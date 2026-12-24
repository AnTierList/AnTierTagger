package net.uku3lig.antiers.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.uku3lig.antiers.Antiers;
import net.uku3lig.antiers.TierCache;
import net.uku3lig.antiers.tierlist.PlayerSearchScreen;
import java.util.function.IntConsumer;

public final class AntiersConfigScreen extends ParentScreen {
    private final AntiersConfig config = Antiers.getManager().getConfig();
    private boolean colors;

    public AntiersConfigScreen(Screen parent) {
        super(Component.literal("Antiers"), parent);
    }

    private void option(int index, String key, Object value, Runnable action) {
        var label = Component.translatable("antiers." + key);
        if (value instanceof Boolean enabled) label.append(enabled ? " ON" : " OFF");
        else if (value instanceof Component text) label.append(" ").append(text);
        addRenderableWidget(Button.builder(label, button -> {
            action.run();
            Antiers.getManager().saveConfig();
            if (Minecraft.getInstance().gui.screen() == this) rebuildWidgets();
        }).bounds(width / 2 - 152 + index % 2 * 154, height / 2 - 76 + index / 2 * 23, 150, 20).build());
    }

    @Override
    protected void init() {
        if (colors) {
            int i = 0;
            for (var entry : config.getTierColors().entrySet()) {
                color(i++, entry.getKey(), entry.getValue(), entry::setValue);
            }
            color(i, "Retired", config.getRetiredColor(), config::setRetiredColor);
            option(11, "config", null, () -> colors = false);
        } else {
            option(0, "config.enabled", config.isEnabled(), () -> config.setEnabled(!config.isEnabled()));
            option(1, "config.gamemode", Component.literal(config.getGameMode().title()), () -> {
                var next = TierCache.findNextMode(config.getGameMode());
                if (!next.isNone()) config.setGameMode(next.id());
            });
            option(2, "config.retired", config.isShowRetired(), () -> config.setShowRetired(!config.isShowRetired()));
            option(3, "config.highest", Component.translatable(config.getHighestMode().getTranslationKey()), () -> {
                var modes = AntiersConfig.HighestMode.values();
                config.setHighestMode(modes[(config.getHighestMode().ordinal() + 1) % modes.length]);
            });
            option(4, "config.icons", config.isShowIcons(), () -> config.setShowIcons(!config.isShowIcons()));
            option(5, "config.playerList", config.isPlayerList(), () -> config.setPlayerList(!config.isPlayerList()));
            option(6, "clear", null, TierCache::refresh);
            option(7, "config.search", null, () -> Minecraft.getInstance().gui.setScreen(new PlayerSearchScreen(this)));
            option(9, "config.names", config.isShowNames(), () -> config.setShowNames(!config.isShowNames()));
            option(8, "colors", null, () -> colors = true);
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 75, height / 2 + 68, 150, 20).build());
    }

    private void color(int index, String name, int value, IntConsumer update) {
        int x = width / 2 - 152 + index % 2 * 154;
        int y = height / 2 - 76 + index / 2 * 23;
        var label = Component.literal(name).withStyle(style -> style.withColor(value));
        addRenderableWidget(new StringWidget(x, y, 60, 20, label, font));
        var input = addRenderableWidget(new EditBox(font, x + 62, y, 85, 20, label));
        input.setMaxLength(6);
        input.setValue("%06X".formatted(value & 0xffffff));
        input.setResponder(text -> {
            if (text.matches("[0-9a-fA-F]{6}")) update.accept(Integer.parseInt(text, 16));
        });
    }

    @Override
    public void onClose() {
        Antiers.getManager().saveConfig();
        super.onClose();
    }
}
