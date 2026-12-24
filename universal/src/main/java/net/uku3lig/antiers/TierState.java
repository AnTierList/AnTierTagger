package net.uku3lig.antiers;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;

final class TierState {
    record Label(String mode, String code, boolean retired) {
        String text() { return (retired ? "R" : "") + code; }

        int score() { return code.charAt(2) * 2 + (code.startsWith("H") ? 0 : 1); }
    }

    static final Map<String, Integer> COLORS = Map.of(
            "HT1", 0xe8ba3a, "LT1", 0xd5b355, "HT2", 0xc4d3e7, "LT2", 0xa0a7b2,
            "HT3", 0xf89f5a, "LT3", 0xc67b42, "HT4", 0x81749a, "LT4", 0x655b79,
            "HT5", 0x8f82a8, "LT5", 0x655b79);
    static final Map<String, String> ICONS = Map.of("axe", "\uEB01", "mace", "\uEB02", "nethpot", "\uEB03",
            "pot", "\uEB04", "smp", "\uEB05", "sword", "\uEB06", "uhc", "\uEB07", "vanilla", "\uEB08", "spear", "\uEB09");
    static final Pattern PREFIX = Pattern.compile("^[\uE700-\uE8FF\uEB00-\uECFF]? *R?[HL]T[1-5] *\\| ");
    static final Map<String, String> KEYS = Map.of("toggle", "enabled", "name", "showNames", "tab", "showTab", "retired", "showRetired", "icons", "showIcons");
    static final List<String> HIGHEST = List.of("fallback", "always", "never");
    static final List<String> PALETTE = List.of("HT1", "LT1", "HT2", "LT2", "HT3", "LT3", "HT4", "LT4", "HT5", "LT5", "retired");
    private static final System.Logger LOG = System.getLogger("Antiers");
    private final Path file;
    private volatile Properties options = new Properties();
    private volatile Map<String, Label> cache = Map.of();
    private List<RankingFeed.Entry> players = List.of();
    volatile List<String> modes = List.of("Vanilla", "UHC", "Pot", "NethPot", "SMP", "Sword", "Axe", "Mace", "Spear");
    private CompletableFuture<Void> updating;

    TierState(Path file) {
        this.file = file;
        reload();
    }

    void start() {
        refresh();
        CompletableFuture.delayedExecutor(5, TimeUnit.MINUTES).execute(this::start);
    }

    synchronized CompletableFuture<Void> refresh() {
        if (updating != null && !updating.isDone()) return updating;
        RankingFeed.get("modes", RankingFeed.Modes.class).thenAccept(data -> {
            if (!data.modes().isEmpty()) modes = List.copyOf(data.modes());
        }).exceptionally(error -> { LOG.log(System.Logger.Level.WARNING, "Mode sync failed", error); return null; });
        updating = RankingFeed.players().thenAccept(this::index).whenComplete((ignored, failure) -> {
            if (failure != null) LOG.log(System.Logger.Level.WARNING, "Antiers sync failed", failure);
        });
        return updating;
    }

    synchronized void index(List<RankingFeed.Entry> entries) {
        Map<String, Label> next = new HashMap<>();
        for (var player : entries) {
            Label tier = select(player);
            if (tier == null) continue;
            next.put(player.name().toLowerCase(Locale.ROOT), tier);
            if (player.uuid() != null) next.put(player.uuid().replace("-", "").toLowerCase(Locale.ROOT), tier);
        }
        players = entries;
        cache = Map.copyOf(next);
    }

    Label get(UUID id, String name) {
        var snapshot = cache;
        Label tier = id == null ? null : snapshot.get(id.toString().replace("-", ""));
        return tier != null ? tier : snapshot.get(name.toLowerCase(Locale.ROOT));
    }

    static Label label(RankingFeed.Entry player, String mode) {
        String code = player.tiers().get(mode);
        boolean retired = player.retired() != null && player.retired().contains(mode);
        String peak = player.peaks() == null ? null : player.peaks().get(mode);
        if (retired && peak != null && COLORS.containsKey(peak)) code = peak;
        return code == null || !COLORS.containsKey(code) ? null : new Label(mode, code, retired);
    }

    private Label select(RankingFeed.Entry player) {
        Label best = null;
        for (String mode : player.tiers().keySet()) {
            Label tier = label(player, mode);
            if (tier == null || (tier.retired && !enabled("retired"))) continue;
            if (mode.equalsIgnoreCase(mode()) && !highest().equals("always")) return tier;
            if (best == null || tier.score() < best.score()) best = tier;
        }
        return highest().equals("never") ? null : best;
    }

    boolean enabled(String action) { return Boolean.parseBoolean(options.getProperty(KEYS.get(action), "true")); }
    String mode() { return options.getProperty("mode", "Vanilla"); }
    String highest() { return options.getProperty("highest", "fallback"); }
    String nextMode() { var list = modes; return list.get((list.indexOf(mode()) + 1) % list.size()); }

    synchronized boolean reload() {
        var loaded = new Properties();
        loaded.setProperty("mode", "Vanilla");
        loaded.setProperty("highest", "fallback");
        KEYS.values().forEach(key -> loaded.setProperty(key, "true"));
        try {
            if (Files.exists(file)) {
                try (var reader = Files.newBufferedReader(file)) { loaded.load(reader); }
            } else save(loaded);
            options = loaded;
            index(players);
            return true;
        } catch (IOException | IllegalArgumentException e) {
            LOG.log(System.Logger.Level.WARNING, "Cannot load Antiers settings", e);
            return false;
        }
    }

    int color(String key) {
        int fallback = key.equals("retired") ? 0xa2d6ff : COLORS.get(key);
        String hex = options.getProperty("color." + key);
        if (hex == null || hex.length() != 6) return fallback;
        try { return Integer.parseInt(hex, 16) & 0xffffff; }
        catch (NumberFormatException ignored) { return fallback; }
    }

    synchronized String changeColor(String key, String value) {
        if (!value.isEmpty() && !value.matches("[0-9a-fA-F]{6}")) return "请输入六位十六进制颜色";
        var updated = (Properties) options.clone();
        if (value.isEmpty()) updated.remove("color." + key);
        else updated.setProperty("color." + key, value);
        try { save(updated); }
        catch (IOException e) { return "保存颜色失败"; }
        options = updated;
        return "颜色已保存";
    }

    private void save(Properties values) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (var writer = Files.newBufferedWriter(temp)) { values.store(writer, "Antiers"); }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    synchronized String change(String action, String argument) {
        if (action.equals("reload")) return reload() ? "配置已重新加载" : "读取配置失败";
        Properties updated = (Properties) options.clone();
        String message;
        if (action.equals("mode")) {
            if (argument.isEmpty() || argument.equalsIgnoreCase("list")) return "当前模式 " + mode() + "\n" + String.join("  ", modes);
            var selected = modes.stream().filter(argument::equalsIgnoreCase).findFirst();
            if (selected.isEmpty()) return "未找到模式  " + String.join("  ", modes);
            updated.setProperty("mode", selected.get());
            message = "当前模式 " + selected.get();
        } else if (action.equals("highest")) {
            String next = HIGHEST.get((HIGHEST.indexOf(highest()) + 1) % HIGHEST.size());
            updated.setProperty("highest", next);
            message = "最高段位 " + highestName(next);
        } else {
            boolean value = !enabled(action);
            updated.setProperty(KEYS.get(action), Boolean.toString(value));
            message = title(action) + (value ? "已开启" : "已关闭");
        }
        try { save(updated); }
        catch (IOException e) { return "保存配置失败"; }
        options = updated;
        index(players);
        return message;
    }

    static String highestName(String value) {
        return switch (value) { case "always" -> "始终显示"; case "never" -> "不显示"; default -> "缺少段位时显示"; };
    }

    static String title(String action) {
        return switch (action) {
            case "toggle" -> "段位显示";
            case "tab" -> "玩家列表";
            case "name" -> "头顶段位";
            case "retired" -> "退役段位";
            case "icons" -> "模式图标";
            default -> throw new IllegalArgumentException(action);
        };
    }
}
