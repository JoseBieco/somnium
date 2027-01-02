package dev.somnium.test;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.minecraft.client.CameraType;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import dev.somnium.block.GiantLampBlock;
import dev.somnium.boss.bogeyman.Bogeyman;
import dev.somnium.boss.bogeyman.BogeymanRules.Attack;
import dev.somnium.boss.bogeyman.Hideout;
import dev.somnium.boss.bogeyman.MusicBoxBlockEntity;
import dev.somnium.boss.bogeyman.RoomLayout;
import dev.somnium.client.BossMusic;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** O Quarto Gigante e cada ato do Bicho-Papão, com a luta de verdade, num servidor dedicado. As capturas são para conferir a olho. */
public class BogeymanClientTest implements FabricClientGameTest {
    private static final BlockPos CENTER = new BlockPos(8, 200, 8);
    private static final int PATIENCE = 400;

    private ClientGameTestContext client;
    private TestDedicatedServerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        world = context.worldBuilder().createServer(); // dedicado: o que o cliente mostra veio mesmo pela rede
        try (var connection = world.connect()) {
            connection.waitForChunksDownload();
            world.runCommand("gamerule send_command_feedback false");
            world.runCommand("gamerule spawn_mobs false");
            world.runCommand("place template somnium_insomnia_plane:giant_room " + (CENTER.getX() - 20) + " " + (CENTER.getY() - 4) + " " + (CENTER.getZ() - 21));
            server(player -> {
                player.setGameMode(GameType.CREATIVE);
                look(player, -11, 9, 11, 0, 3, -4);
            });
            client.runOnClient(mc -> {
                mc.gui.hud.toggle();
                mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.02); // em zero, o jogo nem a toca
            });
            world.runCommand("time set 12600");
            for (int[] at : new int[][] {{-34, 34}, {34, 34}, {-34, -34}, {34, -34}}) {
                server(player -> look(player, at[0], 14, at[1], 0, 10, 0));
                client.waitTicks(at[0] < 0 && at[1] > 0 ? 100 : 30);
                photo("fachada_" + at[0] + "_" + at[1]);
            }
            server(player -> look(player, -11, 9, 11, 0, 3, -4));
            client.waitTicks(20);
            photo("quarto");
            for (double[] at : new double[][] {{0, 1, 4, -11, 2, -9}, {5, 2, -4, 11, 1.5, -12}, {-3, 2, 5, -8, 4, 13}, {4, 2, 5, 11, 2, 11}, {8, 1, 13, 0, 4, -4}}) {
                server(player -> look(player, at[0], at[1], at[2], at[3], at[4], at[5]));
                client.waitTicks(10);
                photo("canto_" + (int) at[3] + "_" + (int) at[5]);
            }
            server(player -> look(player, 7, 1, 6, 13, 3, 0));
            client.waitTicks(10);
            photo("armario_aberto");
            server(player -> {
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().invulnerable = true;
                box(player).wind(player.level(), player);
            });
            until(boss -> boss.inside() != null && boss.inside().isPeeking());
            server(player -> face(player, boss(player).inside(), 6));
            client.waitTicks(12);
            photo("fresta");
            if (!playing()) throw new AssertionError("a luta não tem a música dele");
            begin(Attack.LUNGE, 24, "saindo");
            until(boss -> boss.attackTick() >= 34);
            photo("bote");
            pose(Attack.SWEEP, 23, "varrida");
            pose(Attack.BREATH, 33, "sopro");
            pose(Attack.HANGERS, 18, "cabides_aviso");
            until(boss -> boss.attackTick() >= 30);
            photo("cabides");
            until(boss -> boss.attack() != Attack.HANGERS);
            server(player -> {
                relight(player);
                stand(player, 7);
            });
            begin(Attack.CEILING, 22, "teto_salto");
            until(boss -> boss.attackTick() >= 60);
            server(player -> look(player, -6, 1, 6, boss(player).getX() - CENTER.getX() - 0.5, 9, boss(player).getZ() - CENTER.getZ() - 0.5));
            client.waitTicks(4);
            photo("teto");
            from(0, Attack.JACK, 15, "bau_mexe", 4, 1, -2, 9, 2.5, -10);
            until(boss -> boss.attackTick() >= 47);
            photo("bau_salto");
            until(boss -> boss.attack() != Attack.JACK);
            from(4, Attack.GRAB, 14, "colcha_mexe", 4, 1, 3, 0, 1, -4);
            server(player -> {
                for (Vec3i lamp : RoomLayout.LAMPS) GiantLampBlock.set(player.level(), box(player).at(lamp), lamp.getZ() == 8); // a luz desmancha o braço
            });
            until(boss -> boss.attackTick() >= 37);
            client.waitTicks(3);
            photo("braco");
            server(player -> look(player, 6, 2, -1, 0, 0.6, -2)); // de lado, para ver a manga
            client.waitTicks(2);
            photo("manga");
            until(boss -> boss.attack() != Attack.GRAB);
            from(1, Attack.SEEK, 30, "esconde_esconde", -5, 1, 5, 5, 2, -8);
            until(boss -> boss.attack() != Attack.SEEK);
            server(player -> {
                Bogeyman boss = boss(player);
                aside(boss);
                for (Vec3i lamp : RoomLayout.LAMPS) GiantLampBlock.set(player.level(), box(player).at(lamp), lamp.getZ() == 8); // a luz desmancha as mãos
                boss.begin(Attack.HANDS);
                look(player, 0, 1, 5, 0, 0.8, -1);
            });
            until(boss -> boss.attack() != Attack.HANDS);
            client.waitTicks(5);
            photo("maos");
            server(player -> {
                relight(player);
                aside(boss(player));
                boss(player).stun(40);
                Hideout wardrobe = box(player).hideouts().getFirst();
                Hideout bed = box(player).hideouts().getLast();
                wardrobe.shut();
                bed.shut();
                look(player, 5, 1, 4, 0, 2, -6);
            });
            client.waitTicks(15);
            photo("trancados");
            server(player -> {
                boss(player).stun(100);
                stand(player, 5);
            });
            client.waitTicks(20);
            photo("preso");
            server(player -> {
                stand(player, 5);
                boss(player).hurtServer(player.level(), player.damageSources().genericKill(), 10_000);
            });
            client.waitTicks(30);
            photo("morte");
            client.waitTicks(60);
            if (playing()) throw new AssertionError("a música da luta continua depois do fim");
            server(player -> look(player, 6, 1, -4, 10, 2, -11));
            client.waitTicks(10);
            photo("premio");
            server(player -> {
                var level = player.level();
                BlockPos floor = CENTER.offset(0, 1, 2);
                level.setBlockAndUpdate(floor.west(2), SomniumBlocks.BOGEYMAN_HOOD.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
                level.setBlockAndUpdate(floor, SomniumBlocks.BOGEYMAN_PLUSH.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
                level.setBlockAndUpdate(floor.east(2), SomniumBlocks.NIGHT_LIGHT.defaultBlockState());
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(SomniumBlocks.BOGEYMAN_HOOD));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.BOGEYMAN_HANGER));
                look(player, 0, 1, 5, 0, 1.4, 2);
            });
            client.runOnClient(mc -> mc.gui.hud.toggle());
            client.waitTicks(15);
            photo("itens");
            client.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            client.waitTicks(5);
            photo("capuz");
        } finally {
            world.close();
        }
    }

    private boolean playing() { return client.computeOnClient(mc -> mc.getMusicManager().isPlayingMusic(BossMusic.BOGEYMAN)); }

    private void begin(Attack attack, int tick, String name) {
        server(player -> boss(player).begin(attack));
        until(boss -> boss.attackTick() >= tick);
        photo(name);
    }

    private void pose(Attack attack, int tick, String name) {
        server(player -> {
            relight(player);
            stand(player, 4.5);
        });
        begin(attack, tick, name);
    }

    /** Começa um ataque de dentro de um esconderijo, com a câmera em {@code x y z} olhando para {@code atX atY atZ}. */
    private void from(int hideout, Attack attack, int tick, String name, double x, double y, double z, double atX, double atY, double atZ) {
        server(player -> {
            relight(player);
            Bogeyman boss = boss(player);
            if (boss.inside() != null) boss.leave(boss.inside());
            boss.enter(box(player).hideouts().get(hideout));
            look(player, x, y, z, atX, atY, atZ);
        });
        begin(attack, tick, name);
    }

    /** Põe o chefe no meio do tapete e o jogador diante dele. */
    private static void stand(ServerPlayer player, double away) {
        Bogeyman boss = boss(player);
        if (boss.inside() != null) boss.leave(boss.inside());
        boss.setPos(spot(4, 1, 2));
        look(player, 4, 1, 2 + away, 4, 2.4, 2);
        boss.face(player.position());
    }

    /** Tira o chefe da frente da câmera. */
    private static void aside(Bogeyman boss) {
        if (boss.inside() != null) boss.leave(boss.inside());
        boss.setPos(spot(-10, 1, 9));
    }

    private static void relight(ServerPlayer player) {
        for (Vec3i lamp : RoomLayout.LAMPS) GiantLampBlock.set(player.level(), box(player).at(lamp), true);
    }

    private static void face(ServerPlayer player, Hideout hideout, double away) {
        Vec3 mouth = hideout.mouth(), at = mouth.add(hideout.front().getUnitVec3().scale(away - 1)).add(hideout.front().getClockWise().getUnitVec3().scale(3)); // de lado: há um abajur bem em frente aos armários laterais
        look(player, at.x - CENTER.getX() - 0.5, 1, at.z - CENTER.getZ() - 0.5, mouth.x - CENTER.getX() - 0.5, 3.2, mouth.z - CENTER.getZ() - 0.5);
    }

    private static Vec3 spot(double x, double y, double z) { return Vec3.atBottomCenterOf(CENTER).add(x, y, z); }

    private static void look(ServerPlayer player, double x, double y, double z, double atX, double atY, double atZ) {
        Vec3 from = spot(x, y, z), to = spot(atX, atY, atZ).subtract(from.add(0, player.getEyeHeight(), 0));
        player.teleportTo(player.level(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())), true);
        if (player.isCreative()) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
    }

    private static MusicBoxBlockEntity box(ServerPlayer player) { return (MusicBoxBlockEntity) player.level().getBlockEntity(CENTER.offset(0, 1, 7)); }

    private static Bogeyman boss(ServerPlayer player) { return box(player).boss(); }

    private void until(Predicate<Bogeyman> ready) {
        for (int i = 0; i < PATIENCE; i++) {
            if (world.computeOnServer(server -> ready.test(boss(server.getPlayerList().getPlayers().getFirst())))) return;
            client.waitTicks(1);
        }
        throw new AssertionError("o chefe não chegou lá em " + PATIENCE + " ticks");
    }

    private void server(Consumer<ServerPlayer> action) { world.runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst())); }

    private void photo(String name) { client.takeScreenshot("papao_" + name); }
}
