package ru.twilightfox.brewery.minigame;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import ru.twilightfox.brewery.TwilightBreweryPlugin;

import java.util.*;

public final class BrewMinigameManager {

    public static final int STIR_BUTTON_SLOT = 22;
    private static final int TRACK_START = 9;
    private static final int TRACK_END = 17;

    private final TwilightBreweryPlugin plugin;
    private final Map<UUID, Session> activeSessions = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<String, Integer> pendingQualityBonus = new HashMap<>();

    private boolean enabled;
    private Component guiTitle;
    private long tickInterval;
    private Set<Integer> greenSlots;
    private Set<Integer> yellowSlots;
    private int perfectBonus;
    private int goodBonus;
    private int failPenalty;
    private long cooldownMillis;

    public BrewMinigameManager(TwilightBreweryPlugin plugin) {
        this.plugin = plugin;
        reloadSettings();
    }

    public void reloadSettings() {
        var cfg = plugin.getConfig();
        this.enabled = cfg.getBoolean("minigame.enabled", true);
        String rawTitle = cfg.getString("minigame.gui-title", "<dark_purple>⚗ Помешивание варева</dark_purple>");
        this.guiTitle = MiniMessage.miniMessage().deserialize(rawTitle);
        this.tickInterval = Math.max(1L, cfg.getLong("minigame.tick-interval-ticks", 3L));
        this.greenSlots = new HashSet<>(cfg.getIntegerList("minigame.green-zone-slots"));
        this.yellowSlots = new HashSet<>(cfg.getIntegerList("minigame.yellow-zone-slots"));
        this.perfectBonus = cfg.getInt("minigame.perfect-quality-bonus", 3);
        this.goodBonus = cfg.getInt("minigame.good-quality-bonus", 1);
        this.failPenalty = cfg.getInt("minigame.fail-quality-penalty", 2);
        this.cooldownMillis = cfg.getLong("minigame.cooldown-seconds", 15L) * 1000L;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isMinigameInventory(Inventory inv) {
        return inv != null && inv.getHolder() instanceof MinigameHolder;
    }

    public void startSession(Player player, Location cauldronLoc) {
        if (!enabled || !player.hasPermission("twilightbrewery.minigame")) {
            return;
        }
        long now = System.currentTimeMillis();
        long until = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now < until) {
            long sec = Math.max(1, (until - now) / 1000L);
            player.sendMessage(Component.text("Подождите " + sec + " сек. перед повторным помешиванием.", NamedTextColor.GRAY));
            return;
        }

        endSession(player.getUniqueId());
        MinigameHolder holder = new MinigameHolder(player.getUniqueId());
        Inventory inv = Bukkit.createInventory(holder, 27, guiTitle);
        holder.setInventory(inv);

        renderTrack(inv, TRACK_START);
        inv.setItem(STIR_BUTTON_SLOT, buildItem(Material.BLAZE_ROD, "§6§lПомешать варево",
                List.of("§7Нажмите, когда индикатор", "§aв зелёной зоне температуры!")));

        Session session = new Session(player.getUniqueId(), inv, cauldronLoc);
        session.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> tickSession(session), tickInterval, tickInterval);
        activeSessions.put(player.getUniqueId(), session);
        player.openInventory(inv);
    }

    private void tickSession(Session s) {
        Player p = Bukkit.getPlayer(s.playerId);
        if (p == null || !p.isOnline() || p.getOpenInventory().getTopInventory() != s.inventory) {
            endSession(s.playerId);
            return;
        }
        s.cursor += s.direction;
        if (s.cursor >= TRACK_END) {
            s.cursor = TRACK_END;
            s.direction = -1;
        } else if (s.cursor <= TRACK_START) {
            s.cursor = TRACK_START;
            s.direction = 1;
        }
        renderTrack(s.inventory, s.cursor);
    }

    public void handleStirClick(Player player) {
        Session s = activeSessions.get(player.getUniqueId());
        if (s == null) {
            return;
        }
        int slot = s.cursor;
        int delta;
        if (greenSlots.contains(slot)) {
            delta = perfectBonus;
        } else if (yellowSlots.contains(slot)) {
            delta = goodBonus;
        } else {
            delta = -failPenalty;
        }

        int totalBonus = 0;
        if (s.cauldronLoc != null) {
            String key = locKey(s.cauldronLoc);
            totalBonus = Math.max(-5, Math.min(10, pendingQualityBonus.getOrDefault(key, 0) + delta));
            pendingQualityBonus.put(key, totalBonus);
        }

        String bonusText = s.cauldronLoc != null ? " | Накоплено в котле: %+d".formatted(totalBonus) : "";
        if (greenSlots.contains(slot)) {
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.4f);
            Component msg = Component.text("⚗ Идеально! Температура поймана (%+d к качеству%s)".formatted(delta, bonusText), NamedTextColor.GREEN);
            player.sendActionBar(msg);
            player.sendMessage(msg);
        } else if (yellowSlots.contains(slot)) {
            player.playSound(player.getLocation(), Sound.BLOCK_BREWING_STAND_BREW, 1.0f, 1.1f);
            Component msg = Component.text("⚗ Неплохо! Варево перемешано (%+d к качеству%s)".formatted(delta, bonusText), NamedTextColor.YELLOW);
            player.sendActionBar(msg);
            player.sendMessage(msg);
        } else {
            player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 0.8f);
            Component msg = Component.text("⚗ Перегрев! Качество снижено (%d%s)".formatted(delta, bonusText), NamedTextColor.RED);
            player.sendActionBar(msg);
            player.sendMessage(msg);
        }

        cooldowns.put(player.getUniqueId(), System.currentTimeMillis() + cooldownMillis);
        endSession(player.getUniqueId());
        player.closeInventory();
    }

    public int consumeQualityBonus(Location loc) {
        if (loc == null) return 0;
        Integer bonus = pendingQualityBonus.remove(locKey(loc));
        return bonus == null ? 0 : bonus;
    }

    public void endSession(UUID playerId) {
        Session s = activeSessions.remove(playerId);
        if (s != null && s.task != null) {
            s.task.cancel();
        }
    }

    public void shutdown() {
        new ArrayList<>(activeSessions.keySet()).forEach(this::endSession);
        pendingQualityBonus.clear();
    }

    private void renderTrack(Inventory inv, int cursorSlot) {
        ItemStack filler = buildItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 27; i++) {
            if (i != STIR_BUTTON_SLOT && (i < TRACK_START || i > TRACK_END)) {
                inv.setItem(i, filler);
            }
        }
        for (int slot = TRACK_START; slot <= TRACK_END; slot++) {
            if (slot == cursorSlot) {
                inv.setItem(slot, buildItem(Material.MAGMA_CREAM, "§e§l▶ Индикатор температуры", List.of()));
            } else if (greenSlots.contains(slot)) {
                inv.setItem(slot, buildItem(Material.LIME_STAINED_GLASS_PANE, "§aИдеальная зона", List.of()));
            } else if (yellowSlots.contains(slot)) {
                inv.setItem(slot, buildItem(Material.YELLOW_STAINED_GLASS_PANE, "§eХорошая зона", List.of()));
            } else {
                inv.setItem(slot, buildItem(Material.RED_STAINED_GLASS_PANE, "§cОпасная зона", List.of()));
            }
        }
    }

    private ItemStack buildItem(Material mat, String name, List<String> lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private String locKey(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    private static final class Session {
        final UUID playerId;
        final Inventory inventory;
        final Location cauldronLoc;
        int cursor = TRACK_START;
        int direction = 1;
        BukkitTask task;

        Session(UUID playerId, Inventory inventory, Location cauldronLoc) {
            this.playerId = playerId;
            this.inventory = inventory;
            this.cauldronLoc = cauldronLoc;
        }
    }

    public static final class MinigameHolder implements InventoryHolder {
        private final UUID playerId;
        private Inventory inventory;

        public MinigameHolder(UUID playerId) {
            this.playerId = playerId;
        }

        public UUID getPlayerId() {
            return playerId;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
