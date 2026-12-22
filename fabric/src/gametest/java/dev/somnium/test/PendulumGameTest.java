package dev.somnium.test;

import java.util.List;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import dev.somnium.travel.Rewind;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class PendulumGameTest {
    private static final Vec3 POINT = new Vec3(1.5, 2, 1.5), AWAY = new Vec3(5.5, 2, 5.5);

    /** No ponto, com o Pêndulo na mochila, já vulnerável. */
    private static ServerPlayer ready(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) helper.setBlock(x, 1, z, Blocks.STONE);
        var player = TestPlayers.join(helper, POINT);
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        for (int i = 0; i < 70; i++) player.doTick();
        player.setPos(helper.absoluteVec(POINT));
        player.getInventory().setItem(20, new ItemStack(SomniumItems.RETURN_PENDULUM));
        return player;
    }

    private static ItemStack pendulum(ServerPlayer player) { return player.getInventory().getItem(20); }

    private static void saveAndLeave(GameTestHelper helper, ServerPlayer player) {
        Rewind.save(player);
        player.setPos(helper.absoluteVec(AWAY));
    }

    private static double off(GameTestHelper helper, ServerPlayer player) { return player.position().distanceTo(helper.absoluteVec(POINT)); }

    private static void die(ServerPlayer player, DamageSource source) {
        player.damageCooldownTime = 0;
        player.hurtServer(player.level(), source, 1000);
    }

    @GameTest(maxTicks = 160)
    public void manual(GameTestHelper helper) {
        var player = ready(helper);
        var stack = new ItemStack(SomniumItems.RETURN_PENDULUM);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItem(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND);
        helper.assertTrue(Rewind.isActive(player) && stack.getDamageValue() == 0 && !player.getCooldowns().isOnCooldown(stack), "primeiro uso");
        player.setPos(helper.absoluteVec(AWAY));
        player.fallDistance = 12;
        player.gameMode.useItem(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND);
        helper.assertTrue(off(helper, player) < 0.01 && stack.getDamageValue() == 1 && player.fallDistance == 0 && player.getCooldowns().isOnCooldown(stack), "segundo uso: a " + off(helper, player) + ", gasto " + stack.getDamageValue());
        for (int i = 0; i < 599; i++) player.getCooldowns().tick();
        helper.assertTrue(player.getCooldowns().isOnCooldown(stack), "recarga menor que 600");
        player.getCooldowns().tick();
        helper.assertFalse(player.getCooldowns().isOnCooldown(stack), "recarga maior que 600");

        saveAndLeave(helper, player);
        helper.startSequence().thenIdle(99).thenExecute(() -> {
            Rewind.tick(player);
            helper.assertTrue(Rewind.isActive(player) && !player.getCooldowns().isOnCooldown(stack), "expirou cedo");
        }).thenIdle(3).thenExecute(() -> {
            Rewind.tick(player);
            helper.assertTrue(!Rewind.isActive(player) && !Rewind.manual(player, stack) && off(helper, player) > 3 && player.getCooldowns().isOnCooldown(stack), "não expirou");
            TestPlayers.leave(player);
        }).thenSucceed();
    }

    @GameTest
    public void golpeFatal(GameTestHelper helper) {
        var player = ready(helper);
        saveAndLeave(helper, player);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        die(player, player.damageSources().generic());
        helper.assertTrue(player.isAlive() && player.getHealth() == 4 && off(helper, player) < 0.01 && pendulum(player).getDamageValue() == 4, "vida " + player.getHealth() + ", a " + off(helper, player) + ", gasto " + pendulum(player).getDamageValue());
        helper.assertTrue(player.getOffhandItem().is(Items.TOTEM_OF_UNDYING), "gastou o Totem");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        die(player, player.damageSources().generic());
        boolean dead = player.isDeadOrDying();
        TestPlayers.leave(player);
        helper.assertTrue(dead, "sem ponto salvo deveria morrer");
        helper.succeed();
    }

    @GameTest
    public void vazio(GameTestHelper helper) {
        var player = ready(helper);
        Rewind.save(player);
        Vec3 below = new Vec3(player.getX(), player.level().getMinY() - 3, player.getZ());
        player.setPos(below);
        player.fallDistance = 100;
        player.doTick();
        helper.assertTrue(off(helper, player) < 0.1 && player.getHealth() == 20 && player.fallDistance < 1 && pendulum(player).getDamageValue() == 4, "a " + off(helper, player) + ", vida " + player.getHealth());
        player.setPos(below);
        player.doTick();
        boolean stayed = off(helper, player) > 10;
        TestPlayers.leave(player);
        helper.assertTrue(stayed, "voltou sem ponto salvo");
        helper.succeed();
    }

    @GameTest
    public void kill(GameTestHelper helper) {
        var player = ready(helper);
        saveAndLeave(helper, player);
        die(player, player.damageSources().genericKill());
        boolean dead = player.isDeadOrDying();
        TestPlayers.leave(player);
        helper.assertTrue(dead, "/kill não matou");
        helper.succeed();
    }

    @GameTest
    public void dimensao(GameTestHelper helper) {
        var player = ready(helper);
        Rewind.save(player);
        var plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        player.teleportTo(plane, 0, 300, 0, java.util.Set.of(), 0, 0, true);
        helper.assertTrue(!Rewind.manual(player, pendulum(player)) && !Rewind.rescue(player) && player.level() == plane && pendulum(player).getDamageValue() == 0, "voltou de outra dimensão");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void poucaDurabilidade(GameTestHelper helper) {
        var player = ready(helper);
        pendulum(player).setDamageValue(61);
        saveAndLeave(helper, player);
        die(player, player.damageSources().generic());
        boolean saved = player.isAlive() && off(helper, player) < 0.01, broken = pendulum(player).isEmpty();
        TestPlayers.leave(player);
        helper.assertTrue(saved && broken, "salvou " + saved + ", quebrou " + broken);
        helper.succeed();
    }

    @GameTest
    public void obstruido(GameTestHelper helper) {
        var player = ready(helper);
        saveAndLeave(helper, player);
        helper.setBlock(1, 2, 1, Blocks.STONE);
        helper.setBlock(1, 3, 1, Blocks.STONE);
        helper.assertTrue(Rewind.manual(player, pendulum(player)), "não achou lugar ao lado");
        double off = off(helper, player);
        helper.assertTrue(off > 0.5 && off < 2.5 && helper.getLevel().noCollision(player), "foi para " + off + " do ponto");
        player.setPos(helper.absoluteVec(POINT));
        TestPlayers.leave(player);

        // Outro ponto, agora todo cercado de pedra.
        var arena = NightmareArena.open(helper, 58);
        var other = arena.player(helper, 0, 0);
        other.setPos(arena.at(0, 5, 0));
        other.getInventory().setItem(20, new ItemStack(SomniumItems.RETURN_PENDULUM));
        Rewind.save(other);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-9, 1, -9), arena.floor().offset(9, 14, 9))) arena.level().setBlock(pos, SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState(), 2 | 16);
        other.setPos(arena.at(15, 1, 0));
        boolean fired = Rewind.rescue(other);
        int spent = pendulum(other).getDamageValue();
        TestPlayers.leave(other);
        arena.close();
        helper.assertTrue(!fired && spent == 0, "disparou para dentro da pedra");
        helper.succeed();
    }

    @GameTest
    public void noAr(GameTestHelper helper) {
        var player = ready(helper);
        Vec3 jump = helper.absoluteVec(POINT.add(0, 1.2, 0));
        player.setPos(jump);
        saveAndLeave(helper, player);
        die(player, player.damageSources().generic());
        double off = player.position().distanceTo(jump);
        TestPlayers.leave(player);
        helper.assertTrue(off < 1e-3, "a " + off + " do ponto no ar");
        helper.succeed();
    }

    @GameTest
    public void montado(GameTestHelper helper) {
        var player = ready(helper);
        Rewind.save(player);
        var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, AWAY);
        player.setPos(helper.absoluteVec(AWAY));
        helper.assertTrue(player.startRiding(pig, true, true), "não montou");
        helper.assertTrue(Rewind.manual(player, pendulum(player)) && !player.isPassenger() && off(helper, player) < 0.01, "montado: " + player.getVehicle() + ", a " + off(helper, player));
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void receitas(GameTestHelper helper) {
        Item none = Items.AIR, glass = Items.GLASS, sand = SomniumBlocks.TIME_SAND.asItem(), membrane = SomniumItems.STELLAR_MEMBRANE, gear = SomniumItems.SPECTRAL_GEAR, chain = Items.IRON_CHAIN;
        Map.of(SomniumItems.DREAM_HOURGLASS, List.of(glass, membrane, glass, sand, Items.GOLD_NUGGET, sand, glass, membrane, glass),
            SomniumItems.RETURN_PENDULUM, List.of(chain, none, chain, gear, Items.CLOCK, gear, sand, none, sand)).forEach((result, grid) -> {
                var input = CraftingInput.of(3, 3, grid.stream().map(ItemStack::new).toList());
                var recipe = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
                helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(input).is(result), "receita de " + result);
            });
        helper.assertTrue(new ItemStack(SomniumItems.RETURN_PENDULUM).isValidRepairItem(new ItemStack(gear)), "reparo do Pêndulo");
        helper.succeed();
    }

    @GameTest
    public void emChamas(GameTestHelper helper) {
        var player = ready(helper);
        saveAndLeave(helper, player);
        player.setRemainingFireTicks(300);
        die(player, player.damageSources().lava());
        boolean alive = player.isAlive(), burning = player.getRemainingFireTicks() > 0;
        TestPlayers.leave(player);
        helper.assertTrue(alive && !burning, "vivo " + alive + ", ainda em chamas " + burning);
        helper.succeed();
    }
}
