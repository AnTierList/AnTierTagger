package net.uku3lig.antiers.mixin;

import net.uku3lig.antiers.Antiers;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Player.class, priority = 900)
public class MixinPlayer {
    @ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"))
    public Component antiers$prependTier(Component original) {
        if (Antiers.getManager().getConfig().isEnabled() && Antiers.getManager().getConfig().isShowNames()) {
            Player self = (Player) (Object) this;
            return Antiers.appendTier(self.getUUID(), self.getScoreboardName(), original);
        } else {
            return original;
        }
    }
}
