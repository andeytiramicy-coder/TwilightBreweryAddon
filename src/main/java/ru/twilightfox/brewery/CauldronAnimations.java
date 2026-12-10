package ru.twilightfox.brewery;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public final class CauldronAnimations {

    private CauldronAnimations() {}

    public static void animatePourJars(TwilightBreweryPlugin plugin, Block b, CauldronState st) {
        Location center = b.getLocation().add(0.5, 1.15, 0.5);
        ItemDisplay jar = b.getWorld().spawn(center, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.HONEY_BOTTLE));
            d.setBillboard(Display.Billboard.FIXED);
            d.setPersistent(false);
        });
        new BukkitRunnable() {
            int tick = 0;
            @Override
            public void run() {
                if (tick++ >= 25 || !jar.isValid()) {
                    if (jar.isValid()) jar.remove();
                    st.pouring = false;
                    cancel();
                    return;
                }
                jar.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(-1.1f, 0f, 0f, 1f), new Vector3f(0.75f), new AxisAngle4f()));
                b.getWorld().spawnParticle(Particle.FALLING_HONEY, center, 2, 0.05, 0.05, 0.05, 0.01);
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public static void animateStick(TwilightBreweryPlugin plugin, Player p, Block b, CauldronState st) {
        Location center = b.getLocation().add(0.5, 1.05, 0.5);
        ItemDisplay stick = b.getWorld().spawn(center, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(Material.STICK));
            d.setBillboard(Display.Billboard.FIXED);
            d.setPersistent(false);
        });
        new BukkitRunnable() {
            int tick = 0;
            @Override
            public void run() {
                if (tick++ >= 30 || !stick.isValid()) {
                    if (stick.isValid()) stick.remove();
                    st.stirring = false;
                    st.stirs++;
                    p.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&8[&6TwilightFox&8] &aПеремешано (" + st.stirs + "/3)!"));
                    cancel();
                    return;
                }
                double ang = tick * 0.45;
                stick.teleport(center.clone().add(java.lang.Math.cos(ang) * 0.22, 0, java.lang.Math.sin(ang) * 0.22));
                b.getWorld().spawnParticle(Particle.SPLASH, center.clone().subtract(0, 0.15, 0), 3, 0.12, 0.02, 0.12, 0.01);
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}
