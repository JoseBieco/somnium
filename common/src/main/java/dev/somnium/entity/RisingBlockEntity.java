package dev.somnium.entity;

import dev.somnium.mixin.FallingBlockEntityAccessor;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** O bloco que cai do jogo, com a gravidade invertida: para no teto em vez do chão. */
public class RisingBlockEntity extends FallingBlockEntity {
    private static final int MAX_RISE = 64;

    public RisingBlockEntity(EntityType<? extends RisingBlockEntity> type, Level level) {
        super(type, level);
    }

    public static void rise(ServerLevel level, BlockPos pos, BlockState state) {
        var entity = new RisingBlockEntity(SomniumEntities.RISING_BLOCK, level);
        ((FallingBlockEntityAccessor) entity).somnium$setBlockState(state);
        entity.blocksBuilding = true;
        entity.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        entity.setStartPos(pos);
        level.setBlockAndUpdate(pos, state.getFluidState().createLegacyBlock());
        level.addFreshEntity(entity);
    }

    @Override
    protected double getDefaultGravity() { return -super.getDefaultGravity(); }

    @Override
    public void tick() {
        time++;
        applyGravity();
        move(MoverType.SELF, getDeltaMovement());
        applyEffectsFromBlocks();
        handlePortal();
        if (level() instanceof ServerLevel level && isAlive()) {
            BlockPos pos = blockPosition();
            if (verticalCollision) settle(level, pos);
            else if (getY() - getStartPos().getY() >= MAX_RISE || pos.getY() > level.getMaxY()) drop(level);
        }
        setDeltaMovement(getDeltaMovement().scale(getAirDrag()));
    }

    private void settle(ServerLevel level, BlockPos pos) {
        boolean held = !FallingBlock.isFree(level.getBlockState(pos.above()));
        if (held && FallingBlock.isFree(level.getBlockState(pos)) && level.setBlockAndUpdate(pos, getBlockState())) discard();
        else drop(level);
    }

    private void drop(ServerLevel level) {
        if (dropItem && level.getGameRules().get(GameRules.ENTITY_DROPS)) spawnAtLocation(level, getBlockState().getBlock());
        discard();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("StartPos", BlockPos.CODEC, getStartPos());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setStartPos(input.read("StartPos", BlockPos.CODEC).orElse(blockPosition()));
    }
}
