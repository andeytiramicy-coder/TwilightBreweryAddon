package ru.twilightfox.brewery.minigame;

import com.dre.brewery.Brew;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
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
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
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
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!manager.isEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.isSneaking()) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        Material type = block.getType();
        if (type == Material.WATER_CAULDRON || type == Material.BREWING_STAND) {
            event.setCancelled(true);
            manager.startSession(player, block.getLocation());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCauldronBottleFill(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        ItemStack hand = event.getItem();
        if (hand == null || hand.getType() != Material.GLASS_BOTTLE) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.WATER_CAULDRON) {
            return;
        }

        Player player = event.getPlayer();
        Location cauldronLoc = block.getLocation();

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            int stirBonus = plugin.getStirManager() != null
                    ? plugin.getStirManager().consumeStirBonus(cauldronLoc)
                    : 0;
            int miniBonus = manager.consumeQualityBonus(cauldronLoc);
            int totalBonus = stirBonus + miniBonus;
            if (totalBonus == 0) {
                return;
            }

            ItemStack target = findRecentBrew(player);
            if (target == null) {
                return;
            }

            Brew brew = Brew.get(target);
            if (brew == null) {
                return;
            }

            int updated = Math.max(1, Math.min(10, brew.getQuality() + totalBonus));
            brew.setQuality(updated);
            ItemStack recreated = recreateBrewItem(brew, player);
            if (recreated != null) {
                target.setItemMeta(recreated.getItemMeta());
                target.setType(recreated.getType());
            }

            if (totalBonus > 0) {
                Component msg = Component.text(
                        "⚗ Помешивание улучшило напиток (+" + totalBonus + "★, итого " + updated + "/10★)!",
                        NamedTextColor.GOLD
                );
                player.sendActionBar(msg);
                player.sendMessage(msg);
            } else {
                player.sendActionBar(Component.text(
                        "⚗ Перегрев повлиял на напиток (" + totalBonus + "★, итого " + updated + "/10★)",
                        NamedTextColor.RED
                ));
            }
        }, 1L);
    }

    private ItemStack recreateBrewItem(Brew brew, Player player) {
        try {
            var m = brew.getClass().getMethod("createItem", Player.class);
            if (m.invoke(brew, player) instanceof ItemStack stack) {
                return stack;
            }
        } catch (Exception ignored) {
        }
        try {
            var m = brew.getClass().getMethod("create");
            if (m.invoke(brew) instanceof ItemStack stack) {
                return stack;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private ItemStack findRecentBrew(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack main = inv.getItemInMainHand();
        if (main.getType() == Material.POTION && Brew.get(main) != null) {
            return main;
        }
        ItemStack off = inv.getItemInOffHand();
        if (off.getType() == Material.POTION && Brew.get(off) != null) {
            return off;
        }
        for (ItemStack item : inv.getStorageContents()) {
            if (item != null && item.getType() == Material.POTION && Brew.get(item) != null) {
                return item;
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!manager.isMinigameInventory(event.getView().getTopInventory())) {
            return;
        }
        event.setCancelled(true);
        if (event.getRawSlot() == BrewMinigameManager.STIR_BUTTON_SLOT && event.getWhoClicked() instanceof Player player) {
            manager.handleStirClick(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (manager.isMinigameInventory(event.getInventory())) {
            manager.endSession(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        manager.endSession(event.getPlayer().getUniqueId());
    }
}
