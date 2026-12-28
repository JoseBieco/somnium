package dev.somnium.test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Properties;
import java.util.concurrent.LinkedBlockingQueue;

import dev.somnium.entity.MistRam;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.phys.Vec3;

/** Servidor dedicado com 150 ms de ida e volta: o Carneiro não treme, não é puxado de volta, vence o vão e volta em névoa. Não faz parte da suíte. */
public class RamLatencyMeasure implements FabricClientGameTest {
    private static final int SERVER = 25_731, SLOW = 25_732, ONE_WAY = 75, LENGTH = 40, GAP = 12;

    private record Piece(long due, byte[] bytes) {}

    @Override
    public void runTest(ClientGameTestContext context) {
        var properties = new Properties();
        properties.setProperty("server-port", Integer.toString(SERVER));
        properties.setProperty("network-compression-threshold", "256");
        try (var server = context.worldBuilder().createServer(properties); var door = new ServerSocket(SLOW, 1, InetAddress.getLoopbackAddress())) {
            Thread.ofPlatform().daemon().start(() -> serve(door));
            String address = "localhost:" + SLOW;
            context.runOnClient(mc -> ConnectScreen.startConnecting(mc.gui.screen(), mc, ServerAddress.parseString(address), new ServerData("lento", address, ServerData.Type.OTHER), false, null));
            context.waitFor(mc -> mc.level != null && mc.player != null, 1200);
            context.waitTicks(40);
            server.runOnServer(running -> RamClientTest.prepare(running.getPlayerList().getPlayers().getFirst()));
            context.waitFor(mc -> mc.player.getVehicle() instanceof MistRam, 400);
            context.waitTicks(60);
            ride(context);
            context.runOnClient(mc -> mc.level.disconnect(net.minecraft.network.chat.Component.empty()));
            context.waitTicks(20);
            context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static Vec3 at(ClientGameTestContext context) { return context.computeOnClient(mc -> mc.player.getVehicle() == null ? Vec3.ZERO : mc.player.getVehicle().position()); }

    private static void ride(ClientGameTestContext context) {
        int start = 600;
        context.runOnClient(mc -> mc.player.setYRot(0));
        var input = context.getInput();
        double back = 0, jerk = 0;
        input.holdKey(options -> options.keyUp);
        Vec3 last = at(context);
        double step = 0;
        int ticks = 0;
        boolean charging = false, released = false, gliding = false;
        while (at(context).z < start + LENGTH + GAP + 6 && ticks++ < 260) {
            double z = last.z - start - LENGTH;
            if (!charging && z > -5.5) { input.holdKey(options -> options.keyJump); charging = true; }
            else if (charging && !released && z > -0.8) { input.releaseKey(options -> options.keyJump); released = true; }
            else if (released && !gliding && z > 0.6) { input.holdKey(options -> options.keyJump); gliding = true; }
            context.waitTick();
            Vec3 now = at(context);
            double moved = now.z - last.z;
            back = Math.min(back, moved);
            if (ticks > 20) jerk = Math.max(jerk, Math.abs(moved - step));
            step = moved;
            last = now;
        }
        input.releaseKey(options -> options.keyJump);
        input.releaseKey(options -> options.keyUp);
        double y = at(context).y;
        System.out.println(String.format("MEDE atraso: chegou em %d ticks a z %.1f, altura %.2f, recuo %.3f, maior tranco %.3f", ticks, last.z - start - LENGTH, y - 221, back, jerk));
        // Sai pela lateral e cai no vazio.
        context.waitTicks(20);
        context.runOnClient(mc -> mc.player.setYRot(90));
        input.holdKey(options -> options.keyUp);
        context.waitTicks(30);
        input.releaseKey(options -> options.keyUp);
        int fell = 0;
        double low = at(context).y;
        while (fell++ < 400 && !(low < 100 && at(context).y > 200)) {
            context.waitTick();
            low = Math.min(low, at(context).y);
        }
        context.waitTicks(20);
        System.out.println("MEDE névoa: desceu a " + Math.round(low) + ", voltou a " + at(context) + " em " + fell + " ticks, vida " + context.computeOnClient(mc -> mc.player.getHealth()));
        if (back < -0.01 || jerk > 0.3 || y < 220.9 || at(context).y < 220.9) throw new AssertionError("treme ou não chega");
    }

    private static void serve(ServerSocket door) {
        try {
            Socket near = door.accept(), far = new Socket(InetAddress.getLoopbackAddress(), SERVER);
            near.setTcpNoDelay(true);
            far.setTcpNoDelay(true);
            pipe(near.getInputStream(), far.getOutputStream());
            pipe(far.getInputStream(), near.getOutputStream());
        } catch (IOException e) {
            // o teste acabou
        }
    }

    private static void pipe(InputStream from, OutputStream to) {
        var queue = new LinkedBlockingQueue<Piece>();
        Thread.ofPlatform().daemon().start(() -> {
            byte[] buffer = new byte[65_536];
            try {
                for (int read; (read = from.read(buffer)) >= 0;) queue.add(new Piece(System.nanoTime() + ONE_WAY * 1_000_000L, java.util.Arrays.copyOf(buffer, read)));
            } catch (IOException e) {
                // fechou
            }
        });
        Thread.ofPlatform().daemon().start(() -> {
            try {
                while (true) {
                    Piece piece = queue.take();
                    long wait = piece.due - System.nanoTime();
                    if (wait > 0) Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
                    to.write(piece.bytes);
                    to.flush();
                }
            } catch (IOException | InterruptedException e) {
                // fechou
            }
        });
    }
}
