package net.uku3lig.antiers;

import com.google.gson.Gson;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;

final class RankingFeed {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final String URL = "https://antiers.top/frontier-sync.php?action=";
    private static final Gson JSON = new Gson();

    record Game(State state) {}
    record State(List<Entry> players) {}
    record Profile(Entry player) {}
    record Entry(String name, String uuid, String region, int points, int rank,
                         Map<String, String> tiers, Map<String, String> peaks, Set<String> retired) {
    }

    static <T> CompletableFuture<T> get(String action, Class<T> type) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(URL + action)).timeout(Duration.ofSeconds(12)).GET().build();
        return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(response -> {
                    if (response.statusCode() != 200) throw new IllegalStateException("Antiers HTTP " + response.statusCode());
                    return JSON.fromJson(response.body(), type);
                });
    }

    static CompletableFuture<List<Entry>> players() {
        return get("game", Game.class).thenApply(game -> game.state.players);
    }
}
