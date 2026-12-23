package net.uku3lig.antiers.mixin;

import net.uku3lig.antiers.Antiers;
import net.uku3lig.antiers.config.AntiersConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PlayerTabOverlay.class, priority = 900)
public class MixinPlayerTabOverlay {
    @ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
    @Nullable
    public Component antiers$prependTier(Component original, PlayerInfo entry) {
        AntiersConfig config = Antiers.getManager().getConfig();
        if (config.isEnabled() && config.isPlayerList()) {
            return Antiers.appendTier(entry.getProfile().id(), entry.getProfile().name(), original);
        } else {
            return original;
        }
    }
}
