package dev.somnium.test;

import java.util.Set;

import dev.somnium.boss.waker.DawnHubBlockEntity;
import dev.somnium.boss.waker.DawnHubBlockEntity.State;
import dev.somnium.boss.waker.TowerLayout;
import dev.somnium.boss.waker.Waker;
import dev.somnium.boss.waker.WakerPart;
import dev.somnium.boss.waker.WakerRules;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.travel.DreamTransitions;
import dev.somnium.travel.SomniumSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

/** A luta com o Despertador, só com o piso do mirante. */
public class WakerGameTest {
    static NightmareArena mirante(GameTestHelper helper, int slot) {
        var arena = NightmareArena.open(helper, slot);
        arena.level().setBlockAndUpdate(arena.floor(), SomniumBlocks.DAWN_HUB.defaultBlockState());
        return arena;
    }

    static DawnHubBlockEntity hub(NightmareArena arena) { return (DawnHubBlockEntity) arena.level().getBlockEntity(arena.floor()); }

    static Waker boss(NightmareArena arena) { return hub(arena).boss(); }

    static WakerPart part(NightmareArena arena, WakerPart.Kind kind) { return boss(arena).parts().stream().filter(part -> part.kind() == kind).findFirst().orElseThrow(); }

    static boolean hit(NightmareArena arena, ServerPlayer player, WakerPart.Kind kind) { return part(arena, kind).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7); }

    /** Chamar em todo tick: acorda-o com os dois golpes, em 5 e 20. A luta começa em 20. O piso de teste pode cair no Abismo, onde nascem fantasmas; a Torre, não. */
    static void wake(NightmareArena arena, ServerPlayer player, int now) {
        arena.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(arena.floor()).inflate(40), mob -> !(mob instanceof Waker)).forEach(net.minecraft.world.entity.Entity::discard);
        if (now == 5 || now == 20) hit(arena, player, WakerPart.Kind.LEFT_BELL);
    }

    static void close(NightmareArena arena, ServerPlayer... players) {
        for (ServerPlayer player : players) TestPlayers.leave(player);
        arena.level().removeBlock(arena.floor(), false);
        arena.close();
    }

    @GameTest(maxTicks = 100)
    public void perguntaAntes(GameTestHelper helper) {
        var arena = mirante(helper, 501);
        var player = arena.player(helper, 0, 4);
        var seen = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                boss(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 7);
                seen.append(hub(arena).state());
                hit(arena, player, WakerPart.Kind.LEFT_BELL);
                hit(arena, player, WakerPart.Kind.RIGHT_BELL); // o mesmo golpe, em varredura
                seen.append(' ').append(hub(arena).state());
            }
            if (now != 20) return;
            hit(arena, player, WakerPart.Kind.RIGHT_BELL);
            seen.append(' ').append(hub(arena).state()).append(' ').append(boss(arena).getHealth());
            close(arena, player);
            helper.assertTrue(seen.toString().equals("READY READY FIGHTING 600.0"), seen.toString());
            helper.succeed();
        });
    }

    /** Um sino só não cala; o segundo, já no fim, e com uma flecha, sim. */
    @GameTest(maxTicks = 300)
    public void doisSinosCalam(GameTestHelper helper) {
        var arena = mirante(helper, 502);
        var player = arena.player(helper, 0, 5);
        boolean[] one = {false};
        int[] stunned = {0, 0};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) boss(arena).startRing();
            if (now == 35) hit(arena, player, WakerPart.Kind.LEFT_BELL);
            if (now == 115) {
                one[0] = boss(arena).isRinging();
                Vec3 bell = part(arena, WakerPart.Kind.RIGHT_BELL).getBoundingBox().getCenter(), from = bell.add(0, 0, 5);
                var arrow = new Arrow(arena.level(), player, new ItemStack(Items.ARROW), null);
                arrow.setPos(from);
                arrow.shoot(0, 0.02, -1, 3, 0);
                arena.level().addFreshEntity(arrow);
            }
            if (now > 115 && now <= 210 && boss(arena).isStunned()) {
                if (stunned[0]++ == 0) stunned[1] = now;
            }
            if (now == 210) {
                int marks = hub(arena).marks(player.getUUID());
                close(arena, player);
                helper.assertTrue(one[0] && stunned[1] > 115 && stunned[1] < 125 && Math.abs(stunned[0] - WakerRules.STUN_TICKS) <= 2 && marks == 0, "ainda tocava com um: " + one[0] + ", atordoado em " + stunned[1] + " por " + stunned[0] + ", marcas " + marks);
                helper.succeed();
            }
        });
    }

    /** O terceiro Toque leva só quem já ouviu dois; a luta do outro segue, e a volta é uma vez na Cama da Relojoaria. */
    @GameTest(maxTicks = 500)
    public void terceiroToqueAcorda(GameTestHelper helper) {
        var arena = mirante(helper, 503);
        var player = arena.player(helper, 0, 6);
        var level = helper.getLevel();
        BlockPos home = helper.absolutePos(new BlockPos(2, 2, 2));
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-2, -1, -2), home.offset(3, -1, 3))) level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(home, Blocks.BED.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD).setValue(BedBlock.FACING, Direction.NORTH));
        SomniumSavedData.get(level.getServer()).setReturnPoint(player.getUUID(), new SomniumSavedData.ReturnPoint(level.dimension(), home));
        player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
        player.setHealth(13);
        BlockPos bed = TowerLayout.at(arena.floor(), Direction.NORTH, TowerLayout.BED);
        for (BlockPos pos : BlockPos.betweenClosed(bed.offset(-2, -1, -2), bed.offset(2, -1, 2))) arena.level().setBlockAndUpdate(pos, SomniumBlocks.DREAM_STONE.defaultBlockState());
        arena.level().setBlockAndUpdate(bed, SomniumBlocks.NIGHTMARE_BED.defaultBlockState());
        var late = new ServerPlayer[1];
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            wake(arena, player, now);
            if (now == 25 || now == 135 || now == 245) boss(arena).startRing();
            if (now == 240) late[0] = arena.player(helper, 3, 6);
            if (now == 240) log.append(hub(arena).marks(player.getUUID())).append(' ').append(AdvancementGameTest.has(player, "rude_awakening")).append(' ');
            if (now != 350) return;
            boolean home2 = player.level() == level && player.position().distanceTo(Vec3.atCenterOf(home)) < 4;
            log.append(home2).append(' ').append(player.getHealth()).append(' ').append(player.getInventory().countItem(Items.DIAMOND)).append(' ').append(hub(arena).state()).append(' ').append(hub(arena).marks(late[0].getUUID())).append(' ');
            log.append(AdvancementGameTest.has(player, "rude_awakening")).append(' ').append(AdvancementGameTest.has(late[0], "rude_awakening")).append(' ');
            var from = new SomniumSavedData.ReturnPoint(level.dimension(), home);
            for (int i = 0; i < 2; i++) {
                DreamTransitions.enter(player, from);
                log.append(player.level() == arena.level() && player.position().distanceTo(Vec3.atCenterOf(bed)) < 4).append(' ');
            }
            arena.level().removeBlock(bed, false);
            close(arena, player, late[0]);
            helper.assertTrue(log.toString().equals("2 false true 13.0 5 FIGHTING 1 true false true false "), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 400)
    public void arenaVazia(GameTestHelper helper) {
        var arena = mirante(helper, 504);
        var player = arena.player(helper, 0, 4);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            wake(arena, player, now);
            if (now == 25) boss(arena).setHealth(100);
            if (now == 30) player.setPos(arena.at(18, 1, 0));
            if (now == 220) log.append(hub(arena).state());
            if (now != 240) return;
            log.append(' ').append(hub(arena).state()).append(' ').append(boss(arena).getHealth()).append(' ').append(boss(arena).act()).append(' ').append(JournalGameTest.boss(player, "waker"));
            close(arena, player);
            helper.assertTrue(log.toString().equals("FIGHTING READY 600.0 SLEEP lutou, perdeu, SEEN"), log.toString());
            helper.succeed();
        });
    }

    /** Não morre: volta a dormir, descansa e um dia aceita outra luta. */
    @GameTest(maxTicks = 100)
    public void derrota(GameTestHelper helper) {
        var arena = mirante(helper, 505);
        var player = arena.player(helper, 0, 4);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 30) boss(arena).hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 5000);
            if (now == 32 || now == 45) hit(arena, player, WakerPart.Kind.LEFT_BELL);
            if (now == 50) {
                log.append(hub(arena).state()).append(' ').append(boss(arena).isAlive()).append(' ').append(boss(arena).act());
                var saved = hub(arena).saveWithFullMetadata(arena.level().registryAccess());
                saved.putLong("rest_until", 0);
                arena.level().removeBlockEntity(arena.floor());
                arena.level().setBlockEntity(BlockEntity.loadStatic(arena.floor(), arena.level().getBlockState(arena.floor()), saved, arena.level().registryAccess()));
            }
            if (now != 60) return;
            int bosses = arena.level().getEntitiesOfClass(Waker.class, new net.minecraft.world.phys.AABB(arena.floor()).inflate(20)).size();
            log.append(' ').append(hub(arena).state()).append(' ').append(bosses).append(' ').append(JournalGameTest.boss(player, "waker")).append(' ').append(AdvancementGameTest.has(player, "five_more_minutes"));
            close(arena, player);
            helper.assertTrue(log.toString().equals("RESTING true SLEEP READY 1 lutou, STUDIED true"), log.toString());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void golpeNoCompasso(GameTestHelper helper) {
        var arena = mirante(helper, 506);
        var player = arena.player(helper, 0, 4);
        float[] lost = new float[3];
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now < 25) return;
            Waker boss = boss(arena);
            int which = now >= 60 ? 2 : boss.isOnBeat() ? 0 : 1;
            if (lost[which] == 0) {
                boss.setHealth(600);
                boss.setInvulnerableTime(0);
                if (which == 2 && boss.isOnBeat()) return;
                if (which == 2) hit(arena, player, WakerPart.Kind.KEY);
                else boss.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 10);
                lost[which] = (600 - boss.getHealth()) / (which == 2 ? 0.7F : 1);
            }
            if (lost[2] == 0) return;
            close(arena, player);
            // Um golpe mais fraco também passa menos pela armadura: por isso a folga.
            helper.assertTrue(lost[0] / lost[1] > 1.45 && lost[0] / lost[1] < 1.85 && lost[2] / lost[1] > 1.3, "no pulso " + lost[0] + ", fora " + lost[1] + ", na chave " + lost[2]);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void sinoDeMaoAtrasa(GameTestHelper helper) {
        var arena = mirante(helper, 507);
        var player = arena.player(helper, 0, 4);
        int[] tick = new int[3];
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) boss(arena).startRing();
            if (now != 90) return;
            for (int i = 0; i < 3; i++) {
                tick[i] = boss(arena).ringTick();
                dev.somnium.sound.BellEffects.ring(arena.level(), player.position(), dev.somnium.sound.BellEffects.Source.HAND_BELL, player);
            }
            close(arena, player);
            helper.assertTrue(tick[0] - tick[1] == 40 && tick[1] == tick[2], tick[0] + ", " + tick[1] + ", " + tick[2]);
            helper.succeed();
        });
    }

    /** Sair pela porta no último instante não livra do Toque. */
    @GameTest(maxTicks = 200)
    public void toqueAlcancaQuemSaiPelaPorta(GameTestHelper helper) {
        var arena = mirante(helper, 544);
        var player = arena.player(helper, 0, 6);
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) boss(arena).startRing();
            if (now == 115) player.teleportTo(arena.at(0, 1, -14).x, arena.at(0, 1, -14).y, arena.at(0, 1, -14).z);
            if (now != 130) return;
            int marks = hub(arena).marks(player.getUUID());
            close(arena, player);
            helper.assertTrue(marks == 1, "marcas de quem estava na escada: " + marks);
            helper.succeed();
        });
    }

    /** Vara de pescar, carga de vento e Levitação não o tiram do lugar. De fora do mirante, ninguém o acorda. */
    @GameTest(maxTicks = 100)
    public void ninguemOArrasta(GameTestHelper helper) {
        var arena = mirante(helper, 545);
        var player = arena.player(helper, 0, 15);
        var from = new Vec3[1];
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) from[0] = boss(arena).position();
            if (now >= 5 && now < 30) boss(arena).setDeltaMovement(0.4, 0.4, 0);
            wake(arena, player, now);
            if (now != 40) return;
            double moved = boss(arena).position().distanceTo(from[0]);
            var state = hub(arena).state();
            close(arena, player);
            helper.assertTrue(moved < 0.01 && state == DawnHubBlockEntity.State.READY, "andou " + moved + ", " + state);
            helper.succeed();
        });
    }

    /** O cuco de volta no meio do Toque o cala de vez, e não encurta um atordoamento maior. */
    @GameTest(maxTicks = 200)
    public void cucoCalaOToque(GameTestHelper helper) {
        var arena = mirante(helper, 546);
        var player = arena.player(helper, 0, 8);
        boolean[] again = {false};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            wake(arena, player, now);
            if (now == 25) boss(arena).startRing();
            if (now == 40) boss(arena).stun(20);
            if (now > 41 && now < 100) again[0] |= boss(arena).isRinging();
            if (now == 100) {
                boss(arena).stun(60);
                boss(arena).stun(10);
            }
            if (now != 130) return;
            boolean dazed = boss(arena).isStunned();
            close(arena, player);
            helper.assertTrue(!again[0] && dazed, "tocou de novo " + again[0] + ", ainda tonto " + dazed);
            helper.succeed();
        });
    }

    /** Quem chega depois do primeiro Toque também aprende o que fazer, e ninguém ouve duas vezes. */
    @GameTest(maxTicks = 400)
    public void avisoParaQuemChegaDepois(GameTestHelper helper) {
        var arena = mirante(helper, 642);
        var first = arena.player(helper, 0, 5);
        ServerPlayer[] late = {null};
        WeaverGameTest.ticks(helper, now -> {
            first.setHealth(20);
            wake(arena, first, now);
            if (now == 25 || now == 160) boss(arena).startRing();
            if (now == 140) late[0] = arena.player(helper, 3, 5);
            if (now != 165) return;
            long[] heard = java.util.stream.Stream.of(first, late[0]).mapToLong(player -> ((TestPlayers.Listener) player).heard.stream().filter(message -> message.toString().contains("both_bells")).count()).toArray();
            close(arena, first, late[0]);
            helper.assertTrue(heard[0] == 1 && heard[1] == 1, "avisos: " + java.util.Arrays.toString(heard));
            helper.succeed();
        });
    }
}
