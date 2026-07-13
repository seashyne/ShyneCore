package seashyne.shynecore.client.avatar;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AvatarState {
    private final String avatarId;
    private final String modelId;
    private final Path rootDir;
    private final boolean replaceVanilla;
    private boolean firstPersonMasking;
    private boolean localCameraOnly;
    private boolean hideHeadInFirstPerson;
    private String textureSyncMode = "manifest";
    private String syncedSchemaPath = "";
    private final Map<String, Object> vars = new ConcurrentHashMap<>();
    private final Map<String, Object> syncedVars = new ConcurrentHashMap<>();
    private final Map<String, AvatarPartState> parts = new ConcurrentHashMap<>();
    private final Map<String, String> pathAliases = new ConcurrentHashMap<>();
    private final Map<String, Boolean> vanillaVisibility = new ConcurrentHashMap<>();
    private final List<AvatarAction> actions = new ArrayList<>();
    private final Map<String, AvatarEmoteDefinition> emotes = new ConcurrentHashMap<>();
    private final AvatarAnimationGraph animationGraph = new AvatarAnimationGraph();
    private final AvatarSyncPolicy syncPolicy = new AvatarSyncPolicy();
    private UUID boundEntityId;
    private volatile boolean syncedDirty;
    private volatile boolean snapshotDirty = true;
    private String currentAnimation = "";
    private long currentAnimationStartedAtMillis;

    public AvatarState(String avatarId, String modelId, Path rootDir, boolean replaceVanilla) {
        this.avatarId = avatarId;
        this.modelId = modelId;
        this.rootDir = rootDir;
        this.replaceVanilla = replaceVanilla;
        vanillaVisibility.put("PLAYER", !replaceVanilla);
        vanillaVisibility.put("HEAD", true);
        vanillaVisibility.put("BODY", true);
        vanillaVisibility.put("LEFT_ARM", true);
        vanillaVisibility.put("RIGHT_ARM", true);
        vanillaVisibility.put("LEFT_LEG", true);
        vanillaVisibility.put("RIGHT_LEG", true);
        vanillaVisibility.put("HAT", true);
        vanillaVisibility.put("JACKET", true);
        vanillaVisibility.put("LEFT_SLEEVE", true);
        vanillaVisibility.put("RIGHT_SLEEVE", true);
        vanillaVisibility.put("LEFT_PANTS", true);
        vanillaVisibility.put("RIGHT_PANTS", true);
        vanillaVisibility.put("CAPE", true);
    }

    public String avatarId() { return avatarId; }
    public String modelId() { return modelId; }
    public Path rootDir() { return rootDir; }
    public boolean replaceVanilla() { return replaceVanilla; }
    public Map<String, Object> vars() { return vars; }
    public boolean firstPersonMasking() { return firstPersonMasking; }
    public void setFirstPersonMasking(boolean value) { this.firstPersonMasking = value; this.snapshotDirty = true; }
    public boolean localCameraOnly() { return localCameraOnly; }
    public void setLocalCameraOnly(boolean value) { this.localCameraOnly = value; }
    public boolean hideHeadInFirstPerson() { return hideHeadInFirstPerson; }
    public void setHideHeadInFirstPerson(boolean value) { this.hideHeadInFirstPerson = value; this.snapshotDirty = true; }
    public String textureSyncMode() { return textureSyncMode; }
    public void setTextureSyncMode(String value) { this.textureSyncMode = value == null || value.isBlank() ? "manifest" : value; this.snapshotDirty = true; }
    public String syncedSchemaPath() { return syncedSchemaPath; }
    public void setSyncedSchemaPath(String value) { this.syncedSchemaPath = value == null ? "" : value; }
    public Map<String, Object> syncedVars() { return syncedVars; }
    public Map<String, AvatarPartState> parts() { return parts; }
    public Map<String, Boolean> vanillaVisibility() { return vanillaVisibility; }
    public List<AvatarAction> actions() { return actions; }
    public Map<String, AvatarEmoteDefinition> emotes() { return emotes; }
    public AvatarAnimationGraph animationGraph() { return animationGraph; }
    public AvatarSyncPolicy syncPolicy() { return syncPolicy; }
    public UUID boundEntityId() { return boundEntityId; }
    public void bindEntity(UUID id) { this.boundEntityId = id; }
    public boolean isSyncedDirty() { return syncedDirty; }
    public void markSyncedDirty() { this.syncedDirty = true; }
    public void clearSyncedDirty() { this.syncedDirty = false; }
    public boolean isSnapshotDirty() { return snapshotDirty; }
    public void markSnapshotDirty() { this.snapshotDirty = true; }
    public void clearSnapshotDirty() { this.snapshotDirty = false; }
    public String currentAnimation() { return currentAnimation; }
    public long currentAnimationStartedAtMillis() { return currentAnimationStartedAtMillis; }
    public void setCurrentAnimation(String currentAnimation) {
        this.currentAnimation = currentAnimation == null ? "" : currentAnimation;
        this.currentAnimationStartedAtMillis = System.currentTimeMillis();
        this.snapshotDirty = true;
    }
    public void clearCurrentAnimation() {
        this.currentAnimation = "";
        this.currentAnimationStartedAtMillis = 0L;
        this.snapshotDirty = true;
    }

    public void aliasPath(String alias, String canonical) {
        if (alias == null || alias.isBlank() || canonical == null || canonical.isBlank()) return;
        pathAliases.put(alias, canonical);
        pathAliases.put(alias.toLowerCase(), canonical);
    }

    public String resolvePath(String path) {
        if (path == null || path.isBlank()) return path;
        return pathAliases.getOrDefault(path, pathAliases.getOrDefault(path.toLowerCase(), path));
    }

    public AvatarPartState getPart(String path) {
        snapshotDirty = true;
        return parts.computeIfAbsent(resolvePath(path), k -> new AvatarPartState());
    }

    public void registerAction(AvatarAction action) {
        if (action == null) return;
        synchronized (actions) {
            actions.removeIf(existing -> existing.id().equalsIgnoreCase(action.id()) && existing.page().equalsIgnoreCase(action.page()));
            actions.add(action);
        }
    }

    public void registerEmote(AvatarEmoteDefinition emote) {
        if (emote == null || emote.id() == null || emote.id().isBlank()) return;
        emotes.put(emote.id(), emote);
    }

    public AvatarEmoteDefinition findEmote(String emoteId) {
        if (emoteId == null || emoteId.isBlank()) return null;
        return emotes.get(emoteId);
    }

    public Map<String, List<AvatarAction>> actionsByPage() {
        Map<String, List<AvatarAction>> pages = new LinkedHashMap<>();
        synchronized (actions) {
            for (AvatarAction action : actions) {
                pages.computeIfAbsent(action.page(), ignored -> new ArrayList<>()).add(action);
            }
        }
        return pages;
    }
}
