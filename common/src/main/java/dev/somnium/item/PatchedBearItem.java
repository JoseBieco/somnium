package dev.somnium.item;

import dev.somnium.registry.SomniumEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
        stack.shrink(1); // também no Criativo: ele guarda um item, e assim não se copia
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public boolean canFitInsideContainerItems() { return false; }
}
