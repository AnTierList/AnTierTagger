package net.uku3lig.antiers;

import net.uku3lig.antiers.RankingFeed.Profile;
import net.uku3lig.antiers.model.GameMode;
import net.uku3lig.antiers.model.PlayerInfo;
import net.uku3lig.antiers.model.PlayerInfo.Ranking;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

final class AntiersApi {
    private static final Pattern TIER = Pattern.compile("[HL]T[1-5]");
    private static final Pattern UUID_TEXT = Pattern.compile("(?i)[a-f0-9]{32}|[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}");

    private record Modes(List<String> modes) {}
    private static PlayerInfo convert(RankingFeed.Entry entry) {
        Map<String, Ranking> rankings = new HashMap<>();
        entry.tiers().forEach((mode, code) -> {
            if (code == null || !TIER.matcher(code).matches()) return;
            String peak = entry.peaks() == null ? null : entry.peaks().get(mode);
            boolean validPeak = peak != null && TIER.matcher(peak).matches();
            rankings.put(mode.toLowerCase(Locale.ROOT), new Ranking(code.charAt(2) - '0', position(code),
                    validPeak ? peak.charAt(2) - '0' : null, validPeak ? position(peak) : null,
                    entry.retired() != null && entry.retired().contains(mode)));
        });
        return new PlayerInfo(entry.uuid(), entry.name(), Map.copyOf(rankings), entry.region() == null ? "??" : entry.region(), entry.points(), entry.rank());
    }

    private static int position(String code) {
        return code.charAt(0) == 'H' ? 0 : 1;
    }

    static CompletableFuture<List<GameMode>> modes() {
        return RankingFeed.get("modes", Modes.class).thenApply(data -> data.modes.stream()
                .map(title -> new GameMode(title.toLowerCase(Locale.ROOT), title)).toList());
    }

    static CompletableFuture<List<PlayerInfo>> players() {
        return RankingFeed.players().thenApply(players -> players.stream().map(AntiersApi::convert).toList());
    }

    static CompletableFuture<PlayerInfo> search(String query) {
        String value = query.strip();
        String key;
        if (value.matches("[a-zA-Z0-9_]{1,16}")) key = "name";
        else if (UUID_TEXT.matcher(value).matches()) key = "uuid";
        else return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid player"));
        return RankingFeed.get("player&" + key + "=" + value, Profile.class).thenApply(data -> {
            if (data.player() == null) throw new NoSuchElementException("Unknown player");
            return convert(data.player());
        });
    }
}
