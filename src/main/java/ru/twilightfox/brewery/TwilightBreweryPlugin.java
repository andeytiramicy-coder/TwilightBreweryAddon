package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.twilightfox.brewery.minigame.BrewMinigameListener;
import ru.twilightfox.brewery.minigame.BrewMinigameManager;
import ru.twilightfox.brewery.recipes.CustomDrinkRegistry;

import java.util.List;
import java.util.Objects;

public final class TwilightBreweryPlugin extends JavaPlugin implements CommandExecutor, TabCompleter {

    private BrewMinigameManager minigameManager;
    private CustomDrinkRegistry drinkRegistry;
    private CauldronStirManager stirManager;
    private boolean itemsAdderEnabled;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();
        this.itemsAdderEnabled = Bukkit.getPluginManager().isPluginEnabled("ItemsAdder");
        this.minigameManager = new BrewMinigameManager(this);
        this.drinkRegistry = new CustomDrinkRegistry(this);
        this.stirManager = new CauldronStirManager(this);

        var pm = Bukkit.getPluginManager();
        pm.registerEvents(new BrewMinigameListener(this, minigameManager), this);
        pm.registerEvents(stirManager, this);
        pm.registerEvents(new DrinkConsumeListener(this), this);

        var cmd = Objects.requireNonNull(getCommand("twbrew"));
        cmd.setExecutor(this);
        cmd.setTabCompleter(this);

        drinkRegistry.loadAndRegisterAll();
        getLogger().info("TwilightBreweryAddon включён. ItemsAdder: " + itemsAdderEnabled);
    }

    @Override
    public void onDisable() {
        if (minigameManager != null) minigameManager.shutdown();
        if (stirManager != null) stirManager.cleanup();
    }

    public void reloadAddon() {
        reloadConfig();
        minigameManager.reloadSettings();
        drinkRegistry.loadAndRegisterAll();
    }

    public BrewMinigameManager getMinigameManager() { return minigameManager; }
    public CustomDrinkRegistry getDrinkRegistry() { return drinkRegistry; }
    public CauldronStirManager getStirManager() { return stirManager; }
    public boolean isItemsAdderEnabled() { return itemsAdderEnabled; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("twilightbrewery.admin")) {
                sender.sendMessage(Component.text("Нет прав на выполнение команды.", NamedTextColor.RED));
                return true;
            }
            reloadAddon();
            sender.sendMessage(Component.text("TwilightBreweryAddon перезагружен!", NamedTextColor.GREEN));
            return true;
        }

        if (args[0].equalsIgnoreCase("play") && sender instanceof Player player) {
            minigameManager.startSession(player, null);
            return true;
        }

        if (args[0].equalsIgnoreCase("book") && sender instanceof Player player) {
            player.getInventory().addItem(BrewBookFactory.createRecipeBook(this));
            player.sendMessage(Component.text("Выдана книга рецептов Пивовара!", NamedTextColor.GOLD));
            return true;
        }

        if (args[0].equalsIgnoreCase("give") && sender instanceof Player player) {
            if (!sender.hasPermission("twilightbrewery.admin")) {
                sender.sendMessage(Component.text("Нет прав на выполнение команды.", NamedTextColor.RED));
                return true;
            }
            String id = args.length > 1 ? args[1] : "";
            ItemStack drink = DrinkItemFactory.createDrinkItem(this, id);
            if (drink == null) {
                sender.sendMessage(Component.text("Неизвестный напиток! Используй Tab для выбора.", NamedTextColor.RED));
                return true;
            }
            player.getInventory().addItem(drink);
            player.sendMessage(Component.text("Выдан напиток: " + id, NamedTextColor.GREEN));
            return true;
        }

        if (args[0].equalsIgnoreCase("kit") && sender instanceof Player player) {
            if (!sender.hasPermission("twilightbrewery.admin")) {
                sender.sendMessage(Component.text("Нет прав на выполнение команды.", NamedTextColor.RED));
                return true;
            }
            giveTestKit(player);
            return true;
        }

        sender.sendMessage(Component.text("Использование: /twbrew <reload|play|kit|book|give>", NamedTextColor.YELLOW));
        return true;
    }

    private void giveTestKit(Player player) {
        ItemStack spoon = new ItemStack(Material.STICK);
        var meta = spoon.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Половник пивовара", NamedTextColor.GOLD));
            spoon.setItemMeta(meta);
        }

        player.getInventory().addItem(
                BrewBookFactory.createRecipeBook(this),
                new ItemStack(Material.CAULDRON),
                new ItemStack(Material.WATER_BUCKET),
                new ItemStack(Material.CAMPFIRE),
                new ItemStack(Material.MAGMA_BLOCK),
                new ItemStack(Material.FLINT_AND_STEEL),
                spoon,
                new ItemStack(Material.HONEY_BOTTLE, 4),
                new ItemStack(Material.POTION),
                new ItemStack(Material.CLOCK),
                new ItemStack(Material.GLASS_BOTTLE, 16),
                new ItemStack(Material.WHEAT, 16),
                new ItemStack(Material.APPLE, 16),
                new ItemStack(Material.GLOW_BERRIES, 16),
                new ItemStack(Material.BLAZE_POWDER, 8)
        );

        String pName = player.getName();
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "brew create Сумеречный нектар 10 " + pName);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "brew create Огненный виски Лиса 10 " + pName);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "brew create Туманный сидр 10 " + pName);

        player.sendMessage(Component.text("Выдан полный тестовый набор пивовара, книга рецептов и 3 напитка (10★)!", NamedTextColor.GREEN));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("reload", "play", "kit", "book", "give");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            var sec = getConfig().getConfigurationSection("custom-drinks");
            return sec != null ? List.copyOf(sec.getKeys(false)) : List.of();
        }
        return List.of();
    }
}
