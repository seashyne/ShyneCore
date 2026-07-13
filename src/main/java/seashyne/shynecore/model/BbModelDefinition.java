package seashyne.shynecore.model;

import java.nio.file.Path;
import java.util.List;

public record BbModelDefinition(
    String modelId,
    String sourceModId,
    String displayName,
    Path sourceFile,
    int formatVersion,
    int textureWidth,
    int textureHeight,
    String primaryTextureRelativePath,
    List<BbTextureDefinition> textures,
    List<BbBoneDefinition> bones,
    List<BbCubeDefinition> cubes,
    List<BbAnimationDefinition> animations
) {
    public boolean hasAnimation(String animationName) {
        return animations.stream().anyMatch(a -> a.name().equalsIgnoreCase(animationName));
    }

    public BbAnimationDefinition findAnimation(String animationName) {
        return animations.stream()
            .filter(a -> a.name().equalsIgnoreCase(animationName))
            .findFirst()
            .orElse(null);
    }

    public BbBoneDefinition findBoneByUuid(String uuid) {
        return bones.stream().filter(b -> uuid != null && uuid.equals(b.uuid())).findFirst().orElse(null);
    }

    public BbTextureDefinition primaryTexture() {
        if (textures == null || textures.isEmpty()) return null;
        if (primaryTextureRelativePath != null) {
            for (BbTextureDefinition texture : textures) {
                if (primaryTextureRelativePath.equals(texture.relativePath())) return texture;
            }
        }
        return textures.get(0);
    }
}
