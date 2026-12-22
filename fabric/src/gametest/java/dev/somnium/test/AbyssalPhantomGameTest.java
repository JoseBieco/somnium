package dev.somnium.test;

import java.util.HashSet;
import java.util.TreeSet;

import dev.somnium.entity.SandBolt;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AbyssalPhantomGameTest {
    @GameTest(maxTicks = 400)
    public void disparo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 1);
        var player = arena.player(helper, 0, 0);
        arena.spawn(SomniumEntities.ABYSSAL_PHANTOM, 10, 8, 0);
        var seen = new HashSet<Integer>();
        var shots = new TreeSet<Integer>();
        int[] tick = {0};
        String[] firstHit = {null};
        helper.onEachTick(() -> {
            tick[0]++;
            player.doTick();
            for (SandBolt bolt : arena.level().getEntitiesOfClass(SandBolt.class, new AABB(arena.floor()).inflate(60))) if (seen.add(bolt.getId())) shots.add(tick[0]);
            var slow = player.getEffect(MobEffects.SLOWNESS);
            if (firstHit[0] == null && player.getHealth() < 20) firstHit[0] = player.getHealth() + " " + (slow == null ? "sem efeito" : slow.getAmplifier() + "/" + slow.getDuration());
            if (tick[0] < 300) return;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue("15.0 0/60".equals(firstHit[0]) || "15.0 0/59".equals(firstHit[0]), "primeiro acerto: " + firstHit[0]);
            helper.assertTrue(shots.size() >= 3, "disparos em " + shots);
            Integer last = null;
            for (int shot : shots) {
                if (last != null) helper.assertTrue(Math.abs(shot - last - 60) <= 1, "disparos em " + shots);
                last = shot;
            }
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void escudo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 2);
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        var phantom = arena.spawn(SomniumEntities.ABYSSAL_PHANTOM, 0, 1, 12);
        phantom.setNoAi(true);
        player.startUsingItem(InteractionHand.OFF_HAND);
        int[] tick = {0};
        helper.onEachTick(() -> {
            player.doTick();
            if (++tick[0] == 10) SandBolt.shoot(arena.level(), phantom, player);
            if (tick[0] < 40) return;
            float health = player.getHealth();
            boolean slow = player.hasEffect(MobEffects.SLOWNESS), gone = arena.level().getEntitiesOfClass(SandBolt.class, new AABB(arena.floor()).inflate(60)).isEmpty();
            boolean blocking = player.isBlocking();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(blocking && gone && health == 20 && !slow, "escudo erguido " + blocking + ", areia sumiu " + gone + ", vida " + health + ", lento " + slow);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 700)
    public void lavanda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 3);
        BlockPos flower = arena.floor().offset(12, 1, 0);
        arena.level().setBlock(flower.below(), SomniumBlocks.INSOMNIA_STONE.defaultBlockState(), 2);
        arena.level().setBlock(flower, SomniumBlocks.SPECTRAL_LAVENDER.defaultBlockState(), 2);
        var player = arena.player(helper, 0, 0);
        var phantom = arena.spawn(SomniumEntities.ABYSSAL_PHANTOM, -14, 9, 0);
        double[] closest = {99};
        int[] tick = {0};
        double[] travelled = {0};
        Vec3[] last = {phantom.position()};
        helper.onEachTick(() -> {
            player.setHealth(20);
            closest[0] = Math.min(closest[0], phantom.position().distanceTo(Vec3.atCenterOf(flower)));
            travelled[0] += phantom.position().distanceTo(last[0]);
            last[0] = phantom.position();
            if (++tick[0] < 600) return;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(closest[0] >= 12, "chegou a " + closest[0]);
            helper.assertTrue(travelled[0] > 60, "ficou parado: " + travelled[0]);
            helper.succeed();
        });
    }

    /** Mata {@code times} vezes com Saque III e confere o menor e o maior número de itens. */
    static void loot(GameTestHelper helper, int slot, EntityType<? extends net.minecraft.world.entity.Mob> type, Item item, int times, java.util.function.BiPredicate<Integer, Integer> expected) {
        var arena = NightmareArena.open(helper, slot);
        helper.startSequence().thenIdle(10).thenExecute(() -> { // o chunk forçado só aceita entidades no tick seguinte
            int[] range = killMany(helper, arena, type, item, times);
            helper.assertTrue(expected.test(range[0], range[1]), "de " + range[0] + " a " + range[1]);
        }).thenSucceed();
    }

    private static int[] killMany(GameTestHelper helper, NightmareArena arena, EntityType<? extends net.minecraft.world.entity.Mob> type, Item item, int times) {
        ServerPlayer player = arena.player(helper, 5, 0);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        int min = 99, max = 0;
        for (int i = 0; i < times; i++) {
            LivingEntity mob = arena.spawn(type, 0, 1, 0);
            mob.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1000);
            mob.discard();
            int count = 0;
            for (ItemEntity drop : arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(6))) {
                if (drop.getItem().is(item)) count += drop.getItem().getCount();
                drop.discard();
            }
            min = Math.min(min, count);
            max = Math.max(max, count);
        }
        TestPlayers.leave(player);
        arena.close();
        return new int[] {min, max};
    }

    @GameTest(maxTicks = 40)
    public void saque(GameTestHelper helper) {
        loot(helper, 4, SomniumEntities.ABYSSAL_PHANTOM, SomniumItems.STELLAR_MEMBRANE, 200, (min, max) -> min == 0 && max >= 3 && max <= 5);
    }

    @GameTest(maxTicks = 260, skyAccess = true)
    public void naoQueima(GameTestHelper helper) {
        var phantom = helper.spawnWithNoFreeWill(SomniumEntities.ABYSSAL_PHANTOM, new Vec3(3.5, 4, 3.5));
        helper.startSequence().thenIdle(200).thenExecute(() -> helper.assertTrue(phantom.getHealth() == 30 && !phantom.isOnFire(), "vida " + phantom.getHealth() + ", fogo " + phantom.isOnFire())).thenSucceed();
    }
}
