package dev.somnium.test;

import java.util.function.Consumer;

import dev.somnium.Somnium;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.travel.Clearing;
import dev.somnium.travel.DreamTransitions;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Travessias com um jogador de verdade: o de mentira não dorme nem acumula estatística. */
public class TravelClientTest implements FabricClientGameTest {
    /** Pé da cama. Fica longe do spawn, para distinguir os dois destinos da volta. */
    private static final BlockPos FOOT = new BlockPos(200, 100, 0), HEAD = FOOT.east();
    private static final BlockPos PLANE_BED = new BlockPos(10, 101, 10);
    /** Acima do relevo, que vai até y=176. */
    private static final BlockPos FAR_BED = new BlockPos(300, 180, 0);
    private static final Block RED_BED = Blocks.BED.pick(DyeColor.RED);

    private ClientGameTestContext client;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        speedUp();
        world = context.worldBuilder().create();
        try {
            setUpWorld();
            nightmareBed();
            lastBed();
            ritual();
        } finally {
            world.close();
        }
    }

    private void ritual() {
        // a) 72.000 ticks + Relógio
        lieDown(72_000, RED_BED, Items.CLOCK, InteractionHand.MAIN_HAND);
        waitForPlane(140);
        server(p -> {
            check(p.position().distanceTo(Clearing.ARRIVAL) < 1, "a) chegou em " + p.position());
            check(p.level().getServer().overworld().isDarkOutside(), "a) a noite passou");
            check(!p.isSleeping(), "a) ainda dormindo");
            check(p.getMainHandItem().is(Items.CLOCK), "a) o Relógio foi consumido");
            DreamTransitions.leave(p);
            check(nearBed(p), "a) voltou para " + p.position());
        });

        // O Apanhador de Sonhos também serve de foco
        lieDown(72_000, RED_BED, SomniumBlocks.DREAM_CATCHER.asItem(), InteractionHand.MAIN_HAND);
        waitForPlane(140);
        server(p -> {
            check(p.getMainHandItem().is(SomniumBlocks.DREAM_CATCHER.asItem()), "o Apanhador foi consumido");
            DreamTransitions.leave(p);
        });

        // b) um tick a menos
        lieDown(71_999, RED_BED, Items.CLOCK, InteractionHand.MAIN_HAND);
        staysInOverworld("b)");

        // c) sem foco
        lieDown(72_000, RED_BED, Items.STICK, InteractionHand.MAIN_HAND);
        staysInOverworld("c)");

        // d) levantar ou sofrer dano antes do fim
        lieDown(72_000, RED_BED, Items.CLOCK, InteractionHand.MAIN_HAND);
        client.waitTicks(50);
        server(p -> p.stopSleepInBed(true, true));
        staysInOverworld("d) levantou");
        lieDown(72_000, RED_BED, Items.CLOCK, InteractionHand.MAIN_HAND);
        client.waitTicks(50);
        server(p -> p.hurtServer(p.level(), p.damageSources().generic(), 1));
        staysInOverworld("d) dano");

        // e) cama de palha, Relógio na outra mão
        lieDown(72_000, Blocks.STRAW_BED, Items.CLOCK, InteractionHand.OFF_HAND);
        waitForPlane(140);
        server(p -> {
            check(!p.level().getServer().overworld().getBlockState(HEAD).is(Blocks.STRAW_BED), "e) a cama de palha não se destruiu");
            DreamTransitions.leave(p);
            check(nearSpawn(p), "e) voltou para " + p.position());
        });

        // f) cama de origem quebrada
        lieDown(72_000, RED_BED, Items.CLOCK, InteractionHand.MAIN_HAND);
        waitForPlane(140);
        world.getServer().runCommand("execute in overworld run fill 190 100 -10 210 104 10 air");
        world.getServer().runCommand("execute in overworld run spawnpoint @p 205 100 8");
        server(p -> {
            DreamTransitions.leave(p);
            check(p.level().dimension() == Level.OVERWORLD && p.position().distanceTo(new Vec3(205.5, 100, 8.5)) < 2, "f) voltou para " + p.position());
        });

        // g) sair do jogo no meio
        lieDown(72_000, RED_BED, Items.CLOCK, InteractionHand.MAIN_HAND);
        client.waitTicks(50);
        var save = world.getWorldSave();
        world.close();
        world = save.open();
        setUpWorld();
        staysInOverworld("g)");
    }

    private void nightmareBed() {
        // a) de dia, com o botão direito segurado; f) sem mexer na insônia nem no renascimento
        prepare(SomniumBlocks.NIGHTMARE_BED, "noon");
        world.getServer().runCommand("execute in overworld run spawnpoint @p 205 100 8");
        server(p -> p.getStats().setValue(p, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), 5000));
        for (int i = 0; i < 10; i++) {
            server(p -> { if (p.level().dimension() == Level.OVERWORLD) use(p, FOOT); });
            client.waitTicks(4);
        }
        waitForPlane(40);
        server(p -> {
            check(p.position().distanceTo(Clearing.ARRIVAL) < 1, "a) chegou em " + p.position());
            check(p.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)) >= 5000, "f) zerou a insônia");
            check(p.getRespawnConfig().respawnData().pos().equals(new BlockPos(205, 100, 8)), "f) mudou o renascimento");
        });

        // b) a volta, por uma Cama dentro do Plano
        placeBed(PLANE_BED);
        server(p -> { p.teleportTo(10.5, 101, 11.5); use(p, PLANE_BED); });
        client.waitTicks(DreamTransitions.CROSSING_TICKS - 10);
        server(p -> check(p.level().dimension() == Somnium.INSOMNIA_PLANE, "b) saiu antes da hora"));
        client.waitTicks(20);
        server(p -> check(nearBed(p), "b) voltou para " + p.position()));

        // c) dano, d) afastar-se, e a Cama quebrada no meio
        interrupted("c)", p -> p.hurtServer(p.level(), p.damageSources().generic(), 1));
        interrupted("d)", p -> p.teleportTo(p.getX(), p.getY(), p.getZ() + 2.5));
        interrupted("Cama quebrada:", p -> p.level().destroyBlock(HEAD, false));

        // e) no Nether
        world.getServer().runCommand("execute in the_nether run tp @p 0.5 100 2.5");
        client.waitTicks(20);
        world.getServer().runCommand("execute in the_nether run fill -4 99 -4 4 99 4 stone");
        world.getServer().runCommand("execute in the_nether run fill -4 100 -4 4 103 4 air");
        BlockPos nether = new BlockPos(0, 100, 0);
        placeBed(nether);
        server(p -> { p.teleportTo(0.5, 100, 2.5); use(p, nether); });
        client.waitTicks(80);
        server(p -> {
            check(p.level().dimension() == Level.NETHER, "e) foi transportado");
            check(p.level().getBlockState(nether).is(SomniumBlocks.NIGHTMARE_BED) && p.level().getBlockState(nether.below()).is(Blocks.STONE), "e) a Cama sumiu ou explodiu");
        });
    }

    private void lastBed() {
        // a) sair por uma Cama no Plano e entrar pela do Overworld
        enterByBed();
        goToFarBed();
        world.getServer().runCommand("execute in somnium_insomnia_plane:insomnia_plane run fill 296 179 -4 304 179 4 stone");
        placeBed(FAR_BED);
        server(p -> { p.teleportTo(300.5, 180, 2.5); use(p, FAR_BED); });
        client.waitTicks(70);
        server(p -> check(nearBed(p), "a) voltou para " + p.position()));
        enterByBed();
        server(p -> check(nearFarBed(p), "a) chegou em " + p.position()));

        // e) sair pelo portal não muda o ponto salvo
        client.waitTicks(20);
        server(p -> p.teleportTo(0.5, 101, 0.5));
        client.waitTicks(80);
        server(p -> check(nearBed(p), "e) o portal levou a " + p.level().dimension().identifier() + " " + p.position()));

        // b) o mesmo destino pelo ritual
        lieDown(72_000, RED_BED, Items.CLOCK, InteractionHand.MAIN_HAND);
        waitForPlane(140);
        server(p -> check(nearFarBed(p), "b) chegou em " + p.position()));

        // d) Cama coberta
        client.waitTicks(20);
        world.getServer().runCommand("execute in somnium_insomnia_plane:insomnia_plane run fill 296 180 -4 304 184 4 stone replace air");
        server(DreamTransitions::leave);
        enterByBed();
        server(p -> check(p.position().distanceTo(Clearing.ARRIVAL) < 1, "d) chegou em " + p.position()));

        // c) Cama quebrada
        goToFarBed();
        world.getServer().runCommand("execute in somnium_insomnia_plane:insomnia_plane run fill 296 180 -4 304 184 4 air");
        server(DreamTransitions::leave);
        enterByBed();
        server(p -> check(p.position().distanceTo(Clearing.ARRIVAL) < 1, "c) chegou em " + p.position()));
        server(DreamTransitions::leave);
    }

    private void enterByBed() {
        prepare(SomniumBlocks.NIGHTMARE_BED, "noon");
        server(p -> use(p, FOOT));
        waitForPlane(80);
    }

    private void goToFarBed() {
        world.getServer().runCommand("execute in somnium_insomnia_plane:insomnia_plane run tp @p 300.5 190 2.5");
        client.waitTicks(20);
    }

    private static boolean nearFarBed(ServerPlayer player) {
        return player.level().dimension() == Somnium.INSOMNIA_PLANE && player.position().distanceTo(Vec3.atBottomCenterOf(FAR_BED)) < 3;
    }

    private void interrupted(String name, Consumer<ServerPlayer> interruption) {
        prepare(SomniumBlocks.NIGHTMARE_BED, "noon");
        server(p -> use(p, FOOT));
        client.waitTicks(20);
        server(interruption);
        client.waitTicks(80);
        server(p -> check(p.level().dimension() == Level.OVERWORLD, name + " foi transportado"));
    }

    // ---- apoio ----

    /** Coloca uma Cama do Pesadelo na dimensão em que o jogador está. */
    private void placeBed(BlockPos foot) {
        server(p -> placeBed(p, foot, SomniumBlocks.NIGHTMARE_BED));
    }

    private static void placeBed(ServerPlayer player, BlockPos foot, Block bed) {
        var state = bed.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        player.level().setBlock(foot, state, 2 | 16);
        player.level().setBlock(foot.east(), state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), 2 | 16);
    }

    /** O cliente de teste anda junto com o servidor, a 20 ticks por segundo. Aqui os dois vão a até 200. */
    private void speedUp() {
        client.runOnClient(mc -> {
            mc.options.framerateLimit().set(260);
            mc.options.enableVsync().set(false);
            mc.options.renderDistance().set(5);
            try {
                var timer = Minecraft.class.getDeclaredField("deltaTracker");
                timer.setAccessible(true);
                var millis = DeltaTracker.Timer.class.getDeclaredField("msPerTick");
                millis.setAccessible(true);
                millis.setFloat(timer.get(mc), 5);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
    }

    private void setUpWorld() {
        world.getServer().runCommand("tick rate 200");
        world.getServer().runCommand("difficulty peaceful");
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("execute in overworld run forceload add 190 -10 210 10");
        client.waitTicks(40);
    }

    private void server(Consumer<ServerPlayer> action) {
        world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    /** Põe o jogador ao lado de uma cama nova, de noite, e a usa no mesmo tick. */
    private void lieDown(int ticksSinceRest, Block bed, net.minecraft.world.item.Item held, InteractionHand hand) {
        prepare(bed, "midnight");
        server(p -> {
            p.getInventory().clearContent();
            p.setItemInHand(hand, new ItemStack(held));
            p.getStats().setValue(p, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), ticksSinceRest);
            use(p, FOOT);
            check(p.isSleeping(), "não deitou: " + p.position() + ", " + p.level().getBlockState(FOOT) + ", noite=" + p.level().isDarkOutside());
        });
    }

    private void prepare(Block bed, String time) {
        var s = world.getServer();
        s.runCommand("time set " + time);
        s.runCommand("execute in overworld run tp @a 200.5 100 2.5");
        s.runCommand("execute in overworld run fill 190 99 -10 210 99 10 stone");
        s.runCommand("execute in overworld run fill 190 100 -10 210 104 10 air");
        server(p -> {
            placeBed(p, FOOT, bed);
            p.setRespawnPosition(null, false);
            p.setHealth(p.getMaxHealth());
        });
        client.waitTicks(20);
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private void waitForPlane(int timeout) {
        world.getServer().waitFor(server -> server.getPlayerList().getPlayers().getFirst().level().dimension() == Somnium.INSOMNIA_PLANE, timeout);
    }

    private void staysInOverworld(String name) {
        for (int i = 0; i < 14; i++) {
            client.waitTicks(10);
            server(p -> check(p.level().dimension() == Level.OVERWORLD, name + " foi transportado"));
        }
    }

    private static boolean nearBed(ServerPlayer player) {
        return player.level().dimension() == Level.OVERWORLD && player.position().distanceTo(Vec3.atBottomCenterOf(HEAD)) < 3;
    }

    private static boolean nearSpawn(ServerPlayer player) {
        BlockPos spawn = player.level().getRespawnData().pos();
        return player.level().dimension() == Level.OVERWORLD && Math.hypot(player.getX() - spawn.getX(), player.getZ() - spawn.getZ()) < 30;
    }
}
