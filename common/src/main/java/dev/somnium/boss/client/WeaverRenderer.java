package dev.somnium.boss.client;

import com.geckolib.constant.dataticket.DataTicket;
import dev.somnium.Somnium;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.entity.client.NightmareRenderer;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Serve ao Tecelão e aos clones, que são idênticos de propósito. */
public class WeaverRenderer extends NightmareRenderer<NightmareWeaver> {
    private static final double WINGS = 5;
    private static final DataTicket<Boolean> COLLAPSING = DataTicket.create("somnium_collapsing", Boolean.class);
    private static final Identifier COLLAPSE = Somnium.id("textures/entity/nightmare_weaver_collapse.png");

    public WeaverRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.NIGHTMARE_WEAVER, 1.5F); }

    @Override
    public void addRenderData(NightmareWeaver weaver, @Nullable Void related, LivingEntityRenderState state, float partialTick) { state.addGeckolibData(COLLAPSING, weaver.phase() == 3); }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) { return state.getOrDefaultGeckolibData(COLLAPSING, false) ? COLLAPSE : super.getTextureLocation(state); }

    /** As asas passam muito do corpo; sem isto ele sumiria na borda da tela. */
    @Override
    protected AABB getBoundingBoxForCulling(NightmareWeaver weaver, float partialTick) { return weaver.getBoundingBox().inflate(WINGS); }
}
