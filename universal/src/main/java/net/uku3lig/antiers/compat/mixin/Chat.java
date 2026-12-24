package net.uku3lig.antiers.compat.mixin;

import net.minecraft.client.gui.screens.ChatScreen;
import net.uku3lig.antiers.CompatTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChatScreen.class, remap = false)
abstract class Chat {
    @Group(name = "antiersChat", min = 1, max = 1)
    @Inject(method = "handleChatInput(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void antiers$chat(String input, boolean history, CallbackInfo ci) {
        if (CompatTiers.command(input)) ci.cancel();
    }

    @Group(name = "antiersChat", min = 1, max = 1)
    @Inject(method = "handleChatInput(Ljava/lang/String;Z)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void antiers$legacyChat(String input, boolean history, CallbackInfoReturnable<Boolean> cir) {
        if (CompatTiers.command(input)) cir.setReturnValue(true);
    }
}
