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
        Location baseCenter = cauldron.getLocation().add(0.5, 1.18, 0.5);
        List<Display> displays = new ArrayList<>();

        BlockDisplay foamCap = world.spawn(cauldron.getLocation().add(0.5, 0.84, 0.5), BlockDisplay.class, bd -> {
            bd.setBlock(Material.PURPLE_STAINED_GLASS.createBlockData());
            bd.setPersistent(false);
            bd.addScoreboardTag(DISPLAY_TAG);
            bd.setBrightness(new Display.Brightness(15, 15));
            bd.setTransformation(new Transformation(new Vector3f(-0.34f, 0f, -0.34f), new AxisAngle4f(), new Vector3f(0.68f, 0.08f, 0.68f), new AxisAngle4f()));
        });
        displays.add(foamCap);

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
                d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(0.28f, 1f, 0f, 0.3f), new Vector3f(0.42f), new AxisAngle4f()));
            });
            displays.add(display);
            itemDisplays.add(display);
        }

        ACTIVE_BREWING_DISPLAYS.put(key, displays);
        new BukkitRunnable() {
            int tick = 0;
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
                if (foamCap.isValid()) {
                    float pulse = 0.66f + (float) (Math.sin(tick * 0.18) * 0.04);
                    float rise = (float) (Math.sin(tick * 0.15) * 0.025);
                    foamCap.setTransformation(new Transformation(new Vector3f(-pulse / 2f, rise, -pulse / 2f), new AxisAngle4f((float) (tick * 0.04), 0f, 1f, 0f), new Vector3f(pulse, 0.09f, pulse), new AxisAngle4f()));
                }
                double baseAngle = tick * 0.09;
                double radius = count == 1 ? 0.0 : 0.28;
                float bob = (float) (Math.sin(tick * 0.14) * 0.05);
                for (int i = 0; i < itemDisplays.size(); i++) {
                    ItemDisplay d = itemDisplays.get(i);
                    if (!d.isValid()) continue;
                    double angle = baseAngle + (2.0 * Math.PI * i / itemDisplays.size());
                    d.teleport(baseCenter.clone().add(Math.cos(angle) * radius, bob, Math.sin(angle) * radius));
                    d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f((float) (tick * 0.13), 0.18f, 1f, 0.12f), new Vector3f(0.42f), new AxisAngle4f()));
                }
                if (tick % 6 == 0) {
                    world.spawnParticle(Particle.DUST, baseCenter.clone().subtract(0, 0.18, 0), 4, 0.19, 0.04, 0.19, 0.0, new Particle.DustOptions(Color.fromRGB(0xC2, 0x27, 0xF5), 1.0f));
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
                    st.stirring = false;
                    st.stirs++;
                    Component msg = Component.text("[TwilightBrewery] ", ACCENT_COLOR)
                            .append(Component.text("Варево перемешано (" + st.stirs + "/3)!", NamedTextColor.GREEN))
                            .decoration(TextDecoration.ITALIC, false);
                    p.sendMessage(msg);
                    cancel();
                    return;
                }
                double ang = tick * 0.45;
                stick.teleport(center.clone().add(Math.cos(ang) * 0.22, 0, Math.sin(ang) * 0.22));
                stick.setTransformation(new Transformation(
                        new Vector3f(),
                        new AxisAngle4f(0.35f, (float) Math.sin(ang), 0f, (float) Math.cos(ang)),
                        new Vector3f(0.75f),
                        new AxisAngle4f()
                ));
                b.getWorld().spawnParticle(Particle.SPLASH, center.clone().subtract(0, 0.15, 0), 3, 0.12, 0.02, 0.12, 0.01);
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private static void removeDisplays(List<? extends Display> displays) {
        for (Display d : displays) {
            if (d != null && d.isValid()) {
                d.remove();
            }
        }
    }

    private static String blockKey(Block b) {
        return b.getWorld().getName() + ":" + b.getX() + ":" + b.getY() + ":" + b.getZ();
    }
}
