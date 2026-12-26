package pro.pulsevisuals.watermark.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("pulsewatermark");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pulsewatermark.json");

    private static WatermarkConfig config = new WatermarkConfig();

    private ConfigManager() {}

    public static WatermarkConfig get() {
        return config;
    }

    public static void reset() {
        config = new WatermarkConfig();
    }

    public static void load() {
        if (Files.exists(FILE)) {
            try {
                WatermarkConfig loaded = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), WatermarkConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    config = loaded;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Не удалось прочитать {}, используются настройки по умолчанию", FILE, e);
            }
        } else {
            save();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.warn("Не удалось сохранить {}", FILE, e);
        }
    }
}
