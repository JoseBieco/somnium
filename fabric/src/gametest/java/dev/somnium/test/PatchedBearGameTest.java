package dev.somnium.test;

import java.util.List;

import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.boss.bogeyman.RoomLayout;
import dev.somnium.entity.PatchedBear;
import dev.somnium.entity.PatchedBear.Mood;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.travel.SomniumSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class PatchedBearGameTest {
    private static void use(ServerPlayer player, PatchedBear bear, ItemStack stack, boolean sneak) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(sneak);
        bear.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
        player.setShiftKeyDown(false);
    }

    private static PatchedBear mended(NightmareArena arena, ServerPlayer friend, double x, double z) {
        var bear = arena.spawn(SomniumEntities.PATCHED_BEAR, x, 1, z);
        use(friend, bear, new ItemStack(SomniumBlocks.DREAM_WOOL), false);
        return bear;
    }

    private static List<PatchedBear> bears(NightmareArena arena) { return arena.level().getEntitiesOfClass(PatchedBear.class, new AABB(arena.floor()).inflate(40)); }

    /** O bloco sob os pés de quem está no piso da arena. */
    private static void place(NightmareArena arena, ServerPlayer player, int x, int z) {
        BlockPos pos = arena.floor().offset(x, 0, z);
        player.gameMode.useItemOn(player, arena.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
    }

    @GameTest(maxTicks = 300)
    public void consertar(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 440);
        var first = arena.player(helper, 0, 0);
        var second = arena.player(helper, 12, 12);
        var bear = arena.spawn(SomniumEntities.PATCHED_BEAR, 3, 1, 0);
        use(first, bear, new ItemStack(Items.STRING), false);
        boolean torn = !bear.isMended() && first.getMainHandItem().getCount() == 1;
        use(first, bear, new ItemStack(SomniumBlocks.DREAM_WOOL, 3), false);
        bear.interact(first, InteractionHand.MAIN_HAND, Vec3.ZERO); // o clique segurado não lhe põe a lã na mão
        int left = first.getMainHandItem().getCount();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 2) first.teleportTo(arena.at(-14, 1, 0).x, arena.at(0, 1, 0).y, arena.at(0, 1, 0).z);
            if (now == 100) {
                helper.assertTrue(torn && left == 2 && bear.isMended(), "remendo: " + torn + ", sobraram " + left);
                helper.assertTrue(bear.distanceTo(first) < 5, "não seguiu: " + bear.distanceTo(first));
                use(second, bear, ItemStack.EMPTY, false); // outro jogador o chama
            }
            if (now != 220) return;
            float reached = bear.distanceTo(second);
            arena.close();
            TestPlayers.leave(first);
            TestPlayers.leave(second);
            helper.assertTrue(reached < 5, "não foi com o segundo: " + reached);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 300)
    public void golpe(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 441);
        var player = arena.player(helper, 0, 0);
        var bear = mended(arena, player, 3, 0);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) bear.hurtServer(arena.level(), arena.level().damageSources().playerAttack(player), 1000);
            if (now == 100) helper.assertTrue(bear.isAlive() && bear.getHealth() == bear.getMaxHealth() && bear.mood() == Mood.SIT, "golpe: " + bear.getHealth() + ", " + bear.mood());
            if (now == 110) helper.assertTrue(bear.mood() == Mood.STAND, "não se levantou");
            if (now == 111) bear.snapTo(bear.position().add(0, -400, 0));
            if (now != 140) return;
            boolean back = bear.isAlive() && bear.getY() >= arena.floor().getY();
            arena.close();
            TestPlayers.leave(player);
            helper.assertTrue(back, "perdeu-se no vazio");
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void reinicio(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 442);
        var player = arena.player(helper, 0, 0);
        var bear = mended(arena, player, 3, 0);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 15) return; // passou a pausa do conserto
            use(player, bear, new ItemStack(Items.CLOCK, 2), false);
            int kept = player.getMainHandItem().getCount();
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, arena.level().registryAccess());
            bear.saveWithoutId(output);
            bear.discard();
            var again = arena.spawn(SomniumEntities.PATCHED_BEAR, 3, 1, 0);
            again.load(TagValueInput.create(ProblemReporter.DISCARDING, arena.level().registryAccess(), output.buildResult()));
            boolean same = again.isMended() && again.getMainHandItem().is(Items.CLOCK) && again.getMainHandItem().getCount() == 1 && again.hasHome();
            use(player, again, ItemStack.EMPTY, false);
            boolean returned = player.getMainHandItem().is(Items.CLOCK) && again.getMainHandItem().isEmpty();
            arena.close();
            TestPlayers.leave(player);
            helper.assertTrue(kept == 1 && same && returned, "guardou " + kept + ", igual " + same + ", devolveu " + returned);
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 100)
    public void levar(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 443);
        var player = arena.player(helper, 0, 0);
        var other = arena.player(helper, 1, 0);
        var bear = mended(arena, player, 3, 0);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 15) return; // passou a pausa do conserto
            bear.setCustomName(Component.literal("Tito"));
            use(player, bear, new ItemStack(Items.CLOCK), false);
            use(player, bear, ItemStack.EMPTY, true);
            boolean stays = bear.isAlive() && player.getMainHandItem().isEmpty();
            var data = SomniumSavedData.get(arena.level().getServer());
            data.markBogeymanVictory(player.getUUID());
            data.markBogeymanVictory(other.getUUID());
            use(player, bear, ItemStack.EMPTY, true);
            use(other, bear, ItemStack.EMPTY, true); // no mesmo tick
            ItemStack carried = player.getMainHandItem().copy();
            String got = carried + ", o outro " + other.getMainHandItem() + ", restam " + bears(arena).size();
            boolean one = carried.is(SomniumItems.PATCHED_BEAR) && carried.getCount() == 1 && other.getMainHandItem().isEmpty() && bears(arena).isEmpty();
            place(arena, player, 5, 5);
            boolean paused = bears(arena).isEmpty(); // o clique segurado não o solta de novo
            player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(player.getMainHandItem()));
            place(arena, player, 5, 5);
            var placed = bears(arena);
            boolean back = placed.size() == 1 && placed.getFirst().isMended() && placed.getFirst().getMainHandItem().is(Items.CLOCK) && placed.getFirst().hasCustomName() && player.getMainHandItem().isEmpty();
            use(player, placed.getFirst(), new ItemStack(SomniumItems.PATCHED_BEAR), false);
            boolean nested = placed.getFirst().getMainHandItem().is(SomniumItems.PATCHED_BEAR);
            arena.close();
            TestPlayers.leave(player);
            TestPlayers.leave(other);
            helper.assertTrue(paused && stays && one && back && !nested, "antes da vitória ficou " + stays + "; " + got + "; de volta " + back + "; um dentro do outro " + nested);
            helper.succeed();
        });
    }

    /** No Criativo o jogo devolve a pilha usada: nem o Ursinho nem o item dele podem se copiar. Os cliques passam pelo caminho de verdade. */
    @GameTest(maxTicks = 100)
    public void criativo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 446);
        var player = arena.player(helper, 0, 0);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.PATCHED_BEAR));
        place(arena, player, 3, 0);
        place(arena, player, 6, 0);
        int placed = bears(arena).size();
        boolean empty = player.getMainHandItem().isEmpty();
        var bear = bears(arena).getFirst();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 2));
        player.interactOn(bear, InteractionHand.MAIN_HAND, Vec3.ZERO);
        int left = player.getMainHandItem().getCount(), held = bear.getMainHandItem().getCount();
        arena.close();
        TestPlayers.leave(player);
        helper.assertTrue(placed == 1 && empty && left == 1 && held == 1, "postos " + placed + ", mão vazia " + empty + ", sobraram " + left + ", com ele " + held);
        helper.succeed();
    }

    /** Sem quem o ataque, nada o derruba; e o item destruído solta o que ele guardava. */
    @GameTest(maxTicks = 100)
    public void semAgressor(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 447);
        var player = arena.player(helper, 0, 0);
        var bear = mended(arena, player, 3, 0);
        var stack = new ItemStack(SomniumItems.PATCHED_BEAR);
        stack.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.CLOCK))));
        Vec3 far = arena.at(10, 1, 10);
        var dropped = new net.minecraft.world.entity.item.ItemEntity(arena.level(), far.x, far.y, far.z, stack);
        arena.level().addFreshEntity(dropped);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) {
                bear.hurtServer(arena.level(), arena.level().damageSources().drown(), 2);
                dropped.hurtServer(arena.level(), arena.level().damageSources().cactus(), 100);
            }
            if (now != 8) return;
            boolean up = bear.mood() == Mood.STAND;
            boolean clock = arena.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(arena.floor()).inflate(20)).stream().anyMatch(item -> item.getItem().is(Items.CLOCK));
            arena.close();
            TestPlayers.leave(player);
            helper.assertTrue(up && clock, "de pé " + up + ", relógio no chão " + clock);
            helper.succeed();
        });
    }

    /** Em casa ele fica sentado onde foi posto. */
    @GameTest(maxTicks = 100)
    public void emCasa(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 444);
        var player = arena.player(helper, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.PATCHED_BEAR));
        place(arena, player, 3, 0);
        var bear = bears(arena).getFirst();
        Vec3 spot = bear.position();
        player.teleportTo(arena.at(0, 1, 0).x, arena.at(0, 1, 0).y, arena.at(0, 1, -10).z);
        WeaverGameTest.ticks(helper, now -> {
            if (now != 60) return;
            boolean still = bear.position().distanceTo(spot) < 0.5 && bear.mood() == Mood.SIT;
            arena.close();
            TestPlayers.leave(player);
            helper.assertTrue(still, "saiu do lugar: " + bear.position().distanceTo(spot) + ", " + bear.mood());
            helper.succeed();
        });
    }

    @GameTest(maxTicks = 600)
    public void naLuta(GameTestHelper helper) {
        var arena = BogeymanGameTest.room(helper, 445);
        var player = arena.player(helper, 5, 5);
        var bear = mended(arena, player, 3, 3);
        var twin = mended(arena, player, 2, 3);
        long[] lit = new long[1];
        boolean[] saw = new boolean[2];
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(player.getMaxHealth());
            if (now == 5) BogeymanGameTest.wind(arena, player);
            var box = BogeymanGameTest.box(arena);
            if (now == 6) for (var lamp : RoomLayout.LAMPS) GiantLampBlock.set(arena.level(), arena.floor().offset(lamp), false);
            if (now > 10 && now < 400) {
                var boss = box.boss();
                if (box.hideouts().stream().anyMatch(Hideout::isPeeking) && boss.attack() != Attack.SEEK && bear.mood() == Mood.POINT) saw[0] = true;
                if (now < 330 && boss.attack() == Attack.BREATH) boss.begin(Attack.SWEEP); // que não os apague
                lit[0] = Math.max(lit[0], BogeymanGameTest.lit(arena));
            }
            if (now == 400) box.boss().begin(Attack.SEEK);
            if (now > 402 && now < 430 && box.boss().attack() == Attack.SEEK && bear.mood() == Mood.COVER) saw[1] = true;
            if (now != 430) return;
            BogeymanGameTest.close(arena, player);
            helper.assertTrue(lit[0] >= 1 && lit[0] <= 2, "abajures que acendeu em 390 ticks, com dois ursinhos: " + lit[0]);
            helper.assertTrue(saw[0] && saw[1], "apontou " + saw[0] + ", cobriu os olhos " + saw[1]);
            helper.succeed();
        });
    }
}
