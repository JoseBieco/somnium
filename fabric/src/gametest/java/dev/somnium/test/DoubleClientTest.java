package dev.somnium.test;

import java.util.Set;

import dev.somnium.boss.mirror.DoubleRules.Attack;
import dev.somnium.boss.mirror.Furniture;
import dev.somnium.boss.mirror.MirrorHubBlockEntity;
import dev.somnium.boss.mirror.TheDouble;
import dev.somnium.client.BossMusic;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A sala do espelho e O Duplo em ação: as fotos e a música. */
public class DoubleClientTest implements FabricClientGameTest {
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
                look(player, 0, 3, 10, 0, 2, 0);
            });
            client.waitTicks(40);
            world.getServer().runCommand("place template somnium_insomnia_plane:mirror_room " + (HUB.getX() - 13) + " " + (HUB.getY() - 1) + " " + (HUB.getZ() - 14));
            client.waitTicks(60);
            server((level, player) -> {
                player.setGameMode(GameType.SURVIVAL);
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 99999, 4, false, false));
                look(player, 0, 1, 11, 0, 2, 0);
            });
            client.waitTicks(30);
            photo("sala");
            server((level, player) -> look(player, 1.5, 1, 1.8, 1.2, 1.6, -1.8));
            client.waitTicks(20);
            photo("sozinho");
            server((level, player) -> {
                player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                hub(level).touch(level, player);
            });
            client.waitTicks(8);
            photo("demora");
            client.waitTicks(10);
            server((level, player) -> {
                hub(level).touch(level, player);
                look(player, 3, 1, 5, 0, 1.6, -5);
            });
            client.waitTicks(25);
            photo("moveis");
            server((level, player) -> {
                hub(level).boss().setHealth(hub(level).boss().getMaxHealth() * 0.4F);
                look(player, 1, 1, 3, 0.8, 1.6, -3);
            });
            behind("mao", Attack.HAND, 23);
            server((level, player) -> look(player, 1, 1, 5, 0.6, 1.6, -5));
            behind("estilhacos", Attack.SHARDS, 28);
            client.waitTicks(20);
            if (!client.computeOnClient(mc -> mc.getMusicManager().isPlayingMusic(BossMusic.DOUBLE))) throw new AssertionError("a luta não tem a música dela");
            // a Troca
            server((level, player) -> {
                hub(level).boss().setHealth(hub(level).boss().getMaxHealth() * 0.7F);
                look(player, 1, 1, 5, 0.6, 1.6, -5);
                hub(level).boss().begin(Attack.SWAP);
            });
            client.waitTicks(30);
            photo("troca_aviso");
            client.waitTicks(16);
            photo("troca");
            server((level, player) -> hub(level).boss().furniture().stream().filter(Furniture::isStanding).findFirst().ifPresent(piece -> piece.hurtServer(level, player.damageSources().playerAttack(player), 1)));
            client.waitTicks(4);
            server((level, player) -> look(player, 0, 1, -8, 0, 1.4, -2));
            client.waitTicks(20);
            photo("tonto");
            client.waitTicks(16);
            duel("investida_mira", Attack.CHARGE, 14);
            duel("investida", Attack.CHARGE, 24);
            duel("guarda", Attack.GUARD, 24);
            duel("flecha", Attack.SHOT, 18);
            duel("sombra", Attack.SHADOW, 14);
            server((level, player) -> {
                TheDouble boss = hub(level).boss();
                boss.stun(40);
                boss.setPos(HUB.getX() + 0.5, HUB.getY(), HUB.getZ() - 4.5);
                look(player, 0, 1, -8, 0, 1.4, -4.5);
                boss.setHealth(1);
                boss.damageCooldownTime = 0;
                boss.hurtServer(level, player.damageSources().playerAttack(player), 50);
            });
            client.waitTicks(30);
            photo("olhos");
            client.getInput().pressKey(options -> options.keyToggleGui);
        } finally {
            world.close();
        }
    }

    private static MirrorHubBlockEntity hub(ServerLevel level) { return (MirrorHubBlockEntity) level.getBlockEntity(HUB); }

    private void server(Work work) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            work.on(player.level(), player);
        });
    }

    private void behind(String name, Attack attack, int ticks) {
        server((level, player) -> hub(level).boss().begin(attack));
        client.waitTicks(ticks);
        photo(name);
    }

    /** Ele no meio do lado de lá, de frente para o jogador. */
    private void duel(String name, Attack attack, int ticks) {
        server((level, player) -> {
            TheDouble boss = hub(level).boss();
            boss.setPos(HUB.getX() + 0.5, HUB.getY(), HUB.getZ() - 3.5);
            look(player, 1.5, 1, -8, 0, 1.4, -4);
            boss.face(player.position(), 180);
            boss.begin(attack);
        });
        client.waitTicks(ticks);
        photo(name);
    }

    private void photo(String name) { client.takeScreenshot("duplo_" + name); }

    private static void look(ServerPlayer player, double x, double y, double z, double toX, double toY, double toZ) {
        Vec3 from = new Vec3(HUB.getX() + 0.5 + x, HUB.getY() - 1 + y, HUB.getZ() + 0.5 + z), to = new Vec3(HUB.getX() + 0.5 + toX, HUB.getY() + toY, HUB.getZ() + 0.5 + toZ), way = to.subtract(from.add(0, player.getEyeHeight(), 0));
        player.teleportTo(player.level(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
    }
}
