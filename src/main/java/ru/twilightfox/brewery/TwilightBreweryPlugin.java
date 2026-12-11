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
    private CauldronWorldWidget worldWidget;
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
        this.worldWidget = new CauldronWorldWidget(this);

        var pm = Bukkit.getPluginManager();
        pm.registerEvents(new BrewMinigameListener(this, minigameManager), this);
        pm.registerEvents(stirManager, this);
        pm.registerEvents(worldWidget, this);
        pm.registerEvents(new DrinkConsumeListener(this), this);

        var cmd = Objects.requireNonNull(getCommand("twbrew"));
        cmd.setExecutor(this);
        cmd.setTabCompleter(this);

        Bukkit.getScheduler().runTask(this, () -> drinkRegistry.loadAndRegisterAll());
        getLogger().info("TwilightBreweryAddon включён. ItemsAdder: " + itemsAdderEnabled);
    }

    @Override
    public void onDisable() {
        if (minigameManager != null) minigameManager.shutdown();
        if (worldWidget != null) worldWidget.shutdown();
        if (stirManager != null) stirManager.cleanup();
        CauldronAnimations.cleanupAllDisplays();
    }

    public void reloadAddon() {
        reloadConfig();
        minigameManager.reloadSettings();
        drinkRegistry.loadAndRegisterAll();
    }

    public BrewMinigameManager getMinigameManager() { return minigameManager; }
    public CustomDrinkRegistry getDrinkRegistry() { return drinkRegistry; }
    public CauldronStirManager getStirManager() { return stirManager; }
    public CauldronWorldWidget getWorldWidget() { return worldWidget; }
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

        var accent = net.kyori.adventure.text.format.TextColor.fromHexString("#C227F5");
        var prefix = Component.text("[TwilightBrewery] ", accent).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);

        if (args[0].equalsIgnoreCase("book")) {
            Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player p ? p : null);
            if (target == null) { sender.sendMessage(prefix.append(Component.text("Игрок не найден.", NamedTextColor.RED))); return true; }
            giveSafely(target, BrewBookFactory.createRecipeBook(this));
            sender.sendMessage(prefix.append(Component.text("Книга выдана: " + target.getName(), NamedTextColor.GRAY)));
            return true;
        }

        if (args[0].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("twilightbrewery.admin")) { sender.sendMessage(prefix.append(Component.text("Нет прав.", NamedTextColor.RED))); return true; }
            Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : null;
            String itemId = target != null && args.length >= 3 ? args[2] : (sender instanceof Player && args.length == 2 ? args[1] : null);
            int amtIdx = target != null ? 3 : 2;
            if (target == null && sender instanceof Player self && args.length >= 2) target = self;
            if (target == null || itemId == null) { sender.sendMessage(prefix.append(Component.text("Использование: /twbrew give <игрок> <id|book|kit> [кол-во]", NamedTextColor.YELLOW))); return true; }
            int amount = 1;
            if (args.length > amtIdx) { try { amount = Math.max(1, Math.min(64, Integer.parseInt(args[amtIdx]))); } catch (NumberFormatException ignored) {} }
            if (itemId.equalsIgnoreCase("kit")) { giveTestKit(target); return true; }
            ItemStack item = itemId.equalsIgnoreCase("book") ? BrewBookFactory.createRecipeBook(this) : DrinkItemFactory.createDrinkItem(this, itemId);
            if (item == null) { sender.sendMessage(prefix.append(Component.text("Неизвестный предмет: " + itemId, NamedTextColor.RED))); return true; }
            for (int i = 0; i < amount; i++) giveSafely(target, item.clone());
            sender.sendMessage(prefix.append(Component.text("Выдано " + itemId + " x" + amount + " -> " + target.getName(), NamedTextColor.GRAY)));
            return true;
        }

        if (args[0].equalsIgnoreCase("kit")) {
            if (!sender.hasPermission("twilightbrewery.admin")) {
                sender.sendMessage(Component.text("Нет прав на выполнение команды.", NamedTextColor.RED));
                return true;
            }
            Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player p ? p : null);
            if (target == null) {
                sender.sendMessage(Component.text("Укажите онлайн-игрока: /twbrew kit <игрок>", NamedTextColor.RED));
                return true;
            }
            giveTestKit(target);
            return true;
        }

        sender.sendMessage(Component.text("Использование: /twbrew <reload|play|kit|book|give>", NamedTextColor.YELLOW));
        return true;
    }

    private void giveSafely(Player p, ItemStack item) {
        p.getInventory().addItem(item).values().forEach(d -> p.getWorld().dropItemNaturally(p.getLocation(), d));
    }

    private void giveTestKit(Player player) {
        var accent = net.kyori.adventure.text.format.TextColor.fromHexString("#C227F5");
        var prefix = Component.text("[TwilightBrewery] ", accent).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
        ItemStack spoon = new ItemStack(Material.STICK);
        var meta = spoon.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Половник пивовара", accent).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            spoon.setItemMeta(meta);
        }
        giveSafely(player, BrewBookFactory.createRecipeBook(this));
        for (Material m : List.of(Material.CAULDRON, Material.WATER_BUCKET, Material.CAMPFIRE, Material.MAGMA_BLOCK, Material.FLINT_AND_STEEL, Material.POTION, Material.CLOCK)) giveSafely(player, new ItemStack(m));
        giveSafely(player, spoon);
        giveSafely(player, new ItemStack(Material.HONEY_BOTTLE, 4));
        for (Material m : List.of(Material.GLASS_BOTTLE, Material.WHEAT, Material.APPLE, Material.GLOW_BERRIES)) giveSafely(player, new ItemStack(m, 16));
        giveSafely(player, new ItemStack(Material.BLAZE_POWDER, 8));
        giveSafely(player, createTastingShulker(accent));
        player.sendMessage(prefix.append(Component.text("Выдан набор пивовара и шалкер со всеми напитками!", NamedTextColor.GREEN)));
    }

    private ItemStack createTastingShulker(net.kyori.adventure.text.format.TextColor accent) {
        ItemStack boxItem = new ItemStack(Material.PURPLE_SHULKER_BOX);
        if (boxItem.getItemMeta() instanceof org.bukkit.inventory.meta.BlockStateMeta bsm
                && bsm.getBlockState() instanceof org.bukkit.block.ShulkerBox shulker) {
            var inv = shulker.getInventory();
            inv.addItem(BrewBookFactory.createRecipeBook(this));
            var sec = getConfig().getConfigurationSection("custom-drinks");
            if (sec != null) {
                for (String id : sec.getKeys(false)) {
                    ItemStack drink = DrinkItemFactory.createDrinkItem(this, id, 3);
                    if (drink != null) inv.addItem(drink);
                }
            }
            bsm.setBlockState(shulker);
            bsm.displayName(Component.text("Ящик дегустатора TwilightFox", accent)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            bsm.lore(List.of(
                    Component.text("Содержит книгу рецептов и все", NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                    Component.text("кастомные напитки сервера (3★)", NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false)
            ));
            boxItem.setItemMeta(bsm);
        }
        return boxItem;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) return List.of("reload", "play", "kit", "book", "give");
        var list = new java.util.ArrayList<String>();
        var sec = getConfig().getConfigurationSection("custom-drinks");
        if (args.length == 2 && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("book") || args[0].equalsIgnoreCase("kit"))) {
            Bukkit.getOnlinePlayers().forEach(p -> list.add(p.getName()));
            if (args[0].equalsIgnoreCase("give")) { list.addAll(List.of("book", "kit")); if (sec != null) list.addAll(sec.getKeys(false)); }
            return list;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            list.addAll(List.of("book", "kit"));
            if (sec != null) list.addAll(sec.getKeys(false));
            return list;
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("give")) return List.of("1", "3", "5", "16", "64");
        return List.of();
    }
}
