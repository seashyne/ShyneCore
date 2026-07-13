package seashyne.shynecore.network;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;
import seashyne.shynecore.ShyneCore;
import seashyne.shynecore.animation.AnimationPlayback;
import seashyne.shynecore.animation.AnimationRuntime;
import seashyne.shynecore.attachment.AttachedModelState;
import seashyne.shynecore.attachment.AttachmentRuntime;
import seashyne.shynecore.avatar.AvatarValueCodec;
import seashyne.shynecore.equipment.EquipmentLoadout;
import seashyne.shynecore.equipment.EquipmentRuntime;
import seashyne.shynecore.equipment.WeaponDefinition;
import seashyne.shynecore.model.*;
import seashyne.shynecore.power.PowerState;
import seashyne.shynecore.power.PowerStateMachine;
import seashyne.shynecore.profile.PlayerProfile;
import seashyne.shynecore.profile.PlayerProfileRuntime;
import seashyne.shynecore.skill.SkillDefinition;
import seashyne.shynecore.skill.SkillExecutor;
import seashyne.shynecore.skill.SkillRegistry;
import seashyne.shynecore.skill.SkillSlot;

import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class ShyneNetwork implements BbModelRegistry.Listener, AnimationRuntime.Listener, AttachmentRuntime.Listener,
    PowerStateMachine.Listener, SkillRegistry.Listener, PlayerProfileRuntime.Listener, EquipmentRuntime.Listener {

    public static final Identifier SYNC_MODELS = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_models");
    public static final Identifier PLAY_ANIMATION = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "play_animation");
    public static final Identifier STOP_ANIMATION = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "stop_animation");
    public static final Identifier SYNC_ACTIVE = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_active");
    public static final Identifier SYNC_ATTACHMENTS = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_attachments");
    public static final Identifier SYNC_POWER = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_power");
    public static final Identifier SYNC_SKILLS = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_skills");
    public static final Identifier SYNC_PROFILES = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_profiles");
    public static final Identifier SYNC_WEAPONS = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_weapons");
    public static final Identifier SYNC_LOADOUTS = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_loadouts");
    public static final Identifier SKILL_KEY = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "skill_key");
    public static final Identifier SYNC_AVATAR_VARS = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_avatar_vars");
    public static final Identifier AVATAR_VAR_SET = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "avatar_var_set");
    public static final Identifier AVATAR_SNAPSHOT = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "avatar_snapshot");
    public static final Identifier SYNC_AVATAR_SNAPSHOTS = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "sync_avatar_snapshots");

    public static final CustomPacketPayload.Type<JsonPayload> SYNC_MODELS_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_MODELS);
    public static final CustomPacketPayload.Type<JsonPayload> PLAY_ANIMATION_PAYLOAD = new CustomPacketPayload.Type<>(PLAY_ANIMATION);
    public static final CustomPacketPayload.Type<JsonPayload> STOP_ANIMATION_PAYLOAD = new CustomPacketPayload.Type<>(STOP_ANIMATION);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_ACTIVE_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_ACTIVE);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_ATTACHMENTS_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_ATTACHMENTS);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_POWER_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_POWER);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_SKILLS_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_SKILLS);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_PROFILES_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_PROFILES);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_WEAPONS_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_WEAPONS);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_LOADOUTS_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_LOADOUTS);
    public static final CustomPacketPayload.Type<SkillKeyPayload> SKILL_KEY_PAYLOAD = new CustomPacketPayload.Type<>(SKILL_KEY);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_AVATAR_VARS_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_AVATAR_VARS);
    public static final CustomPacketPayload.Type<AvatarVarSetPayload> AVATAR_VAR_SET_PAYLOAD = new CustomPacketPayload.Type<>(AVATAR_VAR_SET);
    public static final CustomPacketPayload.Type<JsonPayload> AVATAR_SNAPSHOT_PAYLOAD = new CustomPacketPayload.Type<>(AVATAR_SNAPSHOT);
    public static final CustomPacketPayload.Type<JsonPayload> SYNC_AVATAR_SNAPSHOTS_PAYLOAD = new CustomPacketPayload.Type<>(SYNC_AVATAR_SNAPSHOTS);

    public static final Gson GSON = new GsonBuilder().serializeNulls().create();
    private static final Map<Identifier, CustomPacketPayload.Type<JsonPayload>> JSON_PAYLOAD_IDS = createJsonPayloadIds();
    private static boolean payloadsRegistered;

    private MinecraftServer server;
    private final BbModelRegistry registry;
    private final AnimationRuntime animationRuntime;
    private final AttachmentRuntime attachmentRuntime;
    private final PowerStateMachine powerStateMachine;
    private final SkillExecutor skillExecutor;
    private final SkillRegistry skillRegistry;
    private final PlayerProfileRuntime profileRuntime;
    private final EquipmentRuntime equipmentRuntime;

    public ShyneNetwork(BbModelRegistry registry, AnimationRuntime animationRuntime, AttachmentRuntime attachmentRuntime,
                        PowerStateMachine powerStateMachine, SkillExecutor skillExecutor, SkillRegistry skillRegistry,
                        PlayerProfileRuntime profileRuntime, EquipmentRuntime equipmentRuntime) {
        this.registry = registry;
        this.animationRuntime = animationRuntime;
        this.attachmentRuntime = attachmentRuntime;
        this.powerStateMachine = powerStateMachine;
        this.skillExecutor = skillExecutor;
        this.skillRegistry = skillRegistry;
        this.profileRuntime = profileRuntime;
        this.equipmentRuntime = equipmentRuntime;
        this.registry.addListener(this);
        this.animationRuntime.addListener(this);
        this.attachmentRuntime.addListener(this);
        this.powerStateMachine.addListener(this);
        this.skillRegistry.addListener(this);
        this.profileRuntime.addListener(this);
        this.equipmentRuntime.addListener(this);
    }

    public static void registerPayloads() {
        if (payloadsRegistered) return;
        for (CustomPacketPayload.Type<JsonPayload> payloadId : JSON_PAYLOAD_IDS.values()) PayloadTypeRegistry.clientboundPlay().register(payloadId, JsonPayload.codec(payloadId));
        PayloadTypeRegistry.serverboundPlay().register(SKILL_KEY_PAYLOAD, SkillKeyPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AVATAR_VAR_SET_PAYLOAD, AvatarVarSetPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AVATAR_SNAPSHOT_PAYLOAD, JsonPayload.codec(AVATAR_SNAPSHOT_PAYLOAD));
        payloadsRegistered = true;
    }

    public void bindServer(MinecraftServer server) {
        this.server = server;
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> {
            if (s == this.server) {
                profileRuntime.ensurePlayer(handler.player);
                skillExecutor.ensurePlayer(handler.player);
                sendModelSync(handler.player);
                sendActiveSync(handler.player);
                sendAttachmentSync(handler.player);
                sendPowerSync(handler.player);
                sendSkillSync(handler.player);
                sendProfileSync(handler.player);
                sendWeaponSync(handler.player);
                sendLoadoutSync(handler.player);
                sendAvatarVarSync(handler.player);
                sendAvatarSnapshotSync(handler.player);
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(SKILL_KEY_PAYLOAD, (payload, context) -> context.server().execute(() -> {
            SkillSlot mappedSlot = resolveSkillSlot(payload.skill(), payload.slot());
            String equippedSkill = profileRuntime.equippedSkill(context.player().getUUID(), mappedSlot);
            String resolvedSkill = equippedSkill == null || equippedSkill.isBlank() ? payload.skill() : equippedSkill;
            skillExecutor.execute(context.player(), resolvedSkill, mappedSlot, payload.skill(), payload.slot());
        }));
        ServerPlayNetworking.registerGlobalReceiver(AVATAR_VAR_SET_PAYLOAD, (payload, context) -> context.server().execute(() -> {
            NetAvatarVars vars = new NetAvatarVars(context.player().getStringUUID(), payload.avatarId(), AvatarValueCodec.decodeMap(payload.values()));
            broadcast(SYNC_AVATAR_VARS, GSON.toJson(new AvatarVarSyncPayload(List.of(vars))));
        }));
        ServerPlayNetworking.registerGlobalReceiver(AVATAR_SNAPSHOT_PAYLOAD, (payload, context) -> context.server().execute(() -> {
            AvatarSnapshotSyncPayload snapshotPayload = GSON.fromJson(payload.json(), AvatarSnapshotSyncPayload.class);
            if (snapshotPayload == null || snapshotPayload.avatars() == null || snapshotPayload.avatars().isEmpty()) return;
            List<NetAvatarSnapshot> normalized = snapshotPayload.avatars().stream().map(s -> new NetAvatarSnapshot(
                context.player().getStringUUID(), s.avatarId(), s.modelId(), s.replaceVanilla(), s.onlineSync(), s.model(), s.parts(), s.vanillaVisibility(), s.syncedVars(), s.currentAnimation(), s.animationStartedAtMillis()
            )).toList();
            broadcast(SYNC_AVATAR_SNAPSHOTS, GSON.toJson(new AvatarSnapshotSyncPayload(normalized)));
        }));
    }

    @Override public void onRegistryChanged(Collection<BbModelDefinition> allModels) { if (server != null) broadcast(SYNC_MODELS, GSON.toJson(new ModelSyncPayload(toNetModels(allModels)))); }
    @Override public void onPlay(AnimationPlayback playback) { if (server != null) broadcast(PLAY_ANIMATION, GSON.toJson(NetPlayback.from(playback))); }
    @Override public void onStop(UUID entityId) { if (server != null) broadcast(STOP_ANIMATION, GSON.toJson(new StopPayload(entityId.toString()))); }
    @Override public void onAttachmentSync(Collection<AttachedModelState> attachments) { if (server != null) broadcast(SYNC_ATTACHMENTS, GSON.toJson(new AttachmentSyncPayload(attachments.stream().map(NetAttachment::from).toList()))); }
    @Override public void onPowerStatesSync(Collection<PowerState> states) { if (server != null) broadcast(SYNC_POWER, GSON.toJson(new PowerSyncPayload(states.stream().map(NetPowerState::from).toList()))); }
    @Override public void onSkillRegistrySync(Collection<SkillDefinition> skills) { if (server != null) broadcast(SYNC_SKILLS, GSON.toJson(new SkillSyncPayload(skills.stream().map(NetSkillDefinition::from).toList()))); }
    @Override public void onProfileSync(Collection<PlayerProfile> profiles) { if (server != null) broadcast(SYNC_PROFILES, GSON.toJson(new ProfileSyncPayload(profiles.stream().map(NetPlayerProfile::from).toList()))); }
    @Override public void onWeaponRegistrySync(Collection<WeaponDefinition> weapons) { if (server != null) broadcast(SYNC_WEAPONS, GSON.toJson(new WeaponSyncPayload(weapons.stream().map(NetWeaponDefinition::from).toList()))); }
    @Override public void onLoadoutSync(Collection<EquipmentLoadout> loadouts) { if (server != null) broadcast(SYNC_LOADOUTS, GSON.toJson(new LoadoutSyncPayload(loadouts.stream().map(NetEquipmentLoadout::from).toList()))); }

    public void sendModelSync(ServerPlayer player) { send(player, SYNC_MODELS, GSON.toJson(new ModelSyncPayload(toNetModels(registry.all())))); }
    public void sendActiveSync(ServerPlayer player) { send(player, SYNC_ACTIVE, GSON.toJson(new ActiveSyncPayload(animationRuntime.allActive().stream().map(NetPlayback::from).toList()))); }
    public void sendAttachmentSync(ServerPlayer player) { send(player, SYNC_ATTACHMENTS, GSON.toJson(new AttachmentSyncPayload(attachmentRuntime.allAttached().stream().map(NetAttachment::from).toList()))); }
    public void sendPowerSync(ServerPlayer player) { send(player, SYNC_POWER, GSON.toJson(new PowerSyncPayload(powerStateMachine.all().stream().map(NetPowerState::from).toList()))); }
    public void sendSkillSync(ServerPlayer player) { send(player, SYNC_SKILLS, GSON.toJson(new SkillSyncPayload(skillRegistry.all().stream().map(NetSkillDefinition::from).toList()))); }
    public void sendProfileSync(ServerPlayer player) { send(player, SYNC_PROFILES, GSON.toJson(new ProfileSyncPayload(profileRuntime.all().stream().map(NetPlayerProfile::from).toList()))); }
    public void sendWeaponSync(ServerPlayer player) { send(player, SYNC_WEAPONS, GSON.toJson(new WeaponSyncPayload(equipmentRuntime.allWeapons().stream().map(NetWeaponDefinition::from).toList()))); }
    public void sendLoadoutSync(ServerPlayer player) { send(player, SYNC_LOADOUTS, GSON.toJson(new LoadoutSyncPayload(equipmentRuntime.allLoadouts().stream().map(NetEquipmentLoadout::from).toList()))); }
    public void sendAvatarVarSync(ServerPlayer player) { send(player, SYNC_AVATAR_VARS, GSON.toJson(new AvatarVarSyncPayload(List.of()))); }
    public void sendAvatarSnapshotSync(ServerPlayer player) { send(player, SYNC_AVATAR_SNAPSHOTS, GSON.toJson(new AvatarSnapshotSyncPayload(List.of()))); }

    private List<NetModelDefinition> toNetModels(Collection<BbModelDefinition> models) {
        return models.stream().map(m -> new NetModelDefinition(
            m.modelId(), m.sourceModId(), m.displayName(), m.formatVersion(), m.textureWidth(), m.textureHeight(), m.primaryTextureRelativePath(),
            m.textures().stream().map(t -> new NetTextureDefinition(t.id(), t.name(), t.relativePath(), t.width(), t.height())).toList(),
            m.bones().stream().map(b -> new NetBoneDefinition(b.uuid(), b.name(), b.parentName(), b.parentUuid(), b.cubeCount(), b.pivotX(), b.pivotY(), b.pivotZ(), b.rotationX(), b.rotationY(), b.rotationZ(), b.childBoneUuids())).toList(),
            m.cubes().stream().map(c -> new NetCubeDefinition(c.name(), c.parentBoneUuid(), c.fromX(), c.fromY(), c.fromZ(), c.toX(), c.toY(), c.toZ(), c.originX(), c.originY(), c.originZ(), c.rotationX(), c.rotationY(), c.rotationZ(), c.inflate(),
                c.faces().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> new NetFaceUvDefinition(e.getValue().u1(), e.getValue().v1(), e.getValue().u2(), e.getValue().v2(), e.getValue().rotation(), e.getValue().enabled()))),
                c.textureIndex(), c.mirror())).toList(),
            m.animations().stream().map(a -> new NetAnimationDefinition(a.name(), a.lengthSeconds(), a.looping(), a.animatorCount(),
                a.boneAnimations().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> {
                    BbBoneAnimation v = e.getValue();
                    return new NetBoneAnimation(v.boneUuid(), toNetKeys(v.rotation()), toNetKeys(v.position()), toNetKeys(v.scale()));
                })), a.affectedBones())).toList()
        )).toList();
    }

    private List<NetKeyframe> toNetKeys(List<BbKeyframe> keys) { return keys.stream().map(k -> new NetKeyframe(k.time(), k.x(), k.y(), k.z(), k.easing())).toList(); }
    private void broadcast(Identifier channel, String json) { for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player, channel, json); }
    private void send(ServerPlayer player, Identifier channel, String json) {
        CustomPacketPayload.Type<JsonPayload> payloadId = JSON_PAYLOAD_IDS.get(channel);
        if (payloadId == null) throw new IllegalArgumentException("Unregistered Shyne payload channel: " + channel);
        ServerPlayNetworking.send(player, new JsonPayload(payloadId, json));
    }

    private static Map<Identifier, CustomPacketPayload.Type<JsonPayload>> createJsonPayloadIds() {
        Map<Identifier, CustomPacketPayload.Type<JsonPayload>> ids = new LinkedHashMap<>();
        ids.put(SYNC_MODELS, SYNC_MODELS_PAYLOAD);
        ids.put(PLAY_ANIMATION, PLAY_ANIMATION_PAYLOAD);
        ids.put(STOP_ANIMATION, STOP_ANIMATION_PAYLOAD);
        ids.put(SYNC_ACTIVE, SYNC_ACTIVE_PAYLOAD);
        ids.put(SYNC_ATTACHMENTS, SYNC_ATTACHMENTS_PAYLOAD);
        ids.put(SYNC_POWER, SYNC_POWER_PAYLOAD);
        ids.put(SYNC_SKILLS, SYNC_SKILLS_PAYLOAD);
        ids.put(SYNC_PROFILES, SYNC_PROFILES_PAYLOAD);
        ids.put(SYNC_WEAPONS, SYNC_WEAPONS_PAYLOAD);
        ids.put(SYNC_LOADOUTS, SYNC_LOADOUTS_PAYLOAD);
        ids.put(SYNC_AVATAR_VARS, SYNC_AVATAR_VARS_PAYLOAD);
        ids.put(AVATAR_SNAPSHOT, AVATAR_SNAPSHOT_PAYLOAD);
        ids.put(SYNC_AVATAR_SNAPSHOTS, SYNC_AVATAR_SNAPSHOTS_PAYLOAD);
        return Map.copyOf(ids);
    }

    private SkillSlot resolveSkillSlot(String skill, int slot) {
        if (slot == 1) return SkillSlot.PRIMARY;
        if (slot == 2) return SkillSlot.SECONDARY;
        if (slot == 3) return SkillSlot.UTILITY;
        if (slot == 4) return SkillSlot.ULTIMATE;
        String normalized = skill == null ? "" : skill.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "light", "primary" -> SkillSlot.PRIMARY;
            case "heavy", "secondary" -> SkillSlot.SECONDARY;
            case "utility" -> SkillSlot.UTILITY;
            case "finisher", "ultimate" -> SkillSlot.ULTIMATE;
            default -> SkillSlot.fromString(skill);
        };
    }

    public record ModelSyncPayload(List<NetModelDefinition> models) {}
    public record ActiveSyncPayload(List<NetPlayback> playbacks) {}
    public record AttachmentSyncPayload(List<NetAttachment> attachments) {}
    public record PowerSyncPayload(List<NetPowerState> states) {}
    public record SkillSyncPayload(List<NetSkillDefinition> skills) {}
    public record ProfileSyncPayload(List<NetPlayerProfile> profiles) {}
    public record WeaponSyncPayload(List<NetWeaponDefinition> weapons) {}
    public record LoadoutSyncPayload(List<NetEquipmentLoadout> loadouts) {}
    public record AvatarVarSyncPayload(List<NetAvatarVars> vars) {}
    public record AvatarSnapshotSyncPayload(List<NetAvatarSnapshot> avatars) {}
    public record StopPayload(String entityId) {}

    public record NetPlayback(String entityId, String entityName, String modelId, String animationName, long startedAtMillis, double lengthSeconds, boolean looping) { public static NetPlayback from(AnimationPlayback playback) { return new NetPlayback(playback.entityId().toString(), playback.entityName(), playback.modelId(), playback.animationName(), playback.startedAtMillis(), playback.lengthSeconds(), playback.looping()); } }
    public record NetAttachment(String entityId, String entityName, String modelId, float offsetX, float offsetY, float offsetZ, float scale, String anchorBone, boolean visible) { public static NetAttachment from(AttachedModelState state) { return new NetAttachment(state.entityId().toString(), state.entityName(), state.modelId(), state.offsetX(), state.offsetY(), state.offsetZ(), state.scale(), state.anchorBone(), state.visible()); } public AttachedModelState toRuntime() { return new AttachedModelState(UUID.fromString(entityId), entityName, modelId, offsetX, offsetY, offsetZ, scale, anchorBone, visible); } }
    public record NetPowerState(String entityId, String comboId, int stage, String branch, long startedAtMillis, long updatedAtMillis, long resetAtMillis, long cooldownEndsAtMillis, double mana, double maxMana, String currentAnimation, boolean locked) { public static NetPowerState from(PowerState state) { return new NetPowerState(state.entityId().toString(), state.comboId(), state.stage(), state.branch(), state.startedAtMillis(), state.updatedAtMillis(), state.resetAtMillis(), state.cooldownEndsAtMillis(), state.mana(), state.maxMana(), state.currentAnimation(), state.locked()); } public PowerState toRuntime() { return new PowerState(UUID.fromString(entityId), comboId, stage, branch, startedAtMillis, updatedAtMillis, resetAtMillis, cooldownEndsAtMillis, mana, maxMana, currentAnimation, locked); } }
    public record NetSkillDefinition(String skillId, String displayName, String castType, String defaultSlot, double manaCost, int cooldownTicks, String modelId, String animation, List<String> tags) { public static NetSkillDefinition from(SkillDefinition def) { return new NetSkillDefinition(def.skillId(), def.displayName(), def.castType().name(), def.defaultSlot().name(), def.manaCost(), def.cooldownTicks(), def.modelId(), def.animation(), def.tags()); } }
    public record NetPlayerProfile(String playerId, String playerName, int level, long experience, int statPoints, int skillPoints, String playerClass, List<String> unlockedSkills, Map<String, String> equippedSkills, Map<String, Integer> attributes, String teamId, long updatedAtMillis) { public static NetPlayerProfile from(PlayerProfile profile) { return new NetPlayerProfile(profile.playerId().toString(), profile.playerName(), profile.level(), profile.experience(), profile.statPoints(), profile.skillPoints(), profile.playerClass(), profile.unlockedSkills(), profile.equippedSkills(), profile.attributes(), profile.teamId(), profile.updatedAtMillis()); } }
    public record NetWeaponDefinition(String weaponId, String displayName, String itemId, String modelId, String classTag, List<String> grantedSkills, Map<String, Double> statModifiers) { public static NetWeaponDefinition from(WeaponDefinition definition) { return new NetWeaponDefinition(definition.weaponId(), definition.displayName(), definition.itemId(), definition.modelId(), definition.classTag(), definition.grantedSkills(), definition.statModifiers()); } }
    public record NetEquipmentLoadout(String entityId, String mainHandWeaponId, String offHandWeaponId, Map<String, String> slots, long updatedAtMillis) { public static NetEquipmentLoadout from(EquipmentLoadout loadout) { return new NetEquipmentLoadout(loadout.entityId().toString(), loadout.mainHandWeaponId(), loadout.offHandWeaponId(), loadout.slots(), loadout.updatedAtMillis()); } }
    public record NetAvatarPart(String path, boolean visible, float posX, float posY, float posZ, float rotX, float rotY, float rotZ, float scaleX, float scaleY, float scaleZ) {}
    public record NetAvatarSnapshot(String playerId, String avatarId, String modelId, boolean replaceVanilla, boolean onlineSync, NetModelDefinition model, List<NetAvatarPart> parts, Map<String, Boolean> vanillaVisibility, Map<String, Object> syncedVars, String currentAnimation, long animationStartedAtMillis) {}
    public record NetModelDefinition(String modelId, String sourceModId, String displayName, int formatVersion, int textureWidth, int textureHeight, String primaryTextureRelativePath, List<NetTextureDefinition> textures, List<NetBoneDefinition> bones, List<NetCubeDefinition> cubes, List<NetAnimationDefinition> animations) { public BbModelDefinition toRuntime() { return new BbModelDefinition(modelId, sourceModId, displayName, Path.of("<synced>"), formatVersion, textureWidth, textureHeight, primaryTextureRelativePath, textures.stream().map(NetTextureDefinition::toRuntime).toList(), bones.stream().map(NetBoneDefinition::toRuntime).toList(), cubes.stream().map(NetCubeDefinition::toRuntime).toList(), animations.stream().map(NetAnimationDefinition::toRuntime).toList()); } }
    public record NetTextureDefinition(String id, String name, String relativePath, int width, int height) { public BbTextureDefinition toRuntime() { return new BbTextureDefinition(id, name, relativePath, width, height); } }
    public record NetBoneDefinition(String uuid, String name, String parentName, String parentUuid, int cubeCount, float pivotX, float pivotY, float pivotZ, float rotationX, float rotationY, float rotationZ, List<String> childBoneUuids) { public BbBoneDefinition toRuntime() { return new BbBoneDefinition(uuid, name, parentName, parentUuid, cubeCount, pivotX, pivotY, pivotZ, rotationX, rotationY, rotationZ, childBoneUuids); } }
    public record NetCubeDefinition(String name, String parentBoneUuid, float fromX, float fromY, float fromZ, float toX, float toY, float toZ, float originX, float originY, float originZ, float rotationX, float rotationY, float rotationZ, float inflate, Map<String, NetFaceUvDefinition> faces, int textureIndex, boolean mirror) { public BbCubeDefinition toRuntime() { return new BbCubeDefinition(name, parentBoneUuid, fromX, fromY, fromZ, toX, toY, toZ, originX, originY, originZ, rotationX, rotationY, rotationZ, inflate, faces.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().toRuntime())), textureIndex, mirror); } }
    public record NetFaceUvDefinition(float u1, float v1, float u2, float v2, int rotation, boolean enabled) { public BbFaceUvDefinition toRuntime() { return new BbFaceUvDefinition(u1, v1, u2, v2, rotation, enabled); } }
    public record NetAnimationDefinition(String name, double lengthSeconds, boolean looping, int animatorCount, Map<String, NetBoneAnimation> boneAnimations, List<String> affectedBones) { public BbAnimationDefinition toRuntime() { return new BbAnimationDefinition(name, lengthSeconds, looping, animatorCount, boneAnimations.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().toRuntime())), affectedBones); } }
    public record NetBoneAnimation(String boneUuid, List<NetKeyframe> rotation, List<NetKeyframe> position, List<NetKeyframe> scale) { public BbBoneAnimation toRuntime() { return new BbBoneAnimation(boneUuid, rotation.stream().map(NetKeyframe::toRuntime).toList(), position.stream().map(NetKeyframe::toRuntime).toList(), scale.stream().map(NetKeyframe::toRuntime).toList()); } }
    public record NetKeyframe(float time, float x, float y, float z, String easing) { public BbKeyframe toRuntime() { return new BbKeyframe(time, x, y, z, easing); } }
    public record NetAvatarVars(String playerId, String avatarId, Map<String, Object> values) {}

    public record JsonPayload(CustomPacketPayload.Type<JsonPayload> payloadId, String json) implements CustomPacketPayload {
        public static StreamCodec<RegistryFriendlyByteBuf, JsonPayload> codec(CustomPacketPayload.Type<JsonPayload> payloadId) { return ByteBufCodecs.STRING_UTF8.map(json -> new JsonPayload(payloadId, json), JsonPayload::json).cast(); }
        @Override public CustomPacketPayload.Type<JsonPayload> type() { return payloadId; }
    }
    public record AvatarVarSetPayload(String avatarId, Map<String, String> values) implements CustomPacketPayload {
        public static final StreamCodec<RegistryFriendlyByteBuf, AvatarVarSetPayload> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, AvatarVarSetPayload::avatarId, ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8), AvatarVarSetPayload::values, AvatarVarSetPayload::new).cast();
        @Override public CustomPacketPayload.Type<AvatarVarSetPayload> type() { return AVATAR_VAR_SET_PAYLOAD; }
    }
    public record SkillKeyPayload(String skill, int slot) implements CustomPacketPayload {
        public static final StreamCodec<RegistryFriendlyByteBuf, SkillKeyPayload> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SkillKeyPayload::skill, ByteBufCodecs.INT, SkillKeyPayload::slot, SkillKeyPayload::new).cast();
        @Override public CustomPacketPayload.Type<SkillKeyPayload> type() { return SKILL_KEY_PAYLOAD; }
    }
}
