package net.uku3lig.antiers.compat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.io.IOException;
import java.util.List;
import java.util.Set;

public final class Selector implements IMixinConfigPlugin {
    @FunctionalInterface
    interface Classes {
        ClassNode read(String name) throws ClassNotFoundException, IOException;
    }

    // 只读取游戏类的结构 不提前加载玩家类
    static List<String> select(Classes classes) {
        for (String name : List.of("net.minecraft.client.gui.components.PlayerTabOverlay", "net.minecraft.class_355")) {
            try {
                ClassNode tab = classes.read(name);
                if (tab == null) continue;
                for (var method : tab.methods) {
                    String variant = switch (method.name) {
                        case "method_1918" -> "intermediary";
                        case "m_94549_" -> "srg";
                        case "getNameForDisplay" -> "named";
                        default -> null;
                    };
                    if (variant == null) continue;
                    boolean intermediary = variant.equals("intermediary");
                    String component = intermediary ? "Lnet/minecraft/class_2561;" : "Lnet/minecraft/network/chat/Component;";
                    String info = intermediary ? "Lnet/minecraft/class_640;" : "Lnet/minecraft/client/multiplayer/PlayerInfo;";
                    if (!method.desc.equals("(" + info + ")" + component)) continue;
                    ClassNode player = classes.read(intermediary ? "net.minecraft.class_1657" : "net.minecraft.world.entity.player.Player");
                    String display = switch (variant) {
                        case "intermediary" -> "method_5476";
                        case "srg" -> "m_5446_";
                        default -> "getDisplayName";
                    };
                    if (player != null && player.methods.stream().anyMatch(m -> m.name.equals(display) && m.desc.equals("()" + component))) {
                        var chat = classes.read(intermediary ? "net.minecraft.class_408" : "net.minecraft.client.gui.screens.ChatScreen");
                        String handler = switch (variant) {
                            case "intermediary" -> "method_44056";
                            case "srg" -> "m_241797_";
                            default -> "handleChatInput";
                        };
                        var result = List.of(variant + ".Names", variant + ".Tab");
                        if (chat == null || chat.methods.stream().noneMatch(m -> m.name.equals(handler) &&
                                (m.desc.equals("(Ljava/lang/String;Z)V") || m.desc.equals("(Ljava/lang/String;Z)Z")))) return result;
                        return List.of(variant + ".Names", variant + ".Tab", variant + ".Chat");
                    }
                }
            } catch (ClassNotFoundException | IOException ignored) {
                // 不同版本不一定包含相同的类名
            }
        }
        return List.of();
    }

    @Override public List<String> getMixins() {
        if (MixinEnvironment.getCurrentEnvironment().getSide() == MixinEnvironment.Side.SERVER) return List.of();
        var provider = MixinService.getService().getBytecodeProvider();
        var result = select(name -> provider.getClassNode(name, false));
        if (result.isEmpty()) System.getLogger("Antiers").log(System.Logger.Level.WARNING, "No matching Minecraft client interface");
        return result;
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String name, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String name, ClassNode node, String mixin, IMixinInfo info) {}
}
