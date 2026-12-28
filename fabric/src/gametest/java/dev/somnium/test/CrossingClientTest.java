package dev.somnium.test;

import java.util.function.Consumer;

import dev.somnium.Somnium;
import dev.somnium.client.CrossingOverlay;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A travessia pela Cama como a tela a mostra: ida, volta, desistência e sem efeitos de distorção. */
public class CrossingClientTest implements FabricClientGameTest {
    private static final BlockPos FOOT = new BlockPos(200, 100, 0), PLANE_BED = new BlockPos(10, 101, 10);
    private ClientGameTestContext client;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        world = context.worldBuilder().create();
        try {
            for (String command : new String[] {"difficulty peaceful", "gamemode survival @a", "time set midnight", "execute in overworld run forceload add 190 -10 210 10",
                "execute in overworld run fill 195 99 -5 206 104 6 oak_planks", "execute in overworld run fill 196 100 -4 205 103 5 air", "execute in overworld run setblock 200 104 0 glowstone",
                "execute in overworld run tp @a 200.5 100 2.5 180 10"}) world.getServer().runCommand(command);
            client.waitTicks(40);
            bed(FOOT);
            cross("ida", FOOT);
            check(client.computeOnClient(mc -> mc.level.dimension() == Somnium.INSOMNIA_PLANE), "não chegou ao Plano");

            bed(PLANE_BED);
            server(p -> p.teleportTo(10.5, 101, 11.5));
            client.waitTicks(20);
            cross("volta", PLANE_BED);

            // Levar dano abre os olhos na hora, no mesmo lugar.
            client.waitTicks(20);
            server(p -> { p.teleportTo(200.5, 100, 2.5); use(p, FOOT); });
            client.waitTicks(35);
            check(covers(), "não estava caindo");
            server(p -> p.hurtServer(p.level(), p.damageSources().generic(), 1));
            client.waitTicks(16);
            check(!covers() && lying() == 0, "continuou de olhos fechados depois do dano");
            client.takeScreenshot("travessia_desistiu");

            // Sem efeitos de distorção, a câmera fica parada e o vazio não aparece.
            client.runOnClient(mc -> mc.options.screenEffectScale().set(0.0));
            server(p -> { p.setHealth(20); use(p, FOOT); });
            client.waitTicks(20);
            check(lying() == 0, "a câmera se mexeu com o efeito em zero");
            client.waitTicks(20);
            client.takeScreenshot("travessia_conforto");
            client.waitTicks(100);
            check(!covers(), "não abriu os olhos com o efeito em zero");

            // O ritual: a mesma queda, nos últimos segundos de sono.
            client.runOnClient(mc -> mc.options.screenEffectScale().set(1.0));
            world.getServer().runCommand("execute in overworld run tp @a 200.5 100 2.5 180 10");
            client.waitTicks(20);
            server(p -> {
                var bed = net.minecraft.world.level.block.Blocks.BED.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
                p.level().setBlock(FOOT, bed, 2 | 16);
                p.level().setBlock(FOOT.east(), bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), 2 | 16);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CLOCK));
                p.getStats().setValue(p, net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST), 72_000);
                use(p, FOOT);
                check(p.isSleeping(), "não deitou para o ritual");
            });
            client.waitTicks(30);
            check(client.computeOnClient(mc -> mc.player.isSleeping()) && !covers(), "a queda do ritual começou cedo");
            client.waitTicks(50);
            check(covers(), "o ritual não mostrou a queda");
            client.takeScreenshot("travessia_ritual");
            client.waitTicks(90);
            check(!covers() && client.computeOnClient(mc -> mc.level.dimension() == Somnium.INSOMNIA_PLANE), "o ritual não chegou");
            client.takeScreenshot("travessia_ritual_fim");
        } finally {
            world.close();
        }
    }

    private void cross(String name, BlockPos foot) {
        server(p -> use(p, foot));
        int now = 0, shot = 0;
        for (int at : new int[] {6, 10, 18, 22, 33, 48}) {
            client.waitTicks(at - now);
            now = at;
            client.takeScreenshot("travessia_" + name + "_" + ++shot);
        }
        int loading = 0, closed = 0;
        for (; covers() && closed < 400; closed++) {
            boolean screen = client.computeOnClient(mc -> mc.gui.screen() instanceof LevelLoadingScreen);
            if (screen && loading++ == 0) client.takeScreenshot("travessia_" + name + "_carregando");
            client.waitTick();
        }
        boolean uncovered = client.computeOnClient(mc -> mc.gui.screen() instanceof LevelLoadingScreen);
        System.out.println("MEDE travessia " + name + ": " + (now + closed) + " ticks de olhos fechados, " + loading + " carregando");
        check(!uncovered && closed < 400, name + ": a tela de carregamento apareceu, ou os olhos não abriram");
        int since = 0;
        for (int at : new int[] {3, 8, 13, 18}) {
            client.waitTicks(at - since);
            since = at;
            client.takeScreenshot("travessia_" + name + "_abre" + at);
        }
        client.waitTicks(20);
        check(lying() == 0 && !covers(), name + ": a câmera não voltou");
        client.takeScreenshot("travessia_" + name + "_fim");
    }

    private boolean covers() { return client.computeOnClient(mc -> CrossingOverlay.covers()); }

    private float lying() { return client.computeOnClient(mc -> CrossingOverlay.lying(0)); }

    private void bed(BlockPos foot) {
        server(p -> {
            var state = SomniumBlocks.NIGHTMARE_BED.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
            p.level().setBlock(foot, state, 2 | 16);
            p.level().setBlock(foot.east(), state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), 2 | 16);
        });
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private void server(Consumer<ServerPlayer> action) { world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst())); }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
