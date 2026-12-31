package dev.somnium.block;

import java.util.List;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

import dev.somnium.boss.bogeyman.BogeymanRules;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * O que se guarda no Guarda-roupa, no Criado-mudo e no Gaveteiro. Os do corredor do Casarão nascem inquietos: no escuro abrem devagar,
 * com luz por perto param como estão. É a regra que a luta cobra depois.
 */
public class FurnitureBlockEntity extends RandomizableContainerBlockEntity implements WorldlyContainer {
    public static final int CREAK_TICKS = 30, GAPE_TICKS = 40, CALM_TICKS = 120;
    public static final double NOTICE = 14;

    private NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    private boolean restless, guest;
    private int wait = CREAK_TICKS;
    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) { swing(level, true); }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) { swing(level, false); }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int now) {}

        @Override
        public boolean isOwnContainer(Player player) { return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == FurnitureBlockEntity.this; }
    };

    public FurnitureBlockEntity(BlockPos pos, BlockState state) { super(SomniumBlocks.FURNITURE_ENTITY, pos, state); }

    private boolean isWardrobe() { return getBlockState().getBlock() instanceof WardrobeBlock; }

    /** @param guest se um Rastejante sai dele na primeira vez que se abre inteiro */
    public void disturb(boolean guest) {
        restless = true;
        this.guest = guest;
        setChanged();
    }

    /** A metade de cima do guarda-roupa também dá sinal ao comparador. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && getBlockState().getBlock() instanceof WardrobeBlock) level.updateNeighbourForOutputSignal(worldPosition.above(), getBlockState().getBlock());
    }

    public boolean isRestless() { return restless; }

    private void swing(Level level, boolean open) {
        BlockState state = getBlockState();
        if (isWardrobe()) WardrobeBlock.set(level, worldPosition, open ? WardrobeBlock.WIDE : 0);
        else level.setBlockAndUpdate(worldPosition, state.setValue(BedsideTableBlock.OPEN, open));
        sound(open ? "entity.hideout.open" : "entity.hideout.shut", 0.5F, isWardrobe() ? 1.2F : 1.6F);
    }

    private void sound(String name, float volume, float pitch) { level.playSound(null, worldPosition, SomniumSounds.of(name), SoundSource.BLOCKS, volume, pitch); }

    public void tick(ServerLevel level) {
        if (!restless || openers.getOpenerCount() > 0 || --wait > 0) return;
        wait = CREAK_TICKS / 3;
        BlockPos front = worldPosition.relative(getBlockState().getValue(WardrobeBlock.FACING));
        if (level.getBrightness(LightLayer.BLOCK, front) >= BogeymanRules.LIT || level.getNearestPlayer(front.getX(), front.getY(), front.getZ(), NOTICE, player -> !player.isSpectator()) == null) return;
        int open = getBlockState().getValue(WardrobeBlock.OPEN);
        if (open == WardrobeBlock.WIDE) {
            WardrobeBlock.set(level, worldPosition, 0);
            sound("entity.hideout.shut", 0.8F, 1.1F);
            wait = CALM_TICKS + level.getRandom().nextInt(CALM_TICKS);
            return;
        }
        WardrobeBlock.set(level, worldPosition, open + 1);
        sound("entity.hideout.open", 0.5F, 0.6F + open * 0.1F);
        wait = open + 1 == WardrobeBlock.WIDE ? GAPE_TICKS : CREAK_TICKS;
        if (open + 1 < WardrobeBlock.WIDE || !guest) return;
        guest = false;
        setChanged();
        var crawler = SomniumEntities.CRAWLING_PHANTOM.create(level, EntitySpawnReason.TRIGGERED);
        crawler.snapTo(front.getX() + 0.5, front.getY(), front.getZ() + 0.5, getBlockState().getValue(WardrobeBlock.FACING).toYRot(), 0);
        level.addFreshEntity(crawler);
    }

    @Override
    public int getContainerSize() { return getBlockState().is(SomniumBlocks.BEDSIDE_TABLE) ? 9 : 27; }

    @Override
    public int[] getSlotsForFace(Direction side) { return IntStream.range(0, getContainerSize()).toArray(); }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    @Override
    protected NonNullList<ItemStack> getItems() { return items; }

    @Override
    protected void setItems(NonNullList<ItemStack> items) { this.items = items; }

    @Override
    protected Component getDefaultName() { return getBlockState().getBlock().getName(); }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return getContainerSize() == 27 ? ChestMenu.threeRows(id, inventory, this) : new ChestMenu(MenuType.GENERIC_9x1, id, inventory, this, 1);
    }

    @Override
    public void startOpen(ContainerUser user) { if (!remove && !user.getLivingEntity().isSpectator()) openers.incrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState(), user.getContainerInteractionRange()); }

    @Override
    public void stopOpen(ContainerUser user) { if (!remove && !user.getLivingEntity().isSpectator()) openers.decrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState()); }

    @Override
    public List<ContainerUser> getEntitiesWithContainerOpen() { return openers.getEntitiesWithContainerOpen(level, worldPosition); }

    /** Quem saiu do jogo com o móvel aberto não avisa: o contador se confere sozinho. */
    void recheck() { if (!remove) openers.recheckOpeners(level, worldPosition, getBlockState()); }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(input)) ContainerHelper.loadAllItems(input, items);
        restless = input.getBooleanOr("restless", false);
        guest = input.getBooleanOr("guest", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!trySaveLootTable(output)) ContainerHelper.saveAllItems(output, items);
        if (!restless) return;
        output.putBoolean("restless", true);
        output.putBoolean("guest", guest);
    }
}
