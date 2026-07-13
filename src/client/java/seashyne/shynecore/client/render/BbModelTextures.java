package seashyne.shynecore.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import seashyne.shynecore.ShyneCore;
import seashyne.shynecore.model.BbModelDefinition;
import seashyne.shynecore.model.BbTextureDefinition;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BbModelTextures {
    private static final Identifier FALLBACK = Identifier.parse("minecraft:textures/block/white_wool.png");
    private static final Map<Path, CachedTexture> CACHE = new ConcurrentHashMap<>();

    private BbModelTextures() {}

    public static Identifier resolve(BbModelDefinition model) {
        Path path = resolveTexturePath(model);
        if (path == null) return FALLBACK;

        try {
            long modified = Files.getLastModifiedTime(path).toMillis();
            CachedTexture cached = CACHE.get(path);
            if (cached != null && cached.modifiedAtMillis == modified) return cached.id;

            try (InputStream input = Files.newInputStream(path)) {
                NativeImage image = NativeImage.read(input);
                String hash = Integer.toUnsignedString(path.toString().toLowerCase().hashCode(), 36);
                Identifier id = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "dynamic/avatar_" + hash);
                Minecraft.getInstance().getTextureManager().register(
                    id,
                    new DynamicTexture(() -> "Shyne avatar texture " + path.getFileName(), image)
                );
                CACHE.put(path, new CachedTexture(id, modified));
                return id;
            }
        } catch (IOException | RuntimeException error) {
            ShyneCore.LOGGER.warn("[AvatarTexture] Could not load {}: {}", path, error.getMessage());
            return FALLBACK;
        }
    }

    private static Path resolveTexturePath(BbModelDefinition model) {
        if (model == null || model.sourceFile() == null) return null;
        BbTextureDefinition texture = model.primaryTexture();
        if (texture == null || texture.relativePath() == null || texture.relativePath().isBlank()) return null;

        Path root = model.sourceFile().getParent();
        if (root == null) return null;
        Path path = root.resolve(texture.relativePath().replace('/', java.io.File.separatorChar)).normalize();
        if (Files.isRegularFile(path)) return path;

        Path byName = root.resolve("textures").resolve(Path.of(texture.relativePath()).getFileName()).normalize();
        return Files.isRegularFile(byName) ? byName : null;
    }

    private record CachedTexture(Identifier id, long modifiedAtMillis) {}
}
