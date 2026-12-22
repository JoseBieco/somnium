package dev.somnium.test;

import java.util.List;

import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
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
