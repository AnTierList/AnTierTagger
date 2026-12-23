package net.uku3lig.antiers.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.*;

public final class ConfigStore {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = Path.of("config", "antiers.json");
    private static final System.Logger LOG = System.getLogger("Antiers");
    private final AntiersConfig config = load();

    private AntiersConfig load() {
        if (Files.isRegularFile(FILE)) {
            try {
                AntiersConfig saved = JSON.fromJson(Files.readString(FILE), AntiersConfig.class);
                if (saved != null && saved.getHighestMode() != null && saved.getTierColors() != null) return saved;
            } catch (IOException | RuntimeException error) {
                LOG.log(System.Logger.Level.WARNING, "Could not read Antiers settings", error);
            }
        }
        return new AntiersConfig();
    }

    public AntiersConfig getConfig() {
        return config;
    }

    public void saveConfig() {
        try {
            Files.createDirectories(FILE.getParent());
            Path temp = FILE.resolveSibling("antiers.json.tmp");
            Files.writeString(temp, JSON.toJson(config));
            Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            LOG.log(System.Logger.Level.WARNING, "Could not save Antiers settings", error);
        }
    }
}
