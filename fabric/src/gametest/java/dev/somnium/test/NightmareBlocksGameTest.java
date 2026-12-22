package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class NightmareBlocksGameTest {
    private static final BlockPos POS = new BlockPos(3, 2, 3);

    /** Jogador em pé sobre o bloco. O teste chama doTick: a conexão falsa não faz isso. */
    static ServerPlayer standOn(GameTestHelper helper, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 6, 1, 6)) helper.setBlock(pos, block);
        return TestPlayers.join(helper, new Vec3(3.5, 2, 3.5));
    }

    @GameTest
    public void parado(GameTestHelper helper) {
        var player = standOn(helper, SomniumBlocks.INSOMNIA_STONE);
        for (int i = 0; i < 59; i++) player.doTick();
        boolean early = player.hasEffect(MobEffects.SLOWNESS);
        player.doTick();
        var effect = player.getEffect(MobEffects.SLOWNESS);
        TestPlayers.leave(player);
        helper.assertFalse(early, "lento antes de 60 ticks");
        helper.assertTrue(effect != null && effect.getAmplifier() == 0 && effect.getDuration() == 60, "efeito " + effect);
        helper.succeed();
    }

    @GameTest
    public void tijoloSeguro(GameTestHelper helper) {
        for (Block block : new Block[] {SomniumBlocks.INSOMNIA_BRICKS, SomniumBlocks.POLISHED_INSOMNIA_STONE}) {
            var player = standOn(helper, block);
            for (int i = 0; i < 80; i++) player.doTick();
            boolean slow = player.hasEffect(MobEffects.SLOWNESS);
            TestPlayers.leave(player);
            helper.assertFalse(slow, "lento em " + block);
        }
        helper.succeed();
    }

    @GameTest
    public void andando(GameTestHelper helper) {
        var player = standOn(helper, SomniumBlocks.INSOMNIA_STONE);
        for (int i = 1; i <= 120; i++) {
            if (i % 30 == 0) player.setPos(player.getX() + 0.11, player.getY(), player.getZ());
            player.doTick();
        }
        boolean slow = player.hasEffect(MobEffects.SLOWNESS);
        TestPlayers.leave(player);
        helper.assertFalse(slow, "lento andando");
        helper.succeed();
    }

    private static int mine(GameTestHelper helper, ServerPlayer player, Block block, ItemStack tool) {
        var area = new AABB(helper.absolutePos(POS)).inflate(4);
        helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area).forEach(e -> e.discard());
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area).forEach(e -> e.discard());
        helper.setBlock(POS, block);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.gameMode.destroyBlock(helper.absolutePos(POS));
        return helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, area).stream().mapToInt(ExperienceOrb::getValue).sum();
    }

    @GameTest
    public void minerio(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        int xp = mine(helper, player, SomniumBlocks.WAKEFULNESS_ORE, new ItemStack(Items.STONE_PICKAXE));
        int stone = WoodGameTest.dropped(helper, POS, SomniumItems.WAKEFULNESS_CRYSTAL);
        int ironXp = mine(helper, player, SomniumBlocks.WAKEFULNESS_ORE, new ItemStack(Items.IRON_PICKAXE));
        int iron = WoodGameTest.dropped(helper, POS, SomniumItems.WAKEFULNESS_CRYSTAL);
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        mine(helper, player, SomniumBlocks.WAKEFULNESS_ORE, silk);
        int block = WoodGameTest.dropped(helper, POS, SomniumBlocks.WAKEFULNESS_ORE);
        TestPlayers.leave(player);
        helper.assertTrue(stone == 0 && xp == 0, "pedra: " + stone + " cristais, " + xp + " de XP");
        helper.assertTrue(iron == 1 && ironXp >= 3 && ironXp <= 7, "ferro: " + iron + " cristais, " + ironXp + " de XP");
        helper.assertTrue(block == 1, "Toque Suave: " + block);
        helper.succeed();
    }

    @GameTest
    public void teia(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(3.5, 2, 1.5));
        player.setOnGround(true);
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(POS);
        var results = new ArrayList<String>();
        for (var tool : List.of(Items.IRON_SWORD, Items.SHEARS, Items.AIR)) {
            mine(helper, player, SomniumBlocks.SPECTRAL_COBWEB, new ItemStack(tool));
            results.add(WoodGameTest.dropped(helper, POS, Items.STRING) + "/" + WoodGameTest.dropped(helper, POS, SomniumBlocks.SPECTRAL_COBWEB));
            if (tool != Items.AIR) {
                float ours = SomniumBlocks.SPECTRAL_COBWEB.defaultBlockState().getDestroyProgress(player, level, pos);
                float vanilla = Blocks.COBWEB.defaultBlockState().getDestroyProgress(player, level, pos);
                helper.assertTrue(Math.abs(ours - vanilla) < 1e-5, tool + ": progresso " + ours + ", teia comum " + vanilla);
            }
        }
        TestPlayers.leave(player);
        helper.assertTrue(results.equals(List.of("1/0", "0/1", "0/0")), "barbante/teia com espada, tesoura e mão: " + results);
        helper.succeed();
    }

    /** Chunks perto de {@code x} em que centro e cantos são todos do bioma pedido. */
    static List<ChunkPos> chunks(ServerLevel plane, int count, int x, Predicate<String> biome) {
        return chunksWhere(plane, count, x, names -> names.stream().allMatch(biome));
    }

    static List<ChunkPos> chunksWhere(ServerLevel plane, int count, int x, Predicate<List<String>> wanted) {
        var source = plane.getChunkSource();
        var biomes = source.getGenerator().getBiomeSource().createUncachedResolver(source.randomState());
        var found = new ArrayList<ChunkPos>();
        for (int r = 0; r < 60; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            var chunk = new ChunkPos((x >> 4) + dx, dz);
            var names = new ArrayList<String>();
            for (int[] o : new int[][] {{8, 8}, {0, 0}, {15, 0}, {0, 15}, {15, 15}})
                names.add(biomes.getNoiseBiome((chunk.x() * 16 + o[0]) >> 2, 25, (chunk.z() * 16 + o[1]) >> 2).unwrapKey().orElseThrow().identifier().getPath());
            if (wanted.test(names)) found.add(chunk);
            if (found.size() == count) return found;
        }
        throw new AssertionError("só " + found.size() + " chunks");
    }

    static final Predicate<String> NIGHTMARE = b -> b.equals("paralysis_forest") || b.equals("broken_clock_abyss");

    static void each(ServerLevel plane, ChunkPos pos, Block block, Consumer<BlockPos> action) {
        var chunk = plane.getChunk(pos.x(), pos.z());
        for (int s = 0; s < chunk.getSectionsCount(); s++) {
            var section = chunk.getSection(s);
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(block))) continue;
            int y = chunk.getSectionYFromSectionIndex(s) * 16;
            for (int i = 0; i < 4096; i++) if (section.getBlockState(i & 15, i >> 8, i >> 4 & 15).is(block))
                action.accept(new BlockPos(pos.x() * 16 + (i & 15), y + (i >> 8), pos.z() * 16 + (i >> 4 & 15)));
        }
    }

    static int count(ServerLevel plane, List<ChunkPos> chunks, Block block) {
        int[] total = {0};
        for (var chunk : chunks) each(plane, chunk, block, pos -> total[0]++);
        return total[0];
    }

    @GameTest(maxTicks = 400)
    public void veios(GameTestHelper helper) {
        ServerLevel plane = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        long start = System.nanoTime();
        double mean = count(plane, chunks(plane, 200, 2000, NIGHTMARE), SomniumBlocks.WAKEFULNESS_ORE) / 200.0;
        int dream = count(plane, chunks(plane, 50, 300, NIGHTMARE.negate()), SomniumBlocks.WAKEFULNESS_ORE);
        System.out.printf("MINERIO por chunk=%.2f sonho=%d em %d ms%n", mean, dream, (System.nanoTime() - start) / 1_000_000);
        helper.assertTrue(mean >= 2 && mean <= 5, "média " + mean);
        helper.assertTrue(dream == 0, "no Sonho: " + dream);
        helper.succeed();
    }

    /** Fora desta tag, o jogo acha que não há chão: não gera minério nem escolhe a altura certa para nascer mob. */
    @GameTest
    public void solidosContamComoChao(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
        var missing = registry.stream().filter(b -> registry.getKey(b).getNamespace().equals(Somnium.MOD_ID))
            .filter(b -> !b.defaultBlockState().getCollisionShape(helper.getLevel(), BlockPos.ZERO).isEmpty())
            .filter(b -> !b.defaultBlockState().is(net.minecraft.tags.BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP)).map(b -> registry.getKey(b).getPath()).toList();
        helper.assertTrue(missing.isEmpty(), "fora da tag: " + missing);
        helper.succeed();
    }

    @GameTest
    public void receitas(GameTestHelper helper) {
        ItemStack stone = new ItemStack(SomniumBlocks.INSOMNIA_STONE), polished = new ItemStack(SomniumBlocks.POLISHED_INSOMNIA_STONE);
        WoodGameTest.craft(helper, 1, 1, List.of(new ItemStack(SomniumBlocks.PARALYSIS_LOG)), SomniumBlocks.PARALYSIS_PLANKS, 4);
        WoodGameTest.craft(helper, 2, 2, List.of(stone, stone, stone, stone), SomniumBlocks.POLISHED_INSOMNIA_STONE, 4);
        WoodGameTest.craft(helper, 2, 2, List.of(polished, polished, polished, polished), SomniumBlocks.INSOMNIA_BRICKS, 4);
        var level = helper.getLevel();
        var input = new SingleRecipeInput(stone);
        var cut = level.recipeAccess().getRecipes().stream().filter(r -> r.value().getType() == RecipeType.STONECUTTING)
            .map(r -> (net.minecraft.world.item.crafting.StonecutterRecipe) r.value()).filter(r -> r.matches(input, level)).map(r -> r.assemble(input).getItem()).toList();
        for (Block block : new Block[] {SomniumBlocks.POLISHED_INSOMNIA_STONE, SomniumBlocks.INSOMNIA_BRICKS, SomniumBlocks.INSOMNIA_BRICK_STAIRS,
            SomniumBlocks.INSOMNIA_BRICK_SLAB, SomniumBlocks.INSOMNIA_BRICK_WALL}) helper.assertTrue(cut.contains(block.asItem()), "cortador não faz " + block);
        helper.succeed();
    }
}
