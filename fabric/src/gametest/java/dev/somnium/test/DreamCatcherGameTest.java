package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.block.DreamCatcherBlock;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DreamCatcherGameTest {
    private static void hang(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos.south(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, SomniumBlocks.DREAM_CATCHER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    private static void takeDown(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.south(), Blocks.AIR.defaultBlockState());
    }

    /** Os três testes mexem na mesma vizinhança do Overworld, então rodam em sequência, no mesmo tick. */
    @GameTest(skyAccess = true)
    public void protecao(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(), plane = level.getServer().getLevel(Somnium.INSOMNIA_PLANE);
        BlockPos at = helper.absolutePos(new BlockPos(3, 0, 3)).atY(110);

        helper.assertFalse(DreamCatcherBlock.protects(level, at), "protegido sem Apanhador");
        int without = phantoms(helper, at.above(-10));
        hang(level, at);
        for (Direction direction : new Direction[] {Direction.UP, Direction.DOWN, Direction.EAST, Direction.NORTH}) {
            helper.assertTrue(DreamCatcherBlock.protects(level, at.relative(direction, 64)), "a 64 blocos, " + direction);
            helper.assertFalse(DreamCatcherBlock.protects(level, at.relative(direction, 65)), "a 65 blocos, " + direction);
        }
        helper.assertFalse(DreamCatcherBlock.protects(level, at.offset(50, 0, 50)), "o alcance é em linha reta, não um quadrado");
        int with = phantoms(helper, at.above(-10));
        Phantom egg = EntityTypes.PHANTOM.spawn(level, at.north(3), EntitySpawnReason.SPAWN_ITEM_USE);
        takeDown(level, at);
        helper.assertTrue(without > 0 && with == 0, "Phantoms sem o Apanhador: " + without + ", com: " + with);
        helper.assertTrue(egg != null, "o ovo não funcionou");
        egg.discard();

        plane.getChunk(at);
        hang(plane, at);
        helper.assertFalse(DreamCatcherBlock.protects(plane, at), "protege fora do Overworld");
        takeDown(plane, at);
        helper.succeed();
    }

    /** Quantos Phantoms 200 tentativas do jogo criam em volta de um jogador que não dorme, à noite. */
    private static int phantoms(GameTestHelper helper, BlockPos at) {
        ServerLevel level = helper.getLevel();
        var server = level.getServer();
        Difficulty difficulty = level.getDifficulty();
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 2, 3.5));
        player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        player.getStats().setValue(player, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), Integer.MAX_VALUE);
        server.setDifficulty(Difficulty.HARD, true);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set midnight");
        level.updateSkyBrightness();
        for (int i = 0; i < 200; i++) new PhantomSpawner().tick(level, true);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
        level.updateSkyBrightness();
        server.setDifficulty(difficulty, true);
        var born = level.getEntitiesOfClass(Phantom.class, new AABB(at).inflate(60));
        born.forEach(Phantom::discard);
        TestPlayers.leave(player);
        return born.size();
    }

    @GameTest
    public void paredeQuebrada(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 3, 3);
        hang(helper.getLevel(), helper.absolutePos(pos));
        helper.assertTrue(DreamCatcherBlock.protects(helper.getLevel(), helper.absolutePos(pos)), "não protege");
        helper.setBlock(pos.south(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, pos);
        helper.assertFalse(DreamCatcherBlock.protects(helper.getLevel(), helper.absolutePos(pos)), "ainda protege");
        int dropped = WoodGameTest.dropped(helper, pos, SomniumBlocks.DREAM_CATCHER);
        helper.assertTrue(dropped == 1, "itens: " + dropped);
        helper.succeed();
    }
}
