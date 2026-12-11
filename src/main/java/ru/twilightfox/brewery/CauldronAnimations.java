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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CauldronAnimations {

    public static final String DISPLAY_TAG = "twilight_brewery_display";
    private static final TextColor ACCENT_COLOR = TextColor.fromHexString("#C227F5");
    private static final Map<String, List<Display>> ACTIVE_BREWING_DISPLAYS = new HashMap<>();

    private CauldronAnimations() {}

    public static void updateBrewingOrbit(TwilightBreweryPlugin plugin, Block cauldron, List<ItemStack> ingredients) {
        String key = blockKey(cauldron);
        clearBrewingOrbit(cauldron);
        if (ingredients == null || ingredients.isEmpty()) {
            return;
        }

        World world = cauldron.getWorld();
        Location baseCenter = cauldron.getLocation().add(0.5, 0.94, 0.5);
        List<Display> displays = new ArrayList<>();

        List<ItemDisplay> itemDisplays = new ArrayList<>();
        int count = Math.min(ingredients.size(), 6);
        for (int i = 0; i < count; i++) {
            ItemStack sample = ingredients.get(i).clone();
            sample.setAmount(1);
            ItemDisplay display = world.spawn(baseCenter, ItemDisplay.class, d -> {
                d.setItemStack(sample);
                d.setBillboard(Display.Billboard.FIXED);
                d.setPersistent(false);
                d.addScoreboardTag(DISPLAY_TAG);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(1.35f, 1f, 0f, 0.2f), new Vector3f(0.38f), new AxisAngle4f()));
            });
            displays.add(display);
            itemDisplays.add(display);
        }

        ACTIVE_BREWING_DISPLAYS.put(key, displays);
        new BukkitRunnable() {
            int tick = 0;
            double orbitAngle = 0.0;
            @Override
            public void run() {
                List<Display> tracked = ACTIVE_BREWING_DISPLAYS.get(key);
                if (tracked == null || tracked != displays || (cauldron.getType() != Material.CAULDRON && cauldron.getType() != Material.WATER_CAULDRON)) {
                    removeDisplays(displays);
                    ACTIVE_BREWING_DISPLAYS.remove(key, displays);
                    cancel();
                    return;
                }
                tick++;
                CauldronState st = plugin.getStirManager() != null ? plugin.getStirManager().getState(cauldron) : null;
                boolean spinning = st != null && (st.stirring || System.currentTimeMillis() < st.spinUntilMs);
                orbitAngle += spinning ? 0.34 : 0.015;
                double radius = count == 1 ? (spinning ? 0.14 : 0.04) : (spinning ? 0.26 : 0.21);
                for (int i = 0; i < itemDisplays.size(); i++) {
                    ItemDisplay d = itemDisplays.get(i);
                    if (!d.isValid()) continue;
                    double phase = i * 1.35;
                    double angle = orbitAngle + (2.0 * Math.PI * i / itemDisplays.size());
                    double driftX = spinning ? 0.0 : Math.sin(tick * 0.07 + phase) * 0.035;
                    double driftZ = spinning ? 0.0 : Math.cos(tick * 0.06 + phase) * 0.035;
                    float bob = (float) (Math.sin(tick * 0.12 + phase) * (spinning ? 0.045 : 0.025));
                    d.teleport(baseCenter.clone().add(Math.cos(angle) * radius + driftX, bob, Math.sin(angle) * radius + driftZ));
                    float spinRot = spinning ? (float) (tick * 0.28 + phase) : (float) (Math.sin(tick * 0.05 + phase) * 0.35);
                    d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(1.38f, 1f, 0f, 0.18f), new Vector3f(0.38f), new AxisAngle4f(spinRot, 0f, 0f, 1f)));
                }
                if (tick % 4 == 0) {
                    world.spawnParticle(Particle.DUST, baseCenter.clone().add(0, 0.02, 0), spinning ? 6 : 3, 0.21, 0.03, 0.21, 0.0, new Particle.DustOptions(Color.fromRGB(0xC2, 0x27, 0xF5), spinning ? 1.05f : 0.85f));
                }
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    public static void clearBrewingOrbit(Block cauldron) {
        if (cauldron == null) return;
        List<Display> list = ACTIVE_BREWING_DISPLAYS.remove(blockKey(cauldron));
        if (list != null) {
            cauldron.getWorld().spawnParticle(Particle.DUST, cauldron.getLocation().add(0.5, 0.95, 0.5), 14, 0.22, 0.12, 0.22, 0.02, new Particle.DustOptions(Color.fromRGB(0xC2, 0x27, 0xF5), 1.15f));
            removeDisplays(list);
        }
    }

    public static void cleanupAllDisplays() {
        ACTIVE_BREWING_DISPLAYS.values().forEach(CauldronAnimations::removeDisplays);
        ACTIVE_BREWING_DISPLAYS.clear();
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getScoreboardTags().contains(DISPLAY_TAG)) {
                    entity.remove();
                }
            }
        }
    }

    public static void animatePourJars(TwilightBreweryPlugin plugin, Block b, CauldronState st) {
        Location center = b.getLocation().add(0.5, 1.25, 0.5);
        ItemDisplay jar = b.getWorld().spawn(center, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.HONEY_BOTTLE));
            d.setBillboard(Display.Billboard.FIXED);
            d.setPersistent(false);
            d.addScoreboardTag(DISPLAY_TAG);
        });
        b.getWorld().playSound(center, Sound.ITEM_BOTTLE_EMPTY, 0.8f, 1.15f);

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (tick++ >= 24 || !jar.isValid()) {
                    if (jar.isValid()) jar.remove();
                    st.pouring = false;
                    cancel();
                    return;
                }
                float tilt = Math.min(1.65f, tick * 0.09f);
                jar.setTransformation(new Transformation(
                        new Vector3f(0f, -0.05f, 0f),
                        new AxisAngle4f(-tilt, 0f, 0f, 1f),
                        new Vector3f(0.68f),
                        new AxisAngle4f()
                ));
                b.getWorld().spawnParticle(Particle.FALLING_HONEY, center.clone().subtract(0.12, 0.1, 0), 2, 0.04, 0.04, 0.04, 0.01);
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public static void animateStick(TwilightBreweryPlugin plugin, Player p, Block b, CauldronState st) {
        Location center = b.getLocation().add(0.5, 1.05, 0.5);
        ItemDisplay stick = b.getWorld().spawn(center, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.STICK));
            d.setBillboard(Display.Billboard.FIXED);
            d.setPersistent(false);
            d.addScoreboardTag(DISPLAY_TAG);
        });
        b.getWorld().playSound(center, Sound.BLOCK_BREWING_STAND_BREW, 0.7f, 1.2f);

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (tick++ >= 28 || !stick.isValid()) {
                    if (stick.isValid()) stick.remove();
                    cancel();
                    return;
                }
                double angle = tick * 0.45;
                Location target = center.clone().add(Math.cos(angle) * 0.22, Math.sin(tick * 0.2) * 0.04, Math.sin(angle) * 0.22);
                stick.teleport(target);
                stick.setTransformation(new Transformation(
                        new Vector3f(),
                        new AxisAngle4f((float) angle, 0f, 1f, 0.35f),
                        new Vector3f(0.55f),
                        new AxisAngle4f()
                ));
                b.getWorld().spawnParticle(Particle.SPLASH, target, 3, 0.08, 0.05, 0.08, 0.02);
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private static String blockKey(Block b) {
        return b.getWorld().getName() + ":" + b.getX() + ":" + b.getY() + ":" + b.getZ();
    }

    private static void removeDisplays(List<Display> list) {
        for (Display d : list) {
            if (d != null && d.isValid()) {
                d.remove();
            }
        }
    }
}
