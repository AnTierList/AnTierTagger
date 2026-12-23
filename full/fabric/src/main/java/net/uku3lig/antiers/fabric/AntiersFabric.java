package net.uku3lig.antiers.fabric;

import com.llamalad7.mixinextras.lib.semver.Version;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.uku3lig.antiers.Antiers;

public class AntiersFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // noinspection OptionalGetWithoutIsPresent: the mod is you know, loaded so yeah
        String versionString = FabricLoader.getInstance().getModContainer(Antiers.MOD_ID).get().getMetadata().getVersion().getFriendlyString();

        Antiers.onInitialize(Version.parse(versionString));
    }
}
