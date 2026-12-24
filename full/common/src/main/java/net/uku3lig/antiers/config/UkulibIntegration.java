package net.uku3lig.antiers.config;

import net.minecraft.client.gui.screens.Screen;
import net.uku3lig.ukulib.api.UkulibAPI;
import java.util.function.UnaryOperator;

public final class UkulibIntegration implements UkulibAPI {
    @Override
    public UnaryOperator<Screen> supplyConfigScreen() {
        return AntiersConfigScreen::new;
    }
}
