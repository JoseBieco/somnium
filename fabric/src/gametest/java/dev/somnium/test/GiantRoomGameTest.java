package dev.somnium.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.block.GiantLampBlock;
import dev.somnium.block.MusicBoxBlock;
import dev.somnium.boss.bogeyman.BogeymanRules;
import dev.somnium.boss.bogeyman.RoomLayout;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class GiantRoomGameTest {
    /** O quarto com o bloco do meio do piso em {@code arena.floor()}. Devolve para onde ele ficou virado. */
    static Direction place(NightmareArena arena, Rotation rotation) {
        var template = arena.level().getServer().getStructureTemplateManager().getOrEmpty(Somnium.id("giant_room"));
        var pivot = new BlockPos(20, 4, 21);
        BlockPos corner = arena.floor().subtract(pivot);
        template.placeInWorld(arena.level(), corner, corner, new StructurePlaceSettings().setRotation(rotation).setRotationPivot(pivot).setKnownShape(true), RandomSource.create(1), Block.UPDATE_CLIENTS);
        return rotation.rotate(Direction.SOUTH);
    }

    private static List<BlockPos> floor(NightmareArena arena, Direction facing) {
        List<BlockPos> open = new ArrayList<>();
        for (int x = -RoomLayout.HALF; x <= RoomLayout.HALF; x++) for (int z = -RoomLayout.HALF; z <= RoomLayout.HALF; z++) {
            BlockPos pos = RoomLayout.at(arena.floor(), facing, new Vec3i(x, 1, z));
            if (arena.level().getBlockState(pos).isAir()) open.add(pos);
        }
        return open;
    }

    private static void turned(GameTestHelper helper, int slot, Rotation rotation) {
        var arena = NightmareArena.open(helper, slot);
        Direction facing = place(arena, rotation);
        var level = arena.level();
        BlockPos center = arena.floor(), box = RoomLayout.at(center, facing, RoomLayout.MUSIC_BOX);
        BlockState music = level.getBlockState(box);
        helper.assertTrue(music.is(SomniumBlocks.MUSIC_BOX) && music.getValue(MusicBoxBlock.FACING) == facing, "caixa: " + music);
        helper.assertTrue(RoomLayout.center(box, facing).equals(center), "centro a partir da caixa");
        for (Vec3i lamp : RoomLayout.LAMPS) for (int part = 0; part < 3; part++) {
            BlockState state = level.getBlockState(RoomLayout.at(center, facing, lamp).above(part));
            helper.assertTrue(state.is(SomniumBlocks.GIANT_LAMP) && state.getValue(GiantLampBlock.PART) == part && state.getValue(GiantLampBlock.LIT), "abajur " + lamp + ": " + state);
        }
        for (Vec3i wardrobe : RoomLayout.WARDROBES) {
            Direction front = RoomLayout.wardrobeFront(wardrobe);
            for (Vec3i cell : RoomLayout.wardrobeCells(wardrobe)) {
                Vec3i from = cell.subtract(wardrobe);
                int across = Math.abs(front.getAxis() == Direction.Axis.Z ? from.getX() : from.getZ());
                boolean shell = across == RoomLayout.WARDROBE_HALF || from.getY() == RoomLayout.WARDROBE_HEIGHT - 1;
                BlockState state = level.getBlockState(RoomLayout.at(center, facing, cell));
                helper.assertTrue(shell ? sealed(state) : state.isAir(), "armário " + wardrobe + " em " + from + ": " + state);
            }
        }
        for (Vec3i cell : RoomLayout.bedCells()) {
            helper.assertTrue(level.getBlockState(RoomLayout.at(center, facing, cell)).isAir(), "vão da cama em " + cell);
            if (cell.getY() == 2) helper.assertTrue(sealed(level.getBlockState(RoomLayout.at(center, facing, cell.above()))), "colchão sobre " + cell);
        }
        for (Vec3i cell : RoomLayout.chestCells()) helper.assertTrue(sealed(level.getBlockState(RoomLayout.at(center, facing, cell))), "baú em " + cell);
        for (Vec3i cell : RoomLayout.doorCells()) helper.assertTrue(level.getBlockState(RoomLayout.at(center, facing, cell)).isAir(), "porta em " + cell);
        int edge = RoomLayout.HALF + 1, holes = 0;
        for (int x = -edge; x <= edge; x++) for (int y = 0; y <= RoomLayout.HEIGHT + 1; y++) for (int z = -edge; z <= edge; z++)
            if ((Math.abs(x) == edge || Math.abs(z) == edge || y == 0 || y == RoomLayout.HEIGHT + 1) && !sealed(level.getBlockState(RoomLayout.at(center, facing, new Vec3i(x, y, z))))) holes++;
        helper.assertTrue(holes == RoomLayout.doorCells().size(), "vãos na casca: " + holes);
        arena.close();
        helper.succeed();
    }

    private static boolean sealed(BlockState state) { return !state.isAir() && state.getBlock().defaultDestroyTime() < 0; }

    @GameTest
    public void viradoParaOSul(GameTestHelper helper) { turned(helper, 320, Rotation.NONE); }

    @GameTest
    public void viradoParaOOeste(GameTestHelper helper) { turned(helper, 321, Rotation.CLOCKWISE_90); }

    @GameTest
    public void viradoParaONorte(GameTestHelper helper) { turned(helper, 322, Rotation.CLOCKWISE_180); }

    @GameTest
    public void viradoParaOLeste(GameTestHelper helper) { turned(helper, 323, Rotation.COUNTERCLOCKWISE_90); }

    @GameTest
    public void abajur(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 324);
        place(arena, Rotation.NONE);
        var level = arena.level();
        BlockPos base = arena.floor().offset(RoomLayout.LAMPS.getFirst());
        var player = arena.player(helper, -5, -8);
        for (int part = 0; part < 3; part++) {
            boolean before = level.getBlockState(base).getValue(GiantLampBlock.LIT);
            BlockPos touched = base.above(part);
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(touched), Direction.EAST, touched, false));
            for (int each = 0; each < 3; each++) {
                BlockState state = level.getBlockState(base.above(each));
                helper.assertTrue(state.getValue(GiantLampBlock.LIT) != before && state.getValue(GiantLampBlock.PART) == each, "tocou " + part + ", parte " + each + ": " + state);
                helper.assertTrue(state.getLightEmission() == (each == 0 && !before ? 15 : 0), "luz da parte " + each + ": " + state.getLightEmission());
            }
        }
        TestPlayers.leave(player);
        arena.close();
        helper.succeed();
    }

    @GameTest
    public void nadaQuebra(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 325);
        place(arena, Rotation.NONE);
        var level = arena.level();
        Map<BlockPos, BlockState> before = new HashMap<>();
        int edge = RoomLayout.HALF + 1;
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-edge, 0, -edge), arena.floor().offset(edge, RoomLayout.HEIGHT + 1, edge)))
            if (sealed(level.getBlockState(pos))) before.put(pos.immutable(), level.getBlockState(pos));
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        before.forEach((pos, state) -> helper.assertTrue(state.getDestroyProgress(player, level, pos) == 0, "picareta quebra " + state));
        TestPlayers.leave(player);
        for (Vec3i spot : List.of(new Vec3i(-7, 2, -7), new Vec3i(0, 2, -11), new Vec3i(-12, 6, 8), new Vec3i(12, 6, -8), new Vec3i(0, 4, -8), new Vec3i(5, 13, 12), new Vec3i(0, 1, 6))) {
            Vec3 at = Vec3.atCenterOf(arena.floor().offset(spot));
            level.explode(null, at.x, at.y, at.z, 6, true, Level.ExplosionInteraction.TNT);
        }
        before.forEach((pos, state) -> helper.assertTrue(level.getBlockState(pos) == state, "a explosão mudou " + state));
        arena.close();
        helper.succeed();
    }

    @GameTest
    public void nenhumHostilNasce(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 326);
        Direction facing = place(arena, Rotation.NONE);
        List<EntityType<?>> types = new ArrayList<>(NightmareSpawnGameTest.hostiles());
        types.addAll(List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER));
        List<BlockPos> spots = new ArrayList<>(floor(arena, facing));
        for (int x = -3; x <= 3; x++) for (int z = -12; z <= -5; z++) for (int y = 4; y <= 6; y++) spots.add(arena.floor().offset(x, y, z)); // sobre a cama
        for (Vec3i wardrobe : RoomLayout.WARDROBES) spots.add(arena.floor().offset(wardrobe).above(RoomLayout.WARDROBE_HEIGHT));
        for (EntityType<?> type : types) if (type.canSerialize()) for (BlockPos pos : spots)
            helper.assertFalse(SpawnPlacements.isSpawnPositionOk(type, arena.level(), pos), type + " nasce em " + pos.subtract(arena.floor()));
        arena.close();
        helper.succeed();
    }

    @GameTest(maxTicks = 4000)
    public void luzDosAbajures(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 327);
        Direction facing = place(arena, Rotation.NONE);
        double[] share = new double[7];
        int[] lit = {6}, settled = {0};
        WeaverGameTest.ticks(helper, now -> {
            // A luz é refeita fora do tick, e aqui os ticks correm: esperar ela chegar ao pé de cada abajur e assentar.
            for (int i = 0; i < 6; i++) if ((arena.level().getBrightness(LightLayer.BLOCK, arena.floor().offset(RoomLayout.LAMPS.get(i))) == 15) != (i < lit[0])) { settled[0] = 0; return; }
            if (++settled[0] < 40) return;
            settled[0] = 0;
            var spots = floor(arena, facing);
            share[lit[0]] = spots.stream().filter(pos -> arena.level().getBrightness(LightLayer.BLOCK, pos) >= BogeymanRules.LIT).count() / (double) spots.size();
            System.out.printf("MEDE luz do quarto: %d abajures, %.0f%% do piso, tick %d%n", lit[0], share[lit[0]] * 100, now);
            if (lit[0] > 0) {
                for (int i = 0; i < 2; i++) GiantLampBlock.set(arena.level(), arena.floor().offset(RoomLayout.LAMPS.get(--lit[0])), false);
                return;
            }
            arena.close();
            helper.assertTrue(share[6] >= 0.55 && share[4] < share[6] && share[2] < share[4] && share[0] == 0, "luz: " + java.util.Arrays.toString(share));
            helper.succeed();
        });
    }
}
