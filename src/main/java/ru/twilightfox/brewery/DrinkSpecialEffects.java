package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class DrinkSpecialEffects {

    private DrinkSpecialEffects() {}

    public static void trigger(Player p, String id) {
        Location loc = p.getLocation();
        World w = p.getWorld();
        switch (id) {
            case "fox_fire_whiskey", "dragon_breath_rum", "ember_mulled_wine" -> {
                p.setFireTicks(0);
                w.spawnParticle(Particle.FLAME, loc.add(0, 1, 0), 25, 0.4, 0.5, 0.4, 0.05);
                w.playSound(loc, Sound.ENTITY_BLAZE_SHOOT, 0.8f, 1.2f);
                p.sendActionBar(Component.text("🔥 Огненная мощь согревает кровь!", NamedTextColor.GOLD));
            }
            case "shadow_absinthe", "twilight_nectar", "twilight_royal_elixir" -> {
                p.setVelocity(loc.getDirection().multiply(1.1).setY(0.35));
                w.spawnParticle(Particle.WITCH, loc.add(0, 1, 0), 30, 0.4, 0.5, 0.4, 0.05);
                w.playSound(loc, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.3f);
                p.sendActionBar(Component.text("✨ Сумеречный рывок активирован!", NamedTextColor.LIGHT_PURPLE));
            }
            case "mist_cider", "silver_mead", "elven_dew_wine", "honey_kvass" -> {
                clearBadEffects(p);
                p.setFoodLevel(Math.min(20, p.getFoodLevel() + 6));
                p.setSaturation(Math.min(20f, p.getSaturation() + 6f));
                w.spawnParticle(Particle.HEART, loc.add(0, 1.5, 0), 8, 0.4, 0.3, 0.4);
                w.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
                p.sendActionBar(Component.text("🌿 Очищение и прилив бодрости!", NamedTextColor.GREEN));
            }
            case "frost_berry_liqueur", "abyssal_vodka" -> {
                p.setRemainingAir(p.getMaximumAir());
                w.spawnParticle(Particle.SNOWFLAKE, loc.add(0, 1, 0), 25, 0.5, 0.5, 0.5, 0.03);
                w.playSound(loc, Sound.BLOCK_GLASS_BREAK, 0.7f, 1.5f);
                p.sendActionBar(Component.text("❄ Ледяная свежесть глубин!", NamedTextColor.AQUA));
            }
            default -> {
                p.heal(4.0);
                w.spawnParticle(Particle.END_ROD, loc.add(0, 1, 0), 18, 0.4, 0.5, 0.4, 0.04);
                w.playSound(loc, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
                p.sendActionBar(Component.text("🍺 Отличный глоток таверны!", NamedTextColor.YELLOW));
            }
        }
    }

    private static void clearBadEffects(Player p) {
        for (PotionEffect eff : p.getActivePotionEffects()) {
            PotionEffectType t = eff.getType();
            if (t == PotionEffectType.POISON || t == PotionEffectType.WITHER || t == PotionEffectType.SLOWNESS
                    || t == PotionEffectType.WEAKNESS || t == PotionEffectType.BLINDNESS || t == PotionEffectType.NAUSEA) {
                p.removePotionEffect(t);
            }
        }
    }
}
