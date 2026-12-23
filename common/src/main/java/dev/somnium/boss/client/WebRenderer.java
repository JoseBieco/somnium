package dev.somnium.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.somnium.Somnium;
import dev.somnium.boss.TemporalWeb;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/** No aviso, duas faixas fracas que piscam no chão; firme, elas acendem e se erguem. */
public class WebRenderer extends EntityRenderer<TemporalWeb, WebRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityTranslucentEmissive(Somnium.id("textures/entity/temporal_web.png"));
    private static final float LIFT = 0.03F;

    public static class State extends EntityRenderState {
        boolean diagonal, solid;
    }

    public WebRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(TemporalWeb web, State state, float partialTick) {
        super.extractRenderState(web, state, partialTick);
        state.diagonal = web.isDiagonal();
        state.solid = web.isSolid();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int alpha = state.solid ? 255 : 110 + (int) (60 * Mth.sin(state.ageInTicks * 0.6F));
        int color = ARGB.color(alpha, 0xFFFFFF);
        pose.pushPose();
        pose.translate(0, LIFT, 0);
        if (state.diagonal) pose.rotateDegrees(Axis.YP, 45);
        for (int line = 0; line < 2; line++) {
            collector.submitCustomGeometry(pose, TYPE, (at, buffer) -> Quads.flat(at, buffer, TemporalWeb.WIDTH, TemporalWeb.LENGTH, 0, TemporalWeb.LENGTH, color));
            if (state.solid) {
                pose.pushPose();
                pose.translate(0, 0.5F, 0);
                pose.rotateDegrees(Axis.ZP, 90);
                collector.submitCustomGeometry(pose, TYPE, (at, buffer) -> Quads.flat(at, buffer, 1, TemporalWeb.LENGTH, 0, TemporalWeb.LENGTH, color));
                pose.popPose();
            }
            pose.rotateDegrees(Axis.YP, 90);
            pose.translate(0, 0.005F, 0); // o cruzamento não pisca
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
