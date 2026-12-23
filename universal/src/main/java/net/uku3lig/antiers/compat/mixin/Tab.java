package net.uku3lig.antiers.compat.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.uku3lig.antiers.CompatTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerTabOverlay.class, priority = 900, remap = false)
abstract class Tab {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void antiers$tab(PlayerInfo player, CallbackInfoReturnable<Component> cir) {
        Component original = cir.getReturnValue();
        Component result = CompatTiers.tab(original, player.getProfile());
        if (result != original) cir.setReturnValue(result);
    }
}
