package seashyne.shynecore.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import seashyne.shynecore.avatar.AvatarValueCodec;
import seashyne.shynecore.client.avatar.AvatarRuntime;
import seashyne.shynecore.client.state.ClientAnimationState;
import seashyne.shynecore.network.ShyneNetwork;

import java.util.HashMap;
import java.util.Map;

public final class ShyneClientNetworking {
    private ShyneClientNetworking() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_MODELS_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleModelSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_ACTIVE_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleActiveSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_ATTACHMENTS_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleAttachmentSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_POWER_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handlePowerSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_SKILLS_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleSkillSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_PROFILES_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleProfileSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_WEAPONS_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleWeaponSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_LOADOUTS_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleLoadoutSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.PLAY_ANIMATION_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handlePlay(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.STOP_ANIMATION_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleStop(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_AVATAR_VARS_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleAvatarVarSync(payload.json())));
        ClientPlayNetworking.registerGlobalReceiver(ShyneNetwork.SYNC_AVATAR_SNAPSHOTS_PAYLOAD, (payload, context) -> context.client().execute(() -> ClientAnimationState.handleAvatarSnapshotSync(payload.json())));
    }

    public static void sendSkillKey(String skill, int slot) {
        ClientPlayNetworking.send(new ShyneNetwork.SkillKeyPayload(skill, slot));
    }

    public static void sendAvatarVars(String avatarId, Map<String, Object> values) {
        ClientPlayNetworking.send(new ShyneNetwork.AvatarVarSetPayload(avatarId, AvatarValueCodec.encodeMap(values)));
    }

    public static void sendAvatarSnapshot(ShyneNetwork.NetAvatarSnapshot snapshot) {
        if (snapshot == null) return;
        ClientPlayNetworking.send(new ShyneNetwork.JsonPayload(ShyneNetwork.AVATAR_SNAPSHOT_PAYLOAD, ShyneNetwork.GSON.toJson(new ShyneNetwork.AvatarSnapshotSyncPayload(java.util.List.of(snapshot)))));
    }
}
