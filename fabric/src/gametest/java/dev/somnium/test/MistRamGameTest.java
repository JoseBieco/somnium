package dev.somnium.test;

import net.minecraft.world.entity.ai.attributes.Attributes;
import dev.somnium.Somnium;
import dev.somnium.entity.EatDreamGrassGoal;
import dev.somnium.entity.MistRam;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class MistRamGameTest {
    private static final BlockPos AT = new BlockPos(3, 2, 3);

    private static void grass(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) helper.setBlock(pos, SomniumBlocks.DREAM_GRASS_BLOCK);
        for (int i = 0; i <= 7; i++) for (BlockPos pos : new BlockPos[] {new BlockPos(i, 2, 0), new BlockPos(i, 2, 7), new BlockPos(0, 2, i), new BlockPos(7, 2, i)}) helper.setBlock(pos, Blocks.OAK_FENCE);
    }

    /** Carneiro parado sobre uma ilha quadrada no alto do Plano, onde não há mais nada em volta. */
    private static MistRam onIsland(GameTestHelper helper, int x, int size) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        BlockPos center = VegetationGameTest.platform(plane, x, size, 2);
        MistRam ram = SomniumEntities.MIST_RAM.create(plane, EntitySpawnReason.COMMAND);
        ram.snapTo(Vec3.atBottomCenterOf(center.above()));
        plane.addFreshEntity(ram);
        return ram;
    }

    private static double attack(GameTestHelper helper, MistRam ram, float damage) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        Vec3 before = ram.position();
        boolean hurt = ram.hurtServer((ServerLevel) ram.level(), ram.damageSources().playerAttack(player), damage);
        TestPlayers.leave(player);
        helper.assertTrue(hurt, "o ataque não acertou");
        return ram.position().distanceTo(before);
    }

    @GameTest
    public void atributosETosquia(GameTestHelper helper) {
        grass(helper);
        var ram = helper.spawnWithNoFreeWill(SomniumEntities.MIST_RAM, AT);
        helper.assertTrue(ram.getMaxHealth() == 8, "vida " + ram.getMaxHealth());
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        ItemStack shears = new ItemStack(Items.SHEARS);
        player.setItemInHand(InteractionHand.MAIN_HAND, shears);
        ram.mobInteract(player, InteractionHand.MAIN_HAND);
        int first = WoodGameTest.dropped(helper, AT, SomniumBlocks.DREAM_WOOL);
        ram.mobInteract(player, InteractionHand.MAIN_HAND);
        int second = WoodGameTest.dropped(helper, AT, SomniumBlocks.DREAM_WOOL);
        TestPlayers.leave(player);
        helper.assertTrue(first >= 1 && first <= 3 && second == first, "lã: " + first + ", depois " + second);
        helper.assertTrue(ram.isSheared() && shears.getDamageValue() == 1, "desgaste " + shears.getDamageValue());
        helper.succeed();
    }

    private static void kill(GameTestHelper helper, boolean sheared, int wool) {
        grass(helper);
        var ram = helper.spawnWithNoFreeWill(SomniumEntities.MIST_RAM, AT);
        if (sheared) {
            ram.shear(helper.getLevel(), net.minecraft.sounds.SoundSource.PLAYERS, new ItemStack(Items.SHEARS));
            helper.killAllEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class);
        }
        ram.kill(helper.getLevel());
        int count = WoodGameTest.dropped(helper, AT, SomniumBlocks.DREAM_WOOL);
        helper.assertTrue(count == wool, "dropou " + count);
        helper.succeed();
    }

    @GameTest
    public void morteComLa(GameTestHelper helper) { kill(helper, false, 1); }

    @GameTest
    public void morteTosado(GameTestHelper helper) { kill(helper, true, 0); }

    @GameTest
    public void comeERecupera(GameTestHelper helper) {
        grass(helper);
        var ram = helper.spawnWithNoFreeWill(SomniumEntities.MIST_RAM, AT);
        ram.shear(helper.getLevel(), net.minecraft.sounds.SoundSource.PLAYERS, new ItemStack(Items.SHEARS));
        var goal = new EatDreamGrassGoal(ram);
        goal.start();
        int ticks = 0;
        while (goal.canContinueToUse() && ticks < 100) {
            goal.tick();
            ticks++;
        }
        helper.assertBlockPresent(SomniumBlocks.DREAM_DIRT, AT.below());
        helper.assertTrue(!ram.isSheared() && ticks < 100, "não recuperou a lã");
        helper.succeed();
    }

    @GameTest
    public void dissolve(GameTestHelper helper) {
        for (int i = 0; i < 10; i++) {
            var ram = onIsland(helper, 300, 21);
            double moved = attack(helper, ram, 1);
            BlockPos feet = ram.blockPosition();
            helper.assertTrue(moved >= 4 && moved <= 8, "andou " + moved);
            helper.assertTrue(ram.level().getBlockState(feet).isAir() && ram.level().getBlockState(feet.below()).isSolidRender(), "sem chão em " + feet);
            ram.discard();
        }
        helper.succeed();
    }

    /** O empurrão do golpe e o da corrida não vão junto: reaparecer na beira terminaria no vazio. */
    @GameTest(maxTicks = 100)
    public void naoDeslizaDepoisDeReaparecer(GameTestHelper helper) {
        var ram = onIsland(helper, 700, 21);
        ServerLevel plane = (ServerLevel) ram.level();
        for (int x = 680 >> 4; x <= 720 >> 4; x++) for (int z = -420 >> 4; z <= -380 >> 4; z++) plane.setChunkForced(x, z, true);
        ram.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        ram.setPersistenceRequired();
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
            player.teleportTo(plane, ram.getX() - 2, ram.getY(), ram.getZ(), java.util.Set.of(), -90, 0, true);
            for (int i = 0; i < 20; i++) player.doTick();
            player.setSprinting(true);
            Vec3 before = ram.position();
            player.attack(ram);
            Vec3 landed = ram.position();
            TestPlayers.leave(player);
            helper.runAfterDelay(20, () -> {
                double slid = ram.position().distanceTo(landed);
                ram.discard();
                for (int x = 680 >> 4; x <= 720 >> 4; x++) for (int z = -420 >> 4; z <= -380 >> 4; z++) plane.setChunkForced(x, z, false);
                helper.assertTrue(landed.distanceTo(before) >= 4, "não se desfez");
                helper.assertTrue(slid < 0.1, "deslizou " + slid);
                helper.succeed();
            });
        });
    }

    @GameTest
    public void ilhaPequena(GameTestHelper helper) {
        var ram = onIsland(helper, 400, 3);
        double moved = attack(helper, ram, 1);
        ram.discard();
        helper.assertTrue(moved == 0, "saiu da ilha: " + moved);
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void recarga(GameTestHelper helper) {
        var ram = onIsland(helper, 500, 41);
        ram.setNoAi(true);
        force(ram, true); // sem jogador perto, o chunk descarrega e leva o carneiro
        // O chunk forçado demora a pôr o carneiro para andar; antes disso a proteção de um golpe não passa.
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ram.tickCount > 0, "o carneiro não começou a andar"))
            .thenExecute(() -> helper.assertTrue(attack(helper, ram, 1) >= 4, "não se desfez"))
            .thenExecuteAfter(99, () -> {
                double moved = attack(helper, ram, 1);
                helper.assertTrue(moved == 0, "desfez-se antes da hora: " + moved);
            }).thenExecuteAfter(2, () -> {
                // Logo após um golpe, só um mais forte passa pela proteção do jogo.
                double moved = attack(helper, ram, 2);
                force(ram, false);
                ram.discard();
                helper.assertTrue(moved >= 4, "não se desfez de novo: " + moved);
            }).thenSucceed();
    }

    private static void force(MistRam ram, boolean forced) {
        for (int x = 480 >> 4; x <= 520 >> 4; x++) for (int z = -420 >> 4; z <= -380 >> 4; z++) ((ServerLevel) ram.level()).setChunkForced(x, z, forced);
    }

    @GameTest
    public void quedaNaoDissolve(GameTestHelper helper) {
        var ram = onIsland(helper, 600, 21);
        Vec3 before = ram.position();
        boolean hurt = ram.hurtServer((ServerLevel) ram.level(), ram.damageSources().fall(), 1);
        double moved = ram.position().distanceTo(before);
        ram.discard();
        helper.assertTrue(hurt && moved == 0, "queda moveu " + moved);
        helper.succeed();
    }

    @GameTest(maxTicks = 400)
    public void reproduz(GameTestHelper helper) {
        grass(helper);
        var first = helper.spawn(SomniumEntities.MIST_RAM, AT);
        var second = helper.spawn(SomniumEntities.MIST_RAM, AT.east(2));
        helper.assertFalse(first.isFood(new ItemStack(Items.WHEAT)), "aceitou trigo");
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumBlocks.SPECTRAL_LAVENDER, 2));
        first.mobInteract(player, InteractionHand.MAIN_HAND);
        second.mobInteract(player, InteractionHand.MAIN_HAND);
        TestPlayers.leave(player);
        helper.assertTrue(first.isInLove() && second.isInLove(), "não aceitaram a Lavanda");
        helper.succeedWhen(() -> {
            long babies = helper.getEntities(SomniumEntities.MIST_RAM).stream().filter(MistRam::isBaby).count();
            helper.assertTrue(babies == 1, "filhotes: " + babies);
        });
    }
}
