package dev.somnium.test;

import dev.somnium.travel.SomniumSavedData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.travel.Clearing;
import dev.somnium.travel.DreamTransitions;
import dev.somnium.travel.SomniumSavedData.ReturnPoint;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;

public class ClearingGameTest {
    private static final Vec3 IN_PORTAL = new Vec3(0.5, 101, 0.5);

    private static ServerLevel plane(GameTestHelper helper) {
        return helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
    }

    private static Block arch(int x, int y, int z) {
        if (z != 0 || y > 104 || Math.abs(x) > 2) return Blocks.AIR;
        return Math.abs(x) == 2 || y == 104 ? SomniumBlocks.AWAKENING_FRAME : SomniumBlocks.AWAKENING_PORTAL;
    }

    /** Parte de uma das quatro árvores. A chegada e o arco, em |x| < 5, têm de ficar livres até acima do arco. */
    private static boolean treetop(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return (state.is(SomniumBlocks.DREAM_LOG) || state.is(SomniumBlocks.DREAM_LEAVES) || state.is(SomniumBlocks.LIGHT_STRAND))
            && Math.hypot(Math.abs(pos.getX()) - 14, Math.abs(pos.getZ()) - 14) <= 12 && (Math.abs(pos.getX()) >= 5 || pos.getY() > 104);
    }

    @GameTest(maxTicks = 200)
    public void formaUmaVezSoEIndestrutivel(GameTestHelper helper) {
        ServerLevel level = plane(helper);
        List<BlockPos> outside = List.of(new BlockPos(25, 100, 0), new BlockPos(-25, 100, 0), new BlockPos(0, 100, 25), new BlockPos(0, 100, -25));
        var before = outside.stream().map(level::getBlockState).toList();
        Clearing.ensurePlaced(level);
        helper.assertTrue(outside.stream().map(level::getBlockState).toList().equals(before), "o piso passou do raio 24");
        for (BlockPos pos : BlockPos.betweenClosed(-24, 101, -24, 24, 124, 24)) {
            if (Math.hypot(pos.getX(), pos.getZ()) > 24 || treetop(level, pos)) continue;
            helper.assertTrue(level.getBlockState(pos).is(arch(pos.getX(), pos.getY(), pos.getZ())), "bloco errado em " + pos + ": " + level.getBlockState(pos));
        }
        for (int x : new int[] {-23, 0, 23}) helper.assertTrue(level.getBlockState(new BlockPos(x, 100, 0)).is(SomniumBlocks.DREAM_GRASS_BLOCK), "sem piso em x=" + x);
        for (int y = 98; y <= 99; y++) helper.assertTrue(level.getBlockState(new BlockPos(0, y, 0)).is(SomniumBlocks.DREAM_DIRT), "terra em y=" + y);
        for (int y = 90; y <= 97; y++) helper.assertTrue(level.getBlockState(new BlockPos(0, y, 0)).is(SomniumBlocks.DREAM_STONE), "pedra em y=" + y);

        for (int x : new int[] {-14, 14}) for (int z : new int[] {-14, 14})
            helper.assertTrue(level.getBlockState(new BlockPos(x, 101, z)).is(SomniumBlocks.DREAM_LOG), "sem árvore em " + x + ", " + z);

        // Uma Clareira que já existe, como a de um mundo da 0.1.0, não ganha árvores nem perde o que está lá.
        BlockPos gold = new BlockPos(14, 101, 14);
        BlockState log = level.getBlockState(gold);
        level.setBlock(gold, Blocks.GOLD_BLOCK.defaultBlockState(), 2 | 16);
        Clearing.ensurePlaced(level);
        helper.assertTrue(level.getBlockState(gold).is(Blocks.GOLD_BLOCK), "a árvore voltou por cima do ouro");
        level.setBlock(gold, log, 2 | 16);

        BlockPos chest = new BlockPos(5, 101, 5);
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        Clearing.ensurePlaced(level);
        helper.assertTrue(level.getBlockState(chest).is(Blocks.CHEST), "a Clareira foi refeita");

        // Os outros testes usam a mesma Clareira: o que a explosão quebrar volta no fim.
        Map<BlockPos, BlockState> saved = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(-20, 82, -20, 20, 122, 20)) saved.put(pos.immutable(), level.getBlockState(pos));
        level.explode(null, 0.5, 102, 1.5, 10, Level.ExplosionInteraction.TNT);
        helper.assertTrue(level.getBlockState(new BlockPos(0, 100, 3)).isAir(), "a explosão não quebrou nada, teste inválido");
        for (BlockPos pos : BlockPos.betweenClosed(-2, 101, 0, 2, 104, 0))
            helper.assertTrue(level.getBlockState(pos).is(arch(pos.getX(), pos.getY(), 0)), "explosão mudou " + pos);
        saved.forEach((pos, state) -> level.setBlock(pos, state, 2 | 16));
        level.removeBlock(chest, false);
        helper.succeed();
    }

    /** Uma árvore de 20 blocos nascida no relevo passa de y=124; a Clareira não pode deixar a copa no ar. */
    @GameTest
    public void naoSobraCopaSobreAClareira(GameTestHelper helper) throws ReflectiveOperationException {
        ServerLevel level = plane(helper);
        Clearing.ensurePlaced(level);
        var placed = SomniumSavedData.class.getDeclaredField("clearingPlaced");
        placed.setAccessible(true);
        placed.setBoolean(SomniumSavedData.get(level.getServer()), false);
        for (int y = 101; y <= 144; y++) level.setBlock(new BlockPos(6, y, 6), SomniumBlocks.DREAM_LOG.defaultBlockState(), 2 | 16);
        Clearing.ensurePlaced(level);
        for (int y = 101; y <= 144; y++) {
            BlockPos pos = new BlockPos(6, y, 6);
            boolean air = level.getBlockState(pos).isAir();
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            helper.assertTrue(air, "sobrou tronco em y=" + y);
        }
        helper.succeed();
    }

    /** Sem a abertura no relevo, ilhas acima da Clareira a enterravam em 3 de cada 4 mundos. */
    @GameTest
    public void ceuAbertoSobreAClareira(GameTestHelper helper) {
        ServerLevel level = plane(helper);
        var generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        for (int seed = 0; seed < 20; seed++) {
            var random = RandomState.createForTesting(level.registryAccess().lookupOrThrow(Registries.NOISE), seed, generator.generatorSettings().value());
            for (int x = -24; x <= 24; x += 12) for (int z = -24; z <= 24; z += 12) {
                var column = generator.getBaseColumn(x, z, level, random);
                for (int y = 125; y < 180; y++) helper.assertTrue(!column.isSolid(y), "teto em " + x + "," + y + "," + z + " na seed " + seed);
            }
        }
        helper.succeed();
    }

    private static final BlockPos BED = new BlockPos(3, 2, 3);

    /** Jogador que entrou no Plano por uma cama da estrutura de teste. */
    private static ServerPlayer enter(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 6, 1, 6)) helper.setBlock(pos, Blocks.STONE);
        var bed = Blocks.BED.pick(DyeColor.RED).defaultBlockState().setValue(AbstractBedBlock.FACING, Direction.EAST);
        helper.setBlock(BED, bed, 2 | 16);
        helper.setBlock(BED.east(), bed.setValue(AbstractBedBlock.PART, BedPart.HEAD), 2 | 16);
        var player = TestPlayers.join(helper, new Vec3(2.5, 2, 2.5));
        player.fallDistance = 50;
        DreamTransitions.enter(player, new ReturnPoint(Level.OVERWORLD, helper.absolutePos(BED)));
        return player;
    }

    private static void standInPortal(ServerPlayer player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            if (player.level().dimension() == Somnium.INSOMNIA_PLANE) player.setPos(IN_PORTAL);
            player.doTick();
        }
    }

    @GameTest(maxTicks = 200)
    public void entraESaiPeloPortal(GameTestHelper helper) {
        var player = enter(helper);
        helper.assertTrue(player.level() == plane(helper), "não entrou no Plano");
        helper.assertTrue(player.position().distanceTo(new Vec3(0.5, 101, 8.5)) < 0.01, "chegou em " + player.position());
        helper.assertTrue(player.fallDistance == 0, "queda não foi zerada");

        standInPortal(player, DreamTransitions.CROSSING_TICKS - 1);
        helper.assertTrue(player.level() == plane(helper), "saiu antes da hora");
        player.setPos(0.5, 101, 5.5);
        player.doTick();
        standInPortal(player, DreamTransitions.CROSSING_TICKS - 1);
        helper.assertTrue(player.level() == plane(helper), "sair do portal não zerou a contagem");
        standInPortal(player, 1);
        helper.assertTrue(player.level() == helper.getLevel(), "não saiu do Plano");
        helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(helper.absolutePos(BED))) < 2.5, "longe da cama: " + player.position());
        helper.assertTrue(player.fallDistance == 0, "queda não foi zerada na volta");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void chegadaTampadaNaoSufoca(GameTestHelper helper) {
        ServerLevel level = plane(helper);
        Clearing.ensurePlaced(level);
        var wall = List.of(new BlockPos(0, 101, 8), new BlockPos(0, 102, 8));
        wall.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        var player = enter(helper);
        helper.assertTrue(level.noCollision(player), "chegou dentro da parede");
        helper.assertTrue(player.position().distanceTo(Clearing.ARRIVAL) < 2.5, "chegou em " + player.position());
        wall.forEach(pos -> level.removeBlock(pos, false));
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void chegadaCavadaNaoDerrubaNoVazio(GameTestHelper helper) {
        ServerLevel level = plane(helper);
        Clearing.ensurePlaced(level);
        Map<BlockPos, BlockState> saved = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(-2, 85, 6, 2, 100, 10)) saved.put(pos.immutable(), level.getBlockState(pos));
        saved.keySet().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
        var overHole = enter(helper);
        boolean floor = level.getBlockState(overHole.blockPosition().below()).isSolidRender();
        saved.forEach((pos, state) -> level.setBlock(pos, state, 2 | 16));
        helper.assertTrue(floor, "chegou sobre o vazio em " + overHole.position());

        List<BlockPos> filled = BlockPos.betweenClosedStream(-2, 101, 6, 2, 104, 10).map(BlockPos::immutable).toList();
        filled.forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2 | 16));
        var inStone = enter(helper);
        boolean free = level.noCollision(inStone);
        filled.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16));
        helper.assertTrue(free, "chegou dentro da pedra");
        TestPlayers.leave(overHole);
        TestPlayers.leave(inStone);
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void baldeEWitherNaoTiramOArco(GameTestHelper helper) {
        ServerLevel level = plane(helper);
        Clearing.ensurePlaced(level);
        BlockPos film = new BlockPos(0, 101, 0);
        ((BucketItem) Items.WATER_BUCKET).emptyContents(null, level, film, null);
        boolean kept = level.getBlockState(film).is(SomniumBlocks.AWAKENING_PORTAL);
        level.setBlock(film, SomniumBlocks.AWAKENING_PORTAL.defaultBlockState(), 2 | 16);
        helper.assertTrue(kept, "o balde apagou o portal");
        for (Block block : List.of(SomniumBlocks.AWAKENING_FRAME, SomniumBlocks.AWAKENING_PORTAL))
            helper.assertTrue(!WitherBoss.canDestroy(block.defaultBlockState()), "o Wither destrói " + block);
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void semCamaVoltaAoRenascimento(GameTestHelper helper) {
        var player = enter(helper);
        helper.setBlock(BED, Blocks.AIR, 2 | 16);
        helper.setBlock(BED.east(), Blocks.AIR, 2 | 16);
        DreamTransitions.leave(player);
        var spawn = player.level().getRespawnData().pos();
        helper.assertTrue(player.level() == helper.getLevel(), "não voltou ao mundo normal");
        helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(helper.absolutePos(BED))) > 2.5
            || spawn.closerThan(helper.absolutePos(BED), 30), "voltou para a cama quebrada");
        helper.assertTrue(Math.hypot(player.getX() - spawn.getX(), player.getZ() - spawn.getZ()) < 30, "longe do spawn: " + player.position() + " / " + spawn);
        TestPlayers.leave(player);
        helper.succeed();
    }
}
