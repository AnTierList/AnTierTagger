package net.uku3lig.antiers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.lib.semver.ParseException;
import com.llamalad7.mixinextras.lib.semver.Version;
import com.mojang.blaze3d.platform.InputConstants;
import lombok.Getter;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.uku3lig.antiers.config.AntiersConfig;
import net.uku3lig.antiers.config.ConfigStore;
import net.uku3lig.antiers.config.AntiersConfigScreen;
import net.minecraft.client.Minecraft;
import net.uku3lig.antiers.model.GameMode;
import net.uku3lig.antiers.model.PlayerInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

public class Antiers {
    public static final String MOD_ID = "antiers";
    // 兼容已有段位前缀 包括带图标和退役标记的格式
    private static final Pattern TIER_PREFIX = Pattern.compile("^[\uE700-\uE8FF\uEB00-\uECFF]?R?[HL]T[1-5] \\| ");
    private static final String UPDATE_URL_FORMAT = "https://api.modrinth.com/v2/project/antiers/version?game_versions=%s";

    public static final Gson GSON = new GsonBuilder().create();

    @Getter
    private static final ConfigStore manager = new ConfigStore();
    @Getter
    private static final Logger logger = LoggerFactory.getLogger(Antiers.class);
    @Getter
    private static final HttpClient client = HttpClient.newHttpClient();

    // === version checker stuff ===
    @Getter
    private static Version latestVersion = null;
    @Getter
    private static Version currentVersion;
    private static final AtomicBoolean isObsolete = new AtomicBoolean(false);

    public static void onInitialize(Version currentVer) {
        currentVersion = currentVer;

        TierCache.init();

        checkForUpdates();
    }

    public static final class Keys {
        private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "key"));
        public static final KeyMapping MODE = new KeyMapping("antiers.keybind.gamemode", InputConstants.UNKNOWN.getValue(), CATEGORY);
        public static final KeyMapping SETTINGS = new KeyMapping("antiers.keybind.settings", InputConstants.UNKNOWN.getValue(), CATEGORY);
    }

    public static void tick(Minecraft mc) {
        while (Keys.MODE.consumeClick()) {
            GameMode next = TierCache.findNextMode(manager.getConfig().getGameMode());
            if (next.isNone()) continue;
            manager.getConfig().setGameMode(next.id());
            manager.saveConfig();
            if (mc.player != null) mc.player.sendOverlayMessage(next.asStyled(false));
        }
        if (Keys.SETTINGS.consumeClick()) mc.gui.setScreen(new AntiersConfigScreen(mc.gui.screen()));
    }

    public static Component appendTier(UUID uuid, String name, Component text) {
        if (text == null) return null;
        MutableComponent following = getPlayerTier(uuid, name)
                .map(entry -> {
                    Component tierText = getRankingText(entry.ranking(), false);

                    if (manager.getConfig().isShowIcons() && entry.mode() != null && entry.mode().icon().isPresent()) {
                        return Component.literal(entry.mode().icon().get().toString()).append(tierText);
                    } else {
                        return tierText.copy();
                    }
                })
                .orElse(null);

        if (following != null && !TIER_PREFIX.matcher(text.getString()).lookingAt()) {
            following.append(Component.literal(" | ").withStyle(ChatFormatting.GRAY));
            return following.append(text);
        }

        return text;
    }

    public static Optional<PlayerInfo.NamedRanking> getPlayerTier(UUID uuid, String name) {
        AntiersConfig config = manager.getConfig();
        GameMode mode = config.getGameMode();
        return TierCache.getPlayerRankings(uuid, name).flatMap(rankings -> {
            PlayerInfo.Ranking selected = rankings.get(mode.id());
            if (selected != null && !config.isShowRetired() && selected.retired()) selected = null;
            if (config.getHighestMode() == AntiersConfig.HighestMode.ALWAYS ||
                    (selected == null && config.getHighestMode() == AntiersConfig.HighestMode.NOT_FOUND)) {
                return PlayerInfo.getHighestRanking(rankings, config.isShowRetired());
            }
            return Optional.ofNullable(selected).map(ranking -> ranking.asNamed(mode));
        });
    }

    private static MutableComponent getTierText(int tier, int pos, boolean retired) {
        StringBuilder text = new StringBuilder();
        if (retired) text.append("R");
        text.append(pos == 0 ? "H" : "L").append("T").append(tier);

        int color = Antiers.getTierColor(text.toString());
        return Component.literal(text.toString()).withStyle(s -> s.withColor(color));
    }

    public static Component getRankingText(PlayerInfo.Ranking ranking, boolean showPeak) {
        if (ranking.retired() && ranking.peakTier() != null && ranking.peakPos() != null) {
            return getTierText(ranking.peakTier(), ranking.peakPos(), true);
        } else {
            MutableComponent tierText = getTierText(ranking.tier(), ranking.pos(), ranking.retired());

            if (showPeak && ranking.comparablePeak() < ranking.comparableTier()) {
                // warning caused by potential NPE by unboxing of peak{Tier,Pos} which CANNOT happen, see impl of comparablePeak
                // noinspection DataFlowIssue
                tierText.append(Component.literal(" (peak: ").withStyle(s -> s.withColor(ChatFormatting.GRAY)))
                        .append(getTierText(ranking.peakTier(), ranking.peakPos(), false))
                        .append(Component.literal(")").withStyle(s -> s.withColor(ChatFormatting.GRAY)));
            }

            return tierText;
        }
    }

    public static int getTierColor(String tier) {
        if (tier.startsWith("R")) {
            return manager.getConfig().getRetiredColor();
        } else {
            return manager.getConfig().getTierColors().getOrDefault(tier, 0xD3D3D3);
        }
    }

    private static void checkForUpdates() {
        String versionParam = "[\"%s\"]".formatted(SharedConstants.getCurrentVersion().name());
        String fullUrl = UPDATE_URL_FORMAT.formatted(URLEncoder.encode(versionParam, StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(URI.create(fullUrl)).GET().build();

        client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(r -> {
                    String body = r.body();
                    JsonArray array = GSON.fromJson(body, JsonArray.class);

                    if (!array.isEmpty()) {
                        JsonObject root = array.get(0).getAsJsonObject();

                        String versionName = root.get("name").getAsString();
                        if (versionName != null && versionName.toLowerCase(Locale.ROOT).startsWith("[o")) {
                            isObsolete.set(true);
                        }

                        String latestVer = root.get("version_number").getAsString();
                        try {
                            return Version.parse(latestVer);
                        } catch (ParseException e) {
                            logger.warn("Could not parse version number {}", latestVer);
                        }
                    }

                    return null;
                })
                .exceptionally(t -> {
                    logger.warn("Error checking for updates", t);
                    return null;
                }).thenAccept(v -> {
                    logger.info("Found latest version {}", v);
                    latestVersion = v;
                });
    }

    public static boolean isObsolete() {
        return isObsolete.get();
    }
}