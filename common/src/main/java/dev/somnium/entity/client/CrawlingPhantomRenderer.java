package dev.somnium.entity.client;

import dev.somnium.entity.CrawlingPhantom;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

public class CrawlingPhantomRenderer extends NightmareRenderer<CrawlingPhantom> {
    /** 15% de opacidade. */
    private static final int CAMOUFLAGE = 38;

    public CrawlingPhantomRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.CRAWLING_PHANTOM, 0);
    }

    @Override
    public int getRenderColor(CrawlingPhantom phantom, @Nullable Void related, float partialTick) {
        int color = super.getRenderColor(phantom, related, partialTick);
        return phantom.isCamouflaged() ? ARGB.color(CAMOUFLAGE, color) : color;
    }

    @Override
    public @Nullable RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
        return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucentCull(texture);
    }
}
