package net.uku3lig.antiers.compat;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public class CheckSelector {
    private static void check(Selector.Classes classes, String expected) {
        var selected = Selector.select(classes);
        var wanted = expected.isEmpty() ? List.of() : List.of(expected + ".Names", expected + ".Tab", expected + ".Chat");
        if (!wanted.equals(selected)) throw new AssertionError(selected + " expected " + wanted);
    }

    public static void main(String[] args) throws Exception {
        check(name -> { throw new ClassNotFoundException(name); }, "");
        check(name -> {
            var node = new ClassNode();
            if (name.endsWith("ChatScreen")) {
                node.methods.add(new MethodNode(1, "m_241797_", "(Ljava/lang/String;Z)Z", null, null));
                return node;
            }
            boolean tab = name.endsWith("PlayerTabOverlay");
            node.methods.add(new MethodNode(1, tab ? "m_94549_" : "m_5446_",
                    (tab ? "(Lnet/minecraft/client/multiplayer/PlayerInfo;)" : "()") + "Lnet/minecraft/network/chat/Component;", null, null));
            return node;
        }, "srg");
        try (var jar = new JarFile(args[0])) {
            net.uku3lig.antiers.CheckFeatures.run(jar);
            String forge = new String(jar.getInputStream(jar.getJarEntry("META-INF/mods.toml")).readAllBytes());
            if (!forge.contains("versionRange=\"[1.20,26.4]\"") || !forge.contains("clientSideOnly=true") ||
                    !forge.contains("displayTest=\"IGNORE_ALL_VERSION\"")) throw new AssertionError("Forge metadata");
            if (!"antiers.compat.json".equals(jar.getManifest().getMainAttributes().getValue("MixinConfigs")))
                throw new AssertionError("Forge mixin registration");
            var mod = new ClassNode();
            new ClassReader(jar.getInputStream(jar.getJarEntry("net/uku3lig/antiers/CompatMod.class"))).accept(mod, 0);
            for (String loader : List.of("minecraftforge", "neoforged")) {
                if (mod.visibleAnnotations.stream().noneMatch(a -> a.desc.equals("Lnet/" + loader + "/fml/common/Mod;") &&
                        a.values.equals(List.of("value", "antiers")))) throw new AssertionError(loader);
            }
            for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                var reader = new ClassReader(jar.getInputStream(entry));
                if (reader.readShort(6) != 61 || !entry.getName().equals(reader.getClassName() + ".class")) throw new AssertionError(entry);
                if (entry.getName().endsWith("AntiersScreen_srg.class")) {
                    var screen = new ClassNode();
                    reader.accept(screen, 0);
                    for (var method : screen.methods) for (var instruction : method.instructions) {
                        if (instruction instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode call &&
                                call.desc.endsWith("Button$OnPress;") && !call.name.equals("m_93750_")) throw new AssertionError(call.name);
                    }
                }
                if (!entry.getName().contains("/mixin/")) continue;
                var node = new ClassNode();
                reader.accept(node, 0);
                String variant = entry.getName().split("/mixin/")[1].split("/")[0];
                String target = "net/uku3lig/antiers/CompatTiers_" + variant;
                if (jar.getEntry(target + ".class") == null) throw new AssertionError(target);
                boolean found = false;
                for (var method : node.methods) for (var instruction : method.instructions) {
                    if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode call && call.owner.equals(target)) found = true;
                }
                if (!found) throw new AssertionError(entry);
            }
        }
        for (int i = 1; i < args.length; i++) {
            String[] parts = args[i].split(";");
            URL[] sources = new URL[parts.length - 2];
            for (int j = 2; j < parts.length; j++) sources[j - 2] = Path.of(parts[j]).toUri().toURL();
            try (var loader = new URLClassLoader(sources, null)) {
                check(name -> {
                    try (var stream = loader.getResourceAsStream(name.replace('.', '/') + ".class")) {
                        if (stream == null) throw new ClassNotFoundException(name);
                        var node = new ClassNode();
                        new ClassReader(stream).accept(node, ClassReader.SKIP_CODE);
                        return node;
                    }
                }, parts[1]);
            }
            System.out.println(parts[0] + " " + parts[1]);
        }
    }
}
