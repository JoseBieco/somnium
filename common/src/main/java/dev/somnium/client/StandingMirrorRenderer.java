package dev.somnium.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.somnium.block.StandingMirrorBlockEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Quem está diante do espelho, virado e achatado contra o vidro. */
public class StandingMirrorRenderer implements BlockEntityRenderer<StandingMirrorBlockEntity, StandingMirrorRenderer.State> {
    /** O vidro vai de 3,6 a 27,8 e fica 0,3 à frente do meio do bloco, em pontos de 1/16. */
    private static final float FLOOR = 3.8F / 16, FRONT = 0.9F / 16, WIDE = 0.68F;
    /** Um pingo de espessura, para a frente do corpo tapar as costas. */
    private static final float FLAT = 0.04F;
    private static final float NEAR = 0.72F, FAR = 0.45F, SHOULDERS = 0.94F;

    public static class State extends BlockEntityRenderState {
        @Nullable AvatarRenderer<AbstractClientPlayer> renderer;
        @Nullable AvatarRenderState body;
        float yaw, size, across;
    }

    private final EntityRenderDispatcher entities;

    public StandingMirrorRenderer(BlockEntityRendererProvider.Context context) { entities = context.entityRenderer(); }

    /** O NeoForge pergunta aqui. */
    public AABB getRenderBoundingBox(StandingMirrorBlockEntity mirror) { return mirror.getRenderBoundingBox(); }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    @SuppressWarnings("unchecked")
    public void extractRenderState(StandingMirrorBlockEntity mirror, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(mirror, state, partialTick, camera, breaking);
        var seen = mirror.late();
        state.body = null;
        if (seen == null || !(seen.player() instanceof AbstractClientPlayer player) || player.isRemoved()) return;
        state.renderer = (AvatarRenderer<AbstractClientPlayer>) entities.<AbstractClientPlayer>getRenderer(player);
        AvatarRenderState body = state.renderer.createRenderState();
        state.renderer.extractRenderState(player, body, partialTick);
        body.bodyRot = seen.body();
        body.yRot = Mth.wrapDegrees(seen.head());
        body.xRot = seen.pitch();
        body.walkAnimationPos = seen.walk();
        body.walkAnimationSpeed = seen.pace();
        body.isCrouching = seen.sneaking();
        body.pose = seen.sneaking() ? Pose.CROUCHING : Pose.STANDING;
        body.swimAmount = 0;
        body.nameTag = null;
        body.scoreText = null;
        body.displayFireAnimation = false;
        body.lightCoords = state.lightCoords;
        state.yaw = -mirror.yaw();
        state.size = Mth.clampedLerp((seen.ahead() - 1) / (float) (StandingMirrorBlockEntity.REACH - 1), NEAR, FAR);
        float room = Math.max(0, (WIDE - SHOULDERS * state.size) / 2);
        state.across = Math.clamp(seen.across() * state.size, -room, room);
        state.body = body;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.body == null || state.renderer == null) return;
        pose.pushPose();
        pose.translate(0.5F, FLOOR, 0.5F);
        pose.rotateDegrees(Axis.YP, state.yaw);
        pose.translate(state.across, 0, FRONT);
        pose.scale(state.size, state.size, -FLAT);
        state.renderer.submit(state.body, pose, collector, camera);
        pose.popPose();
    }
}
