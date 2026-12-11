package ru.twilightfox.brewery.recipes;

import com.dre.brewery.api.BreweryApi;
import com.dre.brewery.recipe.BEffect;
import com.dre.brewery.recipe.BRecipe;
import com.dre.brewery.recipe.RecipeItem;
import com.dre.brewery.recipe.SimpleItem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import ru.twilightfox.brewery.TwilightBreweryPlugin;

import java.lang.reflect.Method;
import java.util.*;

public final class CustomDrinkRegistry {

    private final TwilightBreweryPlugin plugin;
    private final Map<String, DrinkConfig> loadedDrinks = new LinkedHashMap<>();

    public CustomDrinkRegistry(TwilightBreweryPlugin plugin) {
        this.plugin = plugin;
    }

    public Map<String, DrinkConfig> getLoadedDrinks() {
        return Collections.unmodifiableMap(loadedDrinks);
    }

    public void loadAndRegisterAll() {
        loadedDrinks.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("custom-drinks");
        if (section == null) {
            plugin.getLogger().warning("Секция 'custom-drinks' отсутствует в config.yml — кастомные напитки не загружены.");
            return;
        }
        int failedCount = 0;
        for (String key : section.getKeys(false)) {
            ConfigurationSection sub = section.getConfigurationSection(key);
            if (sub == null) {
                plugin.getLogger().warning("Запись рецепта '" + key + "' имеет неверный формат секции и пропущена.");
                failedCount++;
                continue;
            }
            try {
                DrinkConfig drink = parseDrinkConfig(key, sub);
                if (drink == null) {
                    failedCount++;
                    continue;
                }
                if (registerInBrewery(drink)) {
                    loadedDrinks.put(key, drink);
                } else {
                    failedCount++;
                }
            } catch (Exception ex) {
                failedCount++;
                plugin.getLogger().severe("Непредвиденная ошибка при разборе рецепта '" + key + "': " + ex.getMessage());
            }
        }
        plugin.getLogger().info("Загружено кастомных напитков TwilightFox: " + loadedDrinks.size()
                + (failedCount > 0 ? " (пропущено с ошибками: " + failedCount + ")" : ""));
    }

    private DrinkConfig parseDrinkConfig(String id, ConfigurationSection sub) {
        String name = sub.getString("name", id);
        if (name == null || name.isBlank()) {
            plugin.getLogger().warning("Рецепт '" + id + "': пустое имя напитка, используется ID.");
            name = id;
        }
        String colorName = sub.getString("color", "PURPLE");
        int difficulty = Math.max(1, Math.min(10, sub.getInt("difficulty", 5)));
        int cookingTime = Math.max(1, sub.getInt("cooking-time", 5));
        int distillRuns = Math.max(0, sub.getInt("distill-runs", 1));
        int alcohol = Math.max(0, sub.getInt("alcohol", 15));

        List<String> rawIngredients = sub.getStringList("ingredients");
        if (rawIngredients.isEmpty()) {
            plugin.getLogger().warning("Рецепт '" + id + "' не содержит списка 'ingredients' и пропущен.");
            return null;
        }

        List<RecipeItem> vanillaIngredients = new ArrayList<>();
        List<ItemStack> customIngredients = new ArrayList<>();
        parseIngredients(id, rawIngredients, vanillaIngredients, customIngredients);

        if (vanillaIngredients.isEmpty() && customIngredients.isEmpty()) {
            plugin.getLogger().warning("Рецепт '" + id + "': ни один ингредиент не распознан, рецепт пропущен.");
            return null;
        }

        return new DrinkConfig(
                id, name, colorName, difficulty, cookingTime,
                distillRuns, alcohol, vanillaIngredients, customIngredients,
                parseEffects(id, sub.getStringList("effects")),
                sub.getStringList("lore")
        );
    }

    private void parseIngredients(String recipeId, List<String> rawList, List<RecipeItem> vanillaOut, List<ItemStack> customOut) {
        for (String entry : rawList) {
            if (entry == null || entry.isBlank()) continue;
            String[] parts = entry.split("/");
            String spec = parts[0].trim();
            int amount = parts.length > 1 ? Math.max(1, parseIntSafe(recipeId, "количество ингредиента " + spec, parts[1].trim(), 1)) : 1;

            if (spec.toLowerCase(Locale.ROOT).startsWith("itemsadder:")) {
                String iaId = spec.substring("itemsadder:".length()).trim();
                ItemStack iaItem = resolveItemsAdderStack(recipeId, iaId);
                if (iaItem != null) {
                    ItemStack clone = iaItem.clone();
                    clone.setAmount(amount);
                    customOut.add(clone);
                } else {
                    plugin.getLogger().warning("Рецепт '" + recipeId + "': не найден ItemsAdder-предмет '" + iaId + "'.");
                }
            } else {
                Material mat = Material.matchMaterial(spec);
                if (mat != null && mat.isItem()) {
                    vanillaOut.add(new SimpleItem(mat, (short) amount));
                } else {
                    plugin.getLogger().warning("Рецепт '" + recipeId + "': неизвестный или непредметный материал '" + spec + "'.");
                }
            }
        }
    }

    private ItemStack resolveItemsAdderStack(String recipeId, String namespacedId) {
        if (!plugin.isItemsAdderEnabled()) {
            plugin.getLogger().warning("Рецепт '" + recipeId + "' требует ItemsAdder (" + namespacedId + "), но плагин не активен.");
            return null;
        }
        try {
            Class<?> cls = Class.forName("dev.lone.itemsadder.api.CustomStack");
            Method getInst = cls.getMethod("getInstance", String.class);
            Object stack = getInst.invoke(null, namespacedId);
            if (stack != null) {
                Method getItem = cls.getMethod("getItemStack");
                return (ItemStack) getItem.invoke(stack);
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("Рецепт '" + recipeId + "': сбой API ItemsAdder для '" + namespacedId + "': " + t.getMessage());
        }
        return null;
    }

    private List<BEffect> parseEffects(String recipeId, List<String> rawEffects) {
        List<BEffect> list = new ArrayList<>();
        for (String line : rawEffects) {
            if (line == null || line.isBlank()) continue;
            String[] parts = line.split("/");
            String rawType = parts[0].trim().toLowerCase(Locale.ROOT);
            PotionEffectType type = Registry.POTION_EFFECT_TYPE.get(NamespacedKey.minecraft(rawType));
            if (type == null) {
                type = PotionEffectType.getByName(parts[0].trim().toUpperCase(Locale.ROOT));
            }
            if (type == null) {
                plugin.getLogger().warning("Рецепт '" + recipeId + "': неизвестный эффект зелья '" + parts[0].trim() + "'.");
                continue;
            }
            short level = (short) Math.max(1, parts.length > 1 ? parseIntSafe(recipeId, "уровень эффекта " + rawType, parts[1].trim(), 1) : 1);
            short duration = (short) Math.max(1, parts.length > 2 ? parseIntSafe(recipeId, "длительность эффекта " + rawType, parts[2].trim(), 60) : 60);
            list.add(new BEffect(type, level, level, duration, duration, false));
        }
        return list;
    }

    private boolean registerInBrewery(DrinkConfig drink) {
        try {
            BRecipe.Builder builder = new BRecipe.Builder(drink.name())
                    .setID(drink.id())
                    .difficulty(drink.difficulty())
                    .cook(drink.cookingTime())
                    .distill((byte) drink.distillRuns(), 30)
                    .alcohol(drink.alcohol())
                    .color(drink.color());

            if (!drink.vanillaIngredients().isEmpty()) {
                builder.addIngredient(drink.vanillaIngredients().toArray(new RecipeItem[0]));
            }
            if (!drink.customIngredients().isEmpty()) {
                builder.addIngredient(drink.customIngredients().toArray(new ItemStack[0]));
            }
            if (!drink.effects().isEmpty()) {
                builder.addEffects(drink.effects().toArray(new BEffect[0]));
            }
            for (String line : drink.lore()) {
                builder.addLore(line);
            }
            BreweryApi.addRecipe(builder.get(), true);
            return true;
        } catch (Throwable t) {
            plugin.getLogger().warning("Ошибка регистрации рецепта '" + drink.id() + "' в BreweryX: " + t.getMessage());
            return false;
        }
    }

    private int parseIntSafe(String recipeId, String field, String raw, int fallback) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            plugin.getLogger().warning("Рецепт '" + recipeId + "': некорректное число '" + raw + "' для поля (" + field + "), применено " + fallback + ".");
            return fallback;
        }
    }

    public record DrinkConfig(
            String id, String name, String color, int difficulty,
            int cookingTime, int distillRuns, int alcohol,
            List<RecipeItem> vanillaIngredients, List<ItemStack> customIngredients,
            List<BEffect> effects, List<String> lore
    ) {}
}
