package dev.somnium.entity.client;

import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.animatable.GeoAnimatable;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.jspecify.annotations.Nullable;

/** Os pontos acesos, desenhados como os olhos do Enderman: o Iris não desenha o tipo próprio do GeckoLib. */
public class GlowLayer<T extends GeoAnimatable, O> extends AutoGlowingGeoLayer<T, O, LivingEntityRenderState> {
    public GlowLayer(GeoRenderer<T, O, LivingEntityRenderState> renderer) { super(renderer); }

    @Override
    protected @Nullable RenderType getRenderType(LivingEntityRenderState state) {
        return state.isInvisible ? super.getRenderType(state) : RenderTypes.eyes(getTextureResource(state));
    }
}
