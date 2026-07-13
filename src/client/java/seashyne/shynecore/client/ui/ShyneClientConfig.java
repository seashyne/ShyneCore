package seashyne.shynecore.client.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class ShyneClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("shyne-core").resolve("client_ui.json");

    public boolean showHud = true;
    public boolean showTeams = true;
    public boolean compactHud = false;
    public int hudX = 12;
    public int hudY = 12;
    public double hudScale = 1.0;
    public String keySkillLight = "light";
    public String keySkillHeavy = "heavy";
    public String keySkillFinisher = "finisher";
    public String keySkillUtility = "utility";

    public static ShyneClientConfig load() {
        ShyneClientConfig cfg = new ShyneClientConfig();
        try {
            Files.createDirectories(FILE.getParent());
            if (Files.exists(FILE)) {
                try (Reader reader = Files.newBufferedReader(FILE)) {
                    JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
                    if (obj.has("showHud")) cfg.showHud = obj.get("showHud").getAsBoolean();
                    if (obj.has("showTeams")) cfg.showTeams = obj.get("showTeams").getAsBoolean();
                    if (obj.has("compactHud")) cfg.compactHud = obj.get("compactHud").getAsBoolean();
                    if (obj.has("hudX")) cfg.hudX = obj.get("hudX").getAsInt();
                    if (obj.has("hudY")) cfg.hudY = obj.get("hudY").getAsInt();
                    if (obj.has("hudScale")) cfg.hudScale = obj.get("hudScale").getAsDouble();
                    if (obj.has("keySkillLight")) cfg.keySkillLight = obj.get("keySkillLight").getAsString();
                    if (obj.has("keySkillHeavy")) cfg.keySkillHeavy = obj.get("keySkillHeavy").getAsString();
                    if (obj.has("keySkillFinisher")) cfg.keySkillFinisher = obj.get("keySkillFinisher").getAsString();
                    if (obj.has("keySkillUtility")) cfg.keySkillUtility = obj.get("keySkillUtility").getAsString();
                }
            } else cfg.save();
        } catch (Exception ignored) {}
        return cfg;
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            JsonObject obj = new JsonObject();
            obj.addProperty("showHud", showHud);
            obj.addProperty("showTeams", showTeams);
            obj.addProperty("compactHud", compactHud);
            obj.addProperty("hudX", hudX);
            obj.addProperty("hudY", hudY);
            obj.addProperty("hudScale", hudScale);
            obj.addProperty("keySkillLight", keySkillLight);
            obj.addProperty("keySkillHeavy", keySkillHeavy);
            obj.addProperty("keySkillFinisher", keySkillFinisher);
            obj.addProperty("keySkillUtility", keySkillUtility);
            try (Writer writer = Files.newBufferedWriter(FILE)) { GSON.toJson(obj, writer); }
        } catch (Exception ignored) {}
    }
}
