package dev.somnium.boss.client;

import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.entity.client.NightmareRenderer;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.AABB;

public class WatchmakerRenderer extends NightmareRenderer<Watchmaker> {
    public WatchmakerRenderer(EntityRendererProvider.Context context) { super(context, SomniumEntities.BLIND_WATCHMAKER, 1.2F); }

    /** A bancada e o braço da lâmpada passam da caixa da entidade. */
    @Override
    protected AABB getBoundingBoxForCulling(Watchmaker boss, float partialTick) { return boss.getBoundingBox().inflate(3); }
}
