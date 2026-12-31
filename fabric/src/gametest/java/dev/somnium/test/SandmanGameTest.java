package dev.somnium.test;

import java.util.ArrayList;
import java.util.List;

import dev.somnium.block.SandFountainBlock;
import dev.somnium.block.SandFountainBlock.Water;
import dev.somnium.block.SandHubBlock;
import dev.somnium.boss.BossHost.State;
import dev.somnium.boss.sandman.CourtLayout;
import dev.somnium.boss.sandman.SandHubBlockEntity;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A luta com o João Pestana num pátio de teste: o piso, a Ampulheta e as quatro fontes. O portão fica ao sul. */
public class SandmanGameTest {
    static NightmareArena patio(GameTestHelper helper, int slot) {
        var arena = NightmareArena.open(helper, slot);
        BlockPos hub = arena.floor().above();
        for (BlockPos fountain : CourtLayout.fountains(hub)) {
            for (BlockPos rim : BlockPos.betweenClosed(fountain.offset(-1, -1, -1), fountain.offset(1, -1, 1))) arena.level().setBlockAndUpdate(rim, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            arena.level().setBlockAndUpdate(fountain, SomniumBlocks.SAND_FOUNTAIN.defaultBlockState());
        }
        arena.level().setBlockAndUpdate(hub, SomniumBlocks.SAND_HUB.defaultBlockState().setValue(SandHubBlock.FACING, Direction.SOUTH));
        return arena;
    }

    static SandHubBlockEntity hub(NightmareArena arena) { return (SandHubBlockEntity) arena.level().getBlockEntity(arena.floor().above()); }

    static Sandman boss(NightmareArena arena) { return hub(arena).boss(); }

    static BlockPos fountain(NightmareArena arena, int index) { return CourtLayout.fountains(arena.floor().above()).get(index); }

    static Water water(NightmareArena arena, int index) { return arena.level().getBlockState(fountain(arena, index)).getValue(SandFountainBlock.WATER); }

    /** Como o clique de um jogador, com o que ele tem na mão. */
    static void use(NightmareArena arena, ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, arena.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    /** Chamar em todo tick: vira a Ampulheta em 5 e 20. A luta começa em 20. */
    static void wake(NightmareArena arena, ServerPlayer player, int now) {
        if (now == 5 || now == 20) use(arena, player, arena.floor().above());
    }

    static void hit(NightmareArena arena, ServerPlayer player, float damage) {
        boss(arena).damageCooldownTime = 0;
        boss(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), damage);
    }

    static void grains(NightmareArena arena, ServerPlayer player, int count) { for (int i = 0; i < count; i++) hub(arena).grain(arena.level(), player); }

    static void look(ServerPlayer player, Vec3 at) {
        Vec3 way = at.subtract(player.position());
        player.setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
    }

    static void close(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        BlockPos hub = arena.floor().above();
        arena.level().removeBlock(hub, false);
        for (BlockPos pos : BlockPos.betweenClosed(hub.offset(-17, 0, -17), hub.offset(17, 4, 17))) if (!arena.level().getBlockState(pos).isAir()) arena.level().removeBlock(pos, false);
        arena.close();
    }

    /** De mãos cheias também vale: a primeira virada pergunta, a segunda o acorda. */
    @GameTest(maxTicks = 100)
    public void perguntaAntes(GameTestHelper helper) {
        var arena = patio(helper, 700);
        var player = arena.player(helper, 0, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 4) hit(arena, player, 7);
            wake(arena, player, now);
            if (now == 6) use(arena, player, arena.floor().above()); // o mesmo clique, repetido
            if (now == 7) log.append(hub(arena).state()).append(' ').append(boss(arena).act()).append(' ').append(boss(arena).getHealth());
            if (now != 22) return;
            log.append(' ').append(hub(arena).state()).append(' ').append(boss(arena).getHealth() == boss(arena).getMaxHealth());
            float full = boss(arena).getMaxHealth();
            close(arena, player);
            helper.assertTrue(log.toString().equals("READY SLEEP " + full + " FIGHTING true"), log.toString());
            helper.succeed();
        });
    }

    /** De fora do pátio não se vira a Ampulheta nem se fere o chefe; e nada o arrasta. */
    @GameTest(maxTicks = 100)
    public void deForaNaoConta(GameTestHelper helper) {
        var arena = patio(helper, 701);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        var from = new Vec3[1];
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 3) from[0] = boss(arena).position();
            if (now >= 3 && now < 18) boss(arena).setDeltaMovement(0.5, 0.4, 0);
            if (now == 18) log.append(boss(arena).position().distanceTo(from[0]) < 0.01);
            wake(arena, player, now);
            if (now == 25) {
                float health = boss(arena).getHealth();
                player.setPos(arena.at(0, 1, 17));
                hit(arena, player, 10);
                log.append(' ').append(boss(arena).getHealth() == health);
                player.setPos(arena.at(0, 1, 5));
                hit(arena, player, 10);
                log.append(' ').append(boss(arena).getHealth() < health);
            }
            if (now != 30) return;
            close(arena, player);
            helper.assertTrue(log.toString().equals("true true true"), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 400)
    public void patioVazio(GameTestHelper helper) {
        var arena = patio(helper, 702);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) {
                grains(arena, player, 2);
                hub(arena).bury(arena.level());
                boss(arena).setHealth(100);
            }
            if (now == 30) player.setPos(arena.at(0, 1, 19));
            if (now == 215) log.append(hub(arena).state());
            if (now != 245) return;
            log.append(' ').append(hub(arena).state()).append(' ').append(boss(arena).getHealth() == boss(arena).getMaxHealth()).append(' ').append(boss(arena).act()).append(' ').append(water(arena, 0)).append(' ').append(player.hasEffect(SomniumEffects.SAND));
            close(arena, player);
            helper.assertTrue(log.toString().equals("FIGHTING READY true SLEEP FULL false"), log.toString());
            helper.succeed();
        });
    }

    /** Não morre: senta, dorme e descansa. Nada da luta fica no pátio, e o servidor que volta não o duplica. */
    @GameTest(maxTicks = 200)
    public void derrota(GameTestHelper helper) {
        var arena = patio(helper, 703);
        var player = arena.player(helper, 0, 6);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) boss(arena).begin(Attack.CASTLES);
            if (now == 70) log.append(spires(arena) > 0).append(' ');
            if (now == 71) {
                boss(arena).begin(Attack.SHEEP);
                grains(arena, player, 3);
            }
            if (now == 115) {
                log.append(arena.level().getEntitiesOfClass(dev.somnium.boss.sandman.SandSheep.class, new AABB(arena.floor()).inflate(30)).size()).append(' ');
                hit(arena, player, 9000);
            }
            if (now == 118) {
                int xp = arena.level().getEntitiesOfClass(ExperienceOrb.class, new AABB(arena.floor()).inflate(30)).size();
                log.append(hub(arena).state()).append(' ').append(boss(arena).isAlive()).append(' ').append(boss(arena).act()).append(' ').append(spires(arena)).append(' ').append(arena.level().getEntitiesOfClass(dev.somnium.boss.sandman.SandSheep.class, new AABB(arena.floor()).inflate(30)).size()).append(' ').append(player.hasEffect(SomniumEffects.SAND)).append(' ').append(xp > 0 || player.totalExperience > 0).append(' ');
                BlockPos pos = arena.floor().above();
                var saved = hub(arena).saveWithFullMetadata(arena.level().registryAccess());
                saved.putLong("rest_until", 0);
                arena.level().removeBlockEntity(pos);
                arena.level().setBlockEntity(BlockEntity.loadStatic(pos, arena.level().getBlockState(pos), saved, arena.level().registryAccess()));
            }
            if (now != 125) return;
            log.append(hub(arena).state()).append(' ').append(arena.level().getEntitiesOfClass(Sandman.class, new AABB(arena.floor()).inflate(30)).size());
            close(arena, player);
            helper.assertTrue(log.toString().equals("true 5 RESTING true REST 0 0 false true READY 1"), log.toString());
            helper.succeed();
        });
    }

    private static int spires(NightmareArena arena) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-16, 1, -16), arena.floor().offset(16, 4, 16))) if (arena.level().getBlockState(pos).is(SomniumBlocks.SAND_SPIRE)) count++;
        return count;
    }

    /** Com 2 grãos a fonte só limpa; com 3, dá Olhos Limpos. Seca, não lava; 400 ticks depois, torna a lavar. Com a espada na mão. */
    @GameTest(maxTicks = 600)
    public void fontes(GameTestHelper helper) {
        var arena = patio(helper, 704);
        var player = arena.player(helper, 0, 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now > 21) boss(arena).stun(5);
            if (now == 25) {
                player.setPos(arena.at(-8, 2, -6.4));
                use(arena, player, fountain(arena, 0)); // sem areia, não gasta a água
                log.append(water(arena, 0)).append(' ');
                grains(arena, player, 2);
                use(arena, player, fountain(arena, 0));
                log.append(hub(arena).eyes(player).grains()).append(' ').append(player.hasEffect(SomniumEffects.CLEAR_EYES)).append(' ').append(water(arena, 0)).append(' ');
                grains(arena, player, 3);
                use(arena, player, fountain(arena, 0));
                log.append(hub(arena).eyes(player).grains()).append(' ');
                player.setPos(arena.at(8, 2, -6.4));
                use(arena, player, fountain(arena, 1));
                log.append(hub(arena).eyes(player).grains()).append(' ').append(player.hasEffect(SomniumEffects.CLEAR_EYES)).append(' ');
            }
            if (now == 420) log.append(water(arena, 0));
            if (now != 440) return;
            log.append(' ').append(water(arena, 0));
            close(arena, player);
            helper.assertTrue(log.toString().equals("FULL 0 false DRY 3 0 true DRY FULL"), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 120)
    public void olhosLimposFeremMais(GameTestHelper helper) {
        var arena = patio(helper, 705);
        var player = arena.player(helper, 0, 5);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now != 25) return;
            Sandman boss = boss(arena);
            float full = boss.getHealth();
            hit(arena, player, 10);
            float plain = full - boss.getHealth();
            boss.setHealth(full);
            grains(arena, player, 3);
            hub(arena).eyes(player).wash();
            hit(arena, player, 10);
            float clear = full - boss.getHealth();
            close(arena, player);
            helper.assertTrue(plain > 0 && clear / plain > 1.45 && clear / plain < 1.85, "sem " + plain + ", com " + clear);
            helper.succeed();
        });
    }

    /** O quinto grão deita por 60 ticks, zera a areia, e no cochilo entram no máximo 8 de dano. O toque de um amigo acorda. */
    @GameTest(maxTicks = 300)
    public void cochilo(GameTestHelper helper) {
        var arena = patio(helper, 706);
        var player = arena.player(helper, 0, 9);
        var friend = arena.player(helper, 2, 9);
        var log = new StringBuilder();
        int[] slept = {0};
        WeaverGameTest.ticks(helper, now -> {
            friend.setHealth(20);
            wake(arena, player, now);
            if (now > 21) boss(arena).stun(5);
            if (now >= 25) player.doTick();
            if (now == 25) {
                player.setHealth(20);
                grains(arena, player, 5);
            }
            if (now >= 25 && now < 120 && player.hasEffect(SomniumEffects.NAP)) slept[0]++;
            if (now == 30) log.append(player.getPose()).append(' ').append(hub(arena).eyes(player).grains()).append(' ').append(player.getSpeed() == 0 || player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) == 0).append(' ');
            if (now >= 32 && now < 80 && now % 12 == 0) {
                player.damageCooldownTime = 0;
                boss(arena).strike(arena.level(), player, Attack.LUNGE);
            }
            if (now == 100) log.append(player.getHealth()).append(' ').append(player.getPose()).append(' ');
            if (now == 130) grains(arena, player, 5);
            if (now == 135) friend.interactOn(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
            if (now != 138) return;
            log.append(player.hasEffect(SomniumEffects.NAP)).append(' ').append(Math.abs(slept[0] - 60) <= 2);
            close(arena, player, friend);
            helper.assertTrue(log.toString().equals("SWIMMING 0 true 12.0 STANDING false true"), log + ", dormiu " + slept[0]);
            helper.succeed();
        });
    }

    /** Soterra as quatro; à mão, 30 ticks com o botão apertado; com a pá, 10. Soltar recomeça. */
    @GameTest(maxTicks = 300)
    public void soterrarEDesenterrar(GameTestHelper helper) {
        var arena = patio(helper, 707);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        int[] done = {0, 0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 22) boss(arena).begin(Attack.BURY);
            if (now == 80) {
                for (int i = 0; i < 4; i++) log.append(water(arena, i)).append(' ');
                player.setPos(arena.at(-8, 2, -6.4));
            }
            if (now > 80) boss(arena).stun(5);
            if (now >= 82 && now < 98 && now % 4 == 0) use(arena, player, fountain(arena, 0));
            if (now >= 120 && now % 4 == 0 && done[0] == 0) {
                use(arena, player, fountain(arena, 0));
                if (water(arena, 0) == Water.FULL) done[0] = now - 120;
            }
            if (now == 170) {
                player.setPos(arena.at(8, 2, -6.4));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_SHOVEL));
            }
            if (now >= 180 && now % 4 == 0 && done[1] == 0) {
                use(arena, player, fountain(arena, 1));
                if (water(arena, 1) == Water.FULL) done[1] = now - 180;
            }
            if (now != 200) return;
            close(arena, player);
            helper.assertTrue(log.toString().equals("BURIED BURIED BURIED BURIED ") && done[0] >= 30 && done[0] <= 33 && done[1] >= 10 && done[1] <= 13, log + "à mão " + done[0] + ", com pá " + done[1]);
            helper.succeed();
        });
    }

    /** Pela vida ele soterra duas vezes, a 60% e a 30%, sem que ninguém peça. */
    @GameTest(maxTicks = 700)
    public void soterraPelaVida(GameTestHelper helper) {
        var arena = patio(helper, 708);
        var player = arena.player(helper, 0, 5);
        List<Attack> seen = new ArrayList<>();
        Attack[] before = {null};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now < 21) return;
            hub(arena).eyes(player).wash();
            Sandman boss = boss(arena);
            if (boss.attack() != before[0] && boss.attack() != null) seen.add(boss.attack());
            before[0] = boss.attack();
            if (now == 22) boss.setHealth(boss.getMaxHealth() * 0.59F);
            if (now == 240) boss.setHealth(boss.getMaxHealth() * 0.29F);
            if (now != 600) return;
            close(arena, player);
            helper.assertTrue(seen.getFirst() == Attack.BURY && seen.stream().filter(kind -> kind == Attack.BURY).count() == 2, seen.toString());
            helper.succeed();
        });
    }

    /** Mil golpes de todos os tipos, junto da mureta: ninguém sai do pátio. */
    @GameTest(maxTicks = 900)
    public void ninguemVoaParaFora(GameTestHelper helper) {
        var arena = patio(helper, 709);
        BlockPos hub = arena.floor().above();
        for (int i = -16; i <= 16; i++) for (int y = 0; y < 5; y++) for (BlockPos pos : new BlockPos[] {hub.offset(i, y, -16), hub.offset(i, y, 16), hub.offset(-16, y, i), hub.offset(16, y, i)}) arena.level().setBlockAndUpdate(pos, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        var crowd = new ArrayList<LivingEntity>();
        for (int i = 0; i < 28; i++) {
            double along = -14 + i % 7 * 4.6;
            var victim = arena.spawn(EntityTypes.VILLAGER, i < 14 ? along : i < 21 ? 14.5 : -14.5, 1, i < 7 ? 14.5 : i < 14 ? -14.5 : along);
            victim.removeAllGoals(goal -> true);
            victim.getBrain().removeAllBehaviors();
            crowd.add(victim);
        }
        var kinds = List.of(Attack.HANDFUL, Attack.LUNGE, Attack.SPIN, Attack.CASTLES, Attack.TIDE, Attack.WHIRL, Attack.SHEEP);
        int[] hits = {0};
        WeaverGameTest.ticks(helper, now -> {
            if (now >= 10 && now % 12 == 10 && hits[0] < 1000) for (var victim : crowd) {
                victim.setHealth(20);
                boss(arena).strike(arena.level(), victim, kinds.get(hits[0] % kinds.size()));
                if (victim.getHealth() < 20) hits[0]++;
            }
            if (hits[0] < 1000 || now % 12 != 9) return;
            var out = crowd.stream().filter(victim -> !victim.isAlive() || !CourtLayout.isInside(hub, victim.position())).map(Entity::position).toList();
            close(arena);
            helper.assertTrue(out.isEmpty(), out.size() + " fora em " + hits[0] + " golpes: " + out);
            helper.succeed();
        });
    }

    /** A Maré só vem se há onde subir por perto. */
    @GameTest(maxTicks = 60)
    public void mareExigeLugarAlto(GameTestHelper helper) {
        var arena = patio(helper, 710);
        BlockPos hub = arena.floor().above();
        var log = new StringBuilder();
        for (Vec3 spot : new Vec3[] {arena.at(0, 1, 0), arena.at(15, 1, 15), arena.at(-15, 1, 0)}) log.append(CourtLayout.hasHighGround(arena.level(), hub, spot)).append(' ');
        for (BlockPos fountain : CourtLayout.fountains(hub)) for (Direction side : Direction.Plane.HORIZONTAL) arena.level().removeBlock(fountain.below().relative(side), false);
        log.append(CourtLayout.hasHighGround(arena.level(), hub, arena.at(15, 1, 15))).append(' ');
        arena.level().setBlockAndUpdate(hub.offset(12, 0, 12), SomniumBlocks.SAND_SPIRE.defaultBlockState());
        log.append(CourtLayout.hasHighGround(arena.level(), hub, arena.at(15, 1, 15)));
        close(arena);
        helper.assertTrue(log.toString().equals("true true true false true"), log.toString());
        helper.succeed();
    }

    /** O Elmo de Vigília derruba um grão a cada 200 ticks. */
    @GameTest(maxTicks = 300)
    public void elmoDeVigilia(GameTestHelper helper) {
        var arena = patio(helper, 711);
        var player = arena.player(helper, 0, 5);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(dev.somnium.item.WakefulnessItems.HELMET));
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now > 21) boss(arena).stun(5);
            if (now == 25) grains(arena, player, 2);
            if (now != 240) return;
            int left = hub(arena).eyes(player).grains();
            close(arena, player);
            helper.assertTrue(left == 1, "grãos " + left);
            helper.succeed();
        });
    }

    /** De um pilar alto demais para os golpes dele, os do jogador também não valem. */
    @GameTest(maxTicks = 60)
    public void deCimaNaoConta(GameTestHelper helper) {
        var arena = patio(helper, 743);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now != 25) return;
            for (int up : new int[] {3, 6}) {
                player.setPos(arena.at(0, 1 + up, 3));
                float health = boss(arena).getHealth();
                hit(arena, player, 10);
                log.append(boss(arena).getHealth() < health).append(' ');
            }
            close(arena, player);
            helper.assertTrue(log.toString().equals("true false "), log.toString());
            helper.succeed();
        });
    }

    /** A fonte lavada, soterrada, cavada e lavada de novo conta os 400 ticks da última vez. */
    @GameTest(maxTicks = 620)
    public void fonteRecomecaAContar(GameTestHelper helper) {
        var arena = patio(helper, 744);
        var player = arena.player(helper, 0, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now > 21) boss(arena).stun(5);
            if (now == 25 || now == 200) {
                if (now == 200) SandFountainBlock.set(arena.level(), fountain(arena, 0), Water.FULL); // como quem acabou de cavar
                player.setPos(arena.at(-8, 2, -6.4));
                grains(arena, player, 1);
                use(arena, player, fountain(arena, 0));
            }
            if (now == 199 || now == 440 || now == 605) log.append(water(arena, 0)).append(' ');
            if (now != 605) return;
            close(arena, player);
            helper.assertTrue(log.toString().equals("DRY DRY FULL "), log.toString());
            helper.succeed();
        });
    }

    /** Quem morre perde a areia e o cochilo. E quem está debaixo do pátio não ouve nem apanha. */
    @GameTest(maxTicks = 80)
    public void morteLimpaOsOlhos(GameTestHelper helper) {
        var arena = patio(helper, 745);
        var player = arena.player(helper, 0, 5);
        var friend = arena.player(helper, 2, 5);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            friend.setHealth(20);
            wake(arena, player, now);
            if (now > 21) boss(arena).stun(5);
            if (now == 25) {
                grains(arena, player, 3);
                log.append(hub(arena).hearers().contains(friend)).append(' ');
                friend.setPos(arena.at(2, -5, 5));
                log.append(hub(arena).hearers().contains(friend)).append(' ');
                friend.setPos(arena.at(2, 1, 5));
                player.setHealth(0);
            }
            if (now != 28) return;
            log.append(hub(arena).eyes(player).grains());
            close(arena, player, friend);
            helper.assertTrue(log.toString().equals("true false 0"), log.toString());
            helper.succeed();
        });
    }
}
