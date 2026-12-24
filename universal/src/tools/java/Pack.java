import java.nio.file.*;
import java.util.*;
import java.io.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

// 仅转换兼容版使用的游戏类型和方法 不修改游戏文件
public class Pack extends Remapper {
    private static final Map<String, String> TYPES = Map.ofEntries(
            Map.entry("world/entity/player/Player", "class_1657"),
            Map.entry("client/gui/components/PlayerTabOverlay", "class_355"),
            Map.entry("client/multiplayer/PlayerInfo", "class_640"),
            Map.entry("network/chat/Component", "class_2561"),
            Map.entry("network/chat/MutableComponent", "class_5250"),
            Map.entry("client/gui/screens/ChatScreen", "class_408"),
            Map.entry("client/gui/screens/Screen", "class_437"),
            Map.entry("client/Minecraft", "class_310"),
            Map.entry("client/player/LocalPlayer", "class_746"),
            Map.entry("network/chat/Style", "class_2583"),
            Map.entry("client/gui/components/Button", "class_4185"),
            Map.entry("client/gui/components/Button$Builder", "class_4185$class_7840"),
            Map.entry("client/gui/components/Button$OnPress", "class_4185$class_4241"),
            Map.entry("client/gui/components/EditBox", "class_342"),
            Map.entry("client/gui/components/events/GuiEventListener", "class_364"),
            Map.entry("client/gui/Font", "class_327"),
            Map.entry("client/gui/Gui", "class_329"));
    private static final Map<String, String> INTERMEDIARY = Map.ofEntries(
            Map.entry("getDisplayName", "method_5476"),
            Map.entry("getNameForDisplay", "method_1918"),
            Map.entry("getProfile", "method_2966"),
            Map.entry("getUUID", "method_5667"),
            Map.entry("getScoreboardName", "method_5820"),
            Map.entry("literal", "method_43470"),
            Map.entry("append", "method_10852"),
            Map.entry("getInstance", "method_1551"),
            Map.entry("handleChatInput", "method_44056"),
            Map.entry("setStyle", "method_10862"),
            Map.entry("withColor", "method_36139"),
            Map.entry("init", "method_25426"),
            Map.entry("rebuildWidgets", "method_41843"),
            Map.entry("addRenderableWidget", "method_37063"),
            Map.entry("builder", "method_46430"),
            Map.entry("bounds", "method_46434"),
            Map.entry("build", "method_46431"),
            Map.entry("setMessage", "method_25355"),
            Map.entry("getValue", "method_1882"),
            Map.entry("setValue", "method_1852"),
            Map.entry("setMaxLength", "method_1880"),
            Map.entry("setHint", "method_47404"),
            Map.entry("onClose", "method_25419"));
    private static final Map<String, String> SRG = Map.ofEntries(
            Map.entry("getDisplayName", "m_5446_"),
            Map.entry("getNameForDisplay", "m_94549_"),
            Map.entry("getProfile", "m_105312_"),
            Map.entry("getUUID", "m_20148_"),
            Map.entry("getScoreboardName", "m_6302_"),
            Map.entry("literal", "m_237113_"),
            Map.entry("append", "m_7220_"),
            Map.entry("getInstance", "m_91087_"),
            Map.entry("handleChatInput", "m_241797_"),
            Map.entry("setStyle", "m_6270_"),
            Map.entry("withColor", "m_178520_"),
            Map.entry("init", "m_7856_"),
            Map.entry("rebuildWidgets", "m_232761_"),
            Map.entry("addRenderableWidget", "m_142416_"),
            Map.entry("builder", "m_253074_"),
            Map.entry("bounds", "m_252987_"),
            Map.entry("build", "m_253136_"),
            Map.entry("setMessage", "m_93666_"),
            Map.entry("getValue", "m_94155_"),
            Map.entry("setValue", "m_94144_"),
            Map.entry("setMaxLength", "m_94199_"),
            Map.entry("setHint", "m_257771_"),
            Map.entry("onClose", "m_7379_"));
    private static final Map<String, String> FABRIC_FIELDS = Map.ofEntries(
            Map.entry("EMPTY", "field_24360"),
            Map.entry("player", "field_1724"),
            Map.entry("width", "field_22789"),
            Map.entry("height", "field_22790"),
            Map.entry("font", "field_22793"),
            Map.entry("gui", "field_1705"));
    private static final Map<String, String> SRG_FIELDS = Map.ofEntries(
            Map.entry("EMPTY", "f_131099_"),
            Map.entry("player", "f_91074_"),
            Map.entry("width", "f_96543_"),
            Map.entry("height", "f_96544_"),
            Map.entry("font", "f_96547_"),
            Map.entry("gui", "f_91065_"));
    private static final String BASE = "net/uku3lig/antiers/";
    private static final String MIXINS = BASE + "compat/mixin/";
    private final String variant;
    private final Map<String, String> names;
    private Pack(Map<String, String> names) {
        super(Opcodes.ASM9);
        this.names = names;
        this.variant = names == INTERMEDIARY ? "intermediary" : names == SRG ? "srg" : "named";
    }

    @Override public String map(String type) {
        if (type.startsWith(MIXINS)) return MIXINS + variant + "/" + type.substring(MIXINS.length());
        if (type.equals(BASE + "CompatTiers") || type.equals(BASE + "AntiersScreen")) return type + "_" + variant;
        if (names != INTERMEDIARY || !type.startsWith("net/minecraft/")) return type;
        return "net/minecraft/" + Objects.requireNonNull(TYPES.get(type.substring(14)), type);
    }
    @Override public String mapFieldName(String owner, String name, String descriptor) {
        if (names.isEmpty() || (!owner.startsWith("net/minecraft/") && !owner.equals(BASE + "AntiersScreen"))) return name;
        return (names == SRG ? SRG_FIELDS : FABRIC_FIELDS).getOrDefault(name, name);
    }
    @Override public String mapInvokeDynamicMethodName(String name, String descriptor, Handle bootstrap, Object... arguments) {
        return names == SRG && name.equals("onPress") ? "m_93750_" : name;
    }
    @Override public String mapMethodName(String owner, String name, String descriptor) {
        return owner.startsWith("net/minecraft/") || owner.equals(BASE + "AntiersScreen") ? names.getOrDefault(name, name) : name;
    }
    @Override public Object mapValue(Object value) {
        if (value instanceof String name && (name.equals("getDisplayName") || name.equals("getNameForDisplay")))
            return names.getOrDefault(name, name);
        if (value instanceof String name && name.startsWith("handleChatInput("))
            return names.getOrDefault("handleChatInput", "handleChatInput") + name.substring(name.indexOf('('));
        return super.mapValue(value);
    }
    private static final String ENTRY = "net/uku3lig/antiers/CompatMod";
    // 加载器入口只有一个无参构造方法 实际功能由客户端 Mixin 启动
    private static byte[] entry() {
        ClassWriter out = new ClassWriter(0);
        out.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, ENTRY, null, "java/lang/Object", null);
        for (String loader : List.of("minecraftforge", "neoforged")) {
            var mod = out.visitAnnotation("Lnet/" + loader + "/fml/common/Mod;", true);
            mod.visit("value", "antiers");
            mod.visitEnd();
        }
        var init = out.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(1, 1);
        init.visitEnd();
        out.visitEnd();
        return out.toByteArray();
    }
    private static void write(Path output, String name, byte[] bytes) throws IOException {
        Path file = output.resolve(name + ".class");
        Files.createDirectories(file.getParent());
        Files.write(file, bytes);
    }

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args[0]);
        Path output = Path.of(args[1]);
        var variants = List.of(new Pack(INTERMEDIARY), new Pack(SRG), new Pack(Map.of()));
        write(output, ENTRY, entry());
        try (var files = Files.walk(root)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".class")).sorted().toList()) {
                byte[] bytes = Files.readAllBytes(file);
                ClassReader reader = new ClassReader(bytes);
                String type = reader.getClassName();
                if (!type.startsWith(MIXINS) && !(type.equals(BASE + "CompatTiers") || type.equals(BASE + "AntiersScreen"))) {
                    write(output, type, bytes);
                    continue;
                }
                for (Pack variant : variants) {
                    ClassWriter out = new ClassWriter(0);
                    reader.accept(new ClassRemapper(out, variant), 0);
                    write(output, variant.map(type), out.toByteArray());
                }
            }
        }
    }
}
