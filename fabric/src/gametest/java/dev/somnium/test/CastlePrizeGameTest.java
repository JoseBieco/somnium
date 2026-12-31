package dev.somnium.test;

import java.util.List;

import dev.somnium.Somnium;
import dev.somnium.block.ParasolBlock;
import dev.somnium.block.SandPailBlock;
import dev.somnium.boss.sandman.CourtLayout;
import dev.somnium.boss.sandman.SandHubBlockEntity;
import dev.somnium.item.SandPouch;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os blocos do Castelo de Areia e o que João Pestana deixa. */
public class CastlePrizeGameTest {
    private static BlockPos pail(NightmareArena arena) {
        BlockPos pos = arena.floor().above().north(CourtLayout.PAIL);
        if (!arena.level().getBlockState(pos).is(SomniumBlocks.SAND_PAIL)) arena.level().setBlockAndUpdate(pos, SomniumBlocks.SAND_PAIL.defaultBlockState().setValue(SandPailBlock.FACING, Direction.SOUTH));
        return pos;
    }

    private static boolean isOpen(NightmareArena arena) { return arena.level().getBlockState(pail(arena)).getValue(SandPailBlock.OPEN); }

    private static String share(ServerPlayer player) {
        var bag = player.getInventory();
        int ingots = bag.countItem(BuiltInRegistries.ITEM.getValue(Somnium.id("lunarite_ingot"))), feathers = bag.countItem(SomniumItems.SLUMBER_FEATHER);
        return "" + bag.countItem(SomniumItems.SAND_POUCH) + bag.countItem(SomniumBlocks.PAINTED_PARASOL.asItem()) + bag.countItem(SomniumBlocks.SANDMAN_NIGHTCAP.asItem()) + bag.countItem(SomniumBlocks.SANDMAN_PLUSH.asItem())
            + (ingots >= 4 && ingots <= 8 && feathers >= 3 && feathers <= 6) + " ";
    }

    /** Cada um tira do baldinho a sua parte, uma vez só, mesmo com o mundo recarregado no meio; e ele se levanta depois do último. */
    @GameTest(maxTicks = 200)
    public void premioDeCadaUm(GameTestHelper helper) {
        var arena = SandmanGameTest.patio(helper, 770);
        var first = arena.player(helper, 0, 5);
        var second = arena.player(helper, 4, 5);
        var log = new StringBuilder();
        int[] xp = {0};
        pail(arena);
        WeaverGameTest.ticks(helper, now -> {
            first.setHealth(20);
            second.setHealth(20);
            SandmanGameTest.wake(arena, first, now);
            if (now == 25) {
                SandmanGameTest.use(arena, first, pail(arena));
                log.append(share(first)).append(isOpen(arena)).append(' ');
                SandmanGameTest.boss(arena).setHealth(1);
                SandmanGameTest.hit(arena, first, 10);
                xp[0] = TestOrbs.sum(arena.level().getEntitiesOfClass(ExperienceOrb.class, new AABB(arena.floor()).inflate(30)));
            }
            if (now == 30) {
                log.append(isOpen(arena)).append(' ');
                SandmanGameTest.use(arena, first, pail(arena));
                SandmanGameTest.use(arena, first, pail(arena));
                log.append(share(first));
                var hub = SandmanGameTest.hub(arena);
                var state = hub.getBlockState();
                var saved = hub.saveCustomOnly(arena.level().registryAccess());
                hub.boss().discard();
                arena.level().removeBlock(hub.getBlockPos(), false);
                arena.level().setBlockAndUpdate(hub.getBlockPos(), state);
                SandmanGameTest.hub(arena).loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess(), saved));
            }
            if (now == 40) {
                log.append(isOpen(arena)).append(' ');
                SandmanGameTest.use(arena, second, pail(arena));
                log.append(share(second));
            }
            if (now != 45) return;
            log.append(isOpen(arena)).append(' ').append(AdvancementGameTest.has(first, "sweet_dreams")).append(AdvancementGameTest.has(second, "sweet_dreams")).append(' ')
                .append(dev.somnium.travel.SomniumSavedData.get(arena.level().getServer()).hasBeatenSandman(first.getUUID())).append(JournalGameTest.boss(first, "sandman"));
            SandmanGameTest.close(arena, first, second);
            helper.assertTrue(log.toString().equals("0000false false true 1111true true 1111true false truetrue true" + "lutou, STUDIED") && xp[0] == SandHubBlockEntity.FIRST_EXPERIENCE, log + ", XP " + xp[0]);
            helper.succeed();
        });
    }

    /** Com 3 grãos não vale; com 4, sim. */
    @GameTest(maxTicks = 80)
    public void laveEsseRosto(GameTestHelper helper) {
        var arena = SandmanGameTest.patio(helper, 771);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            SandmanGameTest.wake(arena, player, now);
            if (now != 25) return;
            for (int i = 0; i < 2; i++) {
                player.setPos(arena.at(i == 0 ? -8 : 8, 2, -6.4));
                SandmanGameTest.grains(arena, player, 3 + i);
                SandmanGameTest.use(arena, player, SandmanGameTest.fountain(arena, i));
                log.append(AdvancementGameTest.has(player, "clear_sight")).append(' ');
            }
            SandmanGameTest.close(arena, player);
            helper.assertTrue(log.toString().equals("false true "), log.toString());
            helper.succeed();
        });
    }

    private static void throwSand(ServerPlayer player, ItemStack pouch, net.minecraft.world.entity.Entity target) {
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(pouch));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        pouch.use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    /** O monstro não anda nem bate enquanto dorme; o primeiro golpe acorda e dói o dobro. Longe demais, chefe e jogador não dormem, e nada se gasta. */
    @GameTest(maxTicks = 400)
    public void sacoDeAreia(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 772);
        var player = arena.player(helper, 0, 0);
        var other = arena.player(helper, 5, 0);
        var pouch = new ItemStack(SomniumItems.SAND_POUCH);
        player.setItemInHand(InteractionHand.MAIN_HAND, pouch);
        var husk = EntityTypes.HUSK.create(arena.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        husk.setPos(arena.at(0, 1, 10));
        husk.setPersistenceRequired();
        arena.level().addFreshEntity(husk);
        var log = new StringBuilder();
        Vec3[] bed = {null};
        float[] dealt = new float[2];
        WeaverGameTest.ticks(helper, now -> {
            player.setPos(arena.at(0, 1, 0));
            if (now < 5) husk.setPos(arena.at(0, 1, 10));
            if (now == 3) {
                throwSand(player, pouch, husk);
                log.append(pouch.getDamageValue());
                throwSand(player, pouch, other);
                log.append(pouch.getDamageValue()).append(' ');
            }
            if (now == 5) {
                husk.setPos(arena.at(0, 1, 2));
                throwSand(player, pouch, husk);
                log.append(pouch.getDamageValue()).append(player.getCooldowns().isOnCooldown(pouch)).append(' ');
                bed[0] = husk.position();
                player.setHealth(20);
            }
            if (now == 150) {
                log.append(husk.position().distanceTo(bed[0]) < 0.6).append(player.getHealth() == 20).append(' ');
                for (int i = 0; i < 2; i++) {
                    float before = husk.getHealth();
                    husk.damageCooldownTime = 0;
                    husk.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 3);
                    dealt[i] = before - husk.getHealth();
                }
                log.append(Math.abs(dealt[0] - 2 * dealt[1]) < 0.1).append(' ');
            }
            if (now == 230) log.append(husk.position().distanceTo(player.position()) < 1.9 && player.getHealth() < 20);
            if (now != 231) return;
            husk.discard();
            TestPlayers.leave(player);
            TestPlayers.leave(other);
            helper.assertTrue(log.toString().equals("00 1true truetrue true true"), log + ", golpes " + dealt[0] + " e " + dealt[1]);
            helper.succeed();
        });
    }

    /** Pavio aceso se apaga com o sono, slime dormindo não fere quem encosta, e bicho manso não é alvo. */
    @GameTest(maxTicks = 200)
    public void sacoSoEmMonstro(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 774);
        var player = arena.player(helper, 0, 0);
        var pouch = new ItemStack(SomniumItems.SAND_POUCH);
        player.setItemInHand(InteractionHand.MAIN_HAND, pouch);
        var reason = net.minecraft.world.entity.EntitySpawnReason.COMMAND;
        var cow = EntityTypes.COW.create(arena.level(), reason);
        var creeper = EntityTypes.CREEPER.create(arena.level(), reason);
        var slime = EntityTypes.SLIME.create(arena.level(), reason);
        slime.setSize(2, true);
        cow.setPos(arena.at(0, 1, 3));
        creeper.setPos(arena.at(3, 1, 0));
        slime.setPos(arena.at(-3, 1, 0));
        for (var mob : List.of(cow, creeper, slime)) { mob.setPersistenceRequired(); arena.level().addFreshEntity(mob); }
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setPos(arena.at(0, 1, 0));
            if (now == 2) {
                throwSand(player, pouch, cow);
                log.append(pouch.getDamageValue());
                creeper.setSwellDir(1);
            }
            if (now == 10) {
                throwSand(player, pouch, creeper);
                throwSand(player, pouch, slime);
                log.append(pouch.getDamageValue()).append(' ');
                player.setHealth(20);
            }
            if (now == 20) slime.playerTouch(player);
            if (now != 100) return;
            log.append(creeper.isAlive()).append(player.getHealth() == 20);
            cow.discard();
            creeper.discard();
            slime.discard();
            TestPlayers.leave(player);
            helper.assertTrue(log.toString().equals("02 truetrue"), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 80)
    public void sacoNaoAdormeceChefe(GameTestHelper helper) {
        var arena = SandmanGameTest.patio(helper, 773);
        var player = arena.player(helper, 0, 5);
        var pouch = new ItemStack(SomniumItems.SAND_POUCH);
        player.setItemInHand(InteractionHand.MAIN_HAND, pouch);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now != 10) return;
            player.setPos(SandmanGameTest.boss(arena).position().add(4, 0, 0));
            throwSand(player, pouch, SandmanGameTest.boss(arena));
            boolean slept = SandmanGameTest.boss(arena).hasEffect(dev.somnium.registry.SomniumEffects.NAP);
            int used = pouch.getDamageValue();
            SandmanGameTest.close(arena, player);
            helper.assertTrue(!slept && used == 0, "adormeceu o chefe: " + slept + ", gastou " + used);
            helper.succeed();
        });
    }

    /** O toque troca o sonho nas duas metades, e quebrar qualquer uma solta um só. */
    @GameTest
    public void guardaSol(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1.5, 2, 1.5));
        BlockPos foot = new BlockPos(3, 2, 3);
        helper.setBlock(foot.below(), Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumBlocks.PAINTED_PARASOL));
        WoodGameTest.useOn(helper, player, foot.below());
        boolean tall = helper.getBlockState(foot.above()).is(SomniumBlocks.PAINTED_PARASOL) && helper.getBlockState(foot.above()).getValue(ParasolBlock.HALF) == DoubleBlockHalf.UPPER;
        for (int i = 0; i < 5; i++) WoodGameTest.useOn(helper, player, i % 2 == 0 ? foot : foot.above());
        String dreams = tall ? helper.getBlockState(foot).getValue(ParasolBlock.DREAM) + " " + helper.getBlockState(foot.above()).getValue(ParasolBlock.DREAM) : "sem a metade de cima";
        helper.getLevel().destroyBlock(helper.absolutePos(foot.above()), true);
        int dropped = WoodGameTest.dropped(helper, foot, SomniumBlocks.PAINTED_PARASOL);
        TestPlayers.leave(player);
        helper.assertTrue(dreams.equals("1 1") && dropped == 1 && helper.getBlockState(foot).isAir(), dreams + ", soltou " + dropped);
        helper.succeed();
    }

    @GameTest
    public void gorroNaCabeca(GameTestHelper helper) {
        var player = TestPlayers.join(helper, new Vec3(1.5, 2, 1.5));
        var hat = new ItemStack(SomniumBlocks.SANDMAN_NIGHTCAP);
        boolean fits = player.getEquipmentSlotForItem(hat) == EquipmentSlot.HEAD;
        TestPlayers.leave(player);
        helper.assertTrue(fits, "o gorro não vai na cabeça");
        helper.succeed();
    }

    /** Desce sozinho uma rampa de quatro blocos, sem se ferir, e quem anda contra ela não sobe. */
    @GameTest(maxTicks = 120)
    public void escorregador(GameTestHelper helper) {
        for (int i = 0; i < 4; i++) helper.setBlock(new BlockPos(3, 5 - i, 1 + i), SomniumBlocks.CASTLE_SLIDE.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        for (int z = 5; z < 8; z++) helper.setBlock(new BlockPos(3, 1, z), Blocks.STONE);
        var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(3, 6, 1));
        float full = pig.getHealth();
        helper.runAfterDelay(60, () -> {
            double z = helper.relativeVec(pig.position()).z;
            helper.assertTrue(z > 4.6 && pig.getHealth() == full, "parou em " + z + " com " + pig.getHealth() + " de vida");
            helper.succeed();
        });
    }

    /** Oito blocos: todos se fazem na bancada, nenhum cai e a pá os colhe. */
    @GameTest
    public void blocosDoCastelo(GameTestHelper helper) {
        ItemStack sand = new ItemStack(Items.SAND), lavender = new ItemStack(BuiltInRegistries.ITEM.getValue(Somnium.id("spectral_lavender"))), petals = new ItemStack(Items.PINK_PETALS), brick = new ItemStack(SomniumBlocks.CASTLE_SAND_BRICKS),
            slab = new ItemStack(SomniumBlocks.CASTLE_SAND_BRICK_SLAB), shell = new ItemStack(SomniumBlocks.MOLDED_CASTLE_SAND), glow = new ItemStack(Items.GLOWSTONE), stick = new ItemStack(Items.STICK), none = ItemStack.EMPTY;
        WoodGameTest.craft(helper, 3, 3, List.of(sand, sand, sand, sand, lavender, sand, sand, sand, sand), SomniumBlocks.CASTLE_SAND_BRICKS, 8);
        WoodGameTest.craft(helper, 3, 3, List.of(sand, sand, sand, sand, petals, sand, sand, sand, sand), SomniumBlocks.WET_CASTLE_SAND, 8);
        WoodGameTest.craft(helper, 3, 3, List.of(brick, none, none, brick, brick, none, brick, brick, brick), SomniumBlocks.CASTLE_SAND_BRICK_STAIRS, 4);
        WoodGameTest.craft(helper, 3, 1, List.of(brick, brick, brick), SomniumBlocks.CASTLE_SAND_BRICK_SLAB, 6);
        WoodGameTest.craft(helper, 3, 2, List.of(brick, brick, brick, brick, brick, brick), SomniumBlocks.CASTLE_SAND_BRICK_WALL, 6);
        WoodGameTest.craft(helper, 1, 2, List.of(slab, slab), SomniumBlocks.MOLDED_CASTLE_SAND, 1);
        WoodGameTest.craft(helper, 3, 3, List.of(none, shell, none, shell, glow, shell, none, shell, none), SomniumBlocks.SHELL_LAMP, 4);
        WoodGameTest.craft(helper, 3, 3, List.of(stick, stick, stick, stick, lavender, stick, stick, stick, stick), SomniumBlocks.POPSICLE_PLANKS, 4);
        helper.assertTrue(new ItemStack(SomniumBlocks.POPSICLE_PLANKS).has(net.minecraft.core.component.DataComponents.COOKING_FUEL), "as Tábuas de Palito não queimam na fornalha");
        var blocks = List.of(SomniumBlocks.CASTLE_SAND_BRICKS, SomniumBlocks.CASTLE_SAND_BRICK_STAIRS, SomniumBlocks.CASTLE_SAND_BRICK_SLAB, SomniumBlocks.CASTLE_SAND_BRICK_WALL, SomniumBlocks.MOLDED_CASTLE_SAND, SomniumBlocks.WET_CASTLE_SAND, SomniumBlocks.SHELL_LAMP, SomniumBlocks.POPSICLE_PLANKS);
        for (int i = 0; i < blocks.size(); i++) helper.setBlock(new BlockPos(i % 4 * 2, 4, i / 4 * 4), blocks.get(i));
        helper.runAfterDelay(10, () -> {
            for (int i = 0; i < blocks.size(); i++) {
                BlockPos pos = new BlockPos(i % 4 * 2, 4, i / 4 * 4);
                helper.assertBlockPresent(blocks.get(i), pos);
                helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
                helper.assertTrue(WoodGameTest.dropped(helper, pos, blocks.get(i)) == 1, blocks.get(i) + " não soltou a si mesmo");
            }
            helper.succeed();
        });
    }
}
