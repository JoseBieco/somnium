package dev.somnium.test;

import java.util.List;

import dev.somnium.entity.MistRam;
import dev.somnium.entity.SleeplessRam;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.Somnium;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SleeplessRamGameTest {
    /** Parado: aqui só importa quando ele se revela e ataca, não por onde passeia. */
    private static SleeplessRam still(NightmareArena arena, double x, double z) {
        SleeplessRam ram = arena.spawn(SomniumEntities.SLEEPLESS_RAM, x, 1, z);
        ram.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        return ram;
    }

    @GameTest
    public void atributos(GameTestHelper helper) {
        var ram = SomniumEntities.SLEEPLESS_RAM.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        helper.assertTrue(ram.getMaxHealth() == 16 && ram.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6, "atributos");
        helper.assertTrue(ram.getBbWidth() == SomniumEntities.MIST_RAM.getWidth() && ram.getBbHeight() == SomniumEntities.MIST_RAM.getHeight(), "tamanho diferente do comum");
        helper.succeed();
    }

    @GameTest(maxTicks = 40)
    public void saque(GameTestHelper helper) {
        AbyssalPhantomGameTest.loot(helper, 240, SomniumEntities.SLEEPLESS_RAM, SomniumBlocks.DREAM_WOOL.asItem(), 100, (min, max) -> min == 1 && max >= 3 && max <= 6);
    }

    /** O comum pisca; o Insone, sobre Grama Onírica, não come. */
    @GameTest(maxTicks = 650)
    public void oQueOsDiferencia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 241);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-20, 0, -20), arena.floor().offset(20, 0, 20))) arena.level().setBlock(pos, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState(), 2);
        MistRam[] common = {arena.spawn(SomniumEntities.MIST_RAM, 0, 1, 0), arena.spawn(SomniumEntities.MIST_RAM, 3, 1, 0)};
        for (MistRam ram : common) ram.setNoAi(true);
        for (int i = 0; i < 6; i++) arena.spawn(SomniumEntities.SLEEPLESS_RAM, -6 + i * 2, 1, 6);
        int[] tick = {0}, blinks = {0, 0};
        helper.onEachTick(() -> {
            for (int i = 0; i < 2; i++) if (common[i].isBlinking()) blinks[i]++;
            if (++tick[0] < 600) return;
            int eaten = 0;
            for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-20, 0, -20), arena.floor().offset(20, 0, 20))) if (!arena.level().getBlockState(pos).is(SomniumBlocks.DREAM_GRASS_BLOCK)) eaten++;
            arena.close();
            for (int count : blinks) helper.assertTrue(count >= 4 && count <= 60, "piscou por " + count + " ticks de 600");
            helper.assertTrue(eaten == 0, "comeu " + eaten);
            helper.succeed();
        });
    }

    private static void reveals(GameTestHelper helper, int slot, double distance, boolean reveals) {
        var arena = NightmareArena.open(helper, slot);
        var ram = still(arena, 0, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] == 10) {
                player[0] = arena.player(helper, 0, 0);
                player[0].setPos(ram.position().add(distance, 0, 0));
            }
            if (tick[0] < 30) return;
            boolean revealed = ram.isRevealed();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(revealed == reveals, (reveals ? "não se revelou a " : "se revelou a ") + distance);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 60) public void revelaDePerto(GameTestHelper helper) { reveals(helper, 242, 3, true); }
    @GameTest(maxTicks = 60) public void quietoDeLonge(GameTestHelper helper) { reveals(helper, 243, 4, false); }

    @GameTest(maxTicks = 60)
    public void tesoura(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 244);
        helper.runAfterDelay(10, () -> {
            var ram = still(arena, 0, 0);
            var player = arena.player(helper, 4, 0);
            ItemStack shears = new ItemStack(Items.SHEARS);
            player.setItemInHand(InteractionHand.MAIN_HAND, shears);
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(OreGear.LUNARITE.boots));
            ram.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            boolean calm = !ram.isRevealed();
            player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            ram.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            boolean revealed = ram.isRevealed();
            int wool = arena.level().getEntitiesOfClass(ItemEntity.class, new AABB(arena.floor()).inflate(10)).size();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(calm, "em trégua, a tesoura o revelou");
            helper.assertTrue(revealed, "a tesoura não o revelou");
            helper.assertTrue(wool == 0 && shears.getDamageValue() == 0, "deu lã ou gastou a tesoura");
            helper.succeed();
        });
    }

    /** Nada nos 20 ticks do aviso; depois corre até ele, tira 6 e descansa. */
    @GameTest(maxTicks = 160)
    public void avisaInvesteEPara(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 245);
        var ram = still(arena, 0, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0}, revealed = {0}, hit = {0};
        Vec3[] stop = {null};
        float[] health = {0};
        double[] moved = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            if (tick[0] == 10) player[0] = arena.player(helper, 2.8, 0);
            if (tick[0] <= 10) return;
            if (revealed[0] == 0 && ram.isRevealed()) {
                revealed[0] = tick[0];
                player[0].setPos(arena.at(7, 1, 0));
            }
            if (hit[0] == 0 && player[0].getHealth() < 20) {
                hit[0] = tick[0];
                health[0] = player[0].getHealth();
            }
            if (hit[0] == 0) return;
            // Um instante para assentar; daí até o próximo aviso acabar, não anda.
            if (tick[0] == hit[0] + 3) stop[0] = ram.position();
            if (stop[0] != null) moved[0] = Math.max(moved[0], ram.position().distanceTo(stop[0]));
            if (tick[0] < hit[0] + 38) return;
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(hit[0] - revealed[0] > 20 && hit[0] - revealed[0] < 45, "acertou " + (hit[0] - revealed[0]) + " ticks depois de se revelar");
            helper.assertTrue(health[0] == 14, "vida " + health[0]);
            helper.assertTrue(moved[0] < 0.3, "andou " + moved[0] + " no descanso");
            helper.succeed();
        });
    }

    /** Quem está do outro lado de um vão não o faz cair. */
    @GameTest(maxTicks = 260)
    public void paraNaBorda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 246);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(3, 0, -20), arena.floor().offset(6, 0, 20))) arena.level().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        var ram = still(arena, 0, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        double[] farthest = {0};
        helper.onEachTick(() -> {
            if (++tick[0] == 10) {
                player[0] = arena.player(helper, 8, 0);
                player[0].setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                ram.interact(player[0], InteractionHand.MAIN_HAND, Vec3.ZERO);
            }
            farthest[0] = Math.max(farthest[0], ram.getX() - arena.at(0, 0, 0).x);
            if (tick[0] < 240) return;
            double y = ram.getY();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(y >= 200, "caiu, y " + y);
            helper.assertTrue(farthest[0] > 0.8, "nem investiu");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 160)
    public void emTregua(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 247);
        var ram = still(arena, 0, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] == 10) {
                player[0] = arena.player(helper, 1, 0);
                player[0].setItemSlot(EquipmentSlot.HEAD, new ItemStack(OreGear.LUNARITE.helmet));
            }
            if (tick[0] < 120) return;
            boolean revealed = ram.isRevealed();
            float health = player[0].getHealth();
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(!revealed && health == 20, "não respeitou a trégua");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 160)
    public void vestirNoAviso(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 248);
        var ram = still(arena, 0, 0);
        ServerPlayer[] player = {null};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (++tick[0] == 10) player[0] = arena.player(helper, 2.8, 0);
            if (tick[0] == 22) {
                helper.assertTrue(ram.isRevealed(), "não se revelou");
                player[0].setItemSlot(EquipmentSlot.HEAD, new ItemStack(OreGear.LUNARITE.helmet));
            }
            if (tick[0] < 120) return;
            float health = player[0].getHealth();
            double moved = ram.position().distanceTo(arena.at(0, 1, 0));
            TestPlayers.leave(player[0]);
            arena.close();
            helper.assertTrue(health == 20 && moved < 0.5, "investiu contra quem vestiu a peça, andou " + moved);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 60)
    public void salvaRevelado(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 249);
        helper.runAfterDelay(10, () -> {
            var level = arena.level();
            var ram = still(arena, 0, 0);
            var player = arena.player(helper, 6, 0);
            player.attack(ram);
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            ram.saveWithoutId(out);
            var loaded = SomniumEntities.SLEEPLESS_RAM.create(level, EntitySpawnReason.LOAD);
            boolean before = loaded.isRevealed();
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(!before && loaded.isRevealed(), "voltou disfarçado");
            helper.succeed();
        });
    }

    /** Quantos de 400 rebanhos nascidos a esta distância do centro trazem um Insone. */
    private static int herds(GameTestHelper helper, int distance, Difficulty difficulty, EntitySpawnReason reason) {
        var level = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        var at = new BlockPos(-distance, 210, 0);
        level.setChunkForced(at.getX() >> 4, 0, true);
        level.getChunk(at);
        var where = new AABB(at).inflate(4);
        int found = 0;
        for (int i = 0; i < 400; i++) {
            var first = SomniumEntities.MIST_RAM.create(level, EntitySpawnReason.CHUNK_GENERATION);
            var second = SomniumEntities.MIST_RAM.create(level, EntitySpawnReason.CHUNK_GENERATION);
            first.snapTo(Vec3.atBottomCenterOf(at), 0, 0);
            second.snapTo(Vec3.atBottomCenterOf(at), 0, 0);
            var instance = new DifficultyInstance(difficulty, 0, 0, 0);
            var group = first.finalizeSpawn(level, instance, reason, null);
            second.finalizeSpawn(level, instance, reason, group);
            List<SleeplessRam> impostors = level.getEntitiesOfClass(SleeplessRam.class, where);
            helper.assertTrue(impostors.size() <= 1, impostors.size() + " no mesmo rebanho");
            for (SleeplessRam ram : impostors) {
                helper.assertTrue(ram.isPersistenceRequired(), "sumiria longe do jogador");
                ram.discard();
                found++;
            }
        }
        level.setChunkForced(at.getX() >> 4, 0, false);
        return found;
    }

    @GameTest(maxTicks = 100)
    public void rebanho(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(Somnium.INSOMNIA_PLANE);
        for (int distance : new int[] {150, 300}) level.setChunkForced(-distance >> 4, 0, true);
        NightmareArena.await(level, new BlockPos(-150, 210, 0), new BlockPos(-300, 210, 0));
        var born = EntitySpawnReason.CHUNK_GENERATION;
        int far = herds(helper, 300, Difficulty.NORMAL, born), near = herds(helper, 150, Difficulty.NORMAL, born), peaceful = herds(helper, 300, Difficulty.PEACEFUL, born), later = herds(helper, 300, Difficulty.NORMAL, EntitySpawnReason.NATURAL);
        var rules = level.getGameRules();
        rules.set(GameRules.SPAWN_MONSTERS, false, level.getServer());
        int off = herds(helper, 300, Difficulty.NORMAL, born);
        rules.set(GameRules.SPAWN_MONSTERS, true, level.getServer());
        helper.assertTrue(far >= 165 && far <= 235, far + " de 400 rebanhos");
        helper.assertTrue(near == 0, near + " a 150 blocos do centro");
        helper.assertTrue(peaceful == 0, peaceful + " no Pacífico");
        helper.assertTrue(later == 0 && off == 0, later + " em área já gerada, " + off + " com spawn_monsters desligado");
        helper.succeed();
    }
}
