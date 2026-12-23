package dev.somnium.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import dev.somnium.entity.MemoryFirefly;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public class MemoryFireflyRenderer extends GeoEntityRenderer<MemoryFirefly, LivingEntityRenderState> {
    public MemoryFireflyRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.MEMORY_FIREFLY);
        withRenderLayer(GlowLayer::new);
    }

    /** Brilha no escuro. */
    @Override
    protected int getBlockLightLevel(MemoryFirefly firefly, BlockPos pos) { return 15; }

    /** Só a face virada para a câmera: nas peças sem espessura, frente e verso ficam no mesmo plano e riscariam a textura. */
    @Override
    public @Nullable RenderType getRenderType(LivingEntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
