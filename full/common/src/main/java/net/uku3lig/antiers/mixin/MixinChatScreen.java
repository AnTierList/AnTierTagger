package net.uku3lig.antiers.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.uku3lig.antiers.Antiers;
import net.uku3lig.antiers.ClientCommand;
import net.uku3lig.antiers.config.AntiersConfig;
import net.uku3lig.antiers.model.GameMode;
import java.util.stream.Collectors;
import net.uku3lig.antiers.TierCache;
import net.uku3lig.antiers.config.AntiersConfigScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class MixinChatScreen {
    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
    private void antiers$command(String input, boolean history, CallbackInfo ci) {
        ClientCommand command = ClientCommand.parse(input);
        if (command == null) return;
        ci.cancel();
        Minecraft mc = Minecraft.getInstance();
        if (command.action().equals("settings")) {
            mc.schedule(() -> mc.gui.setScreen(new AntiersConfigScreen(null)));
            return;
        }
        var player = mc.player;
        if (player == null) return;
        if (!command.action().equals("player")) {
            if (command.action().equals("refresh")) {
                TierCache.refresh().whenCompleteAsync((_, error) -> {
                    if (mc.player == player) player.sendSystemMessage(Component.literal(error == null ? "排行榜已刷新" : "刷新排行榜失败"));
                }, mc);
                return;
            }
            player.sendSystemMessage(antiers$setting(command));
            return;
        }
        player.sendSystemMessage(Component.translatable("antiers.search.loading"));
        TierCache.searchPlayer(command.argument()).whenCompleteAsync((info, error) -> {
            if (player != mc.player) return;
            if (error != null) {
                player.sendSystemMessage(Component.translatable("antiers.search.unknown"));
                return;
            }
            var message = Component.literal(info.name() + "  " + info.points() + " Points");
            for (var tier : info.getSortedTiers()) {
                message.append("\n").append(tier.mode().asStyled(false)).append(" ")
                        .append(Antiers.getRankingText(tier.ranking(), true));
            }
            player.sendSystemMessage(message);
        }, mc);
    }

    @org.spongepowered.asm.mixin.Unique
    private static Component antiers$setting(ClientCommand command) {
        var manager = Antiers.getManager();
        var config = manager.getConfig();
        String result;
        switch (command.action()) {
            case "reload" -> { return Component.literal(manager.reload() ? "配置已重新加载" : "未读取到有效配置"); }
            case "mode" -> {
                if (command.argument().isEmpty() || command.argument().equalsIgnoreCase("list")) {
                    return Component.literal(TierCache.getGamemodes().stream().map(GameMode::title).collect(Collectors.joining("  ")));
                }
                var mode = TierCache.findMode(command.argument());
                if (mode.isEmpty()) return Component.literal("未找到模式");
                config.setGameMode(mode.get().id());
                result = "当前模式 " + mode.get().title();
            }
            case "toggle" -> { config.setEnabled(!config.isEnabled()); result = "段位显示" + (config.isEnabled() ? "已开启" : "已关闭"); }
            case "tab" -> { config.setPlayerList(!config.isPlayerList()); result = "玩家列表" + (config.isPlayerList() ? "已开启" : "已关闭"); }
            case "name" -> { config.setShowNames(!config.isShowNames()); result = "头顶段位" + (config.isShowNames() ? "已开启" : "已关闭"); }
            case "icons" -> { config.setShowIcons(!config.isShowIcons()); result = "模式图标" + (config.isShowIcons() ? "已开启" : "已关闭"); }
            case "retired" -> { config.setShowRetired(!config.isShowRetired()); result = "退役段位" + (config.isShowRetired() ? "已开启" : "已关闭"); }
            case "highest" -> {
                var modes = AntiersConfig.HighestMode.values();
                config.setHighestMode(modes[(config.getHighestMode().ordinal() + 1) % modes.length]);
                manager.saveConfig();
                return Component.translatable(config.getHighestMode().getTranslationKey());
            }
            default -> { return Component.literal(ClientCommand.HELP); }
        }
        manager.saveConfig();
        return Component.literal(result);
    }
}
