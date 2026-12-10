package ru.twilightfox.brewery;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

public final class CauldronHoloFormatter {

    private static final Map<Material, String> RU_NAMES = Map.ofEntries(
            Map.entry(Material.WHEAT, "Пшеница"), Map.entry(Material.APPLE, "Яблоко"),
            Map.entry(Material.GLOW_BERRIES, "Свет. ягоды"), Map.entry(Material.SWEET_BERRIES, "Слад. ягоды"),
            Map.entry(Material.HONEY_BOTTLE, "Бутылочка мёда"), Map.entry(Material.HONEYCOMB, "Соты"),
            Map.entry(Material.SUGAR, "Сахар"), Map.entry(Material.SUGAR_CANE, "Тростник"),
            Map.entry(Material.BLAZE_POWDER, "Огн. порошок"), Map.entry(Material.COCOA_BEANS, "Какао-бобы"),
            Map.entry(Material.COAL, "Уголь"), Map.entry(Material.AMETHYST_SHARD, "Аметист"),
            Map.entry(Material.PACKED_ICE, "Плотный лёд"), Map.entry(Material.DRAGON_BREATH, "Дыхание дракона"),
            Map.entry(Material.MAGMA_CREAM, "Сгусток магмы"), Map.entry(Material.MOSS_BLOCK, "Мох"),
            Map.entry(Material.BROWN_MUSHROOM, "Коричн. гриб"), Map.entry(Material.FERMENTED_SPIDER_EYE, "Марин. глаз"),
            Map.entry(Material.GOLDEN_APPLE, "Золотое яблоко"), Map.entry(Material.ENCHANTED_GOLDEN_APPLE, "Зачар. яблоко"),
            Map.entry(Material.GLOWSTONE_DUST, "Светопыль"), Map.entry(Material.PHANTOM_MEMBRANE, "Мембрана фантома"),
            Map.entry(Material.ENDER_PEARL, "Жемчуг Края"), Map.entry(Material.PINK_PETALS, "Розовые лепестки"),
            Map.entry(Material.POTATO, "Картофель"), Map.entry(Material.PRISMARINE_CRYSTALS, "Призмарин"),
            Map.entry(Material.KELP, "Ламинария"), Map.entry(Material.BREAD, "Хлеб"),
            Map.entry(Material.NETHER_WART, "Нарост Незера"), Map.entry(Material.CRIMSON_FUNGUS, "Багровый гриб"),
            Map.entry(Material.REDSTONE, "Редстоун"), Map.entry(Material.GLOW_INK_SAC, "Свет. чернила"),
            Map.entry(Material.DARK_OAK_LOG, "Тёмный дуб"), Map.entry(Material.GOLDEN_CARROT, "Золотая морковь")
    );

    private CauldronHoloFormatter() {}

    public static String formatIngredientsLine(Block b, Map<String, Integer> fallbackItems) {
        Map<String, Integer> items = readFromBrewery(b);
        if (items.isEmpty() && fallbackItems != null) items = fallbackItems;
        if (items.isEmpty()) return "&7В котле: &8пусто";
        List<String> parts = new ArrayList<>();
        for (var entry : items.entrySet()) {
            parts.add("&e" + entry.getKey() + " &fx" + entry.getValue());
        }
        return "&7В котле: " + String.join("&7, ", parts);
    }

    public static String prettyItemName(ItemStack stack) {
        if (stack == null) return "Предмет";
        if (stack.hasItemMeta() && stack.getItemMeta().hasDisplayName()) {
            return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                    .serialize(stack.getItemMeta().displayName());
        }
        return RU_NAMES.getOrDefault(stack.getType(), stack.getType().name().toLowerCase(Locale.ROOT).replace('_', ' '));
    }

    private static Map<String, Integer> readFromBrewery(Block b) {
        Map<String, Integer> out = new LinkedHashMap<>();
        try {
            Class<?> cls = Class.forName("com.dre.brewery.BCauldron");
            Object cauldron = cls.getMethod("get", Block.class).invoke(null, b);
            if (cauldron == null) return out;
            Object ingObj = cls.getMethod("getIngredients").invoke(cauldron);
            if (ingObj == null) return out;
            for (Field f : ingObj.getClass().getDeclaredFields()) {
                f.setAccessible(true);
                Object val = f.get(ingObj);
                if (val instanceof Collection<?> col) {
                    for (Object item : col) {
                        if (item == null) continue;
                        int amt = getInt(item, "getAmount", 1);
                        String label = resolveIngredientLabel(item);
                        out.merge(label, amt, Integer::sum);
                    }
                    if (!out.isEmpty()) break;
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static String resolveIngredientLabel(Object item) {
        try {
            Method mMat = item.getClass().getMethod("getMaterial");
            Object mat = mMat.invoke(item);
            if (mat instanceof Material m) return RU_NAMES.getOrDefault(m, m.name().toLowerCase(Locale.ROOT));
        } catch (Throwable ignored) {}
        try {
            Method mId = item.getClass().getMethod("getItemId");
            Object id = mId.invoke(item);
            if (id != null) return String.valueOf(id);
        } catch (Throwable ignored) {}
        return item.getClass().getSimpleName();
    }

    private static int getInt(Object obj, String method, int def) {
        try {
            return (int) obj.getClass().getMethod(method).invoke(obj);
        } catch (Throwable ignored) {
            return def;
        }
    }
}
