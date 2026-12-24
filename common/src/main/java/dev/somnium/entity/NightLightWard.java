package dev.somnium.entity;

import dev.somnium.Somnium;
import dev.somnium.block.NightLightBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;

/** O que o Abajur de Cabeceira aceso faz com os hostis do mod. Os de estrutura, marcados como persistentes, não ligam. */
final class NightLightWard {
    private static final TagKey<EntityType<?>> WARY = TagKey.create(Registries.ENTITY_TYPE, Somnium.id("night_light_wary"));

    private NightLightWard() {}

    static Vec3 steer(Mob mob, MoverType type, Vec3 step) {
        return type == MoverType.SELF && mob.level() instanceof ServerLevel level && mob.is(WARY) && !mob.isPersistenceRequired() ? LavenderWard.steer(level, mob.position(), step, NightLightBlock.RADIUS, NightLightBlock.POI) : step;
    }

    /** Só para quem nasce sozinho no mundo. */
    static boolean allowsSpawn(Mob mob, LevelReader level) { return !(level instanceof ServerLevel server) || !mob.is(WARY) || !LavenderWard.blocks(server, mob.position(), NightLightBlock.RADIUS, NightLightBlock.POI); }
}
