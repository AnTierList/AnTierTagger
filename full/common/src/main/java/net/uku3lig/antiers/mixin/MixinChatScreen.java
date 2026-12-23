package net.uku3lig.antiers.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.uku3lig.antiers.Antiers;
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
        String[] args = input.strip().split("\\s+", 2);
        if (!args[0].equalsIgnoreCase("/antiers")) return;
        ci.cancel();
        Minecraft mc = Minecraft.getInstance();
        if (args.length == 1) {
            mc.schedule(() -> mc.gui.setScreen(new AntiersConfigScreen(null)));
            return;
        }
        var player = mc.player;
        if (player == null) return;
        player.sendSystemMessage(Component.translatable("antiers.search.loading"));
        TierCache.searchPlayer(args[1]).whenCompleteAsync((info, error) -> {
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
}
