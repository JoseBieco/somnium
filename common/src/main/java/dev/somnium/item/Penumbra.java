package dev.somnium.item;

import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Luz 7 ou menos, ou bioma de Pesadelo: lá a luz do céu conta sempre como 15. */
public final class Penumbra {
    private static final int MAX_LIGHT = 7;

    private Penumbra() {}

    public static boolean isAt(Level level, BlockPos pos) { return level.getMaxLocalRawBrightness(pos) <= MAX_LIGHT || level.getBiome(pos).is(Somnium.NIGHTMARE); }
}
