package ru.twilightfox.brewery;

import org.bukkit.Location;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CauldronState {
    public final Location loc;
    public final Map<String, Integer> droppedItems = new LinkedHashMap<>();
    public final Map<String, ItemStack> orbitSamples = new LinkedHashMap<>();
    public TextDisplay holo;
    public long heatedMillis;
    public long stirWindowUntilMs;
    public long lastAlertFxMs;
    public int seconds;
    public int stirs;
    public int lastPromptStage;
    public String selectedDrinkId;
    public long spinUntilMs;
    public boolean stirring;
    public boolean pouring;

    public CauldronState(Location loc) {
        this.loc = loc;
    }

    public void recordIngredient(String label, ItemStack sample, int amount) {
        if (label == null || label.isBlank()) return;
        droppedItems.merge(label, Math.max(1, amount), Integer::sum);
        if (sample != null && !sample.getType().isAir() && !orbitSamples.containsKey(label)) {
            ItemStack copy = sample.clone();
            copy.setAmount(1);
            orbitSamples.put(label, copy);
        }
    }

    public void clearIngredients() {
        droppedItems.clear();
        orbitSamples.clear();
    }
}
