package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class DrinkConsumeListener implements Listener {

    private final TwilightBreweryPlugin plugin;

    public DrinkConsumeListener(TwilightBreweryPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent e) {
        ItemStack item = e.getItem();
        String drinkId = resolveDrinkId(item);
        if (drinkId == null) return;

        ConfigurationSection sub = plugin.getConfig().getConfigurationSection("custom-drinks." + drinkId);
        if (sub == null) return;

        int stars = resolveStars(item);
        Player p = e.getPlayer();

        for (String line : sub.getStringList("effects")) {
            PotionEffect eff = parsePotionEffect(line, stars);
            if (eff != null) p.addPotionEffect(eff);
        }

        if (stars <= 1) {
            int nauseaTicks = ThreadLocalRandom.current().nextInt(5, 11) * 20;
            p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, nauseaTicks, 0));
            p.sendActionBar(Component.text("Вы выпили напиток плохого качества (" + stars + "★) — эффекты слабые!", NamedTextColor.RED));
        } else if (stars <= 3) {
            p.sendActionBar(Component.text("Неплохой напиток (" + stars + "★)!", NamedTextColor.YELLOW));
        } else {
            p.sendActionBar(Component.text("Превосходный напиток (" + stars + "★) — эффекты усилены!", NamedTextColor.GREEN));
        }

        DrinkSpecialEffects.trigger(p, drinkId);
    }

    private int resolveStars(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 3;
        Integer stored = item.getItemMeta().getPersistentDataContainer()
                .get(new NamespacedKey(plugin, DrinkItemFactory.PDC_STARS_KEY), PersistentDataType.INTEGER);
        return stored != null ? Math.max(0, Math.min(5, stored)) : 3;
    }

    private String resolveDrinkId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        var meta = item.getItemMeta();
        String tag = meta.getPersistentDataContainer().get(new NamespacedKey(plugin, DrinkItemFactory.PDC_KEY), PersistentDataType.STRING);
        if (tag != null) return tag;

        if (!meta.hasDisplayName()) return null;
        String display = PlainTextComponentSerializer.plainText().serialize(meta.displayName()).trim();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("custom-drinks");
        if (sec == null) return null;
        for (String key : sec.getKeys(false)) {
            String cfgName = sec.getString(key + ".name", "");
            if (!cfgName.isEmpty() && display.toLowerCase(Locale.ROOT).startsWith(cfgName.toLowerCase(Locale.ROOT))) {
                return key;
            }
        }
        return null;
    }

    private PotionEffect parsePotionEffect(String raw, int stars) {
        String[] parts = raw.split("/");
        String keyName = parts[0].trim().toLowerCase(Locale.ROOT);
        PotionEffectType type = Registry.POTION_EFFECT_TYPE.get(NamespacedKey.minecraft(keyName));
        if (type == null) type = PotionEffectType.getByName(parts[0].trim().toUpperCase(Locale.ROOT));
        if (type == null) return null;

        int baseLevel = parts.length > 1 ? parseInt(parts[1].trim(), 1) : 1;
        int baseSec = parts.length > 2 ? parseInt(parts[2].trim(), 60) : 60;

        int finalSec;
        int finalAmp;
        if (stars <= 1) {
            finalSec = ThreadLocalRandom.current().nextInt(5, 11);
            finalAmp = 0;
        } else if (stars <= 3) {
            finalSec = stars == 2 ? Math.max(12, (int) Math.round(baseSec * 0.7)) : baseSec;
            finalAmp = Math.max(0, baseLevel - 1);
        } else {
            finalSec = stars == 4 ? (int) Math.round(baseSec * 1.25) : (int) Math.round(baseSec * 1.5);
            finalAmp = Math.max(0, baseLevel + (stars == 5 ? 0 : -1));
        }
        return new PotionEffect(type, finalSec * 20, finalAmp);
    }

    private int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
