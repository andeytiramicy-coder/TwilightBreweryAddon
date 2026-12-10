package ru.twilightfox.brewery;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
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
        this.itemsAdderEnabled = Bukkit.getPluginManager().isPluginEnabled("ItemsAdder");
        this.minigameManager = new BrewMinigameManager(this);
        this.drinkRegistry = new CustomDrinkRegistry(this);
        this.stirManager = new CauldronStirManager(this);

        var pm = Bukkit.getPluginManager();
        pm.registerEvents(new BrewMinigameListener(this, minigameManager), this);
        pm.registerEvents(stirManager, this);

        var cmd = Objects.requireNonNull(getCommand("twbrew"));
        cmd.setExecutor(this);
        cmd.setTabCompleter(this);

        drinkRegistry.loadAndRegisterAll();
        getLogger().info("TwilightBreweryAddon включён. ItemsAdder: " + itemsAdderEnabled);
    }

    @Override
    public void onDisable() {
        if (minigameManager != null) {
            minigameManager.shutdown();
        }
        if (stirManager != null) {
            stirManager.cleanup();
        }
    }

    public void reloadAddon() {
        reloadConfig();
        minigameManager.reloadSettings();
        drinkRegistry.loadAndRegisterAll();
    }

    public BrewMinigameManager getMinigameManager() {
        return minigameManager;
    }

    public CustomDrinkRegistry getDrinkRegistry() {
        return drinkRegistry;
    }

    public CauldronStirManager getStirManager() {
        return stirManager;
    }

    public boolean isItemsAdderEnabled() {
        return itemsAdderEnabled;
    }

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

        sender.sendMessage(Component.text("Использование: /twbrew <reload|play>", NamedTextColor.YELLOW));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("reload", "play");
        }
        return List.of();
    }
}
