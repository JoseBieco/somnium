package dev.somnium.boss.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import dev.somnium.boss.bogeyman.ShadowHand;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public class ShadowHandRenderer extends GeoEntityRenderer<ShadowHand, EntityRenderState> {
    public ShadowHandRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.SHADOW_HAND);
        // As unhas acesas: ela só vive no escuro, e sem isso não se vê de onde vem.
        withRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected RenderType getRenderType(EntityRenderState state) { return RenderTypes.eyes(getTextureResource(state)); }
        });
    }

    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
