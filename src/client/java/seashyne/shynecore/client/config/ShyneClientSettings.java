package seashyne.shynecore.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import seashyne.shynecore.ShyneCore;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ShyneClientSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("shyne-core-client.json");

    public static boolean renderAttachments = true;
    public static boolean renderDebugLines = false;
    public static boolean renderUiHints = true;
    public static boolean autoPlayVisuals = true;
    public static boolean hudEnabled = true;
    public static boolean hudCompact = false;
    public static boolean hudShowProfile = true;
    public static boolean hudShowSkillBar = true;

    private ShyneClientSettings() {}

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            Data data = GSON.fromJson(reader, Data.class);
            if (data == null) return;
            renderAttachments = data.renderAttachments;
            renderDebugLines = data.renderDebugLines;
            renderUiHints = data.renderUiHints;
            autoPlayVisuals = data.autoPlayVisuals;
            hudEnabled = data.hudEnabled;
            hudCompact = data.hudCompact;
            hudShowProfile = data.hudShowProfile;
            hudShowSkillBar = data.hudShowSkillBar;
        } catch (Exception e) {
            ShyneCore.LOGGER.warn("[ShyneCore] Could not load client settings: {}", e.getMessage());
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(snapshot(), writer);
            }
        } catch (IOException e) {
            ShyneCore.LOGGER.warn("[ShyneCore] Could not save client settings: {}", e.getMessage());
        }
    }

    public static void resetDefaults() {
        renderAttachments = true;
        renderDebugLines = false;
        renderUiHints = true;
        autoPlayVisuals = true;
        hudEnabled = true;
        hudCompact = false;
        hudShowProfile = true;
        hudShowSkillBar = true;
        save();
    }

    private static Data snapshot() {
        Data data = new Data();
        data.renderAttachments = renderAttachments;
        data.renderDebugLines = renderDebugLines;
        data.renderUiHints = renderUiHints;
        data.autoPlayVisuals = autoPlayVisuals;
        data.hudEnabled = hudEnabled;
        data.hudCompact = hudCompact;
        data.hudShowProfile = hudShowProfile;
        data.hudShowSkillBar = hudShowSkillBar;
        return data;
    }

    private static final class Data {
        boolean renderAttachments = true;
        boolean renderDebugLines = false;
        boolean renderUiHints = true;
        boolean autoPlayVisuals = true;
        boolean hudEnabled = true;
        boolean hudCompact = false;
        boolean hudShowProfile = true;
        boolean hudShowSkillBar = true;
    }
}
