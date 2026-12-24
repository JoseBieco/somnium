package dev.somnium.item;

import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** O Ursinho no colo. Posto no chão, volta a ser quem era. */
public class PatchedBearItem extends Item {
    public PatchedBearItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var pos = level.getBlockState(context.getClickedPos()).getCollisionShape(level, context.getClickedPos()).isEmpty() ? context.getClickedPos() : context.getClickedPos().relative(context.getClickedFace());
        var bear = SomniumEntities.PATCHED_BEAR.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (bear == null) return InteractionResult.FAIL;
        bear.snapTo(Vec3.atBottomCenterOf(pos), context.getRotation() + 180, 0);
        bear.setYBodyRot(bear.getYRot());
        bear.setYHeadRot(bear.getYRot());
        if (!level.noCollision(bear) || !level.addFreshEntity(bear)) return InteractionResult.FAIL;
        ItemStack stack = context.getItemInHand();
        bear.unpack(stack);
        // Troca a pilha em vez de gastá-la: no Criativo o jogo devolve a gasta, e ele guarda um item.
        if (context.getPlayer() == null) stack.shrink(1);
        else context.getPlayer().setItemInHand(context.getHand(), ItemStack.EMPTY);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void onDestroyed(ItemEntity entity) {
        var held = entity.getItem().set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        if (held != null) ItemUtils.onContainerDestroyed(entity, held.nonEmptyItemCopyStream());
    }

    @Override
    public boolean canFitInsideContainerItems() { return false; }
}
