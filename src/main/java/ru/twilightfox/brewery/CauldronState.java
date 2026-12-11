package ru.twilightfox.brewery;

import org.bukkit.Location;
import org.bukkit.entity.TextDisplay;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CauldronState {
    public final Location loc;
    public final Map<String, Integer> droppedItems = new LinkedHashMap<>();
    public TextDisplay holo;
    public long heatedMillis;
    public long stirWindowUntilMs;
    public long lastAlertFxMs;
    public int seconds;
    public int stirs;
    public int lastPromptStage;
    public long spinUntilMs;
    public boolean stirring;
    public boolean pouring;

    public CauldronState(Location loc) {
        this.loc = loc;
    }
}
