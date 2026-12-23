package net.uku3lig.antiers.compat.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.uku3lig.antiers.CompatTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, priority = 900, remap = false)
abstract class Names {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void antiers$name(CallbackInfoReturnable<Component> cir) {
        Player player = (Player) (Object) this;
        Component original = cir.getReturnValue();
        Component result = CompatTiers.decorate(original, player.getUUID(), player.getScoreboardName(), false);
        if (result != original) cir.setReturnValue(result);
    }
}
