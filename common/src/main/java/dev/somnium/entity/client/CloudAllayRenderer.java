package dev.somnium.entity.client;

import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.somnium.entity.CloudAllay;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public class CloudAllayRenderer extends GeoEntityRenderer<CloudAllay, LivingEntityRenderState> {
    public CloudAllayRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.CLOUD_ALLAY);
        withRenderLayer(AutoGlowingGeoLayer::new);
        shadowRadius = 0.3F;
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        var state = pass.renderState();
        bones.ifPresent("head", bone -> bone.setRotX(bone.getRotX() - state.xRot * Mth.DEG_TO_RAD).setRotY(bone.getRotY() - state.yRot * Mth.DEG_TO_RAD));
    }
}
