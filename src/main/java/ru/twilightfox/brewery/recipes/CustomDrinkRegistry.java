package ru.twilightfox.brewery.recipes;

import com.dre.brewery.api.BreweryApi;
import com.dre.brewery.recipe.BEffect;
import com.dre.brewery.recipe.BRecipe;
import com.dre.brewery.recipe.PotionColor;
import com.dre.brewery.recipe.RecipeItem;
import com.dre.brewery.recipe.SimpleItem;
import dev.lone.itemsadder.api.CustomStack;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import ru.twilightfox.brewery.TwilightBreweryPlugin;

import java.util.*;

public final class CustomDrinkRegistry {

    private final TwilightBreweryPlugin plugin;
    private final Map<String, DrinkConfig> loadedDrinks = new LinkedHashMap<>();

    public CustomDrinkRegistry(TwilightBreweryPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadAndRegisterAll() {
        loadedDrinks.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("custom-drinks");
        if (section == null) {
            plugin.getLogger().warning("Секция custom-drinks не найдена в config.yml.");
            return;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection sub = section.getConfigurationSection(key);
            if (sub == null) {
                continue;
            }
            DrinkConfig drink = parseDrinkConfig(key, sub);
            if (drink == null) {
                continue;
            }
            loadedDrinks.put(key, drink);
            registerInBrewery(drink);
        }
        plugin.getLogger().info("Загружено кастомных напитков TwilightFox: " + loadedDrinks.size());
    }

    private DrinkConfig parseDrinkConfig(String id, ConfigurationSection sub) {
        String name = sub.getString("name", id);
        String colorName = sub.getString("color", "PURPLE");
        int difficulty = Math.max(1, Math.min(10, sub.getInt("difficulty", 5)));
        int cookingTime = Math.max(1, sub.getInt("cooking-time", 5));
        int distillRuns = Math.max(0, sub.getInt("distill-runs", 1));
        int alcohol = Math.max(0, sub.getInt("alcohol", 15));

        List<RecipeItem> ingredients = parseIngredients(sub.getStringList("ingredients"), id);
        if (ingredients.isEmpty()) {
            plugin.getLogger().warning("Напиток " + id + " пропущен: не найдены валидные ингредиенты.");
            return null;
        }

        List<BEffect> effects = parseEffects(sub.getStringList("effects"), id);
        List<String> lore = sub.getStringList("lore");
        PotionColor color = parseColor(colorName);

        return new DrinkConfig(id, name, color, difficulty, cookingTime, distillRuns, alcohol, ingredients, effects, lore);
    }

    private List<RecipeItem> parseIngredients(List<String> rawList, String drinkId) {
        List<RecipeItem> result = new ArrayList<>();
        for (String entry : rawList) {
            String[] parts = entry.split("/");
            String spec = parts[0].trim();
            int amount = parts.length > 1 ? parseIntSafe(parts[1].trim(), 1) : 1;

            if (spec.toLowerCase(Locale.ROOT).startsWith("itemsadder:")) {
                String iaId = spec.substring("itemsadder:".length());
                ItemStack iaItem = resolveItemsAdderStack(iaId);
                if (iaItem != null) {
                    RecipeItem ri = RecipeItem.fromItem(iaItem);
                    ri.setAmount(amount);
                    result.add(ri);
                } else {
                    plugin.getLogger().warning("[" + drinkId + "] Предмет ItemsAdder не найден: " + iaId);
                }
            } else {
                Material mat = Material.matchMaterial(spec);
                if (mat != null) {
                    result.add(new SimpleItem(mat, amount));
                } else {
                    plugin.getLogger().warning("[" + drinkId + "] Неизвестный материал: " + spec);
                }
            }
        }
        return result;
    }

    private ItemStack resolveItemsAdderStack(String namespacedId) {
        if (!plugin.isItemsAdderEnabled()) {
            return null;
        }
        CustomStack stack = CustomStack.getInstance(namespacedId);
        return stack != null ? stack.getItemStack() : null;
    }

    private List<BEffect> parseEffects(List<String> rawEffects, String drinkId) {
        List<BEffect> list = new ArrayList<>();
        for (String line : rawEffects) {
            String[] parts = line.split("/");
            PotionEffectType type = PotionEffectType.getByName(parts[0].trim().toUpperCase(Locale.ROOT));
            if (type == null) {
                plugin.getLogger().warning("[" + drinkId + "] Неизвестный эффект: " + parts[0]);
                continue;
            }
            int level = parts.length > 1 ? parseIntSafe(parts[1].trim(), 1) : 1;
            int duration = parts.length > 2 ? parseIntSafe(parts[2].trim(), 60) : 60;
            list.add(new BEffect(type, level, level, duration, duration));
        }
        return list;
    }

    private PotionColor parseColor(String name) {
        try {
            return PotionColor.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return PotionColor.PURPLE;
        }
    }

    private void registerInBrewery(DrinkConfig drink) {
        try {
            BRecipe.Builder builder = new BRecipe.Builder(drink.name())
                    .difficulty(drink.difficulty())
                    .cookingTime(drink.cookingTime())
                    .distillRuns((byte) drink.distillRuns())
                    .alcohol(drink.alcohol())
                    .color(drink.color())
                    .ingredients(drink.ingredients());
            if (!drink.effects().isEmpty()) {
                builder.effects(drink.effects());
            }
            if (!drink.lore().isEmpty()) {
                builder.lore(drink.lore());
            }
            BRecipe recipe = builder.build();
            BreweryApi.addRecipe(recipe, true);
        } catch (Throwable t) {
            plugin.getLogger().warning("Не удалось зарегистрировать рецепт " + drink.id() + " в BreweryX: " + t.getMessage());
        }
    }

    private int parseIntSafe(String raw, int fallback) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public Map<String, DrinkConfig> getLoadedDrinks() {
        return Collections.unmodifiableMap(loadedDrinks);
    }

    public record DrinkConfig(
            String id,
            String name,
            PotionColor color,
            int difficulty,
            int cookingTime,
            int distillRuns,
            int alcohol,
            List<RecipeItem> ingredients,
            List<BEffect> effects,
            List<String> lore
    ) {
    }
}
