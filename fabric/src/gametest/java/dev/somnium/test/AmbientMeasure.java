package dev.somnium.test;

import java.util.Map;
import java.util.TreeMap;

import dev.somnium.Somnium;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.GameType;

/** Quantas criaturas do ambiente há em volta de quem fica parado no Bosque. Não faz parte da suíte. */
public class AmbientMeasure implements FabricClientGameTest {
    private static final int SAMPLES = 40, EVERY = 50;

    @Override
    public void runTest(ClientGameTestContext context) {
        Map<String, Integer> seen = new TreeMap<>();
        try (var world = context.worldBuilder().adjustSettings(settings -> settings.setSeed("coruja")).create()) {
            world.getServer().runCommand("gamerule spawn_mobs true");
            context.runOnClient(mc -> { mc.options.renderDistance().set(8); mc.options.broadcastOptions(); });
            world.getServer().runOnServer(server -> {
                ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                var player = server.getPlayerList().getPlayers().getFirst();
                var grove = ResourceKey.create(Registries.BIOME, Somnium.id("cloudgrove"));
                BlockPos found = plane.findClosestBiome3d(biome -> biome.is(grove), new BlockPos(0, 100, 0), 2000, 32, 64).getFirst();
                player.setGameMode(GameType.CREATIVE);
                player.teleportTo(plane, found.getX(), 140, found.getZ(), java.util.Set.of(), 0, 0, true);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            context.waitTicks(400);
            for (int i = 0; i < SAMPLES; i++) {
                context.waitTicks(EVERY);
                world.getServer().runOnServer(server -> {
                    for (var entity : server.getLevel(Somnium.INSOMNIA_PLANE).getAllEntities()) if (entity.getType().getCategory() == MobCategory.AMBIENT) seen.merge(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath(), 1, Integer::sum);
                });
            }
        }
        var text = new StringBuilder();
        seen.forEach((name, sum) -> text.append(name).append(' ').append(String.format("%.1f", sum / (double) SAMPLES)).append("; "));
        System.out.println("MEDE ambiente, média: " + text);
    }
}
