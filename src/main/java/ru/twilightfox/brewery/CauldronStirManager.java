package ru.twilightfox.brewery;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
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
                        removeHolo(st);
                        it.remove();
                        continue;
                    }
                    boolean hot = isHeated(b);
                    long elapsedMs = now - st.lastTickMs;
                    st.lastTickMs = now;
                    if (hot) {
                        st.heatedMillis += elapsedMs;
                        st.seconds = (int) (st.heatedMillis / 1000L);
                    }
                    int brewerySec = readBreweryCauldronSeconds(b);
                    if (brewerySec >= 0) {
                        st.seconds = brewerySec;
                        st.heatedMillis = brewerySec * 1000L;
                    }
                    int stage = st.seconds / 50;
                    if (hot && st.stirs < 3 && stage > st.lastPromptStage) {
                        st.lastPromptStage = stage;
                        st.stirWindowUntilMs = now + 15_000L;
                        b.getWorld().playSound(b.getLocation().add(0.5, 1.0, 0.5), Sound.BLOCK_NOTE_BLOCK_PLING, 0.9f, 1.4f);
                    }
                    if (hot && now < st.stirWindowUntilMs && (now - st.lastAlertFxMs) >= 2000L) {
                        st.lastAlertFxMs = now;
                        Location fxLoc = b.getLocation().add(0.5, 0.95, 0.5);
                        b.getWorld().playSound(fxLoc, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.85f, 1.2f);
                        b.getWorld().spawnParticle(Particle.FLAME, fxLoc, 6, 0.22, 0.08, 0.22, 0.01);
                    }
                    updateHolo(st, hot);
                }
            }
        }.runTaskTimer(plugin, 10L, 10L);
    }

    private int readBreweryCauldronSeconds(Block b) {
        try {
            Class<?> cls = Class.forName("com.dre.brewery.BCauldron");
            Object cauldron = cls.getMethod("get", Block.class).invoke(null, b);
            if (cauldron == null) return -1;
            int state = (int) cls.getMethod("getState").invoke(cauldron);
            return state * 60;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onIngredientDrop(ItemSpawnEvent e) {
        new BukkitRunnable() {
            int checks = 0;
            @Override
            public void run() {
                if (!e.getEntity().isValid() || checks++ > 15) { cancel(); return; }
                Block b = e.getEntity().getLocation().getBlock();
                if (b.getType() == Material.WATER_CAULDRON && isHeated(b)) {
                    getOrCreate(b);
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
        if (hand == null) return;

        Material type = hand.getType();
        if (type == Material.HONEY_BOTTLE || type == Material.POTION) {
            if (!isHeated(b)) return;
            Player p = e.getPlayer();
            CauldronState st = getOrCreate(b);
            if (!st.pouring) {
                st.pouring = true;
                p.swingMainHand();
                animatePourJars(b, st);
            }
            return;
        }

        if (type != Material.STICK) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        CauldronState st = getOrCreate(b);
        if (st.stirring) { msg(p, "&8[&6TwilightFox&8] &eВарево уже перемешивается!"); return; }
        if (st.stirs >= 3) { msg(p, "&8[&6TwilightFox&8] &aИдеально перемешано (3/3)!"); return; }
        if (System.currentTimeMillis() > st.stirWindowUntilMs) {
            msg(p, "&8[&6TwilightFox&8] &cКотёл ещё не требует помешивания! Дождись сигнала над котлом.");
            return;
        }

        st.stirWindowUntilMs = 0L;
        st.stirring = true;
        animateStick(p, b, st);
    }

    private void animatePourJars(Block b, CauldronState st) {
        Location center = b.getLocation().add(0.5, 1.15, 0.5);
        ItemDisplay jarA = b.getWorld().spawn(center.clone().add(-0.28, 0.08, 0.0), ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.HONEY_BOTTLE));
            d.setBillboard(Display.Billboard.FIXED);
            d.setPersistent(false);
        });
        ItemDisplay jarB = b.getWorld().spawn(center.clone().add(0.28, 0.08, 0.0), ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.POTION));
            d.setBillboard(Display.Billboard.FIXED);
            d.setPersistent(false);
        });

        new BukkitRunnable() {
            int tick = 0;
            final int total = 35;

            @Override
            public void run() {
                if (tick >= total || !jarA.isValid() || !jarB.isValid() || b.getType() != Material.WATER_CAULDRON) {
                    if (jarA.isValid()) jarA.remove();
                    if (jarB.isValid()) jarB.remove();
                    st.pouring = false;
                    cancel();
                    return;
                }

                double prog = (double) tick / total;
                float shakeX = (float) (java.lang.Math.sin(tick * 2.3) * 0.035);
                float shakeY = (float) (java.lang.Math.cos(tick * 2.9) * 0.04);
                float shakeRot = (float) (java.lang.Math.sin(tick * 2.6) * 0.22);
                float tilt = (float) java.lang.Math.min(1.0, prog * 2.5) * 1.15f + shakeRot;

                jarA.setTransformation(new Transformation(
                        new Vector3f(shakeX, shakeY, 0f),
                        new AxisAngle4f(-tilt, 0f, 0f, 1f),
                        new Vector3f(0.75f, 0.75f, 0.75f),
                        new AxisAngle4f()
                ));
                jarB.setTransformation(new Transformation(
                        new Vector3f(-shakeX, -shakeY, 0f),
                        new AxisAngle4f(tilt, 0f, 0f, 1f),
                        new Vector3f(0.75f, 0.75f, 0.75f),
                        new AxisAngle4f()
                ));

                Location waterTop = b.getLocation().add(0.5, 0.88, 0.5);
                b.getWorld().spawnParticle(Particle.FALLING_HONEY, waterTop.clone().add(-0.12 + shakeX, 0.22, 0), 2, 0.03, 0.02, 0.03, 0.01);
                b.getWorld().spawnParticle(Particle.WITCH, waterTop.clone().add(0.12 - shakeX, 0.22, 0), 2, 0.04, 0.02, 0.04, 0.01);

                b.getWorld().spawnParticle(Particle.BUBBLE_POP, waterTop, 6, 0.22, 0.04, 0.22, 0.02);
                b.getWorld().spawnParticle(Particle.CLOUD, waterTop.clone().add(0, 0.06, 0), 3, 0.18, 0.03, 0.18, 0.01);
                b.getWorld().spawnParticle(Particle.SPLASH, waterTop, 4, 0.2, 0.05, 0.2, 0.03);

                if (tick % 5 == 0) {
                    b.getWorld().playSound(waterTop, Sound.BLOCK_BREWING_STAND_BREW, 0.65f, 1.1f + (float) (prog * 0.4));
                }
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void animateStick(Player p, Block b, CauldronState st) {
        Location center = b.getLocation().add(0.5, 0.78, 0.5);
        Location anchor = p.getLocation().clone();
        Vector dir = center.toVector().subtract(p.getEyeLocation().toVector());
        float baseYaw = (float) java.lang.Math.toDegrees(java.lang.Math.atan2(-dir.getX(), dir.getZ()));

        ItemDisplay stick = b.getWorld().spawn(center, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.STICK));
            d.setBillboard(Display.Billboard.FIXED);
            d.setPersistent(false);
        });

        new BukkitRunnable() {
            int tick = 0;
            @Override
            public void run() {
                if (tick >= 50 || !p.isOnline() || !stick.isValid() || b.getType() != Material.WATER_CAULDRON) {
                    if (stick.isValid()) stick.remove();
                    st.stirring = false;
                    if (p.isOnline()) p.sendActionBar(LegacyComponentSerializer.legacyAmpersand().deserialize(""));
                    if (tick >= 50 && p.isOnline()) {
                        st.stirs++;
                        b.getWorld().playSound(center, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.5f);
                        b.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, center.clone().add(0, 0.35, 0), 18, 0.25, 0.2, 0.25, 0.08);
                        msg(p, "&8[&6TwilightFox&8] &aВы мастерски перемешали варево &f(" + st.stirs + "/3)&a!");
                        updateHolo(st, isHeated(b));
                    }
                    cancel();
                    return;
                }

                double prog = tick / 50.0;
                double eased = prog * prog * (3.0 - 2.0 * prog);
                double ang = eased * java.lang.Math.PI * 6.0;
                double rad = 0.14 + 0.05 * java.lang.Math.sin(prog * java.lang.Math.PI);
                float ox = (float) (java.lang.Math.cos(ang) * rad);
                float oz = (float) (java.lang.Math.sin(ang) * rad);

                stick.setTransformation(new Transformation(
                        new Vector3f(ox, 0.14f, oz),
                        new AxisAngle4f((float) ang, 0f, 1f, 0f),
                        new Vector3f(0.95f, 0.95f, 0.95f),
                        new AxisAngle4f((float) (0.55 + 0.15 * java.lang.Math.sin(ang)), 1f, 0f, 0f)
                ));

                Location pose = anchor.clone();
                pose.setYaw(baseYaw + (float) (java.lang.Math.sin(ang) * 7.5));
                pose.setPitch(38.0f + (float) (java.lang.Math.cos(ang) * 4.5));
                p.teleport(pose);

                if (tick % 4 == 0) {
                    p.swingMainHand();
                    b.getWorld().playSound(center, Sound.ENTITY_GENERIC_SWIM, 0.45f, 1.15f + (float) (prog * 0.35));
                }

                Location pl = center.clone().add(ox * 1.45, 0.16, oz * 1.45);
                b.getWorld().spawnParticle(Particle.BUBBLE_POP, pl, 3, 0.04, 0.04, 0.04, 0.01);
                b.getWorld().spawnParticle(Particle.SPLASH, pl, 2, 0.04, 0.04, 0.04, 0.02);
                if (tick % 3 == 0) b.getWorld().spawnParticle(Particle.WITCH, pl.clone().add(0, 0.1, 0), 1, 0.08, 0.08, 0.08, 0.01);
                if (tick % 5 == 0) b.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, center.clone().add(0, 0.3, 0), 1, 0.1, 0.05, 0.1, 0.01);

                int filled = (int) java.lang.Math.round(prog * 10);
                String bar = "&a" + "█".repeat(filled) + "&8" + "░".repeat(10 - filled);
                p.sendActionBar(LegacyComponentSerializer.legacyAmpersand().deserialize("&d⚗ Помешивание: &8[" + bar + "&8] &f" + (int) (prog * 100) + "%"));
                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public int consumeStirBonus(Location loc) {
        if (loc == null) return 0;
        CauldronState st = activeCauldrons.remove(key(loc));
        if (st == null) return 0;
        removeHolo(st);
        return st.stirs >= 3 ? 2 : (st.stirs > 0 ? 1 : 0);
    }

    private CauldronState getOrCreate(Block b) {
        return activeCauldrons.computeIfAbsent(key(b.getLocation()), k -> {
            TextDisplay td = b.getWorld().spawn(b.getLocation().add(0.5, 1.45, 0.5), TextDisplay.class, d -> {
                d.setBillboard(Display.Billboard.CENTER);
                d.setBackgroundColor(Color.fromARGB(150, 15, 15, 25));
                d.setPersistent(false);
            });
            CauldronState st = new CauldronState(b.getLocation(), td);
            updateHolo(st, isHeated(b));
            return st;
        });
    }

    private void updateHolo(CauldronState st, boolean hot) {
        if (st.holo == null || !st.holo.isValid()) return;
        String t = String.format("%02d:%02d", st.seconds / 60, st.seconds % 60);
        String bar = "&a●".repeat(st.stirs) + "&8○".repeat(3 - st.stirs);
        long remainSec = (st.stirWindowUntilMs - System.currentTimeMillis()) / 1000L;
        String prompt = (hot && remainSec > 0 && st.stirs < 3)
                ? "\n&e&l⚠ ПОМЕШАЙ СЕЙЧАС! &7(" + remainSec + "с)"
                : "";
        String raw = (hot ? "&6🔥 Кипит" : "&7❄ Нет огня") + " &8| &e⏱ " + t + "\n&7Помешивание: " + bar + " &f(" + st.stirs + "/3)" + prompt;
        st.holo.text(LegacyComponentSerializer.legacyAmpersand().deserialize(raw));
    }

    private boolean isHeated(Block b) { return HEAT.contains(b.getRelative(BlockFace.DOWN).getType()); }
    private void msg(Player p, String s) { p.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(s)); }
    private void removeHolo(CauldronState st) { if (st.holo != null && st.holo.isValid()) st.holo.remove(); }
    private String key(Location l) { return l.getWorld().getName() + ":" + l.getBlockX() + ":" + l.getBlockY() + ":" + l.getBlockZ(); }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        CauldronState st = activeCauldrons.remove(key(e.getBlock().getLocation()));
        if (st != null) removeHolo(st);
    }

    public void cleanup() {
        activeCauldrons.values().forEach(this::removeHolo);
        activeCauldrons.clear();
    }

    private static final class CauldronState {
        final Location loc;
        final TextDisplay holo;
        int seconds, stirs, lastPromptStage;
        long heatedMillis = 0L;
        long lastTickMs = System.currentTimeMillis();
        long stirWindowUntilMs = 0L;
        long lastAlertFxMs = 0L;
        boolean stirring, pouring;
        CauldronState(Location loc, TextDisplay holo) { this.loc = loc; this.holo = holo; }
    }
}
