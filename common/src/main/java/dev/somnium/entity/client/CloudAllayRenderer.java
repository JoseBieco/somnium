package dev.somnium.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.entity.CloudAllay;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public class CloudAllayRenderer extends GeoEntityRenderer<CloudAllay, LivingEntityRenderState> {
    public CloudAllayRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.CLOUD_ALLAY);
        withRenderLayer(GlowLayer::new);
        shadowRadius = 0.3F;
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        var state = pass.renderState();
        bones.ifPresent("head", bone -> bone.setRotX(bone.getRotX() - state.xRot * Mth.DEG_TO_RAD).setRotY(bone.getRotY() - state.yRot * Mth.DEG_TO_RAD));
    }

    /** Só a face virada para a câmera: nas peças sem espessura, frente e verso ficam no mesmo plano e riscariam a textura. */
    @Override
    public @Nullable RenderType getRenderType(LivingEntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
