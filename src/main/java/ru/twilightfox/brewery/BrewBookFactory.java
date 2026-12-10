package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.util.List;

public final class BrewBookFactory {

    private BrewBookFactory() {
    }

    public static ItemStack createRecipeBook(TwilightBreweryPlugin plugin) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        if (!(book.getItemMeta() instanceof BookMeta meta)) {
            return book;
        }

        boolean ia = plugin.isItemsAdderEnabled();
        meta.title(Component.text("Книга рецептов Пивовара", NamedTextColor.GOLD, TextDecoration.BOLD));
        meta.author(Component.text("TwilightFox", NamedTextColor.DARK_PURPLE));
        meta.lore(List.of(
                Component.text("Руководство по варке и рецептам", NamedTextColor.GRAY),
                Component.text(ia ? "Режим: ItemsAdder активен" : "Режим: Ванильные аналоги", NamedTextColor.DARK_AQUA)
        ));

        Component p1 = Component.text("⚗ КАК ВАРИТЬ В КОТЛЕ\n\n", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                .append(Component.text("1. Поставь котёл с водой на костёр или огонь.\n", NamedTextColor.BLACK))
                .append(Component.text("2. Брось ингредиенты в воду (клавиша Q).\n", NamedTextColor.BLACK))
                .append(Component.text("3. ПКМ банкой мёда/зелья — вспенить варево.\n", NamedTextColor.BLACK))
                .append(Component.text("4. ПКМ палкой — мешать (до 3 раз, +★).\n", NamedTextColor.BLACK))
                .append(Component.text("5. Shift+ПКМ — мини-игра температуры.", NamedTextColor.BLACK));

        String moonBerry = ia ? "3x Лунная ягода (IA)" : "2x Светящиеся ягоды";
        Component p2 = Component.text("✦ СУМЕРЕЧНЫЙ НЕКТАР\n\n", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                .append(Component.text("Ингредиенты:\n", NamedTextColor.DARK_GRAY, TextDecoration.BOLD))
                .append(Component.text("• " + moonBerry + "\n• 1x Бутылочка мёда\n\n", NamedTextColor.BLACK))
                .append(Component.text("Варка: 8 мин | Дист.: 1\n", NamedTextColor.DARK_BLUE))
                .append(Component.text("Эффекты: Ночное зрение и Скорость.", NamedTextColor.DARK_GREEN));

        String emberRoot = ia ? "2x Огненный корень (IA)" : "5x Пшеница";
        Component p3 = Component.text("✦ ОГНЕННЫЙ ВИСКИ ЛИСА\n\n", NamedTextColor.GOLD, TextDecoration.BOLD)
                .append(Component.text("Ингредиенты:\n", NamedTextColor.DARK_GRAY, TextDecoration.BOLD))
                .append(Component.text("• " + emberRoot + "\n• 1x Огненный порошок\n\n", NamedTextColor.BLACK))
                .append(Component.text("Варка: 12 мин | Дист.: 2\n", NamedTextColor.DARK_BLUE))
                .append(Component.text("Эффекты: Огнестойкость и Сила.", NamedTextColor.DARK_RED));

        String silverLeaf = ia ? "1x Серебряный лист (IA)" : "6x Яблоко";
        Component p4 = Component.text("✦ ТУМАННЫЙ СИДР\n\n", NamedTextColor.DARK_AQUA, TextDecoration.BOLD)
                .append(Component.text("Ингредиенты:\n", NamedTextColor.DARK_GRAY, TextDecoration.BOLD))
                .append(Component.text("• " + silverLeaf + "\n\n", NamedTextColor.BLACK))
                .append(Component.text("Варка: 5 мин | Дист.: 0\n", NamedTextColor.DARK_BLUE))
                .append(Component.text("Эффекты: Регенерация и Плавное падение.", NamedTextColor.DARK_GREEN));

        meta.pages(List.of(p1, p2, p3, p4));
        book.setItemMeta(meta);
        return book;
    }
}
