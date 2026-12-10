package ru.twilightfox.brewery;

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

        Player p = e.getPlayer();
        for (String line : sub.getStringList("effects")) {
            PotionEffect eff = parsePotionEffect(line);
            if (eff != null) p.addPotionEffect(eff);
        }
        DrinkSpecialEffects.trigger(p, drinkId);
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
            if (!cfgName.isEmpty() && display.equalsIgnoreCase(cfgName)) return key;
        }
        return null;
    }

    private PotionEffect parsePotionEffect(String raw) {
        String[] parts = raw.split("/");
        String keyName = parts[0].trim().toLowerCase(Locale.ROOT);
        PotionEffectType type = Registry.POTION_EFFECT_TYPE.get(NamespacedKey.minecraft(keyName));
        if (type == null) type = PotionEffectType.getByName(parts[0].trim().toUpperCase(Locale.ROOT));
        if (type == null) return null;
        int amp = Math.max(0, (parts.length > 1 ? parseInt(parts[1].trim(), 1) : 1) - 1);
        int sec = parts.length > 2 ? parseInt(parts[2].trim(), 60) : 60;
        return new PotionEffect(type, sec * 20, amp);
    }

    private int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
