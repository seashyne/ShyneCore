package seashyne.shynecore.client.avatar;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import seashyne.shynecore.ShyneCore;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class AvatarLoader {
    private static final Gson GSON = new Gson();

    private AvatarLoader() {}

    public static Path avatarsDir() {
        Path gameDir = FabricLoader.getInstance().getGameDir();
        Path shyneRoot = gameDir.resolve("shyne-mods").resolve("avatars");
        Path legacyRoot = gameDir.resolve("avatars");
        return Files.isDirectory(shyneRoot) || !Files.isDirectory(legacyRoot) ? shyneRoot : legacyRoot;
    }

    public static void ensureExamples() {
        try {
            Path root = avatarsDir();
            Files.createDirectories(root);
            extractExample("example_merling", new String[]{"avatar.json", "script.lua", "model.bbmodel", "textures/aura_ring.png"});
            extractExample("example_online_merling", new String[]{"avatar.json", "script.lua", "model.bbmodel", "textures/aura_ring.png"});
            extractExample("example_camera_merling", new String[]{"avatar.json", "script.lua", "model.bbmodel", "textures/aura_ring.png", "synced.schema.json"});
        } catch (IOException e) {
            ShyneCore.LOGGER.warn("[AvatarLoader] Could not extract examples: {}", e.getMessage());
        }
    }

    private static void extractExample(String name, String[] files) throws IOException {
        Path dest = avatarsDir().resolve(name);
        Files.createDirectories(dest);
        for (String file : files) {
            try (InputStream in = AvatarLoader.class.getResourceAsStream("/shyne_runtime/avatars/" + name + "/" + file)) {
                if (in == null) continue;
                Path out = dest.resolve(file);
                Files.createDirectories(out.getParent());
                if (!Files.exists(out)) Files.copy(in, out);
            }
        }
    }

    public static List<Path> discoverAvatarRoots() {
        Path root = avatarsDir();
        if (!Files.isDirectory(root)) return List.of();
        try {
            List<Path> dirs = new ArrayList<>();
            try (var stream = Files.list(root)) {
                stream.filter(Files::isDirectory)
                    .filter(p -> Files.exists(p.resolve("avatar.json")))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .forEach(dirs::add);
            }
            return dirs;
        } catch (IOException e) {
            ShyneCore.LOGGER.warn("[AvatarLoader] Could not list avatars: {}", e.getMessage());
            return List.of();
        }
    }

    public static List<AvatarCatalogEntry> discoverCatalog() {
        List<Path> roots = discoverAvatarRoots();
        if (roots.isEmpty()) return List.of();
        List<AvatarCatalogEntry> entries = new ArrayList<>();
        for (Path root : roots) {
            try {
                AvatarManifest manifest = loadManifest(root);
                entries.add(new AvatarCatalogEntry(
                    manifest.id(),
                    manifest.name(),
                    manifest.version(),
                    manifest.description(),
                    root,
                    manifest
                ));
            } catch (Exception e) {
                ShyneCore.LOGGER.warn("[AvatarLoader] Could not read avatar catalog entry {}: {}", root, e.getMessage());
            }
        }
        entries.sort(Comparator.comparing(AvatarCatalogEntry::name, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(entries);
    }

    public static AvatarManifest loadManifest(Path root) throws IOException {
        JsonObject json = GSON.fromJson(Files.readString(root.resolve("avatar.json")), JsonObject.class);
        return new AvatarManifest(
            json.has("id") ? json.get("id").getAsString() : root.getFileName().toString(),
            json.has("name") ? json.get("name").getAsString() : root.getFileName().toString(),
            json.has("version") ? json.get("version").getAsString() : "1.0.0",
            json.has("main") ? json.get("main").getAsString() : "script.lua",
            json.has("model") ? json.get("model").getAsString() : "model.bbmodel",
            json.has("replace_vanilla") && json.get("replace_vanilla").getAsBoolean(),
            !json.has("online_sync") || json.get("online_sync").getAsBoolean(),
            json.has("description") ? json.get("description").getAsString() : "",
            json.has("first_person_masking") && json.get("first_person_masking").getAsBoolean(),
            json.has("local_camera") && json.get("local_camera").getAsBoolean(),
            json.has("texture_sync_mode") ? json.get("texture_sync_mode").getAsString() : "manifest",
            json.has("synced_schema") ? json.get("synced_schema").getAsString() : ""
        );
    }
}
