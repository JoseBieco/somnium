package dev.somnium.entity.client;

import com.geckolib.renderer.GeoEntityRenderer;
import dev.somnium.entity.PillowOwl;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public class PillowOwlRenderer extends GeoEntityRenderer<PillowOwl, LivingEntityRenderState> {
    public PillowOwlRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.PILLOW_OWL);
        shadowRadius = 0.35F;
    }

    @Override
    public @Nullable RenderType getRenderType(LivingEntityRenderState state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityCutoutCull(texture); }
}
