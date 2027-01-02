package dev.somnium.test;

import java.util.Set;

import dev.somnium.boss.sandman.SandHubBlockEntity;
import dev.somnium.boss.sandman.Sandman;
import dev.somnium.boss.sandman.SandmanRules.Attack;
import dev.somnium.client.BossMusic;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** O pátio e o João Pestana em ação: as fotos, a música e o cochilo na tela. */
public class SandmanClientTest implements FabricClientGameTest {
    private static final BlockPos HUB = new BlockPos(0, 100, 0);
    private ClientGameTestContext client;
    private TestSingleplayerContext world;

    @FunctionalInterface
    private interface Work { void on(ServerLevel level, ServerPlayer player); }

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        world = context.worldBuilder().create();
        try {
            for (String rule : new String[] {"send_command_feedback false", "spawn_mobs false", "advance_time false"}) world.getServer().runCommand("gamerule " + rule);
            world.getServer().runCommand("time set 1000");
            client.getInput().pressKey(options -> options.keyToggleGui);
            server((level, player) -> {
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                look(player, 12, 9, 14, 0, 1, 0);
            });
            client.waitTicks(40);
            world.getServer().runCommand("place template somnium_insomnia_plane:sand_court " + (HUB.getX() - 19) + " " + (HUB.getY() - 1) + " " + (HUB.getZ() - 19));
            client.waitTicks(60);
            photo("patio");
            server((level, player) -> look(player, 0, 6, 34, 0, 3, 0));
            client.waitTicks(20);
            photo("portao");
            server((level, player) -> look(player, 5.5, 1, 5.5, 8, 2, 8));
            client.waitTicks(10);
            photo("fonte");
            server((level, player) -> look(player, 2.5, 1, 1.5, 0, 1.8, -4));
            client.waitTicks(10);
            photo("dormindo");
            server((level, player) -> {
                player.setGameMode(GameType.SURVIVAL);
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 99999, 4, false, false));
                look(player, 0, 1, 5, 0, 1.8, 0);
                hub(level).turn(level, player);
            });
            client.waitTicks(15);
            server((level, player) -> hub(level).turn(level, player));
            client.waitTicks(5);
            act("punhado", Attack.HANDFUL, 26);
            act("punhado_jogado", Attack.HANDFUL, 42);
            act("estocada", Attack.LUNGE, 33);
            act("aberto", Attack.SPIN, 32);
            act("girando", Attack.SPIN, 50);
            act("castelinhos", Attack.CASTLES, 52);
            act("mare", Attack.TIDE, 82);
            server((level, player) -> {
                hub(level).boss().begin(Attack.TIDE);
                look(player, 13, 11, 13, -2, 0, -2);
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            client.waitTicks(85);
            photo("mare_alto");
            server((level, player) -> player.setGameMode(GameType.SURVIVAL));
            act("redemoinho", Attack.WHIRL, 62);
            server((level, player) -> look(player, 5, 7, 11, 3, 0, 5));
            client.waitTicks(3);
            photo("redemoinho_alto");
            act("carneirinhos", Attack.SHEEP, 66);
            act("cantiga", Attack.LULLABY, 70);
            act("soterrar", Attack.BURY, 40);
            server((level, player) -> hub(level).boss().stun(60));
            client.waitTicks(20);
            photo("tonto");
            client.getInput().pressKey(options -> options.keyToggleGui);
            server((level, player) -> { for (int i = 0; i < 3; i++) hub(level).grain(level, player); });
            client.waitTicks(25);
            photo("tela_graos");
            if (!client.computeOnClient(mc -> mc.getMusicManager().isPlayingMusic(BossMusic.SANDMAN))) throw new AssertionError("a luta não tem a música dela");
            server((level, player) -> { for (int i = 0; i < 3; i++) hub(level).grain(level, player); });
            client.waitTicks(25);
            photo("tela_cochilo");
            client.waitTicks(70);
            client.getInput().pressKey(options -> options.keyToggleGui);
            server((level, player) -> {
                Sandman boss = hub(level).boss();
                boss.setPos(boss.center().add(0, 0, -3));
                look(player, 0, 1, 3, 0, 1.6, -3);
                boss.setHealth(1);
                boss.damageCooldownTime = 0;
                boss.hurtServer(level, player.damageSources().playerAttack(player), 20);
            });
            client.waitTicks(110);
            photo("vencido");
            client.getInput().pressKey(options -> options.keyToggleGui);
        } finally {
            world.close();
        }
    }

    private static SandHubBlockEntity hub(ServerLevel level) { return (SandHubBlockEntity) level.getBlockEntity(HUB); }

    private void server(Work work) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            work.on(player.level(), player);
        });
    }

    /** O chefe começa do meio, de frente para o jogador. */
    private void act(String name, Attack attack, int ticks) {
        server((level, player) -> {
            Sandman boss = hub(level).boss();
            boss.setHealth(boss.getMaxHealth() * 0.7F);
            hub(level).eyes(player).wash();
            boss.setPos(boss.center().add(0, 0, -3));
            look(player, 3, 1, 5, 0, 1.8, -3);
            boss.begin(attack);
        });
        client.waitTicks(ticks);
        photo(name);
    }

    private void photo(String name) { client.takeScreenshot("pestana_" + name); }

    private static void look(ServerPlayer player, double x, double y, double z, double toX, double toY, double toZ) {
        Vec3 from = new Vec3(HUB.getX() + 0.5 + x, HUB.getY() - 1 + y, HUB.getZ() + 0.5 + z), to = new Vec3(HUB.getX() + 0.5 + toX, HUB.getY() + toY, HUB.getZ() + 0.5 + toZ), way = to.subtract(from.add(0, player.getEyeHeight(), 0));
        player.teleportTo(player.level(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
    }
}
