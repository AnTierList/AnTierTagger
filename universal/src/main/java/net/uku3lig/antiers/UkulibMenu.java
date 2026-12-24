package net.uku3lig.antiers;

import net.uku3lig.ukulib.api.UkulibAPI;
import java.util.function.Function;
import java.util.function.UnaryOperator;

// 早期 Ukulib 使用 Function 返回值 由编译器生成兼容桥接方法
interface LegacyMenu {
    Function<?, ?> supplyConfigScreen();
}

@SuppressWarnings({"rawtypes", "unchecked"})
public final class UkulibMenu implements UkulibAPI, LegacyMenu {
    @Override
    public UnaryOperator supplyConfigScreen() {
        return UkulibMenu::open;
    }

    private static Object open(Object parent) {
        try {
            String variant;
            try {
                Class.forName("net.minecraft.class_437", false, UkulibMenu.class.getClassLoader());
                variant = "intermediary";
            } catch (ClassNotFoundException modern) {
                variant = "named";
            }
            Class<?> screen = Class.forName("net.uku3lig.antiers.AntiersScreen_" + variant);
            return screen.getConstructor(screen.getSuperclass()).newInstance(parent);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot open Antiers settings", e);
        }
    }
}
