package net.uku3lig.antiers;

import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;

public final class CheckFeatures {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void run(JarFile jar) throws Exception {
        check(ClientCommand.parse("/attack") == null && ClientCommand.parse("hello") == null, "Unrelated chat");
        check(ClientCommand.parse("/antiers").action().equals("settings"), "Settings");
        check(ClientCommand.parse("/at mode Sword").equals(new ClientCommand("mode", "Sword")), "Mode command");
        check(ClientCommand.parse("/at Fox2021").equals(new ClientCommand("player", "Fox2021")), "Player lookup");
        check(ClientCommand.parse("/at player help").argument().equals("help"), "Reserved names");
        var dir = Files.createTempDirectory("antiers-check");
        var file = dir.resolve("settings.properties");
        try {
            TierState state = new TierState(file);
            var player = new RankingFeed.Entry("Fox2021", null, "AS", 4, 1, Map.of("Sword", "LT4", "Axe", "HT5"), Map.of("Axe", "HT3"), Set.of("Axe"));
            state.index(List.of(player));
            check(state.get(null, "fox2021").text().equals("RHT3"), "Retired peak");
            state.change("retired", "");
            var label = state.get(null, "FOX2021");
            check(label.mode().equals("Sword") && label.text().equals("LT4"), "Fallback icon and tier");
            check(state.color("LT4") == 0x655b79, "Original colors");
            state.changeColor("LT4", "FCAB12");
            state.change("mode", "sWoRD");
            state.change("retired", "");
            check(state.get(null, "Fox2021").mode().equals("Sword"), "Preferred mode");
            state.change("highest", "");
            check(state.get(null, "Fox2021").mode().equals("Axe"), "Immediate cache update");
            for (String key : TierState.KEYS.keySet()) state.change(key, "");
            var saved = new TierState(file);
            check(saved.mode().equals("Sword") && saved.color("LT4") == 0xfcab12, "Saved settings");
            for (String key : TierState.KEYS.keySet()) check(!saved.enabled(key), key);
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
        check(TierState.PREFIX.matcher("\uEB06 LT4 | Fox2021").lookingAt(), "Repeated tier");
        var icons = new HashSet<>(TierState.ICONS.values());
        var font = jar.getJarEntry("assets/minecraft/font/default.json");
        try (var stream = jar.getInputStream(font)) {
            for (var item : JsonParser.parseString(new String(stream.readAllBytes())).getAsJsonObject().getAsJsonArray("providers")) {
                var provider = item.getAsJsonObject();
                var icon = provider.getAsJsonArray("chars").get(0).getAsString();
                String path = provider.get("file").getAsString().replace("antiers:", "assets/antiers/textures/");
                check(jar.getJarEntry(path) != null, path);
                icons.remove(icon);
            }
        }
        check(icons.isEmpty(), "Missing gamemode icons");
        check(new UkulibMenu().supplyConfigScreen() != null, "Ukulib menu");
    }
}
