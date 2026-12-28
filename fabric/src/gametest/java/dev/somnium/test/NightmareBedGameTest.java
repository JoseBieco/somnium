package dev.somnium.test;

import java.util.List;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEffects;
import dev.somnium.travel.DreamTransitions;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class NightmareBedGameTest {
    /** Coloca a Cama com o item, virada para o sul: pé em (3,2,3), cabeceira em (3,2,4). */
    private static void place(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 6, 1, 6)) helper.setBlock(pos, Blocks.STONE);
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumBlocks.NIGHTMARE_BED));
        BlockPos floor = helper.absolutePos(new BlockPos(3, 1, 3));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
        TestPlayers.leave(player);
        helper.assertBlockPresent(SomniumBlocks.NIGHTMARE_BED, new BlockPos(3, 2, 3));
        helper.assertBlockPresent(SomniumBlocks.NIGHTMARE_BED, new BlockPos(3, 2, 4));
    }

    private static void breakAndCount(GameTestHelper helper, BlockPos broken) {
        place(helper);
        helper.getLevel().destroyBlock(helper.absolutePos(broken), true);
        helper.runAfterDelay(3, () -> {
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 4));
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(3, 2, 3))).inflate(3));
            int count = drops.stream().map(ItemEntity::getItem).filter(s -> s.is(SomniumBlocks.NIGHTMARE_BED.asItem())).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(count == 1, "dropou " + count);
            helper.succeed();
        });
    }

    @GameTest
    public void quebrarOPe(GameTestHelper helper) { breakAndCount(helper, new BlockPos(3, 2, 3)); }

    @GameTest
    public void quebrarACabeceira(GameTestHelper helper) { breakAndCount(helper, new BlockPos(3, 2, 4)); }

    /** Jogador ao lado de uma Cama já pronta; a posição da Cama vem dele. */
    private static ServerPlayer nextToBed(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) helper.setBlock(pos, Blocks.STONE);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(3, 2, 3)), SomniumBlocks.NIGHTMARE_BED.defaultBlockState());
        return TestPlayers.join(helper, new Vec3(2.5, 2, 2.5));
    }

    private static void use(GameTestHelper helper, ServerPlayer player, int ticks) {
        DreamTransitions.beginBed(player, helper.absolutePos(new BlockPos(3, 2, 3)));
        for (int i = 0; i < ticks; i++) DreamTransitions.tick(player);
    }

    private static boolean dreaming(ServerPlayer player) { return player.level().dimension() == Somnium.INSOMNIA_PLANE; }

    /** O que a tela sabe da travessia, ou -1. */
    private static int crossing(ServerPlayer player) {
        var effect = player.getEffect(SomniumEffects.CROSSING);
        return effect == null ? -1 : effect.isVisible() || effect.showIcon() ? 99 : effect.getAmplifier();
    }

    @GameTest
    public void adormece(GameTestHelper helper) {
        var player = nextToBed(helper);
        use(helper, player, 1);
        int asleep = crossing(player);
        for (int i = 0; i < DreamTransitions.CROSSING_TICKS - 2; i++) DreamTransitions.tick(player);
        boolean early = dreaming(player), blind = player.hasEffect(MobEffects.BLINDNESS);
        DreamTransitions.tick(player);
        boolean arrived = dreaming(player);
        int landed = crossing(player);
        TestPlayers.leave(player);
        helper.assertTrue(asleep == 0 && !early && !blind && arrived && landed == DreamTransitions.LANDED, "adormecendo " + asleep + ", cedo " + early + ", cego " + blind + ", chegou " + arrived + " com " + landed);
        helper.succeed();
    }

    /** Quem volta por outro caminho, como acordado pelo Despertador, também tem a chegada. */
    @GameTest
    public void acorda(GameTestHelper helper) {
        var player = nextToBed(helper);
        use(helper, player, DreamTransitions.CROSSING_TICKS);
        DreamTransitions.leave(player);
        int landed = crossing(player);
        boolean home = !dreaming(player);
        TestPlayers.leave(player);
        helper.assertTrue(home && landed == (DreamTransitions.LANDED | DreamTransitions.WAKING), "voltou " + home + " com " + landed);
        helper.succeed();
    }

    @GameTest
    public void cancelada(GameTestHelper helper) {
        var player = nextToBed(helper);
        use(helper, player, 10);
        int before = crossing(player);
        player.hurtTime = 10;
        DreamTransitions.tick(player);
        int hurt = crossing(player);
        player.hurtTime = 0;
        use(helper, player, 10);
        player.setPos(player.position().add(3, 0, 0));
        DreamTransitions.tick(player);
        int walked = crossing(player);
        TestPlayers.leave(player);
        helper.assertTrue(before == 0 && hurt == -1 && walked == -1, "antes " + before + ", dano " + hurt + ", andou " + walked);
        helper.succeed();
    }

    /** O jogo salva o jogador logo depois: a tela fechada voltaria com ele. */
    @GameTest
    public void saiuDoJogoNaEspera(GameTestHelper helper) {
        var player = nextToBed(helper);
        use(helper, player, 10);
        int during = crossing(player);
        player.disconnect();
        int after = crossing(player);
        TestPlayers.leave(player);
        helper.assertTrue(during == 0 && after == -1, "na espera " + during + ", salvo com ele " + after);
        helper.succeed();
    }

    /** Vale para a Cegueira que já existia e para a que chega durante a espera. */
    @GameTest
    public void cegueiraAlheia(GameTestHelper helper) {
        var player = nextToBed(helper);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400));
        use(helper, player, 10);
        player.hurtTime = 10;
        DreamTransitions.tick(player);
        boolean before = player.hasEffect(MobEffects.BLINDNESS);
        player.hurtTime = 0;
        player.removeEffect(MobEffects.BLINDNESS);
        use(helper, player, 10);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400));
        player.hurtTime = 10;
        DreamTransitions.tick(player);
        boolean during = player.hasEffect(MobEffects.BLINDNESS);
        TestPlayers.leave(player);
        helper.assertTrue(before && during, "a que existia " + before + ", a que chegou " + during);
        helper.succeed();
    }

    @GameTest
    public void receita(GameTestHelper helper) {
        ItemStack none = ItemStack.EMPTY, p = new ItemStack(Items.PHANTOM_MEMBRANE), l = new ItemStack(SomniumBlocks.DREAM_WOOL), t = new ItemStack(SomniumBlocks.DREAM_PLANKS);
        var input = CraftingInput.of(3, 3, List.of(none, p, none, l, l, l, t, t, t));
        var recipe = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "nenhuma receita");
        ItemStack result = recipe.get().value().assemble(input);
        helper.assertTrue(result.is(SomniumBlocks.NIGHTMARE_BED.asItem()) && result.getCount() == 1, "produziu " + result);
        helper.succeed();
    }
}
