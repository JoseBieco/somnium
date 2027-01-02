package dev.somnium.test;

import java.util.Set;

import dev.somnium.boss.watchmaker.WatchHubBlockEntity;
import dev.somnium.boss.watchmaker.Watchmaker;
import dev.somnium.boss.watchmaker.WatchmakerRules;
import dev.somnium.boss.watchmaker.WatchmakerRules.Attack;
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

/** A rosácea e o Relojoeiro Cego em ação: as fotos e a música. */
public class WatchmakerClientTest implements FabricClientGameTest {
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
                look(player, 10, 9, 11, 0, 1, -2);
            });
            client.waitTicks(40);
            world.getServer().runCommand("place template somnium_insomnia_plane:fallen_rose " + (HUB.getX() - 15) + " " + (HUB.getY() - 1) + " " + (HUB.getZ() - 15));
            client.waitTicks(60);
            photo("rosacea");
            server((level, player) -> look(player, 0, 8, 36, 0, 7, 0));
            client.waitTicks(20);
            photo("frente");
            server((level, player) -> look(player, 3, 1, 1.5, 0, 1.8, -3));
            client.waitTicks(10);
            photo("trabalhando");
            server((level, player) -> {
                player.setGameMode(GameType.SURVIVAL);
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 99999, 4, false, false));
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
                look(player, 0, 1, 5, 0, 1.8, 0);
                hub(level).wind(level, player);
            });
            client.waitTicks(15);
            server((level, player) -> hub(level).wind(level, player));
            client.waitTicks(5);
            wide("pinca", Attack.PINCER, 17);
            wide("pinca_fecha", Attack.PINCER, 27);
            wide("martelo", Attack.HAMMER, 30);
            wide("martelada", Attack.HAMMER, 37);
            act("molas", Attack.SPRINGS, 40);
            act("pendulo", Attack.PENDULUM, 58);
            server((level, player) -> {
                hub(level).boss().begin(Attack.GLASS);
                look(player, 11, 11, 13, 0, 0, -1);
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            });
            client.waitTicks(35);
            photo("vitral_alto");
            server((level, player) -> player.setGameMode(GameType.SURVIVAL));
            act("vitral", Attack.GLASS, 35);
            act("instante", Attack.INSTANT, 48);
            act("gavetas", Attack.DRAWERS, 28);
            wide("gavetas_chao", Attack.DRAWERS, 58);
            client.waitTicks(60);
            wide("pendulo_alto", Attack.PENDULUM, 50);
            client.waitTicks(80);
            // A Volta: cinco golpes e o Eco que os repete
            server((level, player) -> {
                hub(level).setTurnTick(WatchmakerRules.TURN_EVERY - WatchmakerRules.TURN_WARNING - 1);
                look(player, 4, 1, 6, 0, 1.8, -5);
            });
            client.waitTicks(30);
            photo("volta_aviso");
            server((level, player) -> {
                Watchmaker boss = hub(level).boss();
                boss.setPos(boss.center().add(0, 0, -3));
                look(player, 1.5, 1, -0.5, 0, 1.8, -3);
            });
            for (int i = 0; i < 3; i++) {
                server((level, player) -> {
                    hub(level).boss().damageCooldownTime = 0;
                    player.attack(hub(level).boss());
                });
                client.waitTicks(15);
            }
            client.waitTicks(46);
            server((level, player) -> {
                hub(level).boss().stun(120);
                look(player, 6, 1, 1, 0, 1.6, -2);
            });
            client.waitTicks(33);
            photo("eco");
            client.getInput().pressKey(options -> options.keyToggleGui);
            client.waitTicks(10);
            photo("eco_tela");
            // Na tela, o Eco não pode ficar no caminho da espada.
            if (!client.computeOnClient(mc -> {
                var echoes = mc.level.getEntitiesOfClass(net.minecraft.world.entity.decoration.Mannequin.class, mc.player.getBoundingBox().inflate(20));
                return !echoes.isEmpty() && echoes.stream().noneMatch(echo -> echo.isPickable() || echo.isPushable());
            })) throw new AssertionError("o Eco engole golpes, ou sumiu");
            if (!client.computeOnClient(mc -> mc.getMusicManager().isPlayingMusic(BossMusic.WATCHMAKER))) throw new AssertionError("a luta não tem a música dela");
            client.getInput().pressKey(options -> options.keyToggleGui);
            server((level, player) -> {
                Watchmaker boss = hub(level).boss();
                boss.setPos(boss.center().add(0, 0, -3));
                look(player, 0, 1, 2, 0, 1.6, -3);
                boss.setHealth(1);
                boss.damageCooldownTime = 0;
                boss.hurtServer(level, player.damageSources().playerAttack(player), 20);
            });
            client.waitTicks(50);
            photo("lupas");
            client.waitTicks(30);
            photo("vencido");
            client.getInput().pressKey(options -> options.keyToggleGui);
        } finally {
            world.close();
        }
    }

    private static WatchHubBlockEntity hub(ServerLevel level) { return (WatchHubBlockEntity) level.getBlockEntity(HUB); }

    private void server(Work work) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            work.on(player.level(), player);
        });
    }

    /** O chefe começa do meio, de frente para o jogador. */
    private void act(String name, Attack attack, int ticks) {
        server((level, player) -> {
            Watchmaker boss = hub(level).boss();
            boss.setHealth(boss.getMaxHealth() * 0.7F);
            boss.setPos(boss.center().add(0, 0, -3));
            look(player, 3, 1, 5, 0, 1.8, -3);
            boss.hear(player.position());
            boss.begin(attack);
        });
        client.waitTicks(ticks);
        photo(name);
    }

    /** O mesmo, visto de longe: ele ataca um ponto vazio. */
    private void wide(String name, Attack attack, int ticks) {
        server((level, player) -> {
            Watchmaker boss = hub(level).boss();
            boss.setHealth(boss.getMaxHealth() * 0.7F);
            boss.setPos(boss.center().add(0, 0, -3));
            boss.hear(boss.center().add(1, 0, 4));
            boss.begin(attack);
            look(player, 9, 1, 9, 0, 2, 0);
        });
        client.waitTicks(ticks);
        photo(name);
    }

    private void photo(String name) { client.takeScreenshot("relojoeiro_" + name); }

    private static void look(ServerPlayer player, double x, double y, double z, double toX, double toY, double toZ) {
        Vec3 from = new Vec3(HUB.getX() + 0.5 + x, HUB.getY() - 1 + y, HUB.getZ() + 0.5 + z), to = new Vec3(HUB.getX() + 0.5 + toX, HUB.getY() + toY, HUB.getZ() + 0.5 + toZ), way = to.subtract(from.add(0, player.getEyeHeight(), 0));
        player.teleportTo(player.level(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
    }
}
