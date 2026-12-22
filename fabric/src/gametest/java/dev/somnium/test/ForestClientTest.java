package dev.somnium.test;

import java.util.function.Consumer;

import com.mojang.blaze3d.platform.NativeImage;
import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** A Floresta da Paralisia vista pelo jogador, e a Névoa que embaça a visão de quem está dentro dela. */
public class ForestClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        world = context.worldBuilder().create();
        try {
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("gamerule spawn_mobs false");
            world.getServer().runCommand("difficulty normal");
            client.getInput().pressKey(options -> options.keyToggleGui);
            if (System.getenv("SEM_NEVOA") == null) mist();
            if (System.getenv("SEM_FLORESTA") == null) forest();
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    /** Uma parede em preto e branco a 9 blocos some para quem está na Névoa e continua à vista de quem está fora. */
    private void mist() {
        BlockPos stage = new BlockPos(0, 230, 900);
        server(p -> {
            ServerLevel plane = plane(p);
            p.setGameMode(GameType.CREATIVE);
            for (BlockPos pos : BlockPos.betweenClosed(stage.offset(-6, 0, -3), stage.offset(6, 0, 10))) plane.setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2);
            for (BlockPos pos : BlockPos.betweenClosed(stage.offset(-6, 1, 9), stage.offset(6, 6, 9)))
                plane.setBlock(pos, (pos.getX() % 2 == 0 ? Blocks.SEA_LANTERN : Blocks.COAL_BLOCK).defaultBlockState(), 2);
            p.teleportTo(plane, 0.5, 231, 900.5, java.util.Set.of(), 0, 0, true);
        });
        double clear = contrast("nevoa_sem");
        server(p -> fill(p, stage.offset(-6, 1, 3), stage.offset(6, 4, 4), SomniumBlocks.SOLID_MIST));
        double outside = contrast("nevoa_por_fora");
        server(p -> fill(p, stage.offset(-2, 1, -2), stage.offset(2, 4, 4), SomniumBlocks.SOLID_MIST));
        client.waitTicks(30);
        double inside = contrast("nevoa_por_dentro");
        System.out.println("NEVOA contraste: sem " + clear + ", por fora " + outside + ", por dentro " + inside);
        check(outside > clear * 0.3, "de fora a Névoa tapa demais: " + outside + " de " + clear);
        check(inside < clear * 0.08, "por dentro a Névoa não embaça: " + inside + " de " + clear);
        server(p -> fill(p, stage.offset(-6, 1, -2), stage.offset(6, 4, 4), Blocks.AIR));
        client.waitTicks(40);
        double after = contrast("nevoa_depois");
        check(after > clear * 0.9, "a visão não voltou ao sair: " + after + " de " + clear);
    }

    private void forest() {
        BlockPos[] spot = {null};
        server(p -> {
            ServerLevel plane = plane(p);
            var area = VegetationGameTest.findArea(plane, "paralysis_forest");
            p.setGameMode(GameType.SPECTATOR);
            int best = -1;
            // O lugar plano com mais árvores em volta.
            for (int x = 16; x < 80; x += 4) for (int z = 16; z < 80; z += 4) {
                BlockPos at = ground(plane, area.x() * 16 + x, area.z() * 16 + z);
                if (at == null) continue;
                int score = 0;
                for (int dx = -12; dx <= 12; dx += 2) for (int dz = 3; dz <= 20; dz += 2) {
                    BlockPos other = ground(plane, at.getX() + dx, at.getZ() + dz);
                    if (other == null) continue;
                    if (Math.abs(other.getY() - at.getY()) <= 3) score++;
                    if (plane.getBlockState(other).is(SomniumBlocks.PARALYSIS_LOG)) score += 4;
                }
                if (score > best) { best = score; spot[0] = at; }
            }
            p.teleportTo(plane, spot[0].getX() + 0.5, spot[0].getY() + 0.2, spot[0].getZ() + 0.5, java.util.Set.of(), 0, -4, true);
        });
        world.getConnection().waitForChunksRender();
        client.waitTicks(60);
        client.takeScreenshot("floresta_chao");
        look(spot[0], 0, 0.2, 0, 50, -8);
        client.takeScreenshot("floresta_chao_lado");
        look(spot[0], -14, 16, -14, -45, 32);
        client.takeScreenshot("floresta_alto");
        // Retratos da Sentinela, no lugar dela.
        for (int i = 0; i < 2; i++) {
            int turn = i;
            server(p -> {
                ServerLevel plane = plane(p);
                plane.getEntitiesOfClass(dev.somnium.entity.ParalysisSentinel.class, new net.minecraft.world.phys.AABB(spot[0]).inflate(30)).forEach(e -> e.discard());
                BlockPos at = ground(plane, spot[0].getX(), spot[0].getZ() + 3);
                if (at == null || Math.abs(at.getY() - spot[0].getY()) > 1) at = spot[0].south(3);
                var mob = SomniumEntities.PARALYSIS_SENTINEL.create(plane, EntitySpawnReason.COMMAND);
                mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180 + turn * 50, 0);
                mob.setYBodyRot(180 + turn * 50);
                mob.setYHeadRot(180 + turn * 50);
                mob.setNoAi(true);
                plane.addFreshEntity(mob);
            });
            look(spot[0], 0, 0.1, 0, 0, 0);
            client.takeScreenshot("floresta_sentinela_" + i);
        }
    }

    private void look(BlockPos spot, double x, double y, double z, float yaw, float pitch) {
        server(p -> p.teleportTo(plane(p), spot.getX() + 0.5 + x, spot.getY() + y, spot.getZ() + 0.5 + z, java.util.Set.of(), yaw, pitch, true));
        client.waitTicks(30);
    }

    /** Primeiro lugar livre acima da pedra, sem contar o que cresce nela. */
    private static BlockPos ground(ServerLevel plane, int x, int z) {
        plane.getChunk(x >> 4, z >> 4);
        for (int y = plane.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > 40; y--)
            if (plane.getBlockState(new BlockPos(x, y, z)).is(SomniumBlocks.INSOMNIA_STONE)) return new BlockPos(x, y + 1, z);
        return null;
    }

    private double contrast(String name) {
        client.waitTicks(15);
        try (var in = java.nio.file.Files.newInputStream(client.takeScreenshot(name)); NativeImage image = NativeImage.read(in)) {
            double sum = 0, squares = 0;
            int n = 0;
            for (int x = image.getWidth() * 2 / 5; x < image.getWidth() * 3 / 5; x += 2) for (int y = image.getHeight() * 2 / 5; y < image.getHeight() / 2; y += 2) {
                int color = image.getPixel(x, y);
                double light = ((color >> 16 & 255) + (color >> 8 & 255) + (color & 255)) / 3.0;
                sum += light; squares += light * light; n++;
            }
            return Math.sqrt(Math.max(0, squares / n - sum / n * (sum / n)));
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    private static void fill(ServerPlayer p, BlockPos from, BlockPos to, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) plane(p).setBlock(pos, block.defaultBlockState(), 2);
    }

    private static ServerLevel plane(ServerPlayer p) { return p.level().getServer().getLevel(Somnium.INSOMNIA_PLANE); }

    private void server(Consumer<ServerPlayer> action) {
        world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
