package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import java.util.*;

public final class BrewBookFactory {

    private static final Map<String, String> EFF_RU = Map.ofEntries(
            Map.entry("NIGHT_VISION", "Ночное зрение"), Map.entry("SPEED", "Скорость"),
            Map.entry("FIRE_RESISTANCE", "Огнестойкость"), Map.entry("INCREASE_DAMAGE", "Сила"),
            Map.entry("STRENGTH", "Сила"), Map.entry("REGENERATION", "Регенерация"),
            Map.entry("FAST_DIGGING", "Спешка"), Map.entry("HASTE", "Спешка"),
            Map.entry("DAMAGE_RESISTANCE", "Сопротивление"), Map.entry("RESISTANCE", "Сопротивление"),
            Map.entry("SLOW", "Замедление"), Map.entry("SATURATION", "Насыщение"),
            Map.entry("INVISIBILITY", "Невидимость"), Map.entry("WATER_BREATHING", "Подводное дыхание"),
            Map.entry("LUCK", "Удача"), Map.entry("JUMP", "Прыгучесть"),
            Map.entry("SLOW_FALLING", "Плавное падение"), Map.entry("ABSORPTION", "Поглощение"),
            Map.entry("DOLPHINS_GRACE", "Грация дельфина"), Map.entry("HEALTH_BOOST", "Прилив здоровья")
    );

    private BrewBookFactory() {}

    public static ItemStack createRecipeBook(TwilightBreweryPlugin plugin) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        if (!(book.getItemMeta() instanceof BookMeta meta)) return book;

        meta.title(Component.text("Книга рецептов Пивовара", NamedTextColor.GOLD, TextDecoration.BOLD));
        meta.author(Component.text("TwilightFox", NamedTextColor.DARK_PURPLE));
        meta.lore(List.of(Component.text("Полный сборник из 20 рецептов", NamedTextColor.GRAY)));

        List<Component> pages = new ArrayList<>();
        pages.add(Component.text("⚗ КАК ВАРИТЬ В КОТЛЕ\n\n", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                .append(Component.text("1. Котёл с водой на костёр/огонь.\n", NamedTextColor.BLACK))
                .append(Component.text("2. Брось ингредиенты в воду.\n", NamedTextColor.BLACK))
                .append(Component.text("3. ПКМ мёдом/зельем — пена.\n", NamedTextColor.BLACK))
                .append(Component.text("4. ПКМ палкой — мешать (3 раза).\n", NamedTextColor.BLACK))
                .append(Component.text("5. Shift+ПКМ — мини-игра.\n\n", NamedTextColor.BLACK))
                .append(Component.text("Листай далее -> 20 рецептов!", NamedTextColor.DARK_GREEN, TextDecoration.BOLD)));

        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("custom-drinks");
        if (sec != null) {
            int idx = 1;
            for (String key : sec.getKeys(false)) {
                ConfigurationSection sub = sec.getConfigurationSection(key);
                if (sub != null) pages.add(buildRecipePage(idx++, sub));
            }
        }
        meta.pages(pages);
        book.setItemMeta(meta);
        return book;
    }

    private static Component buildRecipePage(int idx, ConfigurationSection sub) {
        String name = sub.getString("name", "Напиток");
        int cook = sub.getInt("cooking-time", 5);
        int dist = sub.getInt("distill-runs", 0);
        int alc = sub.getInt("alcohol", 10);

        Component page = Component.text("№" + idx + " " + name.toUpperCase(Locale.ROOT) + "\n\n", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                .append(Component.text("Состав:\n", NamedTextColor.DARK_GRAY, TextDecoration.BOLD));
        for (String raw : sub.getStringList("ingredients")) {
            String[] p = raw.split("/");
            String itemRu = CauldronHoloFormatter.prettySpecName(p[0].trim());
            String amt = p.length > 1 ? p[1].trim() : "1";
            page = page.append(Component.text("• " + itemRu + " x" + amt + "\n", NamedTextColor.BLACK));
        }
        page = page.append(Component.text("\nВарка: " + cook + "м | Дист: " + dist + " | " + alc + "%\n", NamedTextColor.DARK_BLUE))
                .append(Component.text("Эффекты: ", NamedTextColor.DARK_GREEN, TextDecoration.BOLD));
        List<String> effNames = new ArrayList<>();
        for (String raw : sub.getStringList("effects")) {
            String[] p = raw.split("/");
            String code = p[0].trim().toUpperCase(Locale.ROOT);
            effNames.add(EFF_RU.getOrDefault(code, code));
        }
        return page.append(Component.text(String.join(", ", effNames), NamedTextColor.DARK_GREEN));
    }
}
