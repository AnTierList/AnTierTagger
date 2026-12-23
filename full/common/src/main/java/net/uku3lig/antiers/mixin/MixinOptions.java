package net.uku3lig.antiers.mixin;

import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping;
import net.uku3lig.antiers.Antiers;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Arrays;

@Mixin(Options.class)
public abstract class MixinOptions {
    @Shadow @Mutable @Final public KeyMapping[] keyMappings;

    @Inject(method = "load", at = @At("HEAD"))
    private void antiers$registerKeys(CallbackInfo ci) {
        for (KeyMapping mapping : keyMappings) if (mapping == Antiers.Keys.MODE) return;
        int size = keyMappings.length;
        keyMappings = Arrays.copyOf(keyMappings, size + 2);
        keyMappings[size] = Antiers.Keys.MODE;
        keyMappings[size + 1] = Antiers.Keys.SETTINGS;
    }
}
