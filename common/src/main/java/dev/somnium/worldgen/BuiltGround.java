package dev.somnium.worldgen;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.Structure;

/** A natureza nasce depois das estruturas, e o piso de grama de algumas serve de chão a ela. */
final class BuiltGround {
    private BuiltGround() {}

    /** Há uma estrutura a até {@code margin} blocos, no plano? {@code margin} vai até 16. Uma muda plantada por alguém cresce em qualquer lugar. */
    static boolean near(WorldGenLevel level, BlockPos pos, int margin) { return near(level, pos, margin, structure -> true); }

    static boolean near(WorldGenLevel level, BlockPos pos, int margin, Predicate<Structure> kind) {
        if (!(level instanceof WorldGenRegion region)) return false;
        var structures = level.getLevel().structureManager().forWorldGenRegion(region);
        for (int x = pos.getX() - margin >> 4; x <= pos.getX() + margin >> 4; x++) for (int z = pos.getZ() - margin >> 4; z <= pos.getZ() + margin >> 4; z++)
            for (var start : structures.startsForStructure(x, z, kind)) {
                var box = start.getBoundingBox();
                if (pos.getX() >= box.minX() - margin && pos.getX() <= box.maxX() + margin && pos.getZ() >= box.minZ() - margin && pos.getZ() <= box.maxZ() + margin) return true;
            }
        return false;
    }
}
