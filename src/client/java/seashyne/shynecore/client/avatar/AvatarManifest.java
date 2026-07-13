package seashyne.shynecore.client.avatar;

public record AvatarManifest(
    String id,
    String name,
    String version,
    String main,
    String model,
    boolean replaceVanilla,
    boolean onlineSync,
    String description,
    boolean firstPersonMasking,
    boolean localCamera,
    String textureSyncMode,
    String syncedSchema
) {}
