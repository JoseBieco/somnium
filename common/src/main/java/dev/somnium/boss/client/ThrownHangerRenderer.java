package dev.somnium.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.somnium.boss.bogeyman.ThrownHanger;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** O cabide deitado, girando no próprio eixo como um bumerangue. */
public class ThrownHangerRenderer extends ThrownItemRenderer<ThrownHanger> {
    private static final float SCALE = 2, SPIN = 48;

    public ThrownHangerRenderer(EntityRendererProvider.Context context) { super(context, SCALE, true); }

    @Override
    public void submit(ThrownItemRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, state.boundingBoxHeight / 2, 0);
        pose.rotateDegrees(Axis.YP, state.ageInTicks * SPIN);
        pose.rotateDegrees(Axis.XP, 90);
        pose.scale(SCALE, SCALE, SCALE);
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
