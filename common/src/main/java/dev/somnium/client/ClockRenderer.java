package dev.somnium.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.somnium.Somnium;
import dev.somnium.block.ClockBlockEntity;
import dev.somnium.block.ClockFaceBlock;
import dev.somnium.registry.SomniumBlocks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Os dois ponteiros, rentes ao mostrador. */
public class ClockRenderer implements BlockEntityRenderer<ClockBlockEntity, ClockRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityCutoutCull(Somnium.id("textures/block/clock_hands.png"));
    /** Onde fica o rosto do Despertador de Mesa: à frente e abaixo do meio do bloco. */
    private static final float DESK_FRONT = 2.75F / 16, DESK_DOWN = -1.2F / 16, DESK_SPAN = 0.5F, FACE_FRONT = 0.5F;
    private static final float LONG = 0.38F, SHORT = 0.25F, THICK = 0.055F, LIFT = 0.012F;

    public static class State extends BlockEntityRenderState {
        float span, minutes, front, up, yaw;
        int light;
    }

    public ClockRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(ClockBlockEntity clock, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(clock, state, partialTick, camera, breaking);
        var block = clock.getBlockState();
        boolean desk = block.is(SomniumBlocks.ALARM_CLOCK);
        int part = desk ? ClockFaceBlock.ALONE : block.getValue(ClockFaceBlock.PART);
        state.span = clock.span() > 0 ? clock.span() : desk ? DESK_SPAN : part == ClockFaceBlock.ALONE ? 1 : part == ClockFaceBlock.MIDDLE ? 3 : 0;
        if (state.span == 0) return;
        Direction facing = block.getValue(HorizontalDirectionalBlock.FACING);
        state.minutes = clock.minutes(partialTick);
        state.front = desk ? DESK_FRONT : FACE_FRONT;
        state.up = desk ? DESK_DOWN : 0;
        state.yaw = -facing.toYRot();
        // O Mostrador é um bloco cheio: a luz é a da frente dele.
        state.light = LightCoordsUtil.getLightCoords(clock.getLevel(), desk ? clock.getBlockPos() : clock.getBlockPos().relative(facing));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.span == 0) return;
        pose.pushPose();
        pose.translate(0.5F, 0.5F + state.up, 0.5F);
        pose.rotateDegrees(Axis.YP, state.yaw);
        pose.translate(0, 0, state.front);
        hand(state, pose, collector, state.minutes / ClockBlockEntity.TURN, SHORT, 1.5F, 1);
        hand(state, pose, collector, state.minutes % 60 / 60, LONG, 1, 2);
        pose.popPose();
    }

    private static void hand(State state, PoseStack pose, SubmitNodeCollector collector, float turn, float length, float wide, int layer) {
        pose.pushPose();
        pose.rotateDegrees(Axis.ZN, turn * 360);
        float x = THICK * wide * state.span / 2, top = length * state.span, bottom = -THICK * state.span, z = LIFT * layer * (float) Math.sqrt(state.span);
        collector.submitCustomGeometry(pose, TYPE, (at, buffer) -> {
            corner(at, buffer, -x, bottom, z, 0, 1, state.light);
            corner(at, buffer, x, bottom, z, 1, 1, state.light);
            corner(at, buffer, x, top, z, 1, 0, state.light);
            corner(at, buffer, -x, top, z, 0, 0, state.light);
        });
        pose.popPose();
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int light) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }

    /** Os ponteiros dos grandes passam muito do bloco. */
    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public int getViewDistance() { return 128; }
}
