package net.uku3lig.antiers.config;

import java.util.LinkedHashMap;
import net.uku3lig.antiers.TierCache;
import net.uku3lig.antiers.model.GameMode;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Optional;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AntiersConfig implements Serializable {
    private boolean enabled = true;
    private String gameMode = "vanilla";
    private boolean showRetired = true;
    private HighestMode highestMode = HighestMode.NOT_FOUND;
    private boolean showIcons = true;
    private boolean showNames = true;
    private boolean playerList = true;
    private int retiredColor = 0xa2d6ff;
    private LinkedHashMap<String, Integer> tierColors = defaultColors();

    public GameMode getGameMode() {
        Optional<GameMode> opt = TierCache.findMode(this.gameMode);
        if (opt.isPresent()) {
            return opt.get();
        } else {
            GameMode first = TierCache.getGamemodes().getFirst();
            if (!first.isNone()) this.gameMode = first.id();
            return first;
        }
    }

    private static LinkedHashMap<String, Integer> defaultColors() {
        LinkedHashMap<String, Integer> colors = new LinkedHashMap<>();
        colors.put("HT1", 0xe8ba3a);
        colors.put("LT1", 0xd5b355);
        colors.put("HT2", 0xc4d3e7);
        colors.put("LT2", 0xa0a7b2);
        colors.put("HT3", 0xf89f5a);
        colors.put("LT3", 0xc67b42);
        colors.put("HT4", 0x81749a);
        colors.put("LT4", 0x655b79);
        colors.put("HT5", 0x8f82a8);
        colors.put("LT5", 0x655b79);

        return colors;
    }

    @Getter
    @AllArgsConstructor
    public enum HighestMode {
        NEVER("never", "antiers.highest.never"),
        NOT_FOUND("not_found", "antiers.highest.not_found"),
        ALWAYS("always", "antiers.highest.always"),
        ;

        private final String name;
        private final String translationKey;
    }
}
