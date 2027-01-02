package dev.somnium.test;

import net.minecraft.core.component.DataComponents;
import java.util.List;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class WoodGameTest {
    private static final BlockPos POS = new BlockPos(3, 2, 3);

    static void craft(GameTestHelper helper, int width, int height, List<ItemStack> input, ItemLike result, int count) {
        var level = helper.getLevel();
        var grid = CraftingInput.of(width, height, input);
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level);
        helper.assertTrue(recipe.isPresent(), "nenhuma receita para " + result.asItem());
        ItemStack made = recipe.get().value().assemble(grid);
        helper.assertTrue(made.is(result.asItem()) && made.getCount() == count, "produziu " + made);
    }

    static void useOn(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    static int dropped(GameTestHelper helper, BlockPos relative, ItemLike item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(relative)).inflate(4)).stream()
            .map(ItemEntity::getItem).filter(s -> s.is(item.asItem())).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest
    public void gravetosETabuas(GameTestHelper helper) {
        ItemStack plank = new ItemStack(SomniumBlocks.DREAM_PLANKS);
        craft(helper, 1, 2, List.of(plank, plank), Items.STICK, 4);
        craft(helper, 1, 1, List.of(new ItemStack(SomniumBlocks.DREAM_LOG)), SomniumBlocks.DREAM_PLANKS, 4);
        craft(helper, 1, 1, List.of(new ItemStack(SomniumBlocks.STRIPPED_DREAM_WOOD)), SomniumBlocks.DREAM_PLANKS, 4);
        helper.succeed();
    }

    @GameTest
    public void descascar(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        var log = SomniumBlocks.DREAM_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        helper.setBlock(POS, log);
        useOn(helper, player, POS);
        helper.assertTrue(helper.getBlockState(POS) == log, "mão vazia descascou");
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        useOn(helper, player, POS);
        TestPlayers.leave(player);
        var after = helper.getBlockState(POS);
        helper.assertTrue(after.is(SomniumBlocks.STRIPPED_DREAM_LOG) && after.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "ficou " + after);
        helper.assertTrue(axe.getDamageValue() == 1, "desgaste " + axe.getDamageValue());
        helper.succeed();
    }

    @GameTest(maxTicks = 60)
    public void folhasSomem(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(new BlockPos(0, 3, 3), SomniumBlocks.DREAM_LOG);
        for (int x = 1; x <= 7; x++) helper.setBlock(new BlockPos(x, 3, 3), SomniumBlocks.DREAM_LEAVES);
        helper.runAfterDelay(20, () -> {
            for (int x = 6; x <= 7; x++) {
                BlockPos pos = helper.absolutePos(new BlockPos(x, 3, 3));
                level.getBlockState(pos).randomTick(level, pos, level.getRandom());
            }
            helper.assertBlockPresent(SomniumBlocks.DREAM_LEAVES, new BlockPos(6, 3, 3));
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 3, 3)).getValue(LeavesBlock.DISTANCE) == 6, "distância errada");
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(7, 3, 3));
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void tabuasDeixamALuzPassar(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 5, 6, 5)) helper.setBlock(pos, Blocks.STONE);
        helper.setBlock(new BlockPos(3, 3, 3), Blocks.AIR);
        helper.setBlock(new BlockPos(3, 4, 3), SomniumBlocks.DREAM_PLANKS);
        helper.setBlock(new BlockPos(3, 5, 3), Blocks.GLOWSTONE);
        // A luz é calculada fora do tick, então o prazo é folgado; o valor não.
        helper.succeedWhen(() -> {
            int light = helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(new BlockPos(3, 3, 3)));
            helper.assertTrue(light == 13, "luz sob a tábua: " + light);
        });
    }

    private static void creativeBreak(GameTestHelper helper, BlockPos broken) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 6, 1, 6)) helper.setBlock(pos, Blocks.STONE);
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumBlocks.NIGHTMARE_BED));
        useOn(helper, player, new BlockPos(3, 1, 3));
        helper.assertBlockPresent(SomniumBlocks.NIGHTMARE_BED, new BlockPos(3, 2, 4));
        player.setGameMode(GameType.CREATIVE);
        player.gameMode.destroyBlock(helper.absolutePos(broken));
        TestPlayers.leave(player);
        helper.runAfterDelay(3, () -> {
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 4));
            helper.assertTrue(dropped(helper, POS, SomniumBlocks.NIGHTMARE_BED) == 0, "dropou no Criativo");
            helper.succeed();
        });
    }

    @GameTest
    public void camaQuebradaNoCriativoPeloPe(GameTestHelper helper) { creativeBreak(helper, new BlockPos(3, 2, 3)); }

    @GameTest
    public void camaQuebradaNoCriativoPelaCabeceira(GameTestHelper helper) { creativeBreak(helper, new BlockPos(3, 2, 4)); }

    @GameTest(maxTicks = 40)
    public void receitaDaCamaAparece(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> key = ResourceKey.create(Registries.RECIPE, Somnium.id("nightmare_bed"));
        helper.assertFalse(player.getRecipeBook().contains(key), "já conhecia a receita");
        player.getInventory().add(new ItemStack(SomniumBlocks.DREAM_WOOL));
        helper.runAfterDelay(5, () -> {
            boolean known = player.getRecipeBook().contains(key);
            TestPlayers.leave(player);
            helper.assertTrue(known, "a receita não apareceu");
            helper.succeed();
        });
    }

    @GameTest
    public void todaReceitaAparece(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var unlocked = new java.util.HashSet<ResourceKey<?>>();
        for (var advancement : server.getAdvancements().getAllAdvancements()) unlocked.addAll(advancement.value().rewards().recipes());
        var missing = server.getRecipeManager().getRecipes().stream().map(recipe -> recipe.id())
            .filter(id -> id.identifier().getNamespace().equals(Somnium.MOD_ID) && !unlocked.contains(id)).map(id -> id.identifier().getPath()).toList();
        helper.assertTrue(missing.isEmpty(), "nunca aparecem no livro: " + missing);
        helper.succeed();
    }

    /** Queima na fornalha e vira adubo igual ao equivalente de carvalho. */
    @GameTest
    public void combustivelEAdubo(GameTestHelper helper) {
        var same = new java.util.LinkedHashMap<Block, Block>();
        same.put(SomniumBlocks.DREAM_PLANKS, Blocks.OAK_PLANKS);
        same.put(SomniumBlocks.DREAM_LOG, Blocks.OAK_LOG);
        same.put(SomniumBlocks.STRIPPED_DREAM_LOG, Blocks.STRIPPED_OAK_LOG);
        same.put(SomniumBlocks.DREAM_WOOD, Blocks.OAK_WOOD);
        same.put(SomniumBlocks.STRIPPED_DREAM_WOOD, Blocks.STRIPPED_OAK_WOOD);
        same.put(SomniumBlocks.DREAM_STAIRS, Blocks.OAK_STAIRS);
        same.put(SomniumBlocks.DREAM_SLAB, Blocks.OAK_SLAB);
        same.put(SomniumBlocks.DREAM_FENCE, Blocks.OAK_FENCE);
        same.put(SomniumBlocks.DREAM_FENCE_GATE, Blocks.OAK_FENCE_GATE);
        same.put(SomniumBlocks.DREAM_DOOR, Blocks.OAK_DOOR);
        same.put(SomniumBlocks.DREAM_TRAPDOOR, Blocks.OAK_TRAPDOOR);
        same.put(SomniumBlocks.DREAM_BUTTON, Blocks.OAK_BUTTON);
        same.put(SomniumBlocks.DREAM_PRESSURE_PLATE, Blocks.OAK_PRESSURE_PLATE);
        same.put(SomniumBlocks.DREAM_LEAVES, Blocks.OAK_LEAVES);
        same.put(SomniumBlocks.DREAM_SAPLING, Blocks.OAK_SAPLING);
        same.put(SomniumBlocks.PARALYSIS_LOG, Blocks.OAK_LOG);
        same.put(SomniumBlocks.PARALYSIS_WOOD, Blocks.OAK_WOOD);
        same.put(SomniumBlocks.PARALYSIS_PLANKS, Blocks.OAK_PLANKS);
        same.put(SomniumBlocks.PARALYSIS_STAIRS, Blocks.OAK_STAIRS);
        same.put(SomniumBlocks.PARALYSIS_SLAB, Blocks.OAK_SLAB);
        same.put(SomniumBlocks.PARALYSIS_FENCE, Blocks.OAK_FENCE);
        same.put(SomniumBlocks.DREAM_WOOL, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE));
        same.put(SomniumBlocks.SPECTRAL_LAVENDER, Blocks.DANDELION);
        same.put(SomniumBlocks.GIANT_SPECTRAL_LAVENDER, Blocks.SUNFLOWER);
        var wrong = new java.util.ArrayList<String>();
        same.forEach((ours, vanilla) -> {
            for (var type : List.of(DataComponents.COOKING_FUEL, DataComponents.COMPOSTABLE))
                if (!java.util.Objects.equals(new ItemStack(ours).get(type), new ItemStack(vanilla).get(type))) wrong.add(ours + " " + type);
        });
        helper.assertTrue(wrong.isEmpty(), "diferente do carvalho: " + wrong);
        helper.succeed();
    }

    /** Todo bloco do mod com item precisa de nome nos dois idiomas, modelo, e loot (se não for indestrutível). */
    @GameTest
    public void blocosCompletos(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
        var missing = new java.util.ArrayList<String>();
        for (Block block : registry) {
            var id = registry.getKey(block);
            if (!id.getNamespace().equals(Somnium.MOD_ID)) continue;
            for (String path : List.of("assets/somnium_insomnia_plane/blockstates/" + id.getPath() + ".json"))
                if (Somnium.class.getClassLoader().getResource(path) == null) missing.add(path);
            for (String lang : List.of("pt_br", "en_us")) if (!lang(lang).contains("\"block.somnium_insomnia_plane." + id.getPath() + "\"")) missing.add(lang + ":" + id.getPath());
            if (block.asItem() != Items.AIR) for (String path : List.of("assets/somnium_insomnia_plane/items/" + id.getPath() + ".json", "data/somnium_insomnia_plane/loot_table/blocks/" + id.getPath() + ".json"))
                if (Somnium.class.getClassLoader().getResource(path) == null) missing.add(path);
        }
        helper.assertTrue(missing.isEmpty(), "falta " + missing);
        helper.succeed();
    }

    private static String lang(String name) {
        try (var in = Somnium.class.getClassLoader().getResourceAsStream("assets/somnium_insomnia_plane/lang/" + name + ".json")) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
}
