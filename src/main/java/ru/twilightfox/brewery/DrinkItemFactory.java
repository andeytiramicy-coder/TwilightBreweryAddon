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
import java.util.concurrent.ThreadLocalRandom;

public final class DrinkItemFactory {

    public static final String PDC_KEY = "twilight_drink_id";
    public static final String PDC_STARS_KEY = "twilight_drink_stars";
    public static final String PDC_TIER_KEY = "twilight_drink_tier";
    public static final String PDC_ALCOHOL_KEY = "twilight_drink_alcohol";
    public static final TextColor ACCENT_COLOR = TextColor.fromHexString("#C227F5");
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private DrinkItemFactory() {}

    public static ItemStack createDrinkItem(TwilightBreweryPlugin plugin, String id) {
        return createDrinkItem(plugin, id, 5, 100);
    }

    public static ItemStack createDrinkItem(TwilightBreweryPlugin plugin, String id, int stirs) {
        int approxScore = Math.max(0, Math.min(100, stirs * 25));
        return createDrinkItem(plugin, id, rollStars(approxScore), approxScore);
    }

    public static int rollStars(int successScore) {
        int clamped = Math.max(0, Math.min(100, successScore));
        int roll = ThreadLocalRandom.current().nextInt(100);
        if (clamped >= 80) {
            if (roll < 55) return 5;
            if (roll < 90) return 4;
            return 3;
        } else if (clamped >= 55) {
            if (roll < 15) return 4;
            if (roll < 60) return 3;
            if (roll < 90) return 2;
            return 1;
        } else if (clamped >= 30) {
            if (roll < 35) return 2;
            if (roll < 80) return 1;
            return 0;
        } else {
            return roll < 30 ? 1 : 0;
        }
    }

    public static String resolveTierName(int stars) {
        if (stars <= 1) return "Плохое";
        if (stars <= 3) return "Хорошее";
        return "Отличное";
    }

    public static NamedTextColor resolveTierColor(int stars) {
        if (stars <= 1) return NamedTextColor.RED;
        if (stars <= 3) return NamedTextColor.YELLOW;
        return NamedTextColor.GREEN;
    }

    public static ItemStack createDrinkItem(TwilightBreweryPlugin plugin, String id, int starsInput, int successScore) {
        ConfigurationSection sub = plugin.getConfig().getConfigurationSection("custom-drinks." + id);
        if (sub == null) return null;

        ItemStack item = new ItemStack(Material.POTION);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        if (meta == null) return item;

        int stars = Math.max(0, Math.min(5, starsInput));
        String tierName = resolveTierName(stars);
        NamedTextColor tierColor = resolveTierColor(stars);

        String rawName = sub.getString("name", id);
        int baseAlcohol = sub.getInt("alcohol", 15);
        double mult = switch (stars) {
            case 0 -> 0.50;
            case 1 -> 0.65;
            case 2 -> 0.85;
            case 3 -> 1.00;
            case 4 -> 1.15;
            default -> 1.30;
        };
        int finalAlcohol = Math.max(1, (int) Math.round(baseAlcohol * mult));

        Component titleComponent = parseStyledText(rawName, ACCENT_COLOR)
                .append(Component.text(" " + "★".repeat(stars) + "☆".repeat(5 - stars), NamedTextColor.GOLD))
                .decoration(TextDecoration.ITALIC, false);

        meta.displayName(titleComponent);
        meta.setColor(parseColor(sub.getString("color", "PURPLE")));
        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);

        var pdc = meta.getPersistentDataContainer();
        pdc.set(new NamespacedKey(plugin, PDC_KEY), PersistentDataType.STRING, id);
        pdc.set(new NamespacedKey(plugin, PDC_STARS_KEY), PersistentDataType.INTEGER, stars);
        pdc.set(new NamespacedKey(plugin, PDC_TIER_KEY), PersistentDataType.STRING, tierName);
        pdc.set(new NamespacedKey(plugin, PDC_ALCOHOL_KEY), PersistentDataType.INTEGER, finalAlcohol);

        List<Component> lore = new ArrayList<>();
        for (String line : sub.getStringList("lore")) {
            lore.add(parseStyledText(line, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        }
        lore.add(Component.empty());
        lore.add(Component.text("Качество: ", NamedTextColor.GRAY)
                .append(Component.text(tierName + " (" + stars + "/5 ★)", tierColor))
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Крепость: ", NamedTextColor.GRAY)
                .append(Component.text(finalAlcohol + "%", NamedTextColor.WHITE))
                .append(Component.text(" | Шанс варки: ", NamedTextColor.GRAY))
                .append(Component.text(Math.max(0, Math.min(100, successScore)) + "%", ACCENT_COLOR))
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
