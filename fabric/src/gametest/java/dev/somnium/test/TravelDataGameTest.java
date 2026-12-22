package dev.somnium.test;

import java.util.UUID;

import dev.somnium.Somnium;
import dev.somnium.travel.SafeSpot;
import dev.somnium.travel.SomniumSavedData;
import dev.somnium.travel.SomniumSavedData.ReturnPoint;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public class TravelDataGameTest {
    @GameTest
    public void idaEVoltaPeloCodec(GameTestHelper helper) {
        var data = new SomniumSavedData();
        UUID player = UUID.randomUUID(), other = UUID.randomUUID();
        helper.assertTrue(data.returnPoint(player).isEmpty() && data.lastBed(player).isEmpty() && !data.isClearingPlaced(), "deveria começar vazio");
        var point = new ReturnPoint(Level.OVERWORLD, new BlockPos(-5, 64, 9000));
        data.setReturnPoint(player, point);
        data.setLastBed(player, new BlockPos(300, 101, 0));
        data.markClearingPlaced();
        helper.assertTrue(data.isDirty(), "alterar deveria marcar para salvar");

        var tag = SomniumSavedData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        var read = SomniumSavedData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        helper.assertTrue(read.returnPoint(player).orElseThrow().equals(point), "returnPoint perdido");
        helper.assertTrue(read.lastBed(player).orElseThrow().equals(new BlockPos(300, 101, 0)), "lastBed perdido");
        helper.assertTrue(read.isClearingPlaced(), "clearingPlaced perdido");
        helper.assertTrue(read.returnPoint(other).isEmpty() && read.lastBed(other).isEmpty(), "dados de outro jogador");
        read.setLastBed(other, BlockPos.ZERO);
        helper.succeed();
    }

    @GameTest
    public void umaInstanciaPorServidor(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        helper.assertTrue(SomniumSavedData.get(server) == SomniumSavedData.get(server), "instâncias diferentes");
        helper.assertTrue(SomniumSavedData.TYPE.id().equals(Somnium.id("travel")), "id errado");
        helper.succeed();
    }

    @GameTest
    public void lugarSeguroAoLado(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 2, 3);
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 4, 1, 4)) helper.setBlock(pos, Blocks.STONE);
        helper.setBlock(center, Blocks.STONE_SLAB);
        var spot = SafeSpot.near(helper.getLevel(), helper.absolutePos(center)).orElseThrow();
        helper.assertTrue(helper.getLevel().noCollision(EntityTypes.PLAYER.getDimensions().makeBoundingBox(spot)), "colide em " + spot);
        BlockPos chosen = BlockPos.containing(spot);
        helper.assertTrue(chosen.getY() == helper.absolutePos(center).getY() && chosen.distManhattan(helper.absolutePos(center)) == 1, "deveria ser ao lado, foi " + chosen);
        helper.succeed();
    }

    @GameTest
    public void cercadoDePedra(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 4, 3, 4)) helper.setBlock(pos, Blocks.STONE);
        helper.assertTrue(SafeSpot.near(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 3))).isEmpty(), "deveria não achar lugar");
        helper.succeed();
    }

    @GameTest
    public void soVazioEmVolta(GameTestHelper helper) {
        helper.assertTrue(SafeSpot.near(helper.getLevel(), helper.absolutePos(new BlockPos(3, 5, 3))).isEmpty(), "deveria não achar lugar");
        helper.succeed();
    }

    @GameTest
    public void evitaPerigo(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 4, 1, 4)) helper.setBlock(pos, Blocks.MAGMA_BLOCK);
        helper.assertTrue(SafeSpot.near(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 3))).isEmpty(), "escolheu magma");
        helper.succeed();
    }
}
