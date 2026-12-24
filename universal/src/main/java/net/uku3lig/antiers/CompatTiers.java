package net.uku3lig.antiers;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public final class CompatTiers {
    static final TierState STATE = new TierState(Path.of("config", "antiers-compat.properties"));
    private static final Method NAME = accessor("name", "getName");
    private static final Method ID = accessor("id", "getId");

    static { STATE.start(); }

    private static Method accessor(String modern, String legacy) {
        for (String name : List.of(modern, legacy)) {
            try { return GameProfile.class.getMethod(name); }
            catch (NoSuchMethodException ignored) {}
        }
        return null;
    }

    static MutableComponent colored(String text, int color) {
        return Component.literal(text).setStyle(Style.EMPTY.withColor(color));
    }

    static MutableComponent badge(TierState.Label tier) {
        MutableComponent root = Component.literal("");
        String icon = TierState.ICONS.get(tier.mode().toLowerCase(Locale.ROOT));
        if (STATE.enabled("icons") && icon != null) root.append(Component.literal(icon + " "));
        return root.append(colored(tier.text(), STATE.color(tier.retired() ? "retired" : tier.code())));
    }

    public static Component tab(Component original, GameProfile profile) {
        if (NAME == null || ID == null || !STATE.enabled("tab")) return original;
        try { return decorate(original, (UUID) ID.invoke(profile), (String) NAME.invoke(profile), true); }
        catch (ReflectiveOperationException ignored) { return original; }
    }

    public static Component decorate(Component original, UUID id, String name, boolean tab) {
        if (original == null || name == null || !STATE.enabled("toggle") || (!tab && !STATE.enabled("name"))) return original;
        var tier = STATE.get(id, name);
        if (tier == null || TierState.PREFIX.matcher(original.getString()).lookingAt()) return original;
        return badge(tier).append(colored(" | ", 0xaaaaaa)).append(original);
    }

    private static Component profile(RankingFeed.Entry player) {
        var text = colored(player.name(), 0x74e0db)
                .append(colored("  积分 " + player.points() + "  总排名 " + player.rank() + "  地区 " + player.region(), 0xf1d592));
        for (String mode : player.tiers().keySet()) {
            var label = TierState.label(player, mode);
            if (label == null) continue;
            text.append(colored("\n" + mode + "  ", 0xffffff)).append(badge(label));
            String peak = player.peaks() == null ? null : player.peaks().get(mode);
            if (peak != null && !peak.equals(label.code()) && TierState.COLORS.containsKey(peak)) {
                text.append(colored("  历史最高 " + peak, STATE.color(peak)));
            }
        }
        return text;
    }

    private static void message(Component text) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        for (String name : List.of("displayClientMessage", "method_7353", "m_5661_")) {
            try {
                player.getClass().getMethod(name, Component.class, boolean.class).invoke(player, text, false);
                return;
            } catch (NoSuchMethodException ignored) {
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        player.sendSystemMessage(text);
    }

    public static boolean command(String input) {
        var command = ClientCommand.parse(input);
        if (command == null) return false;
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) return true;
        switch (command.action()) {
            case "settings" -> {
                // 聊天界面关闭后再打开设置
                CompletableFuture.runAsync(() -> mc.execute(() -> {
                    if (mc.player == player) AntiersScreen.show(new AntiersScreen(null));
                }));
            }
            case "help" -> message(Component.literal(ClientCommand.HELP));
            case "refresh" -> STATE.refresh().whenCompleteAsync((ignored, error) -> {
                if (mc.player == player) message(Component.literal(error == null ? "排行榜已刷新" : "刷新失败  保留上次数据"));
            }, mc);
            case "player" -> {
                message(Component.literal("正在查询段位"));
                RankingFeed.search(command.argument()).whenCompleteAsync((info, error) -> {
                    if (mc.player == player) message(error == null ? profile(info) : Component.literal("未找到玩家或查询失败"));
                }, mc);
            }
            default -> message(Component.literal(STATE.change(command.action(), command.argument())));
        }
        return true;
    }
}
