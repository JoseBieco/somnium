package dev.somnium.boss.client;

import dev.somnium.boss.NightmareWeaver;
import dev.somnium.entity.client.NightmareRenderer;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** Serve ao Tecelão e aos clones, que são idênticos de propósito. */
public class WeaverRenderer extends NightmareRenderer<NightmareWeaver> {
    private static final double WINGS = 5;

    public WeaverRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.NIGHTMARE_WEAVER, 1.5F); }

    /** As asas passam muito do corpo; sem isto ele sumiria na borda da tela. */
    @Override
    protected AABB getBoundingBoxForCulling(NightmareWeaver weaver, float partialTick) { return weaver.getBoundingBox().inflate(WINGS); }
}
