package ru.twilightfox.brewery.recipes;

import com.dre.brewery.api.BreweryApi;
import com.dre.brewery.recipe.BEffect;
import com.dre.brewery.recipe.BRecipe;
import com.dre.brewery.recipe.RecipeItem;
import com.dre.brewery.recipe.SimpleItem;
import org.bukkit.Material;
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

    public void loadAndRegisterAll() {
        loadedDrinks.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("custom-drinks");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection sub = section.getConfigurationSection(key);
            if (sub == null) continue;
            DrinkConfig drink = parseDrinkConfig(key, sub);
            if (drink == null) continue;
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

        List<RecipeItem> vanillaIngredients = new ArrayList<>();
        List<ItemStack> customIngredients = new ArrayList<>();
        parseIngredients(sub.getStringList("ingredients"), vanillaIngredients, customIngredients);

        if (vanillaIngredients.isEmpty() && customIngredients.isEmpty()) return null;

        return new DrinkConfig(
                id, name, colorName, difficulty, cookingTime,
                distillRuns, alcohol, vanillaIngredients, customIngredients,
                parseEffects(sub.getStringList("effects")),
                sub.getStringList("lore")
        );
    }

    private void parseIngredients(List<String> rawList, List<RecipeItem> vanillaOut, List<ItemStack> customOut) {
        for (String entry : rawList) {
            String[] parts = entry.split("/");
            String spec = parts[0].trim();
            int amount = parts.length > 1 ? parseIntSafe(parts[1].trim(), 1) : 1;

            if (spec.toLowerCase(Locale.ROOT).startsWith("itemsadder:")) {
                ItemStack iaItem = resolveItemsAdderStack(spec.substring("itemsadder:".length()));
                if (iaItem != null) {
                    ItemStack clone = iaItem.clone();
                    clone.setAmount(amount);
                    customOut.add(clone);
                }
            } else {
                Material mat = Material.matchMaterial(spec);
                if (mat != null) {
                    vanillaOut.add(new SimpleItem(mat, (short) amount));
                }
            }
        }
    }

    private ItemStack resolveItemsAdderStack(String namespacedId) {
        if (!plugin.isItemsAdderEnabled()) return null;
        try {
            Class<?> cls = Class.forName("dev.lone.itemsadder.api.CustomStack");
            Method getInst = cls.getMethod("getInstance", String.class);
            Object stack = getInst.invoke(null, namespacedId);
            if (stack != null) {
                Method getItem = cls.getMethod("getItemStack");
                return (ItemStack) getItem.invoke(stack);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private List<BEffect> parseEffects(List<String> rawEffects) {
        List<BEffect> list = new ArrayList<>();
        for (String line : rawEffects) {
            String[] parts = line.split("/");
            PotionEffectType type = PotionEffectType.getByName(parts[0].trim().toUpperCase(Locale.ROOT));
            if (type == null) continue;
            short level = (short) (parts.length > 1 ? parseIntSafe(parts[1].trim(), 1) : 1);
            short duration = (short) (parts.length > 2 ? parseIntSafe(parts[2].trim(), 60) : 60);
            list.add(new BEffect(type, level, level, duration, duration, false));
        }
        return list;
    }

    private void registerInBrewery(DrinkConfig drink) {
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
        } catch (Throwable t) {
            plugin.getLogger().warning("Ошибка регистрации рецепта " + drink.id() + ": " + t.getMessage());
        }
    }

    private int parseIntSafe(String raw, int fallback) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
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