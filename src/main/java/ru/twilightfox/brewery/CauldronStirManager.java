package ru.twilightfox.brewery;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.*;

public final class CauldronStirManager implements Listener {

    private final TwilightBreweryPlugin plugin;
    private final Map<String, CauldronState> activeCauldrons = new HashMap<>();
    private static final Set<Material> HEAT = Set.of(
            Material.FIRE, Material.SOUL_FIRE, Material.CAMPFIRE,
            Material.SOUL_CAMPFIRE, Material.LAVA, Material.MAGMA_BLOCK
    );

    public CauldronStirManager(TwilightBreweryPlugin plugin) {
        this.plugin = plugin;
        startTimerLoop();
    }

    public CauldronState getState(Block b) {
        return b == null ? null : activeCauldrons.get(key(b));
    }

    public CauldronState getOrCreateState(Block b) {
        return getOrCreate(b);
    }

    public boolean tryPourDrinkFromMenu(Player player, Block b, CauldronState st) {
        if (player == null || b == null || st == null || b.getType() != Material.WATER_CAULDRON) return false;
        var items = CauldronHoloFormatter.collectCauldronItems(b, st.droppedItems);
        var hint = RecipeHintMatcher.findBestMatch(plugin, items);
        if (hint == null || !hint.complete() || st.seconds < hint.cookSeconds()) return false;

        ItemStack bottle = null;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item != null && item.getType() == Material.GLASS_BOTTLE) {
                bottle = item;
                break;
            }
        }
        if (bottle == null) {
            msg(player, "&8[&6TwilightFox&8] &cНужна пустая стеклянная бутылочка в инвентаре!");
            return false;
        }

        int miniBonus = plugin.getMinigameManager() != null
                ? plugin.getMinigameManager().consumeQualityBonus(b.getLocation())
                : 0;
        int overcookSec = Math.max(0, st.seconds - hint.cookSeconds());
        int successScore = Math.max(5, Math.min(100,
                35 + Math.min(3, st.stirs) * 15 + miniBonus * 6 - (overcookSec / 5) * 4));
        int rolledStars = DrinkItemFactory.rollStars(successScore);
        ItemStack drink = DrinkItemFactory.createDrinkItem(plugin, hint.drinkId(), rolledStars, successScore);
        if (drink != null) {
            drink.setAmount(1);
            bottle.setAmount(bottle.getAmount() - 1);
            var overflow = player.getInventory().addItem(drink);
            overflow.values().forEach(left -> b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 1.05, 0.5), left));
            b.getWorld().playSound(b.getLocation().add(0.5, 0.8, 0.5), Sound.ITEM_BOTTLE_FILL, 1.0f, 1.1f);
            String tierLabel = DrinkItemFactory.resolveTierName(rolledStars);
            msg(player, "&8[&6TwilightFox&8] &aВы разлили: &6" + hint.drinkName()
                    + " &7(" + tierLabel + ", &e" + rolledStars + "/5★&7, шанс &d" + successScore + "%&7)");
        }
        st.clearIngredients();
        st.seconds = 0;
        st.stirs = 0;
        b.setType(Material.CAULDRON);
        CauldronAnimations.clearBrewingOrbit(b);
        removeHolo(st);
        activeCauldrons.remove(key(b));
        return true;
    }

    private void startTimerLoop() {
        new BukkitRunnable() {
            @Override
            public void run() {
                long now = System.currentTimeMillis();
                var it = activeCauldrons.entrySet().iterator();
                while (it.hasNext()) {
                    CauldronState st = it.next().getValue();
                    Block b = st.loc.getBlock();
                    if (b.getType() != Material.WATER_CAULDRON) {
                        CauldronAnimations.clearBrewingOrbit(b);
                        removeHolo(st);
                        it.remove();
                        continue;
                    }
                    var inCauldron = CauldronHoloFormatter.collectCauldronItems(b, st.droppedItems);
                    var hint = RecipeHintMatcher.findBestMatch(plugin, inCauldron);
                    boolean ready = isHeated(b) && (hasAllRecipeIngredients(b) || (hint != null && hint.complete()));
                    if (ready) {
                        st.seconds += 1;
                        st.heatedMillis = st.seconds * 1000L;
                    }
                    int stage = st.seconds / 15;
                    if (ready && st.stirs < 3 && stage > st.lastPromptStage) {
                        st.lastPromptStage = stage;
                        st.stirWindowUntilMs = now + 3_000L;
                        b.getWorld().playSound(b.getLocation().add(0.5, 1.0, 0.5), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
                    }
                    if (ready && now < st.stirWindowUntilMs && (now - st.lastAlertFxMs) >= 1000L) {
                        st.lastAlertFxMs = now;
                        Location fx = b.getLocation().add(0.5, 0.95, 0.5);
                        b.getWorld().playSound(fx, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.9f, 1.3f);
                        b.getWorld().spawnParticle(Particle.FLAME, fx, 8, 0.22, 0.08, 0.22, 0.01);
                    }
                    updateHolo(st, ready, inCauldron, hint);
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private boolean hasAllRecipeIngredients(Block b) {
        try {
            Class<?> cls = Class.forName("com.dre.brewery.BCauldron");
            Object cauldron = cls.getMethod("get", Block.class).invoke(null, b);
            if (cauldron == null) return false;
            Object ing = cls.getMethod("getIngredients").invoke(cauldron);
            if (ing == null) return false;
            for (var m : ing.getClass().getMethods()) {
                if (m.getName().equals("hasRecipe") && m.getParameterCount() == 0) {
                    return (boolean) m.invoke(ing);
                }
                if ((m.getName().equals("getCookRecipe") || m.getName().equals("getBestRecipe")) && m.getParameterCount() == 0) {
                    return m.invoke(ing) != null;
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIngredientDrop(ItemSpawnEvent e) {
        ItemStack stack = e.getEntity().getItemStack().clone();
        new BukkitRunnable() {
            int checks = 0;
            @Override
            public void run() {
                if (!e.getEntity().isValid() || checks++ > 15) { cancel(); return; }
                Block b = e.getEntity().getLocation().getBlock();
                if (b.getType() == Material.WATER_CAULDRON && isHeated(b)) {
                    CauldronState st = getOrCreate(b);
                    st.recordIngredient(CauldronHoloFormatter.prettyItemName(stack), stack, stack.getAmount());
                    var items = CauldronHoloFormatter.collectCauldronItems(b, st.droppedItems);
                    var hint = RecipeHintMatcher.findBestMatch(plugin, items);
                    updateHolo(st, hasAllRecipeIngredients(b) || (hint != null && hint.complete()), items, hint);
                    CauldronAnimations.updateBrewingOrbit(plugin, b, new ArrayList<>(st.orbitSamples.values()));
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 2L, 3L);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onStir(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block b = e.getClickedBlock();
        if (b == null || b.getType() != Material.WATER_CAULDRON) return;
        ItemStack hand = e.getItem();
        if (hand == null || hand.getType().isAir()) {
            if (isHeated(b) && plugin.getWorldWidget() != null) {
                e.setCancelled(true);
                e.getPlayer().swingMainHand();
                plugin.getWorldWidget().openOrToggle(e.getPlayer(), b);
            }
            return;
        }
        Material type = hand.getType();
        if (type == Material.GLASS_BOTTLE) {
            CauldronState st = activeCauldrons.get(key(b));
            if (st != null) {
                var items = CauldronHoloFormatter.collectCauldronItems(b, st.droppedItems);
                var hint = RecipeHintMatcher.findBestMatch(plugin, items);
                if (hint != null && hint.complete() && st.seconds >= hint.cookSeconds()) {
                    e.setCancelled(true);
                    int miniBonus = plugin.getMinigameManager() != null
                            ? plugin.getMinigameManager().consumeQualityBonus(b.getLocation())
                            : 0;
                    int overcookSec = Math.max(0, st.seconds - hint.cookSeconds());
                    int successScore = Math.max(5, Math.min(100,
                            35 + Math.min(3, st.stirs) * 15 + miniBonus * 6 - (overcookSec / 5) * 4));
                    int rolledStars = DrinkItemFactory.rollStars(successScore);
                    ItemStack drink = DrinkItemFactory.createDrinkItem(plugin, hint.drinkId(), rolledStars, successScore);
                    if (drink != null) {
                        drink.setAmount(1);
                        hand.setAmount(hand.getAmount() - 1);
                        var overflow = e.getPlayer().getInventory().addItem(drink);
                        overflow.values().forEach(left -> b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 1.05, 0.5), left));
                        b.getWorld().playSound(b.getLocation().add(0.5, 0.8, 0.5), Sound.ITEM_BOTTLE_FILL, 1.0f, 1.1f);
                        String tierLabel = DrinkItemFactory.resolveTierName(rolledStars);
                        msg(e.getPlayer(), "&8[&6TwilightFox&8] &aВы разлили: &6" + hint.drinkName()
                                + " &7(" + tierLabel + ", &e" + rolledStars + "/5★&7, шанс &d" + successScore + "%&7)");
                    }
                    st.clearIngredients();
                    st.seconds = 0;
                    st.stirs = 0;
                    b.setType(Material.CAULDRON);
                    CauldronAnimations.clearBrewingOrbit(b);
                    removeHolo(st);
                    activeCauldrons.remove(key(b));
                    return;
                }
                st.clearIngredients();
                CauldronAnimations.clearBrewingOrbit(b);
            }
            return;
        }
        if ((type == Material.HONEY_BOTTLE || type == Material.POTION) && isHeated(b)) {
            CauldronState st = getOrCreate(b);
            if (!st.pouring) {
                st.pouring = true;
                e.getPlayer().swingMainHand();
                CauldronAnimations.animatePourJars(plugin, b, st);
            }
            return;
        }
        if (type == Material.STICK && isHeated(b)) {
            CauldronState st = getOrCreate(b);
            st.spinUntilMs = System.currentTimeMillis() + 2_200L;
        }
        if (type != Material.STICK) {
            if (isHeated(b) && type.isItem() && type != Material.WATER_BUCKET && type != Material.BUCKET) {
                e.setCancelled(true);
                Player p = e.getPlayer();
                ItemStack snap = hand.clone();
                snap.setAmount(1);
                if (p.getGameMode() != GameMode.CREATIVE) {
                    hand.setAmount(hand.getAmount() - 1);
                }
                p.swingMainHand();
                Location fx = b.getLocation().add(0.5, 0.95, 0.5);
                b.getWorld().playSound(fx, Sound.ENTITY_GENERIC_SPLASH, 0.65f, 1.35f);
                b.getWorld().spawnParticle(Particle.SPLASH, fx, 8, 0.16, 0.05, 0.16, 0.02);

                CauldronState st = getOrCreate(b);
                st.droppedItems.merge(CauldronHoloFormatter.prettyItemName(snap), 1, Integer::sum);
                var items = CauldronHoloFormatter.collectCauldronItems(b, st.droppedItems);
                var hint = RecipeHintMatcher.findBestMatch(plugin, items);
                updateHolo(st, hasAllRecipeIngredients(b) || (hint != null && hint.complete()), items, hint);
                CauldronAnimations.updateBrewingOrbit(plugin, b, resolveOrbitStacks(st.droppedItems, snap));
            }
            return;
        }
        e.setCancelled(true);
        Player p = e.getPlayer();
        CauldronState st = getOrCreate(b);
        if (!st.stirring) {
            st.stirring = true;
            p.swingMainHand();
            CauldronAnimations.animateStick(plugin, p, st.loc.getBlock(), st);
        }
    }

    private List<ItemStack> resolveOrbitStacks(Map<String, Integer> dropped, ItemStack latest) {
        List<ItemStack> list = new ArrayList<>();
        if (latest != null && latest.getType().isItem()) {
            list.add(latest.clone());
        }
        if (dropped != null) {
            for (String label : dropped.keySet()) {
                Material mat = matchMaterialByLabel(label);
                if (mat != null && mat.isItem() && list.stream().noneMatch(i -> i.getType() == mat)) {
                    list.add(new ItemStack(mat));
                }
                if (list.size() >= 6) break;
            }
        }
        return list;
    }

    private Material matchMaterialByLabel(String label) {
        if (label == null) return null;
        String low = label.toLowerCase(Locale.ROOT);
        if (low.contains("пшениц")) return Material.WHEAT;
        if (low.contains("золот") && low.contains("яблок")) return Material.GOLDEN_APPLE;
        if (low.contains("яблок")) return Material.APPLE;
        if (low.contains("свет") && low.contains("ягод")) return Material.GLOW_BERRIES;
        if (low.contains("ягод")) return Material.SWEET_BERRIES;
        if (low.contains("мёд") || low.contains("мед")) return Material.HONEY_BOTTLE;
        if (low.contains("сот")) return Material.HONEYCOMB;
        if (low.contains("сахар")) return Material.SUGAR;
        if (low.contains("огн")) return Material.BLAZE_POWDER;
        if (low.contains("аметист")) return Material.AMETHYST_SHARD;
        if (low.contains("гриб")) return Material.BROWN_MUSHROOM;
        if (low.contains("нарост")) return Material.NETHER_WART;
        if (low.contains("морков")) return Material.GOLDEN_CARROT;
        return Material.matchMaterial(label.toUpperCase(Locale.ROOT).replace(' ', '_'));
    }

    private void unusedNoop() {
        Block b = null;
        Player p = null;
        CauldronState st = null;
        if (st.stirring || st.stirs >= 3 || System.currentTimeMillis() > st.stirWindowUntilMs) {
            msg(p, "&8[&6TwilightFox&8] &cСейчас нельзя перемешать котёл!");
            return;
        }
        st.stirWindowUntilMs = 0L;
        st.stirring = true;
        CauldronAnimations.animateStick(plugin, p, b, st);
    }

    private void updateHolo(CauldronState st, boolean brewing, Map<String, Integer> items, RecipeHintMatcher.HintResult hint) {
        Block b = st.loc.getBlock();
        if (st.holo == null || !st.holo.isValid()) {
            st.holo = b.getWorld().spawn(b.getLocation().add(0.5, 1.75, 0.5), TextDisplay.class, td -> {
                td.setBillboard(Display.Billboard.CENTER);
                td.setPersistent(false);
                td.setShadowed(true);
            });
        }
        String itemsLine = CauldronHoloFormatter.formatIngredientsLine(items);
        String hintLine;
        if (hint == null) {
            hintLine = "&7Добавьте ингредиенты по рецепту";
        } else if (!hint.complete()) {
            hintLine = "&eДля «&6" + hint.drinkName() + "&e» не хватает: &c" + String.join("&7, &c", hint.missing());
        } else if (brewing) {
            int left = Math.max(0, hint.cookSeconds() - st.seconds);
            hintLine = "&a🔥 Варится «&f" + hint.drinkName() + "&a»: &f" + st.seconds + "с &7(осталось ~" + left + "с)";
        } else {
            hintLine = "&c🔥 Разведите огонь под котлом для «&6" + hint.drinkName() + "&c»!";
        }
        String text = "&6⚗ Котёл пивовара &8| &bПомешивания: &f" + st.stirs + "/3\n" + itemsLine + "\n" + hintLine;
        st.holo.text(LegacyComponentSerializer.legacyAmpersand().deserialize(text));
    }

    private CauldronState getOrCreate(Block b) { return activeCauldrons.computeIfAbsent(key(b), k -> new CauldronState(b.getLocation())); }
    private boolean isHeated(Block b) { return HEAT.contains(b.getRelative(BlockFace.DOWN).getType()); }
    private boolean isCauldronActive(Block b) {
        try {
            return Class.forName("com.dre.brewery.BCauldron").getMethod("get", Block.class).invoke(null, b) != null;
        } catch (Throwable ignored) { return false; }
    }
    private String key(Block b) { return b.getWorld().getName() + ":" + b.getX() + ":" + b.getY() + ":" + b.getZ(); }
    private void removeHolo(CauldronState st) { if (st.holo != null && st.holo.isValid()) st.holo.remove(); }
    public int consumeStirBonus(Location loc) {
        if (loc == null) return 0;
        CauldronState st = activeCauldrons.remove(key(loc.getBlock()));
        if (st == null) return 0;
        removeHolo(st);
        return st.stirs;
    }

    public void cleanup() { activeCauldrons.values().forEach(this::removeHolo); activeCauldrons.clear(); }
    private void msg(Player p, String s) { p.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(s)); }
}
