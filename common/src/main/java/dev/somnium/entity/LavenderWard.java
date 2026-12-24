package dev.somnium.entity;

import java.util.Comparator;
import java.util.Optional;

import dev.somnium.Somnium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** O raio em volta da Lavanda Espectral em que os Phantoms do mod não entram. */
public final class LavenderWard {
    public static final ResourceKey<PoiType> POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, Somnium.id("spectral_lavender"));
    private static final double MARGIN = 0.25;

    private LavenderWard() {}

    public static boolean blocks(ServerLevel level, Vec3 pos, double radius) { return blocks(level, pos, radius, POI); }

    static boolean blocks(ServerLevel level, Vec3 pos, double radius, ResourceKey<PoiType> poi) { return nearest(level, pos, radius, poi).isPresent(); }

    private static Optional<Vec3> nearest(ServerLevel level, Vec3 pos, double radius, ResourceKey<PoiType> kind) {
        return level.getPoiManager().getInRange(type -> type.is(kind), BlockPos.containing(pos), Mth.ceil(radius) + 1, PoiManager.Occupancy.ANY)
            .map(PoiRecord::getPos).filter(at -> level.getBlockState(at).getValueOrElse(BlockStateProperties.LIT, true)) // o abajur apagado não conta
            .map(at -> Vec3.atCenterOf(at)).filter(flower -> flower.distanceToSqr(pos) < radius * radius).min(Comparator.comparingDouble(flower -> flower.distanceToSqr(pos)));
    }

    /** O mesmo passo, desviado na horizontal para contornar a Lavanda. Quem já está dentro é levado para fora. */
    public static Vec3 steer(ServerLevel level, Vec3 pos, Vec3 step, double radius) { return steer(level, pos, step, radius, POI); }

    static Vec3 steer(ServerLevel level, Vec3 pos, Vec3 step, double radius, ResourceKey<PoiType> poi) {
        double longest = step.horizontalDistance() + 0.1;
        radius += MARGIN; // a queda e o chão mudam a altura depois da conta
        Vec3 result = step;
        for (int i = 0; i < 4; i++) {
            Vec3 next = pos.add(result);
            var flower = nearest(level, next, radius, poi);
            if (flower.isEmpty()) return result;
            Vec3 center = flower.get();
            double height = next.y - center.y, edge = Math.sqrt(radius * radius - height * height) + 1.0E-3;
            Vec3 away = new Vec3(next.x - center.x, 0, next.z - center.z);
            away = away.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : away.normalize();
            Vec3 out = new Vec3(center.x + away.x * edge - pos.x, 0, center.z + away.z * edge - pos.z);
            if (out.length() > longest) out = out.normalize().scale(longest);
            result = new Vec3(out.x, step.y, out.z);
        }
        // Encurralado entre várias flores: parado é melhor que dentro.
        return blocks(level, pos, radius, poi) || !blocks(level, pos.add(result), radius, poi) ? result : Vec3.ZERO;
    }
}
