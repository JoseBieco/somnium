package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.entity.MistRam;
import dev.somnium.entity.SleeplessRam;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.sound.BellEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** O Carneiro com dono e sela. O movimento, que é do cliente, está em RamClientTest. */
public class RamRidingGameTest {
    private static void use(ServerPlayer player, MistRam ram, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.interactOn(ram, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    private static MistRam mount(NightmareArena arena, ServerPlayer player) {
        MistRam ram = arena.spawn(SomniumEntities.MIST_RAM, 2, 1, 2);
        ram.trust(player);
        ram.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(SomniumItems.CLOUD_SADDLE));
        return ram;
    }

    /** Uma chance em três, 20 de vida, e a sela só em quem já confia. */
    @GameTest
    public void amizadeESela(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 550);
        var player = arena.player(helper, 0, 0);
        MistRam ram = arena.spawn(SomniumEntities.MIST_RAM, 2, 1, 2);
        use(player, ram, new ItemStack(SomniumItems.CLOUD_SADDLE));
        boolean refused = !ram.isSaddled() && player.getMainHandItem().is(SomniumItems.CLOUD_SADDLE);
        int trusting = 0, gifts = 0;
        for (int i = 0; i < 60; i++) {
            MistRam other = arena.spawn(SomniumEntities.MIST_RAM, 2, 1, 2);
            var lavender = new ItemStack(SomniumBlocks.GIANT_SPECTRAL_LAVENDER, 2);
            use(player, other, lavender);
            gifts += 2 - lavender.getCount();
            if (other.isTrusting()) trusting++;
            other.discard();
        }
        ram.trust(player);
        use(player, ram, new ItemStack(SomniumItems.CLOUD_SADDLE));
        String state = refused + " " + ram.isSaddled() + " " + ram.getHealth() + "/" + ram.getMaxHealth() + " " + player.getMainHandItem().isEmpty() + " " + gifts;
        use(player, ram, ItemStack.EMPTY);
        boolean riding = player.getVehicle() == ram && ram.getControllingPassenger() == player;
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(state.equals("true true 20.0/20.0 true 60") && riding && trusting > 8 && trusting < 34, state + ", montou " + riding + ", confiaram " + trusting + " de 60");
        helper.succeed();
    }

    /** Dono, vida, sela e ordem de ficar passam pelo disco. */
    @GameTest
    public void guardaTudo(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 551);
        var player = arena.player(helper, 0, 0);
        MistRam ram = mount(arena, player);
        ram.setHealth(13);
        player.setShiftKeyDown(true);
        use(player, ram, ItemStack.EMPTY);
        player.setShiftKeyDown(false);
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess());
        ram.saveWithoutId(output);
        MistRam copy = SomniumEntities.MIST_RAM.create(arena.level(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        copy.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, arena.level().registryAccess(), output.buildResult()));
        String state = copy.getHealth() + "/" + copy.getMaxHealth() + " " + copy.isOwnedBy(player) + " " + copy.isSaddled() + " " + copy.isStaying();
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(state.equals("13.0/20.0 true true true"), state);
        helper.succeed();
    }

    /** A tesoura tira a lã, depois a sela; morto, ele devolve a sela. */
    @GameTest
    public void tesouraEMorte(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 552);
        var player = arena.player(helper, 0, 0);
        MistRam ram = mount(arena, player);
        var log = new StringBuilder();
        for (int i = 0; i < 2; i++) {
            use(player, ram, new ItemStack(Items.SHEARS));
            log.append(ram.isSheared()).append(ram.isSaddled()).append(' ');
        }
        MistRam other = arena.spawn(SomniumEntities.MIST_RAM, 4, 1, 4);
        other.trust(player);
        use(player, other, new ItemStack(SomniumItems.CLOUD_SADDLE));
        other.kill(arena.level());
        long saddles = arena.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(arena.floor()).inflate(10), item -> item.getItem().is(SomniumItems.CLOUD_SADDLE)).size();
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(log.toString().equals("truetrue truefalse ") && saddles == 2, log + ", selas no chão " + saddles);
        helper.succeed();
    }

    /** Montado, leva o golpe sem sumir; quem confia cai sem se ferir, e o sem dono cai como antes. */
    @GameTest
    public void golpeEQueda(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 553);
        var player = arena.player(helper, 0, 0);
        MistRam ram = mount(arena, player), wild = arena.spawn(SomniumEntities.MIST_RAM, -5, 1, -5);
        use(player, ram, ItemStack.EMPTY);
        Vec3 before = ram.position();
        ram.hurtServer(arena.level(), arena.level().damageSources().generic(), 1);
        ram.setInvulnerableTime(0);
        ram.hurtServer(arena.level(), arena.level().damageSources().mobAttack(wild), 2);
        boolean stood = ram.position().equals(before) && player.getVehicle() == ram;
        float health = ram.getHealth();
        ram.causeFallDamage(30, 1, arena.level().damageSources().fall());
        wild.causeFallDamage(7, 1, arena.level().damageSources().fall());
        String state = stood + " " + (health < 20 && health > 15) + " " + (health == ram.getHealth()) + " " + (wild.getHealth() < 8) + " " + player.getHealth();
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(state.equals("true true true true 20.0"), state);
        helper.succeed();
    }

    /** Abaixo das ilhas, voltam os dois ao último chão firme; antes de um minuto, não de novo. */
    @GameTest(maxTicks = 200)
    public void voltaEmNevoa(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 554);
        var player = arena.player(helper, 0, 0);
        MistRam ram = mount(arena, player);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) use(player, ram, ItemStack.EMPTY);
            if (now == 20 || now == 60) ram.teleportTo(ram.getX(), MistRam.LOWEST - 5, ram.getZ());
            if (now == 40 || now == 64) log.append(ram.getY() > 190).append(' ').append(player.getVehicle() == ram).append(' ').append(player.getHealth()).append("; ");
            if (now == 40) arena.level().setBlockAndUpdate(ram.blockPosition(), SomniumBlocks.INSOMNIA_BRICKS.defaultBlockState());
            if (now != 65) return;
            TestPlayers.leave(player);
            ram.discard();
            arena.close();
            helper.assertTrue(log.toString().startsWith("true true 20.0; false true"), log.toString());
            helper.succeed();
        });
    }

    /** O Sino de Mão traz só o Carneiro de quem o toca, também de outra ilha. */
    @GameTest(maxTicks = 60)
    public void sinoChama(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 555);
        var player = arena.player(helper, -14, -14);
        var stranger = arena.player(helper, -14, -10);
        MistRam mine = mount(arena, player), theirs = mount(arena, stranger), wild = arena.spawn(SomniumEntities.MIST_RAM, 10, 1, 10);
        for (MistRam ram : new MistRam[] {mine, theirs, wild}) ram.snapTo(arena.at(12, 1, 12));
        helper.runAfterDelay(5, () -> {
            BellEffects.ring(arena.level(), player.position(), BellEffects.Source.HAND_BELL, player);
            double near = mine.distanceTo(player), other = theirs.distanceTo(player), free = wild.distanceTo(player);
            boolean floor = arena.level().noCollision(mine);
            TestPlayers.leave(player);
            TestPlayers.leave(stranger);
            arena.close();
            helper.assertTrue(near < 6 && floor && other > 20 && free > 20, "o meu a " + near + ", o do outro a " + other + ", o solto a " + free);
            helper.succeed();
        });
    }

    /** O Insone aceita a Lavanda, deixa chegar perto e se revela para quem tenta montar. */
    @GameTest(maxTicks = 80)
    public void insoneEngana(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 556);
        var player = arena.player(helper, 0, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumBlocks.GIANT_SPECTRAL_LAVENDER, 2));
        SleeplessRam ram = arena.spawn(SomniumEntities.SLEEPLESS_RAM, 0, 1, 0);
        ram.setNoAi(false);
        var log = new StringBuilder();
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 20) {
                log.append(ram.isRevealed()).append(' ');
                player.interactOn(ram, InteractionHand.MAIN_HAND, Vec3.ZERO);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            if (now == 40) {
                log.append(ram.isRevealed()).append(' ');
                player.interactOn(ram, InteractionHand.MAIN_HAND, Vec3.ZERO);
                log.append(ram.isRevealed());
            }
            if (now != 41) return;
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(log.toString().equals("false false true"), log.toString());
            helper.succeed();
        });
    }

    /** Tosado, ele não dá lã ao morrer, mas a sela é do jogador. */
    @GameTest
    public void selaDoTosado(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 557);
        var player = arena.player(helper, 0, 0);
        MistRam ram = arena.spawn(SomniumEntities.MIST_RAM, 2, 1, 2);
        ram.trust(player);
        use(player, ram, new ItemStack(Items.SHEARS));
        arena.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(arena.floor()).inflate(10)).forEach(net.minecraft.world.entity.Entity::discard);
        use(player, ram, new ItemStack(SomniumItems.CLOUD_SADDLE));
        ram.kill(arena.level());
        var left = arena.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(arena.floor()).inflate(10)).stream().map(item -> item.getItem().getItem().toString()).toList();
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(left.equals(java.util.List.of("somnium_insomnia_plane:cloud_saddle")), "ficou " + left);
        helper.succeed();
    }

    /** Quem salta fora no meio do vão não perde o Carneiro. */
    @GameTest(maxTicks = 100)
    public void voltaSozinho(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 558);
        var player = arena.player(helper, 0, 0);
        MistRam ram = mount(arena, player);
        WeaverGameTest.ticks(helper, now -> {
            if (now == 5) use(player, ram, ItemStack.EMPTY);
            if (now == 15) player.stopRiding();
            if (now == 16) ram.teleportTo(ram.getX(), MistRam.LOWEST - 5, ram.getZ());
            if (now != 30) return;
            double y = ram.getY();
            boolean alive = ram.isAlive();
            TestPlayers.leave(player);
            ram.discard();
            arena.close();
            helper.assertTrue(alive && y > 190, "ficou em " + y);
            helper.succeed();
        });
    }

    /** Do chão ao ar e ao chão, em linha reta. */
    private static boolean leap(NightmareArena arena, MistRam ram, ServerPlayer player, double from, double to, boolean jumpsOff) {
        AdvancementGameTest.forget(player, "counting_sheep");
        player.startRiding(ram, true, false);
        for (double x = from; x <= to; x += 0.35) {
            boolean ground = x == from || x + 0.35 > to;
            if (jumpsOff && x > 0) player.stopRiding();
            Vec3 at = arena.at(x, ground ? 1 : 3, 0);
            ram.setPos(at.x, at.y, at.z);
            ram.tick();
        }
        return AdvancementGameTest.has(player, "counting_sheep");
    }

    /** Conta o vão, e não o voo: 12 blocos sem chão, com o mesmo cavaleiro do começo ao fim. */
    @GameTest
    public void contandoCarneirinhos(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 640);
        var player = arena.player(helper, 0, 10);
        MistRam ram = mount(arena, player);
        boolean flat = leap(arena, ram, player, -8, 8, false);
        for (int x = -6; x <= 5; x++) for (int z = -2; z <= 2; z++) arena.level().setBlockAndUpdate(arena.floor().offset(x, 0, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        boolean twelve = leap(arena, ram, player, -6.2, 5.4, false), far = leap(arena, ram, player, -8, 8, false), alone = leap(arena, ram, player, -8, 8, true);
        for (int z = -2; z <= 2; z++) arena.level().setBlockAndUpdate(arena.floor().offset(5, 0, z), SomniumBlocks.DREAM_STONE.defaultBlockState());
        boolean eleven = leap(arena, ram, player, -8, 8, false);
        TestPlayers.leave(player);
        arena.close();
        helper.assertTrue(!flat && twelve && far && !alone && !eleven, "sobre chão " + flat + ", 12 rente " + twelve + ", 12 com folga " + far + ", saltou fora " + alone + ", 11 " + eleven);
        helper.succeed();
    }

    /** Mandado ficar, ele ainda come a relva e recupera a lã. */
    @GameTest(maxTicks = 3000)
    public void paradoAindaDaLa(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 559);
        for (BlockPos pos : BlockPos.betweenClosed(arena.floor().offset(-9, 0, -9), arena.floor().offset(9, 0, 9))) arena.level().setBlockAndUpdate(pos, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState());
        var player = arena.player(helper, 0, 0);
        var flock = new java.util.ArrayList<MistRam>();
        for (int i = 0; i < 12; i++) {
            MistRam ram = arena.spawn(SomniumEntities.MIST_RAM, i % 4 * 4 - 6, 1, i / 4 * 4 - 4);
            ram.trust(player);
            ram.shear(arena.level(), net.minecraft.sounds.SoundSource.PLAYERS, new ItemStack(Items.SHEARS));
            player.setShiftKeyDown(true);
            player.setPos(ram.position().add(1, 0, 0));
            use(player, ram, ItemStack.EMPTY);
            flock.add(ram);
        }
        player.setShiftKeyDown(false);
        var spots = flock.stream().map(MistRam::position).toList();
        WeaverGameTest.ticks(helper, now -> {
            boolean grown = flock.stream().anyMatch(ram -> !ram.isSheared());
            if (!grown && now < 2900) return;
            double walked = 0;
            for (int i = 0; i < flock.size(); i++) walked = Math.max(walked, flock.get(i).position().distanceTo(spots.get(i)));
            boolean all = flock.stream().allMatch(MistRam::isStaying);
            String company = arena.company(player);
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(grown && all && walked < 1.5, "recuperou " + grown + ", todos parados " + all + ", andou " + walked + ": de " + spots + " para " + flock.stream().map(MistRam::position).toList() + ", vidas " + flock.stream().map(MistRam::getHealth).toList() + company);
            helper.succeed();
        });
    }

    /** Quem dá a Lavanda e vai embora não deixa um Insone manso para sempre. */
    @GameTest(maxTicks = 900)
    public void insoneCansaDeEsperar(GameTestHelper helper) {
        var arena = NightmareArena.open(helper, 565);
        var player = arena.player(helper, 0, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumBlocks.GIANT_SPECTRAL_LAVENDER));
        SleeplessRam ram = arena.spawn(SomniumEntities.SLEEPLESS_RAM, 0, 1, 0);
        ram.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        boolean[] soon = {false};
        WeaverGameTest.ticks(helper, now -> {
            player.setHealth(20);
            if (now == 10) {
                player.interactOn(ram, InteractionHand.MAIN_HAND, Vec3.ZERO);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            if (now == 300) soon[0] = ram.isRevealed();
            if (now < 800 && !(now > 300 && ram.isRevealed())) return;
            boolean late = ram.isRevealed();
            TestPlayers.leave(player);
            arena.close();
            helper.assertTrue(!soon[0] && late, "cedo " + soon[0] + ", depois " + late);
            helper.succeed();
        });
    }
}
