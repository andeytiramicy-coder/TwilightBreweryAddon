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
            Map.entry(Material.DARK_OAK_LOG, "Тёмный дуб"), Map.entry(Material.GOLDEN_CARROT, "Золотая морковь"),
            Map.entry(Material.CRYING_OBSIDIAN, "Плачущий обсидиан"), Map.entry(Material.OBSIDIAN, "Обсидиан"),
            Map.entry(Material.BEETROOT, "Свёкла"), Map.entry(Material.EMERALD, "Изумруд"),
            Map.entry(Material.FERN, "Папоротник"), Map.entry(Material.GHAST_TEAR, "Слеза гаста"),
            Map.entry(Material.CACTUS, "Кактус"), Map.entry(Material.CHORUS_FRUIT, "Плод хоруса"),
            Map.entry(Material.GOLD_NUGGET, "Золотой самородок")
    );

    private static final Map<String, String> CUSTOM_RU = Map.of(
            "moon_berry", "Лунная ягода",
            "ember_root", "Огненный корень",
            "silver_leaf", "Серебряный лист"
    );

    private CauldronHoloFormatter() {}

    public static Map<String, Integer> collectCauldronItems(Block b, Map<String, Integer> fallback) {
        Map<String, Integer> merged = new LinkedHashMap<>();
        if (fallback != null && !fallback.isEmpty()) {
            merged.putAll(fallback);
        }
        Map<String, Integer> breweryItems = readFromBrewery(b);
        for (var e : breweryItems.entrySet()) {
            merged.merge(e.getKey(), e.getValue(), Math::max);
        }
        return merged;
    }

    public static String formatIngredientsLine(Map<String, Integer> items) {
        if (items == null || items.isEmpty()) return "&7В котле: &8пусто";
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

    public static String prettySpecName(String spec) {
        String clean = spec.contains(":") ? spec.substring(spec.lastIndexOf(':') + 1) : spec;
        if (CUSTOM_RU.containsKey(clean.toLowerCase(Locale.ROOT))) return CUSTOM_RU.get(clean.toLowerCase(Locale.ROOT));
        Material mat = Material.matchMaterial(clean);
        return mat != null ? RU_NAMES.getOrDefault(mat, clean) : clean;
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
                if (f.get(ingObj) instanceof Collection<?> col) {
                    for (Object item : col) {
                        if (item != null) out.merge(resolveLabel(item), getInt(item, "getAmount", 1), Integer::sum);
                    }
                    if (!out.isEmpty()) break;
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static String resolveLabel(Object item) {
        try {
            Object mat = item.getClass().getMethod("getMaterial").invoke(item);
            if (mat instanceof Material m) return RU_NAMES.getOrDefault(m, m.name().toLowerCase(Locale.ROOT));
        } catch (Throwable ignored) {}
        try {
            Object id = item.getClass().getMethod("getItemId").invoke(item);
            if (id != null) return prettySpecName(String.valueOf(id));
        } catch (Throwable ignored) {}
        return item.getClass().getSimpleName();
    }

    private static int getInt(Object obj, String method, int def) {
        try { return (int) obj.getClass().getMethod(method).invoke(obj); } catch (Throwable ignored) { return def; }
    }
}
