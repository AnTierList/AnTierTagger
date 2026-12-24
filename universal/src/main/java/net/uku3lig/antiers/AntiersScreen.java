package net.uku3lig.antiers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.uku3lig.ukulib.utils.Ukutils;
import java.util.List;

public final class AntiersScreen extends Screen {
    private final TierState state = CompatTiers.STATE;
    private EditBox input;
    private int colorIndex = -1;
    private String status = "Antiers  段位设置";

    private final Screen parent;

    public AntiersScreen(Screen parent) {
        super(Component.literal("Antiers"));
        this.parent = parent;
    }

    @Override public void onClose() { show(parent); }

    static void show(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        // 新版将屏幕管理移至 Gui 旧版保留在 Minecraft
        for (String name : List.of("setScreen", "method_1507", "m_91152_")) {
            try {
                Minecraft.class.getMethod(name, Screen.class).invoke(mc, screen);
                return;
            } catch (NoSuchMethodException ignored) {
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        mc.gui.setScreen(screen);
    }

    private void option(int index, String label, Runnable task) {
        int x = width / 2 - 151 + index % 2 * 153;
        int y = height / 2 - 67 + index / 2 * 23;
        addRenderableWidget(Button.builder(Component.literal(label), button -> task.run()).bounds(x, y, 149, 20).build());
    }

    private void change(String action, String value) {
        status = state.change(action, value);
        rebuildWidgets();
    }

    private void colors(int x, int y) {
        String key = TierState.PALETTE.get(colorIndex);
        var hex = addRenderableWidget(new EditBox(font, x, y + 46, 149, 20, Component.literal("六位颜色值")));
        hex.setMaxLength(6);
        hex.setValue("%06X".formatted(state.color(key)));
        var sample = CompatTiers.colored(key.equals("retired") ? "退役段位" : key, state.color(key));
        addRenderableWidget(Button.builder(sample, button -> {
            colorIndex = (colorIndex + 1) % TierState.PALETTE.size();
            rebuildWidgets();
        }).bounds(x, y + 23, 149, 20).build());
        option(1, "下一个段位", () -> {
            colorIndex = (colorIndex + 1) % TierState.PALETTE.size();
            rebuildWidgets();
        });
        option(3, "保存颜色", () -> {
            status = state.changeColor(key, hex.getValue());
            rebuildWidgets();
        });
        option(4, "恢复默认颜色", () -> {
            status = state.changeColor(key, "");
            rebuildWidgets();
        });
        option(5, "返回设置", () -> {
            colorIndex = -1;
            status = "Antiers  段位设置";
            rebuildWidgets();
        });
    }

    @Override protected void init() {
        String query = input == null ? "" : input.getValue();
        int x = width / 2 - 151;
        int y = height / 2 - 90;
        Button heading = Button.builder(CompatTiers.colored(status, 0x77e4dc), button -> {})
                .bounds(x, y, 302, 20).build();
        addRenderableWidget(heading);
        if (colorIndex >= 0) {
            colors(x, y);
            return;
        }
        int index = 0;
        for (String key : List.of("toggle", "icons", "name", "tab", "retired")) {
            option(index++, TierState.title(key) + (state.enabled(key) ? "  开启" : "  关闭"), () -> change(key, ""));
        }
        option(5, "模式  " + state.mode(), () -> change("mode", state.nextMode()));
        option(6, "最高段位  " + TierState.highestName(state.highest()), () -> change("highest", ""));
        option(7, "刷新排行榜", () -> {
            heading.setMessage(Component.literal("正在刷新排行榜"));
            state.refresh().whenCompleteAsync((ignored, error) -> heading.setMessage(Component.literal(
                    error == null ? "排行榜已刷新" : "刷新失败  保留上次数据")), Minecraft.getInstance());
        });
        input = addRenderableWidget(new EditBox(font, x, y + 115, 149, 20, Component.literal("玩家名称")));
        input.setMaxLength(36);
        input.setHint(Component.literal("玩家名称或 UUID"));
        input.setValue(query);
        option(9, "查询玩家", () -> {
            String name = input.getValue().strip();
            if (name.isEmpty()) return;
            show(null);
            CompatTiers.command("/antiers player " + name);
        });
        option(10, "段位颜色", () -> {
            colorIndex = 0;
            status = "段位颜色  输入六位十六进制颜色";
            rebuildWidgets();
        });
        option(11, "重载配置", () -> change("reload", ""));
        // 旧版 NeoForge 和 Forge 没有对应的 Ukulib 发布包
        try { addRenderableWidget(Ukutils.doneButton(width, height, parent)); }
        catch (NoClassDefFoundError | NoSuchMethodError unavailable) {
            addRenderableWidget(Button.builder(Component.literal("完成"), button -> onClose())
                    .bounds(width / 2 - 100, height - 27, 200, 20).build());
        }
    }
}
