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
    record Modes(List<String> modes) {}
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

    static CompletableFuture<Entry> search(String query) {
        String value = query.strip();
        String key;
        if (value.matches("[a-zA-Z0-9_]{1,16}")) key = "name";
        else if (value.matches("(?i)[a-f0-9]{32}|[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}")) key = "uuid";
        else return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid player"));
        return get("player&" + key + "=" + value, Profile.class).thenApply(data -> {
            if (data.player == null) throw new NoSuchElementException("Unknown player");
            return data.player;
        });
    }

    static CompletableFuture<List<Entry>> players() {
        return get("game", Game.class).thenApply(game -> game.state.players);
    }
}
