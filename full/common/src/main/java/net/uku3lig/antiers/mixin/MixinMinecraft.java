package net.uku3lig.antiers.mixin;

import net.minecraft.client.Minecraft;
import net.uku3lig.antiers.Antiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinMinecraft {
    @Inject(method = "tick", at = @At("TAIL"))
    private void antiers$tick(CallbackInfo ci) {
        Antiers.tick((Minecraft) (Object) this);
    }
}
