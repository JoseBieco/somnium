package dev.somnium.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import dev.somnium.entity.CuckooBird;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public class CuckooBirdRenderer extends GeoEntityRenderer<CuckooBird, EntityRenderState> {
    public CuckooBirdRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.CUCKOO_BIRD); }

    /** Só a face virada para a câmera: nas peças sem espessura, frente e verso ficam no mesmo plano e riscariam a textura. */
    @Override
    public @Nullable RenderType getRenderType(EntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
