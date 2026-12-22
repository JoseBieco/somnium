package dev.somnium.entity.client;

import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.renderer.GeoEntityRenderer;
import dev.somnium.entity.MemoryFirefly;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;

public class MemoryFireflyRenderer extends GeoEntityRenderer<MemoryFirefly, LivingEntityRenderState> {
    public MemoryFireflyRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.MEMORY_FIREFLY);
        withRenderLayer(AutoGlowingGeoLayer::new);
    }

    /** Brilha no escuro. */
    @Override
    protected int getBlockLightLevel(MemoryFirefly firefly, BlockPos pos) { return 15; }
}
