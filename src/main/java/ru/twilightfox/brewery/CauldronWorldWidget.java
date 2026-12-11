package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CauldronWorldWidget implements Listener {

    public static final String WIDGET_TAG = "twilight_cauldron_widget";
    private static final TextColor ACCENT = TextColor.fromHexString("#C227F5");
    private static final double MAX_DISTANCE_SQ = 36.0;

    private final TwilightBreweryPlugin plugin;
    private final Map<UUID, WidgetSession> sessions = new HashMap<>();
    private final Map<UUID, HitAction> buttonLookup = new HashMap<>();

    public CauldronWorldWidget(TwilightBreweryPlugin plugin) {
        this.plugin = plugin;
        startTrackerTask();
    }

    private void startTrackerTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                var it = sessions.entrySet().iterator();
                while (it.hasNext()) {
                    var entry = it.next();
                    Player p = Bukkit.getPlayer(entry.getKey());
                    WidgetSession ws = entry.getValue();
                    Block b = ws.cauldronLoc.getBlock();
                    if (p == null || !p.isOnline() || b.getType() != Material.WATER_CAULDRON
                            || !p.getWorld().equals(b.getWorld())
                            || p.getLocation().distanceSquared(ws.cauldronLoc.clone().add(0.5, 0.5, 0.5)) > MAX_DISTANCE_SQ) {
                        destroySession(ws);
                        it.remove();
                        continue;
                    }
                    updateVisual(p, ws);
                }
            }
        }.runTaskTimer(plugin, 5L, 5L);
    }

    public void openOrToggle(Player player, Block cauldron) {
        if (cauldron == null || cauldron.getType() != Material.WATER_CAULDRON) return;
        WidgetSession existing = sessions.get(player.getUniqueId());
        if (existing != null && existing.cauldronLoc.equals(cauldron.getLocation())) {
            updateVisual(player, existing);
            return;
        }
        closeFor(player);

        List<String> keys = getRecipeKeys();
        if (keys.isEmpty()) return;

        CauldronStirManager stirMgr = plugin.getStirManager();
        CauldronState st = stirMgr != null ? stirMgr.getOrCreateState(cauldron) : new CauldronState(cauldron.getLocation());
        int idx = st.selectedDrinkId != null ? Math.max(0, keys.indexOf(st.selectedDrinkId)) : 0;
        st.selectedDrinkId = keys.get(idx);

        World world = cauldron.getWorld();
        Location center = cauldron.getLocation().add(0.5, 1.48, 0.5);
        Vector toPlayer = player.getLocation().toVector().subtract(center.toVector()).setY(0);
        if (toPlayer.lengthSquared() < 0.001) toPlayer = new Vector(0, 0, 1);
        toPlayer.normalize();
        Vector right = new Vector(-toPlayer.getZ(), 0, toPlayer.getX()).normalize();

        Location panelLoc = center.clone().add(toPlayer.clone().multiply(0.38));
        TextDisplay panel = world.spawn(panelLoc, TextDisplay.class, td -> {
            td.setVisibleByDefault(false);
            td.setBillboard(Display.Billboard.CENTER);
            td.setAlignment(TextDisplay.TextAlignment.CENTER);
            td.setShadowed(true);
            td.setSeeThrough(false);
            td.setLineWidth(240);
            td.setBackgroundColor(Color.fromARGB(185, 18, 10, 28));
            td.setBrightness(new Display.Brightness(15, 15));
            td.setPersistent(false);
            td.addScoreboardTag(WIDGET_TAG);
        });

        Location btnBase = panelLoc.clone().subtract(0, 0.24, 0);
        Interaction prevBtn = spawnButton(world, btnBase.clone().add(right.clone().multiply(-0.46)), 0.34f, 0.34f);
        Interaction actBtn = spawnButton(world, btnBase.clone(), 0.52f, 0.34f);
        Interaction nextBtn = spawnButton(world, btnBase.clone().add(right.clone().multiply(0.46)), 0.34f, 0.34f);

        WidgetSession ws = new WidgetSession(player.getUniqueId(), cauldron.getLocation(), idx, panel, prevBtn, actBtn, nextBtn);
        sessions.put(player.getUniqueId(), ws);
        buttonLookup.put(prevBtn.getUniqueId(), new HitAction(player.getUniqueId(), ButtonType.PREV));
        buttonLookup.put(actBtn.getUniqueId(), new HitAction(player.getUniqueId(), ButtonType.ACTION));
        buttonLookup.put(nextBtn.getUniqueId(), new HitAction(player.getUniqueId(), ButtonType.NEXT));

        player.showEntity(plugin, panel);
        player.showEntity(plugin, prevBtn);
        player.showEntity(plugin, actBtn);
        player.showEntity(plugin, nextBtn);

        updateVisual(player, ws);
        player.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.35f);
    }

    private Interaction spawnButton(World world, Location loc, float width, float height) {
        return world.spawn(loc, Interaction.class, inter -> {
            inter.setVisibleByDefault(false);
            inter.setInteractionWidth(width);
            inter.setInteractionHeight(height);
            inter.setResponsive(true);
            inter.setPersistent(false);
            inter.addScoreboardTag(WIDGET_TAG);
        });
    }

    private void updateVisual(Player player, WidgetSession ws) {
        if (!ws.panel.isValid()) return;
        List<String> keys = getRecipeKeys();
        if (keys.isEmpty()) return;
        ws.index = ((ws.index % keys.size()) + keys.size()) % keys.size();
        String drinkId = keys.get(ws.index);

        Block b = ws.cauldronLoc.getBlock();
        CauldronStirManager stirMgr = plugin.getStirManager();
        CauldronState st = stirMgr != null ? stirMgr.getOrCreateState(b) : null;
        if (st != null) st.selectedDrinkId = drinkId;

        ConfigurationSection sub = plugin.getConfig().getConfigurationSection("custom-drinks." + drinkId);
        if (sub == null) return;

        String name = sub.getString("name", drinkId);
        int cookMin = sub.getInt("cooking-time", 5);
        int fastSec = plugin.getConfig().getInt("test-fast-cook-seconds", 0);
        int reqSec = fastSec > 0 ? fastSec : cookMin * 60;
        int curSec = st != null ? st.seconds : 0;
        int curStirs = st != null ? st.stirs : 0;

        Map<String, Integer> inCauldron = CauldronHoloFormatter.collectCauldronItems(b, st != null ? st.droppedItems : Map.of());
        Component ingLine = Component.empty();
        List<String> rawIng = sub.getStringList("ingredients");
        for (int i = 0; i < rawIng.size(); i++) {
            String[] p = rawIng.get(i).split("/");
            String label = CauldronHoloFormatter.prettySpecName(p[0].trim());
            int need = p.length > 1 ? parseInt(p[1].trim(), 1) : 1;
            int have = inCauldron.getOrDefault(label, 0);
            if (i > 0) ingLine = ingLine.append(Component.text(" • ", NamedTextColor.DARK_GRAY));
            ingLine = ingLine.append(Component.text(label + " " + have + "/" + need,
                    have >= need ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
        }

        var hint = RecipeHintMatcher.findBestMatch(plugin, inCauldron);
        boolean readyToPour = hint != null && hint.complete() && curSec >= hint.cookSeconds();

        Component actionLabel = readyToPour
                ? Component.text("[ 🧪 РАЗЛИТЬ 1 СКЛЯНКУ ]", NamedTextColor.AQUA, TextDecoration.BOLD)
                : Component.text("[ ➕ ПОЛОЖИТЬ ИЗ ИНВЕНТАРЯ ]", NamedTextColor.GREEN, TextDecoration.BOLD);

        Component text = Component.text("⚗ " + name + " ", ACCENT, TextDecoration.BOLD)
                .append(Component.text("(" + (ws.index + 1) + "/" + keys.size() + ")\n", NamedTextColor.GRAY))
                .append(ingLine)
                .append(Component.text("\nВарка: " + curSec + "/" + reqSec + "с | Помешиваний: " + curStirs + "/3\n", NamedTextColor.LIGHT_PURPLE))
                .append(Component.text("[ ⬅ ]  ", NamedTextColor.GOLD, TextDecoration.BOLD))
                .append(actionLabel)
                .append(Component.text("  [ ➡ ]", NamedTextColor.GOLD, TextDecoration.BOLD));

        ws.panel.text(text);
    }

@EventHandler(priority = EventPriority.HIGH)
    public void onWidgetClick(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        handleButtonHit(e.getPlayer(), e.getRightClicked(), e);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onWidgetAtClick(PlayerInteractAtEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        handleButtonHit(e.getPlayer(), e.getRightClicked(), e);
    }

    private void handleButtonHit(Player player, Entity clicked, Cancellable event) {
        HitAction hit = buttonLookup.get(clicked.getUniqueId());
        if (hit == null) return;
        event.setCancelled(true);
        if (!hit.ownerId.equals(player.getUniqueId())) return;

        WidgetSession ws = sessions.get(player.getUniqueId());
        if (ws == null) return;
        List<String> keys = getRecipeKeys();
        if (keys.isEmpty()) return;

        if (hit.type == ButtonType.PREV) {
            ws.index = (ws.index - 1 + keys.size()) % keys.size();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.1f);
            updateVisual(player, ws);
        } else if (hit.type == ButtonType.NEXT) {
            ws.index = (ws.index + 1) % keys.size();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.25f);
            updateVisual(player, ws);
        } else if (hit.type == ButtonType.ACTION) {
            Block b = ws.cauldronLoc.getBlock();
            CauldronStirManager stirMgr = plugin.getStirManager();
            if (stirMgr == null || b.getType() != Material.WATER_CAULDRON) return;
            CauldronState st = stirMgr.getOrCreateState(b);
            Map<String, Integer> inCauldron = CauldronHoloFormatter.collectCauldronItems(b, st.droppedItems);
            var hint = RecipeHintMatcher.findBestMatch(plugin, inCauldron);
            if (hint != null && hint.complete() && st.seconds >= hint.cookSeconds()) {
                if (stirMgr.tryPourDrinkFromMenu(player, b, st)) {
                    closeFor(player);
                }
                return;
            }
            if (tryDepositNextNeeded(player, b, st, keys.get(ws.index))) {
                updateVisual(player, ws);
            }
        }
    }

    private boolean tryDepositNextNeeded(Player player, Block b, CauldronState st, String drinkId) {
        ConfigurationSection sub = plugin.getConfig().getConfigurationSection("custom-drinks." + drinkId);
        if (sub == null) return false;
        Map<String, Integer> inCauldron = CauldronHoloFormatter.collectCauldronItems(b, st.droppedItems);

        ItemStack mainHand = player.getInventory().getItemInMainHand();
        for (String line : sub.getStringList("ingredients")) {
            String[] p = line.split("/");
            String spec = p[0].trim();
            int need = p.length > 1 ? parseInt(p[1].trim(), 1) : 1;
            String label = CauldronHoloFormatter.prettySpecName(spec);
            int have = inCauldron.getOrDefault(label, 0);
            if (have >= need) continue;

            if (!mainHand.getType().isAir() && CauldronHoloFormatter.prettyItemName(mainHand).equalsIgnoreCase(label)) {
                consumeAndAdd(b, st, mainHand, label);
                return true;
            }
            for (ItemStack slotItem : player.getInventory().getStorageContents()) {
                if (slotItem != null && !slotItem.getType().isAir()
                        && CauldronHoloFormatter.prettyItemName(slotItem).equalsIgnoreCase(label)) {
                    consumeAndAdd(b, st, slotItem, label);
                    return true;
                }
            }
        }
        player.sendActionBar(Component.text("Нет недостающих ингредиентов для этого рецепта!", NamedTextColor.YELLOW));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.8f);
        return false;
    }

    private void consumeAndAdd(Block b, CauldronState st, ItemStack source, String label) {
        ItemStack one = source.clone();
        one.setAmount(1);
        source.setAmount(source.getAmount() - 1);
        st.recordIngredient(label, one, 1);

        Location fx = b.getLocation().add(0.5, 0.95, 0.5);
        b.getWorld().playSound(fx, Sound.ENTITY_GENERIC_SPLASH, 0.7f, 1.35f);
        b.getWorld().spawnParticle(Particle.DUST, fx, 10, 0.2, 0.05, 0.2, 0.0,
                new Particle.DustOptions(Color.fromRGB(0xC2, 0x27, 0xF5), 1.0f));
        CauldronAnimations.updateBrewingOrbit(plugin, b, new ArrayList<>(st.orbitSamples.values()));
    }

    public void closeFor(Player player) {
        if (player == null) return;
        WidgetSession ws = sessions.remove(player.getUniqueId());
        if (ws != null) destroySession(ws);
    }

    private void destroySession(WidgetSession ws) {
        buttonLookup.remove(ws.prevBtn.getUniqueId());
        buttonLookup.remove(ws.actBtn.getUniqueId());
        buttonLookup.remove(ws.nextBtn.getUniqueId());
        if (ws.panel.isValid()) ws.panel.remove();
        if (ws.prevBtn.isValid()) ws.prevBtn.remove();
        if (ws.actBtn.isValid()) ws.actBtn.remove();
        if (ws.nextBtn.isValid()) ws.nextBtn.remove();
    }

    public void shutdown() {
        sessions.values().forEach(this::destroySession);
        sessions.clear();
        buttonLookup.clear();
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e.getScoreboardTags().contains(WIDGET_TAG)) e.remove();
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        closeFor(e.getPlayer());
    }

    private List<String> getRecipeKeys() {
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("custom-drinks");
        return sec == null ? List.of() : new ArrayList<>(sec.getKeys(false));
    }

    private int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }

    private enum ButtonType { PREV, ACTION, NEXT }
    private record HitAction(UUID ownerId, ButtonType type) {}

    private static final class WidgetSession {
        private final UUID ownerId;
        private final Location cauldronLoc;
        private int index;
        private final TextDisplay panel;
        private final Interaction prevBtn;
        private final Interaction actBtn;
        private final Interaction nextBtn;

        private WidgetSession(UUID ownerId, Location cauldronLoc, int index,
                              TextDisplay panel, Interaction prevBtn, Interaction actBtn, Interaction nextBtn) {
            this.ownerId = ownerId;
            this.cauldronLoc = cauldronLoc;
            this.index = index;
            this.panel = panel;
            this.prevBtn = prevBtn;
            this.actBtn = actBtn;
            this.nextBtn = nextBtn;
        }
    }
}
