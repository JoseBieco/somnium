package dev.somnium.boss.client;

import dev.somnium.boss.mirror.Furniture;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;

/** Os móveis do outro lado: têm um pouco de luz própria, porque a luta depende de vê-los de longe. */
public class FurnitureRenderer extends BossPropRenderer<Furniture> {
    private static final int LIGHT = 13;

    public FurnitureRenderer(EntityRendererProvider.Context context, String model) { super(context, model, 1); }

    @Override
    protected int getBlockLightLevel(Furniture piece, BlockPos pos) { return Math.max(LIGHT, super.getBlockLightLevel(piece, pos)); }
}
