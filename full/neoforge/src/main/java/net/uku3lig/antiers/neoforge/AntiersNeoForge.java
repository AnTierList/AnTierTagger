package net.uku3lig.antiers.neoforge;

import com.llamalad7.mixinextras.lib.semver.Version;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.uku3lig.antiers.Antiers;

@Mod(value = Antiers.MOD_ID, dist = Dist.CLIENT)
public class AntiersNeoForge {
    public AntiersNeoForge(ModContainer container) {
        String versionString = container.getModInfo().getVersion().toString();
        Antiers.onInitialize(Version.parse(versionString));
    }
}
