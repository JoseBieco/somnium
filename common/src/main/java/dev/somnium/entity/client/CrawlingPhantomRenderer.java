package dev.somnium.entity.client;

import com.geckolib.constant.dataticket.DataTicket;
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
    private static final DataTicket<Boolean> HIDDEN = DataTicket.create("somnium_camouflaged", Boolean.class);

    public CrawlingPhantomRenderer(EntityRendererProvider.Context context) {
        super(context, SomniumEntities.CRAWLING_PHANTOM, 0);
    }

    @Override
    public void addRenderData(CrawlingPhantom phantom, @Nullable Void related, LivingEntityRenderState state, float partialTick) {
        state.addGeckolibData(HIDDEN, phantom.isCamouflaged());
    }

    /** Camuflado, nem os olhos o entregam. */
    @Override
    protected boolean glows(LivingEntityRenderState state) { return !state.getOrDefaultGeckolibData(HIDDEN, false); }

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
