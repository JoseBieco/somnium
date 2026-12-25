package dev.somnium.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.somnium.Somnium;
import dev.somnium.boss.waker.WakerPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/** Os sinos e a chave não têm imagem própria, salvo o halo no sino que ainda falta calar. */
public class WakerPartRenderer extends EntityRenderer<WakerPart, WakerPartRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityTranslucentEmissive(Somnium.id("textures/entity/waker_bell_halo.png"));
    private static final float SIZE = 2.1F, SWELL = 0.25F, PULSE_TICKS = 10;

    public static class State extends EntityRenderState {
        boolean ringing;
    }

    public WakerPartRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(WakerPart part, State state, float partialTick) {
        super.extractRenderState(part, state, partialTick);
        state.ringing = part.isRinging();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.ringing) return;
        float size = SIZE + SWELL * (float) Math.sin(state.ageInTicks / PULSE_TICKS * Math.PI * 2);
        pose.pushPose();
        pose.translate(0, state.boundingBoxHeight / 2, 0);
        pose.rotate(camera.orientation);
        pose.rotateDegrees(Axis.XP, 90); // o plano nasce deitado
        collector.submitCustomGeometry(pose, TYPE, (at, buffer) -> Quads.flat(at, buffer, size, size, 0, 1, 0xFFFFFFFF));
        pose.popPose();
    }
}
