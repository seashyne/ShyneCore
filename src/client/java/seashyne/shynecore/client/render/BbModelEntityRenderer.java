package seashyne.shynecore.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import seashyne.shynecore.attachment.AttachedModelState;
import seashyne.shynecore.client.avatar.AvatarPartState;
import seashyne.shynecore.client.config.ShyneClientSettings;
import seashyne.shynecore.client.state.ClientAnimationState;
import seashyne.shynecore.model.BbBoneDefinition;
import seashyne.shynecore.model.BbCubeDefinition;
import seashyne.shynecore.model.BbFaceUvDefinition;
import seashyne.shynecore.model.BbModelDefinition;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BbModelEntityRenderer {
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

    private BbModelEntityRenderer() {}

    public static void init() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (entityType == EntityType.PLAYER && renderer instanceof AvatarRenderer<?> avatarRenderer) {
                @SuppressWarnings("unchecked")
                RenderLayerParent<AvatarRenderState, PlayerModel> parent =
                    (RenderLayerParent<AvatarRenderState, PlayerModel>) avatarRenderer;
                helper.register(new ShyneAvatarLayer(parent));
            }
        });
    }

    private static final class ShyneAvatarLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private ShyneAvatarLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, AvatarRenderState state, float yRot, float xRot) {
            if (!ShyneClientSettings.renderAttachments) return;
            Minecraft client = Minecraft.getInstance();
            if (client.level == null) return;
            Entity entity = client.level.getEntity(state.id);
            if (entity == null) return;

            UUID entityId = entity.getUUID();
            AttachedModelState attachment = ClientAnimationState.getAttachment(entityId);
            if (attachment == null || !attachment.visible()) return;
            BbModelDefinition model = ClientAnimationState.getModel(attachment.modelId());
            if (model == null || model.cubes().isEmpty()) return;

            Identifier texture = BbModelTextures.resolve(model);
            poseStack.pushPose();
            poseStack.translate(-attachment.offsetX(), -attachment.offsetY(), attachment.offsetZ());
            poseStack.scale(attachment.scale(), attachment.scale(), attachment.scale());
            collector.order(1).submitCustomGeometry(
                poseStack,
                RenderTypes.entityCutout(texture),
                (pose, vertices) -> renderModel(pose, vertices, model, entityId, lightCoords)
            );
            poseStack.popPose();
        }
    }

    private static void renderModel(PoseStack.Pose pose, VertexConsumer vertices, BbModelDefinition model, UUID entityId, int lightCoords) {
        Matrix4f modelToWorld = new Matrix4f(pose.pose())
            .translate(0.0f, 1.5f, 0.0f)
            .scale(1.0f / 16.0f, -1.0f / 16.0f, 1.0f / 16.0f);

        Map<String, BonePose> bonePoses = new HashMap<>();
        for (BbBoneDefinition bone : model.bones()) {
            buildBonePose(model, bone, entityId, bonePoses, new HashSet<>());
        }

        var playback = ClientAnimationState.getPlayback(entityId);
        for (BbCubeDefinition cube : model.cubes()) {
            BonePose bonePose = cube.parentBoneUuid() == null ? BonePose.IDENTITY : bonePoses.getOrDefault(cube.parentBoneUuid(), BonePose.IDENTITY);
            if (!bonePose.visible) continue;

            Matrix4f transform = new Matrix4f(modelToWorld).mul(bonePose.matrix);
            transform.translate(cube.originX(), cube.originY(), cube.originZ());
            transform.rotateZYX(cube.rotationZ() * DEG_TO_RAD, cube.rotationY() * DEG_TO_RAD, cube.rotationX() * DEG_TO_RAD);
            transform.translate(-cube.originX(), -cube.originY(), -cube.originZ());
            emitCube(vertices, transform, cube, model.textureWidth(), model.textureHeight(), lightCoords);
        }
    }

    private static BonePose buildBonePose(
        BbModelDefinition model,
        BbBoneDefinition bone,
        UUID entityId,
        Map<String, BonePose> cache,
        Set<String> visiting
    ) {
        BonePose cached = cache.get(bone.uuid());
        if (cached != null) return cached;
        if (!visiting.add(bone.uuid())) return BonePose.IDENTITY;

        BonePose parent = BonePose.IDENTITY;
        if (bone.parentUuid() != null) {
            BbBoneDefinition parentBone = model.findBoneByUuid(bone.parentUuid());
            if (parentBone != null) parent = buildBonePose(model, parentBone, entityId, cache, visiting);
        }

        Matrix4f matrix = new Matrix4f(parent.matrix);
        boolean visible = parent.visible;
        var playback = ClientAnimationState.getPlayback(entityId);
        BbModelAnimator.Transform animation = playback == null
            ? new BbModelAnimator.Transform(
                new Vector3f(bone.pivotX(), bone.pivotY(), bone.pivotZ()),
                new Vector3f(bone.rotationX(), bone.rotationY(), bone.rotationZ()),
                new Vector3f(1, 1, 1)
            )
            : BbModelAnimator.sampleBoneTransform(model, playback.animationName(), bone.uuid(), playback.startedAtMillis(), System.currentTimeMillis(), 0f);

        AvatarPartState part = ClientAnimationState.getAvatarPartState(entityId, model.modelId(), "model." + bone.name());
        Vector3f pivot = new Vector3f(animation.pivot());
        Vector3f rotation = new Vector3f(animation.rotation());
        Vector3f scale = new Vector3f(animation.scale());
        if (part != null) {
            visible &= part.visible();
            pivot.add(part.posX(), part.posY(), part.posZ());
            rotation.add(part.rotX(), part.rotY(), part.rotZ());
            scale.mul(part.scaleX(), part.scaleY(), part.scaleZ());
        }

        matrix.translate(pivot.x, pivot.y, pivot.z);
        matrix.rotateZYX(rotation.z * DEG_TO_RAD, rotation.y * DEG_TO_RAD, rotation.x * DEG_TO_RAD);
        matrix.scale(scale.x, scale.y, scale.z);
        matrix.translate(-bone.pivotX(), -bone.pivotY(), -bone.pivotZ());

        BonePose result = new BonePose(matrix, visible);
        cache.put(bone.uuid(), result);
        visiting.remove(bone.uuid());
        return result;
    }

    private static void emitCube(VertexConsumer vertices, Matrix4f transform, BbCubeDefinition cube, int textureWidth, int textureHeight, int lightCoords) {
        float inflate = cube.inflate();
        float x1 = Math.min(cube.fromX(), cube.toX()) - inflate;
        float y1 = Math.min(cube.fromY(), cube.toY()) - inflate;
        float z1 = Math.min(cube.fromZ(), cube.toZ()) - inflate;
        float x2 = Math.max(cube.fromX(), cube.toX()) + inflate;
        float y2 = Math.max(cube.fromY(), cube.toY()) + inflate;
        float z2 = Math.max(cube.fromZ(), cube.toZ()) + inflate;

        face(vertices, transform, cube.faces().get("north"), textureWidth, textureHeight, lightCoords, 0, 0, -1,
            x2, y1, z1, x2, y2, z1, x1, y2, z1, x1, y1, z1);
        face(vertices, transform, cube.faces().get("south"), textureWidth, textureHeight, lightCoords, 0, 0, 1,
            x1, y1, z2, x1, y2, z2, x2, y2, z2, x2, y1, z2);
        face(vertices, transform, cube.faces().get("west"), textureWidth, textureHeight, lightCoords, -1, 0, 0,
            x1, y1, z1, x1, y2, z1, x1, y2, z2, x1, y1, z2);
        face(vertices, transform, cube.faces().get("east"), textureWidth, textureHeight, lightCoords, 1, 0, 0,
            x2, y1, z2, x2, y2, z2, x2, y2, z1, x2, y1, z1);
        face(vertices, transform, cube.faces().get("up"), textureWidth, textureHeight, lightCoords, 0, 1, 0,
            x1, y2, z2, x1, y2, z1, x2, y2, z1, x2, y2, z2);
        face(vertices, transform, cube.faces().get("down"), textureWidth, textureHeight, lightCoords, 0, -1, 0,
            x1, y1, z1, x1, y1, z2, x2, y1, z2, x2, y1, z1);
    }

    private static void face(
        VertexConsumer vertices, Matrix4f transform, BbFaceUvDefinition uv, int textureWidth, int textureHeight, int lightCoords,
        float nx, float ny, float nz, float... positions
    ) {
        if (uv == null || !uv.enabled()) return;
        float u1 = uv.u1() / Math.max(1, textureWidth);
        float v1 = uv.v1() / Math.max(1, textureHeight);
        float u2 = uv.u2() / Math.max(1, textureWidth);
        float v2 = uv.v2() / Math.max(1, textureHeight);
        float[][] coords = {{u1, v2}, {u1, v1}, {u2, v1}, {u2, v2}};
        int shift = Math.floorMod(uv.rotation() / 90, 4);

        Vector3f normal = new Matrix3f(transform).invert().transpose().transform(new Vector3f(nx, ny, nz)).normalize();
        for (int i = 0; i < 4; i++) {
            int p = i * 3;
            float[] tex = coords[(i + shift) % 4];
            vertices.addVertex(transform, positions[p], positions[p + 1], positions[p + 2])
                .setColor(-1)
                .setUv(tex[0], tex[1])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(lightCoords)
                .setNormal(normal.x, normal.y, normal.z);
        }
    }

    private record BonePose(Matrix4f matrix, boolean visible) {
        private static final BonePose IDENTITY = new BonePose(new Matrix4f(), true);
    }
}
