package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class DrinkItemFactory {

    public static final String PDC_KEY = "twilight_drink_id";

    private DrinkItemFactory() {}

    public static ItemStack createDrinkItem(TwilightBreweryPlugin plugin, String id) {
        return createDrinkItem(plugin, id, 3);
    }

    public static ItemStack createDrinkItem(TwilightBreweryPlugin plugin, String id, int stirs) {
        ConfigurationSection sub = plugin.getConfig().getConfigurationSection("custom-drinks." + id);
        if (sub == null) return null;

        ItemStack item = new ItemStack(Material.POTION);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        if (meta == null) return item;

        int stars = Math.max(0, Math.min(3, stirs));
        String name = sub.getString("name", id);
        int alcohol = sub.getInt("alcohol", 15);
        meta.displayName(Component.text(name + " " + "★".repeat(stars) + "☆".repeat(3 - stars), NamedTextColor.GOLD));
        meta.setColor(parseColor(sub.getString("color", "PURPLE")));
        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, PDC_KEY), PersistentDataType.STRING, id);

        List<Component> lore = new ArrayList<>();
        for (String line : sub.getStringList("lore")) {
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize(line));
        }
        lore.add(Component.text("Качество: " + stars + "/3 ★ | Крепость: " + alcohol + "%", NamedTextColor.GRAY));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static Color parseColor(String name) {
        return switch (name.toUpperCase()) {
            case "GOLD", "ORANGE" -> Color.ORANGE;
            case "YELLOW" -> Color.YELLOW;
            case "AQUA", "DARK_AQUA" -> Color.AQUA;
            case "BLUE" -> Color.BLUE;
            case "GREEN", "DARK_GREEN" -> Color.GREEN;
            case "RED", "DARK_RED" -> Color.RED;
            case "LIGHT_PURPLE" -> Color.FUCHSIA;
            case "WHITE" -> Color.WHITE;
            case "DARK_GRAY" -> Color.GRAY;
            default -> Color.PURPLE;
        };
    }
}
