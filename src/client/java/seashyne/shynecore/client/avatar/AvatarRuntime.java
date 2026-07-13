package seashyne.shynecore.client.avatar;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import seashyne.shynecore.ShyneCore;
import seashyne.shynecore.animation.AnimationPlayback;
import seashyne.shynecore.attachment.AttachedModelState;
import seashyne.shynecore.client.network.ShyneClientNetworking;
import seashyne.shynecore.client.state.ClientAnimationState;
import seashyne.shynecore.model.BbBoneDefinition;
import seashyne.shynecore.model.BbModelDefinition;
import seashyne.shynecore.model.BbModelParser;
import seashyne.shynecore.network.ShyneNetwork;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public final class AvatarRuntime {
    private static AvatarState active;
    private static AvatarManifest activeManifest;
    private static BbModelDefinition activeModel;
    private static ClientLuaAvatarRuntime script;
    private static List<AvatarCatalogEntry> catalog = List.of();
    private static boolean initialized;
    private static int snapshotTicks;

    private AvatarRuntime() {}

    public static void init() {
        AvatarLoader.ensureExamples();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            if (!initialized) {
                initialized = true;
                activateFirstAvailable(client);
            }
            if (script != null) script.tick(client);
            if (active != null && active.isSyncedDirty()) {
                ShyneClientNetworking.sendAvatarVars(active.avatarId(), active.syncPolicy().filterSyncedVars(active.syncedVars()));
                active.clearSyncedDirty();
            }
            if (active != null && activeManifest != null && activeManifest.onlineSync()) {
                snapshotTicks++;
                if (snapshotTicks >= 10 || active.isSnapshotDirty()) {
                    snapshotTicks = 0;
                    ShyneClientNetworking.sendAvatarSnapshot(buildLocalSnapshot(client));
                    active.clearSnapshotDirty();
                }
            }
            syncAttachment(client);
        });
    }

    public static AvatarState active() { return active; }
    public static AvatarManifest manifest() { return activeManifest; }
    public static List<AvatarCatalogEntry> catalog() { return catalog; }
    public static boolean shouldHideLocalPlayer() { return active != null && active.replaceVanilla(); }
    public static boolean shouldMaskFirstPerson() { return active != null && active.firstPersonMasking(); }
    public static boolean shouldUseLocalOnlyCamera() { return active != null && active.localCameraOnly(); }
    public static boolean shouldHideHeadInFirstPerson() { return active != null && active.hideHeadInFirstPerson(); }
    public static boolean isVanillaPartVisible(String key) { return isVanillaPartVisible(null, key); }
    public static boolean isVanillaPartVisible(UUID playerId, String key) {
        if (playerId != null) {
            Boolean remote = ClientAnimationState.getRemoteVanillaVisibility(playerId, key);
            if (remote != null) return remote;
        }
        if (active == null) return true;
        return active.vanillaVisibility().getOrDefault(key, !shouldHideLocalPlayer());
    }

    public static void activateFirstAvailable(Minecraft client) {
        refreshCatalog();
        if (catalog.isEmpty()) return;
        try { activate(catalog.get(0).root(), client); } catch (Exception e) {
            ShyneCore.LOGGER.error("[AvatarRuntime] Could not activate avatar: {}", e.getMessage(), e);
        }
    }

    public static void refreshCatalog() {
        catalog = AvatarLoader.discoverCatalog();
    }

    public static boolean activateAvatar(String avatarId, Minecraft client) {
        if (avatarId == null || avatarId.isBlank()) return false;
        refreshCatalog();
        for (AvatarCatalogEntry entry : catalog) {
            if (entry.id().equalsIgnoreCase(avatarId) || entry.name().equalsIgnoreCase(avatarId)) {
                try {
                    activate(entry.root(), client);
                    return true;
                } catch (Exception e) {
                    ShyneCore.LOGGER.error("[AvatarRuntime] Could not activate avatar {}: {}", avatarId, e.getMessage(), e);
                    return false;
                }
            }
        }
        return false;
    }

    public static boolean reloadActive(Minecraft client) {
        if (active == null) {
            activateFirstAvailable(client);
            return active != null;
        }
        try {
            activate(active.rootDir(), client);
            return true;
        } catch (Exception e) {
            ShyneCore.LOGGER.error("[AvatarRuntime] Could not reload active avatar {}: {}", active.avatarId(), e.getMessage(), e);
            return false;
        }
    }

    public static void activate(Path root, Minecraft client) throws IOException {
        var manifest = AvatarLoader.loadManifest(root);
        String modelId = "avatar:" + manifest.id();
        BbModelDefinition model = BbModelParser.parse(root.resolve(manifest.model()), manifest.id());
        activeManifest = manifest;
        activeModel = model;
        ClientAnimationState.putLocalModel(modelId, model);
        active = new AvatarState(manifest.id(), modelId, root, manifest.replaceVanilla());
        active.setFirstPersonMasking(manifest.firstPersonMasking());
        active.setLocalCameraOnly(manifest.localCamera());
        active.setTextureSyncMode(manifest.textureSyncMode());
        active.setSyncedSchemaPath(manifest.syncedSchema());
        active.syncPolicy().setAllowRemoteSnapshot(manifest.onlineSync());
        active.syncPolicy().setAllowRemoteVars(manifest.onlineSync());
        active.bindEntity(client.player != null ? client.player.getUUID() : UUID.randomUUID());
        indexModelPaths(model, active);
        script = new ClientLuaAvatarRuntime(active, root.resolve(manifest.main()));
        if (!script.load()) ShyneCore.LOGGER.warn("[AvatarRuntime] Lua script did not load for {}", manifest.id());
        if (script != null) script.entityInit(client);
        syncAttachment(client);
        active.markSnapshotDirty();
        if (manifest.onlineSync()) ShyneClientNetworking.sendAvatarSnapshot(buildLocalSnapshot(client));
        ShyneCore.LOGGER.info("[AvatarRuntime] Activated avatar {} from {}", manifest.id(), root);
    }

    private static void indexModelPaths(BbModelDefinition model, AvatarState state) {
        Set<String> children = new HashSet<>();
        for (BbBoneDefinition bone : model.bones()) {
            children.addAll(bone.childBoneUuids());
            state.aliasPath(bone.uuid(), "model." + bone.name());
        }
        for (BbBoneDefinition bone : model.bones()) {
            if (!children.contains(bone.uuid())) {
                aliasRecursive(model, state, bone, "model." + bone.name());
            }
        }
    }

    private static void aliasRecursive(BbModelDefinition model, AvatarState state, BbBoneDefinition bone, String path) {
        state.aliasPath(path, path);
        state.aliasPath(bone.name(), path);
        state.aliasPath("model." + bone.name(), path);
        state.aliasPath(path.toLowerCase(), path);
        state.aliasPath("models." + path, path);
        for (String childId : bone.childBoneUuids()) {
            BbBoneDefinition child = model.findBoneByUuid(childId);
            if (child != null) aliasRecursive(model, state, child, path + "." + child.name());
        }
    }

    public static void syncAttachment(Minecraft client) {
        if (client.player == null || active == null) return;
        Player player = client.player;
        active.bindEntity(player.getUUID());
        ClientAnimationState.putLocalAttachment(new AttachedModelState(player.getUUID(), player.getName().getString(), active.modelId(), 0f, 0f, 0f, 1f, "", true));
    }

    public static void playAnimation(String animationName) {
        if (active == null || active.boundEntityId() == null) return;
        active.setCurrentAnimation(animationName);
        ClientAnimationState.putLocalPlayback(new AnimationPlayback(active.boundEntityId(), "local-player", active.modelId(), animationName, System.currentTimeMillis(), 2.0, true));
    }

    public static void stopAnimation() {
        if (active == null || active.boundEntityId() == null) return;
        active.clearCurrentAnimation();
        ClientAnimationState.removeLocalPlayback(active.boundEntityId());
    }

    public static boolean playEmote(String emoteId) {
        if (active == null) return false;
        AvatarEmoteDefinition emote = active.findEmote(emoteId);
        if (emote == null) return false;
        playAnimation(emote.animation());
        return true;
    }

    public static boolean triggerAnimationGraph(String trigger) {
        if (active == null || trigger == null || trigger.isBlank()) return false;
        String emoteId = active.animationGraph().resolve(trigger);
        if (emoteId == null || emoteId.isBlank()) return false;
        return playEmote(emoteId);
    }

    public static void renderHook() {
        if (script != null) script.render();
        if (active == null) return;
        if (activeModel != null) ClientAnimationState.putLocalModel(active.modelId(), activeModel);
        UUID entityId = active.boundEntityId();
        for (var entry : active.parts().entrySet()) {
            ClientAnimationState.setAvatarPartState(entityId, active.modelId(), entry.getKey(), entry.getValue().copy());
        }
    }

    public static ShyneNetwork.NetAvatarSnapshot buildLocalSnapshot(Minecraft client) {
        if (active == null || activeModel == null) return null;
        String playerId = client.player == null ? UUID.randomUUID().toString() : client.player.getStringUUID();
        List<ShyneNetwork.NetAvatarPart> parts = new ArrayList<>();
        Map<String, AvatarPartState> visibleParts = active.syncPolicy().filterParts(active.parts());
        for (var entry : visibleParts.entrySet()) {
            AvatarPartState p = entry.getValue();
            parts.add(new ShyneNetwork.NetAvatarPart(entry.getKey(), p.visible(), p.posX(), p.posY(), p.posZ(), p.rotX(), p.rotY(), p.rotZ(), p.scaleX(), p.scaleY(), p.scaleZ()));
        }
        return new ShyneNetwork.NetAvatarSnapshot(
            playerId,
            active.avatarId(),
            active.modelId(),
            active.replaceVanilla(),
            activeManifest == null || activeManifest.onlineSync(),
            toNetModel(activeModel),
            parts,
            new LinkedHashMap<>(active.syncPolicy().filterVanillaVisibility(active.vanillaVisibility())),
            new LinkedHashMap<>(active.syncPolicy().filterSyncedVars(active.syncedVars())),
            active.currentAnimation(),
            active.currentAnimationStartedAtMillis()
        );
    }

    private static ShyneNetwork.NetModelDefinition toNetModel(BbModelDefinition m) {
        return new ShyneNetwork.NetModelDefinition(
            m.modelId(), m.sourceModId(), m.displayName(), m.formatVersion(), m.textureWidth(), m.textureHeight(), m.primaryTextureRelativePath(),
            m.textures().stream().map(t -> new ShyneNetwork.NetTextureDefinition(t.id(), t.name(), t.relativePath(), t.width(), t.height())).toList(),
            m.bones().stream().map(b -> new ShyneNetwork.NetBoneDefinition(b.uuid(), b.name(), b.parentName(), b.parentUuid(), b.cubeCount(), b.pivotX(), b.pivotY(), b.pivotZ(), b.rotationX(), b.rotationY(), b.rotationZ(), b.childBoneUuids())).toList(),
            m.cubes().stream().map(c -> new ShyneNetwork.NetCubeDefinition(c.name(), c.parentBoneUuid(), c.fromX(), c.fromY(), c.fromZ(), c.toX(), c.toY(), c.toZ(), c.originX(), c.originY(), c.originZ(), c.rotationX(), c.rotationY(), c.rotationZ(), c.inflate(),
                c.faces().entrySet().stream().collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, e -> new ShyneNetwork.NetFaceUvDefinition(e.getValue().u1(), e.getValue().v1(), e.getValue().u2(), e.getValue().v2(), e.getValue().rotation(), e.getValue().enabled()))),
                c.textureIndex(), c.mirror())).toList(),
            m.animations().stream().map(a -> new ShyneNetwork.NetAnimationDefinition(a.name(), a.lengthSeconds(), a.looping(), a.animatorCount(),
                a.boneAnimations().entrySet().stream().collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, e -> {
                    var v = e.getValue();
                    return new ShyneNetwork.NetBoneAnimation(v.boneUuid(), toNetKeys(v.rotation()), toNetKeys(v.position()), toNetKeys(v.scale()));
                })), a.affectedBones())).toList()
        );
    }

    private static List<ShyneNetwork.NetKeyframe> toNetKeys(List<seashyne.shynecore.model.BbKeyframe> keys) {
        return keys.stream().map(k -> new ShyneNetwork.NetKeyframe(k.time(), k.x(), k.y(), k.z(), k.easing())).toList();
    }
}
