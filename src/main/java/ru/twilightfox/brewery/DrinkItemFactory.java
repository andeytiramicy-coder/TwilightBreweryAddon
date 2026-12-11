package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class DrinkItemFactory {

    public static final String PDC_KEY = "twilight_drink_id";
    public static final TextColor ACCENT_COLOR = TextColor.fromHexString("#C227F5");
    private static final MiniMessage MM = MiniMessage.miniMessage();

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
        String rawName = sub.getString("name", id);
        int alcohol = sub.getInt("alcohol", 15);

        Component titleComponent = parseStyledText(rawName, ACCENT_COLOR)
                .append(Component.text(" " + "★".repeat(stars) + "☆".repeat(3 - stars), NamedTextColor.GOLD))
                .decoration(TextDecoration.ITALIC, false);

        meta.displayName(titleComponent);
        meta.setColor(parseColor(sub.getString("color", "PURPLE")));
        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, PDC_KEY), PersistentDataType.STRING, id);

        List<Component> lore = new ArrayList<>();
        for (String line : sub.getStringList("lore")) {
            lore.add(parseStyledText(line, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        }
        lore.add(Component.empty());
        lore.add(Component.text("Качество: ", NamedTextColor.GRAY)
                .append(Component.text(stars + "/3 ★", ACCENT_COLOR))
                .append(Component.text(" | Крепость: ", NamedTextColor.GRAY))
                .append(Component.text(alcohol + "%", NamedTextColor.WHITE))
                .decoration(TextDecoration.ITALIC, false));

        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static Component parseStyledText(String raw, TextColor defaultColor) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty().decoration(TextDecoration.ITALIC, false);
        }
        if (raw.contains("<") && raw.contains(">")) {
            return MM.deserialize(raw).colorIfAbsent(defaultColor).decoration(TextDecoration.ITALIC, false);
        }
        if (raw.contains("&") || raw.contains("§")) {
            return LegacyComponentSerializer.legacyAmpersand()
                    .deserialize(raw.replace('§', '&'))
                    .colorIfAbsent(defaultColor)
                    .decoration(TextDecoration.ITALIC, false);
        }
        return Component.text(raw, defaultColor).decoration(TextDecoration.ITALIC, false);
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
            default -> Color.fromRGB(0xC2, 0x27, 0xF5);
        };
    }
}
