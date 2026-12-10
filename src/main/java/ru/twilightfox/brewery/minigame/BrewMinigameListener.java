package ru.twilightfox.brewery.minigame;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import ru.twilightfox.brewery.TwilightBreweryPlugin;

public final class BrewMinigameListener implements Listener {

    private final TwilightBreweryPlugin plugin;
    private final BrewMinigameManager manager;

    public BrewMinigameListener(TwilightBreweryPlugin plugin, BrewMinigameManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onCauldronInteract(PlayerInteractEvent event) {
        if (!manager.isEnabled() || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.isSneaking()) {
            return;
        }
        Material type = block.getType();
        if (type == Material.WATER_CAULDRON || type == Material.BREWING_STAND) {
            event.setCancelled(true);
            manager.startSession(player, block.getLocation());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!manager.isMinigameInventory(event.getView().getTopInventory())) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getRawSlot() == BrewMinigameManager.STIR_BUTTON_SLOT) {
            manager.handleStirClick(player);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (manager.isMinigameInventory(event.getInventory())) {
            manager.endSession(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        manager.endSession(event.getPlayer().getUniqueId());
    }
}
