package ru.twilightfox.brewery;

import org.bukkit.configuration.ConfigurationSection;
import java.util.*;

public final class RecipeHintMatcher {

    public record HintResult(String drinkId, String drinkName, int cookSeconds, boolean complete, List<String> missing) {}

    private RecipeHintMatcher() {}

    public static HintResult findBestMatch(TwilightBreweryPlugin plugin, Map<String, Integer> inCauldron) {
        if (inCauldron == null || inCauldron.isEmpty()) return null;
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("custom-drinks");
        if (sec == null) return null;

        int fastCook = plugin.getConfig().getInt("test-fast-cook-seconds", 0);
        HintResult best = null;
        int bestScore = -1;

        for (String key : sec.getKeys(false)) {
            ConfigurationSection sub = sec.getConfigurationSection(key);
            if (sub == null) continue;
            String name = sub.getString("name", key);
            int cookSec = fastCook > 0 ? fastCook : Math.max(1, sub.getInt("cooking-time", 5)) * 60;
            Map<String, Integer> req = parseReq(sub.getStringList("ingredients"));
            if (req.isEmpty()) continue;

            int matched = 0;
            int totalReq = 0;
            List<String> missing = new ArrayList<>();
            for (var e : req.entrySet()) {
                totalReq += e.getValue();
                int have = inCauldron.getOrDefault(e.getKey(), 0);
                matched += Math.min(have, e.getValue());
                if (have < e.getValue()) {
                    missing.add(e.getKey() + " x" + (e.getValue() - have));
                }
            }
            if (matched <= 0) continue;
            int score = matched * 100 - (totalReq - matched);
            if (score > bestScore) {
                bestScore = score;
                best = new HintResult(key, name, cookSec, missing.isEmpty(), missing);
            }
        }
        return best;
    }

    private static Map<String, Integer> parseReq(List<String> raw) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String line : raw) {
            String[] p = line.split("/");
            String spec = p[0].trim();
            int amt = p.length > 1 ? parseInt(p[1].trim(), 1) : 1;
            String label = CauldronHoloFormatter.prettySpecName(spec);
            map.merge(label, amt, Integer::sum);
        }
        return map;
    }

    private static int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
