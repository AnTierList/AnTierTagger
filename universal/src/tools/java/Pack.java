import java.nio.file.*;
import java.util.*;
import java.io.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

// 仅转换兼容版使用的游戏类型和方法 不修改游戏文件
public class Pack extends Remapper {
    private static final Map<String, String> TYPES = Map.of(
            "world/entity/player/Player", "class_1657", "client/gui/components/PlayerTabOverlay", "class_355",
            "client/multiplayer/PlayerInfo", "class_640", "network/chat/Component", "class_2561",
            "network/chat/MutableComponent", "class_5250");
    private static final Map<String, String> INTERMEDIARY = Map.of(
            "getDisplayName", "method_5476", "getNameForDisplay", "method_1918", "getProfile", "method_2966",
            "getUUID", "method_5667", "getScoreboardName", "method_5820", "literal", "method_43470", "append", "method_10852");
    private static final Map<String, String> SRG = Map.of(
            "getDisplayName", "m_5446_", "getNameForDisplay", "m_94549_", "getProfile", "m_105312_",
            "getUUID", "m_20148_", "getScoreboardName", "m_6302_", "literal", "m_237113_", "append", "m_7220_");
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
        if (type.equals(BASE + "CompatTiers")) return type + "_" + variant;
        if (names != INTERMEDIARY || !type.startsWith("net/minecraft/")) return type;
        return "net/minecraft/" + Objects.requireNonNull(TYPES.get(type.substring(14)), type);
    }
    @Override public String mapMethodName(String owner, String name, String descriptor) {
        return owner.startsWith("net/minecraft/") ? names.getOrDefault(name, name) : name;
    }
    @Override public Object mapValue(Object value) {
        if (value instanceof String name && (name.equals("getDisplayName") || name.equals("getNameForDisplay")))
            return names.getOrDefault(name, name);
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
                if (!type.startsWith(MIXINS) && !type.equals(BASE + "CompatTiers")) {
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
