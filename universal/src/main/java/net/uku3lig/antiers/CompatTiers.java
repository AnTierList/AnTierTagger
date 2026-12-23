package net.uku3lig.antiers;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;

public final class CompatTiers {
    private static final Pattern PREFIX = Pattern.compile("^[\uE700-\uE8FF\uEB00-\uECFF]?R?[HL]T[1-5] \\| ");
    private static final Pattern CODE = Pattern.compile("[HL]T[1-5]");
    private static final Properties OPTIONS = new Properties();
    private static volatile Map<String, String> cache = Map.of();
    private static final System.Logger LOG = System.getLogger("Antiers");
    private static final Method NAME = accessor("name", "getName");
    private static final Method ID = accessor("id", "getId");

    static {
        Path file = Path.of("config", "antiers-compat.properties");
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, "mode=Vanilla\nshowRetired=true\nshowTab=true\nshowNames=true\n", StandardOpenOption.CREATE_NEW);
            }
            try (var reader = Files.newBufferedReader(file)) { OPTIONS.load(reader); }
        } catch (IOException | IllegalArgumentException e) {
            LOG.log(System.Logger.Level.WARNING, "Cannot load Antiers settings", e);
        }
        CompletableFuture.runAsync(CompatTiers::refresh);
    }

    private static Method accessor(String modern, String legacy) {
        for (String name : List.of(modern, legacy)) {
            try { return GameProfile.class.getMethod(name); }
            catch (NoSuchMethodException ignored) {}
        }
        return null;
    }

    private static void refresh() {
        RankingFeed.players().thenAccept(players -> {
            Map<String, String> next = new HashMap<>();
            for (var player : players) {
                String tier = select(player);
                if (tier == null) continue;
                next.put(player.name().toLowerCase(Locale.ROOT), tier);
                if (player.uuid() != null) next.put(player.uuid().replace("-", "").toLowerCase(Locale.ROOT), tier);
            }
            cache = Map.copyOf(next);
        }).whenComplete((ignored, failure) -> {
            if (failure != null) LOG.log(System.Logger.Level.WARNING, "Antiers sync failed", failure);
            CompletableFuture.delayedExecutor(5, TimeUnit.MINUTES).execute(CompatTiers::refresh);
        });
    }

    static String select(RankingFeed.Entry player) {
        String best = null;
        int score = Integer.MAX_VALUE;
        for (var entry : player.tiers().entrySet()) {
            String mode = entry.getKey();
            String code = entry.getValue();
            boolean retired = player.retired() != null && player.retired().contains(mode);
            if (retired && !enabled("showRetired")) continue;
            if (retired && player.peaks() != null) code = player.peaks().getOrDefault(mode, code);
            if (code == null || !CODE.matcher(code).matches()) continue;
            int rank = code.charAt(2) * 2 + (code.startsWith("H") ? 0 : 1);
            String label = retired ? "R" + code : code;
            if (mode.equalsIgnoreCase(OPTIONS.getProperty("mode", "Vanilla"))) return label;
            if (rank < score) { best = label; score = rank; }
        }
        return best;
    }

    private static boolean enabled(String key) {
        return Boolean.parseBoolean(OPTIONS.getProperty(key, "true"));
    }

    public static Component tab(Component original, GameProfile profile) {
        if (NAME == null || ID == null || !enabled("showTab")) return original;
        try { return decorate(original, (UUID) ID.invoke(profile), (String) NAME.invoke(profile), true); }
        catch (ReflectiveOperationException ignored) { return original; }
    }

    public static Component decorate(Component original, UUID id, String name, boolean tab) {
        if (original == null || name == null || (!tab && !enabled("showNames"))) return original;
        var snapshot = cache;
        String tier = id == null ? null : snapshot.get(id.toString().replace("-", ""));
        if (tier == null) tier = snapshot.get(name.toLowerCase(Locale.ROOT));
        if (tier == null || PREFIX.matcher(original.getString()).lookingAt()) return original;
        return Component.literal(tier + " | ").append(original);
    }
}
