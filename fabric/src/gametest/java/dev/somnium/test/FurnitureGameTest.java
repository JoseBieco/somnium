package dev.somnium.test;

import dev.somnium.block.BedsideTableBlock;
import dev.somnium.block.FurnitureBlockEntity;
import dev.somnium.block.PictureFrameBlock;
import dev.somnium.block.SmallMusicBoxBlockEntity;
import dev.somnium.block.WardrobeBlock;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class FurnitureGameTest {
    private static final BlockPos AT = new BlockPos(3, 2, 3);

    /** Põe como um jogador põe, olhando para o norte: a frente fica para o sul. */
    private static ServerPlayer place(GameTestHelper helper, Block block) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 6.5));
        player.setYRot(180);
        helper.setBlock(AT.below(), Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
        use(helper, player, AT.below());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return player;
    }

    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos at) {
        BlockPos pos = helper.absolutePos(at);
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(AT)).inflate(5), entity -> entity.getItem().is(item)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    /** Como quando o chunk sai e volta do disco. */
    private static void reload(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        BlockState state = level.getBlockState(pos);
        var saved = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
        level.removeBlockEntity(pos);
        level.setBlockEntity(BlockEntity.loadStatic(pos, state, saved, level.registryAccess()));
    }

    private static void stores(GameTestHelper helper, Block block, int size) {
        var player = place(helper, block);
        BlockPos pos = helper.absolutePos(AT);
        helper.assertTrue(helper.getLevel().getBlockEntity(pos) instanceof Container box && box.getContainerSize() == size, "não guarda " + size);
        use(helper, player, AT);
        helper.assertTrue(player.containerMenu.slots.size() == size + 36, "tela com " + player.containerMenu.slots.size());
        player.containerMenu.getSlot(size - 1).set(new ItemStack(Items.DIAMOND, 5));
        boolean open = block == SomniumBlocks.WARDROBE ? helper.getLevel().getBlockState(pos.above()).getValue(WardrobeBlock.OPEN) == WardrobeBlock.WIDE : helper.getLevel().getBlockState(pos).getValue(BedsideTableBlock.OPEN);
        player.closeContainer();
        boolean shut = block == SomniumBlocks.WARDROBE ? helper.getLevel().getBlockState(pos).getValue(WardrobeBlock.OPEN) == 0 : !helper.getLevel().getBlockState(pos).getValue(BedsideTableBlock.OPEN);
        reload(helper);
        boolean kept = ((Container) helper.getLevel().getBlockEntity(pos)).getItem(size - 1).getCount() == 5;
        player.gameMode.destroyBlock(block == SomniumBlocks.WARDROBE ? pos.above() : pos);
        TestPlayers.leave(player);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(open && shut && kept, "abriu " + open + ", fechou " + shut + ", guardou " + kept);
            helper.assertTrue(dropped(helper, Items.DIAMOND) == 5 && dropped(helper, block.asItem()) == 1, "soltou " + dropped(helper, Items.DIAMOND) + " diamantes e " + dropped(helper, block.asItem()) + " móveis");
            helper.assertTrue(helper.getLevel().getBlockState(pos).isAir() && helper.getLevel().getBlockState(pos.above()).isAir(), "sobrou metade");
            helper.succeed();
        });
    }

    @GameTest
    public void guardaRoupa(GameTestHelper helper) { stores(helper, SomniumBlocks.WARDROBE, 27); }

    @GameTest
    public void criadoMudo(GameTestHelper helper) { stores(helper, SomniumBlocks.BEDSIDE_TABLE, 9); }

    /** Um toque troca a imagem, a sexta volta à primeira, e ele cai com a parede. */
    @GameTest
    public void quadro(GameTestHelper helper) {
        helper.setBlock(AT.north(), Blocks.STONE);
        helper.setBlock(AT, SomniumBlocks.PICTURE_FRAME.defaultBlockState().setValue(PictureFrameBlock.FACING, Direction.SOUTH));
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 6.5));
        for (int i = 1; i <= 6; i++) {
            use(helper, player, AT);
            helper.assertBlockProperty(AT, PictureFrameBlock.IMAGE, i % 6);
        }
        TestPlayers.leave(player);
        helper.setBlock(AT.north(), Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(dropped(helper, SomniumBlocks.PICTURE_FRAME.asItem()) == 1, "não caiu com a parede");
            helper.succeed();
        });
    }

    /** Sem disco, o tema da casa. Com o do mod, a melodia dele; os do jogo não entram. */
    @GameTest
    public void caixinhaDeMusica(GameTestHelper helper) {
        var player = place(helper, SomniumBlocks.SMALL_MUSIC_BOX);
        var box = (SmallMusicBoxBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(AT));
        use(helper, player, AT);
        helper.assertTrue(box.songs().isPlaying(), "não tocou o tema");
        use(helper, player, AT);
        helper.assertTrue(!box.songs().isPlaying(), "não parou");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSIC_DISC_CAT));
        use(helper, player, AT);
        helper.assertTrue(player.getMainHandItem().is(Items.MUSIC_DISC_CAT) && box.disc().isEmpty(), "aceitou um disco do jogo");
        box.songs().stop(helper.getLevel(), box.getBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.MUSIC_DISC_INSOMNIA));
        use(helper, player, AT);
        helper.assertTrue(player.getMainHandItem().isEmpty() && box.songs().isPlaying() && box.songs().getSong().description().equals(net.minecraft.network.chat.Component.translatable("jukebox_song.somnium_insomnia_plane.insomnia_box")), "não tocou o disco do mod");
        reload(helper);
        BlockPos pos = helper.absolutePos(AT);
        helper.assertTrue(((SmallMusicBoxBlockEntity) helper.getLevel().getBlockEntity(pos)).disc().is(SomniumItems.MUSIC_DISC_INSOMNIA), "perdeu o disco");
        player.gameMode.destroyBlock(pos);
        TestPlayers.leave(player);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(dropped(helper, SomniumItems.MUSIC_DISC_INSOMNIA) == 1 && dropped(helper, SomniumBlocks.SMALL_MUSIC_BOX.asItem()) == 1, "não soltou o disco e a caixinha");
            helper.succeed();
        });
    }

    private static FurnitureBlockEntity restless(GameTestHelper helper, boolean guest) {
        helper.setBlock(AT.below(), Blocks.STONE);
        helper.setBlock(AT, SomniumBlocks.WARDROBE.defaultBlockState().setValue(WardrobeBlock.FACING, Direction.SOUTH));
        helper.setBlock(AT.above(), SomniumBlocks.WARDROBE.defaultBlockState().setValue(WardrobeBlock.FACING, Direction.SOUTH).setValue(WardrobeBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        var wardrobe = (FurnitureBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(AT));
        wardrobe.disturb(guest);
        helper.onEachTick(() -> NightmareArena.settleLight(helper.getLevel(), helper.absolutePos(AT)));
        return wardrobe;
    }

    private static int open(GameTestHelper helper) { return helper.getLevel().getBlockState(helper.absolutePos(AT)).getValue(WardrobeBlock.OPEN); }

    private static int crawlers(GameTestHelper helper) { return helper.getLevel().getEntities(SomniumEntities.CRAWLING_PHANTOM, new AABB(helper.absolutePos(AT)).inflate(12), entity -> true).size(); }

    /** No escuro as portas se abrem, com luz param onde estão, e no escuro de novo continuam até soltar um só Rastejante. */
    @GameTest(maxTicks = 700)
    public void armarioInquieto(GameTestHelper helper) {
        restless(helper, true);
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 7.5));
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        int[] frozen = {0};
        helper.runAfterDelay(FurnitureBlockEntity.CREAK_TICKS + 5, () -> {
            frozen[0] = open(helper);
            helper.setBlock(AT.south(), Blocks.GLOWSTONE);
        });
        helper.runAfterDelay(FurnitureBlockEntity.CREAK_TICKS + 155, () -> {
            helper.assertTrue(frozen[0] == 1 && open(helper) == 1 && crawlers(helper) == 0, "com luz: de " + frozen[0] + " foi a " + open(helper));
            helper.setBlock(AT.south(), Blocks.AIR);
        });
        helper.runAfterDelay(FurnitureBlockEntity.CREAK_TICKS + 265, () -> helper.assertTrue(crawlers(helper) == 1, "soltou " + crawlers(helper)));
        helper.runAfterDelay(660, () -> {
            int all = crawlers(helper);
            helper.getLevel().getEntities(SomniumEntities.CRAWLING_PHANTOM, new AABB(helper.absolutePos(AT)).inflate(12), entity -> true).forEach(net.minecraft.world.entity.Entity::discard);
            TestPlayers.leave(player);
            helper.assertTrue(all == 1, "soltou outro na segunda vez: " + all);
            helper.succeed();
        });
    }

    /** O que um jogador faz e põe em casa não se abre sozinho. */
    @GameTest(maxTicks = 200)
    public void armarioDoJogadorFicaQuieto(GameTestHelper helper) {
        var player = place(helper, SomniumBlocks.WARDROBE);
        helper.runAfterDelay(150, () -> {
            TestPlayers.leave(player);
            helper.assertTrue(open(helper) == 0, "abriu sozinho");
            helper.succeed();
        });
    }

    /** Um funil enche o guarda-roupa por cima, e outro o esvazia por baixo. */
    @GameTest(maxTicks = 200)
    public void funisNoGuardaRoupa(GameTestHelper helper) {
        TestPlayers.leave(place(helper, SomniumBlocks.WARDROBE));
        helper.setBlock(AT.above(2), Blocks.HOPPER);
        ((Container) helper.getLevel().getBlockEntity(helper.absolutePos(AT.above(2)))).setItem(0, new ItemStack(Items.DIAMOND, 5));
        helper.runAfterDelay(60, () -> {
            int inside = ((Container) helper.getLevel().getBlockEntity(helper.absolutePos(AT))).countItem(Items.DIAMOND);
            helper.setBlock(AT.below(), Blocks.HOPPER);
            helper.runAfterDelay(60, () -> {
                int below = ((Container) helper.getLevel().getBlockEntity(helper.absolutePos(AT.below()))).countItem(Items.DIAMOND);
                helper.assertTrue(inside == 5 && below == 5, "entraram " + inside + ", saíram " + below);
                helper.succeed();
            });
        });
    }
}
