package dev.somnium.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.somnium.Somnium;
import dev.somnium.boss.InsomniaNeedle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/** Dois planos em cruz ao longo do voo. */
public class NeedleRenderer extends EntityRenderer<InsomniaNeedle, NeedleRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityTranslucentEmissive(Somnium.id("textures/entity/insomnia_needle.png"));
    private static final float LENGTH = 0.9F, WIDTH = 0.16F;

    public static class State extends EntityRenderState {
        float yaw, pitch;
    }

    public NeedleRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(InsomniaNeedle needle, State state, float partialTick) {
        super.extractRenderState(needle, state, partialTick);
        state.yaw = needle.getYRot(partialTick);
        state.pitch = needle.getXRot(partialTick);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, state.boundingBoxHeight / 2, 0);
        pose.rotateDegrees(Axis.YP, state.yaw);
        pose.rotateDegrees(Axis.XP, -state.pitch);
        for (int side = 0; side < 2; side++) {
            collector.submitCustomGeometry(pose, TYPE, (at, buffer) -> Quads.flat(at, buffer, WIDTH, LENGTH, 0, 1, 0xFFFFFFFF));
            pose.rotateDegrees(Axis.ZP, 90);
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
