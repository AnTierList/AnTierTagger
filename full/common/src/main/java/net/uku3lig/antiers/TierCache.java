package net.uku3lig.antiers;

import net.uku3lig.antiers.model.GameMode;
import net.uku3lig.antiers.model.PlayerInfo;
import net.uku3lig.antiers.model.PlayerInfo.Ranking;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class TierCache {
    private static final AtomicBoolean refreshing = new AtomicBoolean();
    private static volatile List<GameMode> modes = List.of(GameMode.NONE);
    private static volatile Map<String, Map<String, Ranking>> rankings = Map.of();

    public static void init() {
        refresh();
        CompletableFuture.delayedExecutor(5, TimeUnit.MINUTES).execute(TierCache::init);
    }

    public static void refresh() {
        if (!refreshing.compareAndSet(false, true)) return;
        var loadModes = AntiersApi.modes().thenAccept(result -> {
            if (!result.isEmpty()) modes = result;
        });
        var loadPlayers = AntiersApi.players().thenAccept(players -> {
            Map<String, Map<String, Ranking>> next = new HashMap<>();
            for (PlayerInfo player : players) {
                next.put(player.name().toLowerCase(Locale.ROOT), player.rankings());
                if (player.uuid() != null) next.put(player.uuid().replace("-", "").toLowerCase(Locale.ROOT), player.rankings());
            }
            rankings = Map.copyOf(next);
        });
        CompletableFuture.allOf(loadModes, loadPlayers).whenComplete((_, error) -> {
            refreshing.set(false);
            if (error != null) Antiers.getLogger().warn("Antiers sync failed", error);
        });
    }

    public static List<GameMode> getGamemodes() {
        return modes;
    }

    public static Optional<Map<String, Ranking>> getPlayerRankings(UUID uuid, String name) {
        var snapshot = rankings;
        var byId = snapshot.get(uuid.toString().replace("-", ""));
        return Optional.ofNullable(byId != null ? byId : snapshot.get(name.toLowerCase(Locale.ROOT)));
    }

    public static CompletableFuture<PlayerInfo> searchPlayer(String query) {
        return AntiersApi.search(query);
    }

    public static GameMode findNextMode(GameMode current) {
        var snapshot = modes;
        return snapshot.get((snapshot.indexOf(current) + 1) % snapshot.size());
    }

    public static Optional<GameMode> findMode(String id) {
        return modes.stream().filter(m -> m.id().equalsIgnoreCase(id)).findFirst();
    }

    public static GameMode findModeOrUgly(String id) {
        return findMode(id).orElseGet(() -> new GameMode(id, id));
    }

    private TierCache() {}
}
