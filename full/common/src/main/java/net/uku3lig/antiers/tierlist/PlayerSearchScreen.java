package net.uku3lig.antiers.tierlist;

import net.uku3lig.antiers.TierCache;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Services;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jetbrains.annotations.NotNull;

import net.uku3lig.antiers.config.ParentScreen;
import net.minecraft.client.gui.components.EditBox;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class PlayerSearchScreen extends ParentScreen {
    private EditBox textField;
    private Button searchButton;

    private boolean searching = false;
    private CompletableFuture<?> future = null;

    public PlayerSearchScreen(Screen parent) {
        super(Component.translatable("antiers.search"), parent);
    }

    @Override
    protected void init() {
        String username = I18n.get("antiers.search.user");
        this.textField = addRenderableWidget(new EditBox(font, width / 2 - 100, height / 2 - 30, 200, 20, Component.literal(username)));
        textField.setHint(Component.literal(username));
        textField.setMaxLength(16);

        this.searchButton = this.addRenderableWidget(
                Button.builder(Component.translatable("antiers.search"), _ -> this.loadAndShowProfile())
                        .bounds(this.width / 2 - 100, this.height / 4 + 96 + 12, 200, 20)
                        .build()
        );

        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_CANCEL, _ -> {
                            if (this.future != null) {
                                this.future.cancel(true);
                            }
                            this.onClose();
                        })
                        .bounds(this.width / 2 - 100, this.height / 4 + 120 + 12, 200, 20)
                        .build()
        );

        this.setInitialFocus(this.textField);
    }

    @Override
    public void tick() {
        super.tick();
        this.searchButton.active = this.textField.getValue().matches("[a-zA-Z0-9_]{1,16}") && !searching;
    }

    private void loadAndShowProfile() {
        String username = this.textField.getValue();
        this.searching = true;
        this.searchButton.setMessage(Component.translatable("antiers.search.loading"));

        Minecraft mc = Minecraft.getInstance();
        Services services = mc.services();
        var profile = CompletableFuture.supplyAsync(() -> services.profileResolver().fetchByName(username)
                .orElseGet(() -> new GameProfile(UUID.randomUUID(), username)));
        this.future = TierCache.searchPlayer(username).thenAcceptBothAsync(profile, (info, user) -> {
            if (mc.gui.screen() != this) return;
            Supplier<PlayerSkin> lookup = mc.getSkinManager().createLookup(user, true);
            PlayerSkinWidget skin = new PlayerSkinWidget(60, 144, mc.getEntityModels(), lookup);
            skin.setPosition(width / 2 - 65, (height - 144) / 2);
            mc.gui.setScreen(new PlayerInfoScreen(this, info, skin));
        }, mc).whenCompleteAsync((_, error) -> {
            searching = false;
            searchButton.setMessage(Component.translatable(error == null ? "antiers.search" : "antiers.search.unknown"));
        }, mc);
    }

    @Override
    public void resize(int width, int height) {
        String string = this.textField.getValue();
        this.init(width, height);
        this.textField.setValue(string);
    }

    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, 20, 16777215);
    }
}
