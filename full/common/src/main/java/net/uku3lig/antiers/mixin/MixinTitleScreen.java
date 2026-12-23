package net.uku3lig.antiers.mixin;

import com.llamalad7.mixinextras.lib.semver.Version;
import com.mojang.blaze3d.Blaze3D;
import net.uku3lig.antiers.Antiers;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.URI;
import java.util.concurrent.atomic.AtomicBoolean;

@Mixin(value = TitleScreen.class, priority = 900)
public class MixinTitleScreen extends Screen {
    @Unique
    private static final AtomicBoolean antiers$hasCheckedVersion = new AtomicBoolean(false);

    protected MixinTitleScreen(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    public void antiers$showUpdateScreen(CallbackInfo ci) {
        if (antiers$hasCheckedVersion.get()) return;

        Version currentVersion = Antiers.getCurrentVersion();
        Version latestVersion = Antiers.getLatestVersion();

        if (Antiers.isObsolete()) {
            Minecraft.getInstance().gui.setScreen(new ConfirmScreen(
                    b -> {
                        if (b) {
                            Minecraft.getInstance().stop();
                        } else {
                            Minecraft.getInstance().gui.setScreen(this);
                        }
                    },
                    Component.translatable("antiers.obsolete.title"),
                    Component.translatable("antiers.obsolete.desc"),
                    Component.translatable("menu.quit"),
                    Component.translatable("antiers.outdated.ignore")
            ));
        } else if (currentVersion != null && latestVersion != null && latestVersion.isHigherThan(currentVersion)) {
            Component newVersion = Component.literal(latestVersion.toString()).withStyle(ChatFormatting.GREEN);

            Minecraft.getInstance().gui.setScreen(new ConfirmScreen(
                    b -> {
                        if (b) {
                            URI uri = URI.create("https://modrinth.com/mod/antiers/version/" + latestVersion);
                            Blaze3D.openUri(uri);
                        }

                        Minecraft.getInstance().gui.setScreen(this);
                    },
                    Component.translatable("antiers.outdated.title"),
                    Component.translatable("antiers.outdated.desc", newVersion),
                    Component.translatable("antiers.outdated.download"),
                    Component.translatable("antiers.outdated.ignore")
            ));
        }

        antiers$hasCheckedVersion.set(true);
    }
}
