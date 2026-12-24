package dev.somnium.test;

import java.util.Set;

import dev.somnium.Somnium;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import dev.somnium.worldgen.structure.ManorStructure;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/** O Casarão num mundo gerado pelo jogo: a busca que o mapa faz, e as fotos. */
public class ManorClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;
    private ManorIslandPiece house;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        world = context.worldBuilder().adjustSettings(settings -> settings.setGenerateStructures(true)).create();
        try {
            for (String rule : new String[] {"send_command_feedback false", "spawn_mobs false", "advance_time false"}) world.getServer().runCommand("gamerule " + rule);
            client.getInput().pressKey(options -> options.keyToggleGui);
            client.runOnClient(c -> { c.options.renderDistance().set(8); c.options.broadcastOptions(); });
            world.getServer().runOnServer(server -> {
                ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                var manor = StructureSite.structure(plane, "wardrobe_manor");
                long start = System.nanoTime();
                var found = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(manor), new BlockPos(500, 100, 500), 100, false);
                System.out.println("MEDE busca do Casarão: " + (System.nanoTime() - start) / 1_000_000 + " ms, em " + found);
                if (found == null) throw new AssertionError("nenhum Casarão a até 100 regiões");
                StructureStart built = plane.getChunk(found.getFirst()).getStartForStructure(manor.value());
                house = (ManorIslandPiece) built.getPieces().getFirst();
                map(plane);
            });
            shot("longe", 34, 24, 100, 25, 24, 30);
            shot("frente", 14, 9, 72, 27, 14, 30);
            shot("lado", 72, 14, 50, 30, 10, 22);
            world.getServer().runOnServer(server -> { // ao lado do rasgado, um já consertado e com um item na mão
                var bear = dev.somnium.registry.SomniumEntities.PATCHED_BEAR.create(server.getLevel(Somnium.INSOMNIA_PLANE), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                var item = new net.minecraft.world.item.ItemStack(dev.somnium.registry.SomniumItems.PATCHED_BEAR);
                item.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CLOCK))));
                bear.unpack(item);
                bear.snapTo(Vec3.atBottomCenterOf(ManorStructure.at(house.center(), house.door(), 24, 1, 21)), house.door().rotate(net.minecraft.core.Direction.SOUTH).toYRot(), 0);
                server.getLevel(Somnium.INSOMNIA_PLANE).addFreshEntity(bear);
            });
            shot("ursinhos", 25, 1, 24, 23, 0, 20);
            shot("hall", 31, 4, 35, 27, 4, 16);
            shot("hall_volta", 29, 9, 17, 27, 2, 34);
            shot("jantar", 17, 4, 34, 12, 1, 18);
            shot("cozinha", 7, 4, 34, 4, 1, 26);
            shot("biblioteca", 36, 4, 12, 20, 1, 10);
            shot("armario", 17, 10, 18, 11, 9, 18);
            shot("corredor", 34, 10, 11, 12, 9, 11);
            shot("corredor_oeste", 14, 10, 34, 14, 9, 16);
            shot("sotao", 22, 37, 14, 24, 34, 31);
            shot("sotao_volta", 20, 37, 30, 25, 34, 10);
            shot("torre", 40, 24, 37, 43, 22, 38);
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    /** O Quarto Trancado: metade dos baús traz o mapa, e ele marca um Casarão de verdade. */
    private void map(ServerLevel plane) {
        var table = plane.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, Somnium.id("chests/locked_room")));
        int maps = 0;
        for (int i = 0; i < 40; i++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(plane).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, new Vec3(500, 100, 500)).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (var item : table.getRandomItems(params, 7_919L * i)) {
                if (!item.is(net.minecraft.world.item.Items.FILLED_MAP)) continue;
                maps++;
                var mark = item.get(net.minecraft.core.component.DataComponents.MAP_DECORATIONS).decorations().values().iterator().next();
                if (Math.hypot(mark.x() - house.center().getX(), mark.z() - house.center().getZ()) > 64) throw new AssertionError("o mapa marca " + mark + ", e a casa está em " + house.center());
            }
        }
        System.out.println("MEDE mapas em 40 baús: " + maps);
        if (maps < 10 || maps > 30) throw new AssertionError(maps + " mapas em 40 baús");
    }

    private void shot(String name, int x, int y, int z, int toX, int toY, int toZ) {
        world.getServer().runOnServer(server -> {
            Vec3 from = Vec3.atCenterOf(ManorStructure.at(house.center(), house.door(), x, y, z)), to = Vec3.atCenterOf(ManorStructure.at(house.center(), house.door(), toX, toY, toZ)), way = to.subtract(from);
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setGameMode(GameType.SPECTATOR);
            player.teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
        });
        client.waitTicks(name.equals("longe") ? 240 : 50);
        client.takeScreenshot("casarao_" + name);
    }
}
