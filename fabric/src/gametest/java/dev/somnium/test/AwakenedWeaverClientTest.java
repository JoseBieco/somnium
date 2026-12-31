package dev.somnium.test;

import java.util.Set;
import java.util.function.Consumer;

import com.geckolib.cache.GeckoLibResources;
import dev.somnium.Somnium;
import dev.somnium.boss.NightmareWeaver;
import dev.somnium.boss.WeaverAltarBlockEntity;
import dev.somnium.registry.SomniumBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** O Tecelão Desperto na tela: a arte existe, e uma foto de cada pesadelo emprestado no Mostrador de verdade. */
public class AwakenedWeaverClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestSingleplayerContext world;
    private BlockPos center;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        client.runOnClient(mc -> {
            for (String name : new String[] {"fly", "spread", "scream", "dive", "hover", "exhausted", "transition", "death", "gears_clockwise", "gears_counter"})
                check(GeckoLibResources.getBakedAnimations().getAnimation(Somnium.id("entity/nightmare_weaver_awake"), new net.minecraft.resources.Identifier[0], name) != null, "sem animação " + name);
            for (String texture : new String[] {"nightmare_weaver_awake", "nightmare_weaver_awake_glowmask", "nightmare_weaver_awake_collapse", "nightmare_weaver_awake_collapse_glowmask", "weaver_bell"})
                check(mc.getResourceManager().getResource(Somnium.id("textures/entity/" + texture + ".png")).isPresent(), "sem textura " + texture);
        });
        world = context.worldBuilder().create();
        try {
            for (String command : new String[] {"gamerule send_command_feedback false", "gamerule spawn_mobs false", "difficulty normal"}) world.getServer().runCommand(command);
            server(p -> {
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(p.level().getServer().getLevel(Somnium.INSOMNIA_PLANE), 8.5, 130, 8.5, Set.of(), 180, 0, true);
            });
            client.waitTicks(100);
            world.getServer().runCommand("execute in somnium:insomnia_plane run place structure somnium:broken_dial 0 100 0");
            client.waitTicks(20);
            server(p -> {
                for (BlockPos pos : BlockPos.betweenClosed(-40, 101, -40, 56, 101, 56)) if (p.level().getBlockState(pos).is(SomniumBlocks.WEAVER_ALTAR)) center = pos.below().immutable();
                check(center != null, "sem altar");
                AwakenedWeaverGameTest.beat(p, 0);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
                altar(p.level()).touchCrouching(p.level(), p, WeaverAltarGameTest.hourglass());
                p.teleportTo(p.level(), center.getX() + 0.5, 106, center.getZ() + 9.5, Set.of(), 180, 0, true);
            });
            face(430, "rosto", NightmareWeaver.Act.FLY);
            face(430, "grito", NightmareWeaver.Act.SCREAM);
            face(90, "colapso", NightmareWeaver.Act.HOVER);
            borrowed(365, 40, "luz", 0, 13);
            borrowed(279, 60, "sinos", 0, 13);
            borrowed(193, 85, "mare", 0, 13);
            borrowed(129, 70, "volta", 4, 13);
            borrowed(51, 60, "duplo", 0, 13);
        } finally {
            world.close();
        }
    }

    private static WeaverAltarBlockEntity altar(ServerLevel level, BlockPos center) { return WeaverAltarBlockEntity.at(level, center); }

    private WeaverAltarBlockEntity altar(ServerLevel level) { return altar(level, center); }

    /** Parado, de perto. */
    private void face(float health, String name, NightmareWeaver.Act act) {
        server(p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            fresh(p, health);
            var boss = altar(p.level()).boss();
            boss.setNoAi(true);
            boss.snapTo(center.getX() + 0.5, 106, center.getZ() + 3.5, 20, 0);
            boss.yBodyRot = boss.yHeadRot = 20;
            boss.show(act);
            p.teleportTo(p.level(), center.getX() + 0.5, 106, center.getZ() + 9.5, Set.of(), 180, 0, true);
        });
        client.waitTicks(25);
        client.takeScreenshot("desperto_" + name);
    }

    private void fresh(ServerPlayer p, float health) {
        var altar = altar(p.level());
        // Renasce um ponto acima: os pesadelos de antes já passaram, e este ainda vai começar.
        altar.boss().setHealth(health + 1);
        altar.tick(p.level());
        altar.boss().discard();
        altar.tick(p.level());
        altar.boss().setHealth(health);
    }

    private void borrowed(float health, int after, String name, double x, double z) {
        server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100_000, 4, false, false, false));
            fresh(p, health);
            p.teleportTo(p.level(), center.getX() + 0.5 + x, z < 1 ? 102 : 101, center.getZ() + 0.5 + z, Set.of(), 180, 4, true);
        });
        client.waitTicks(after);
        client.takeScreenshot("desperto_" + name);
    }

    private void server(Consumer<ServerPlayer> action) { world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst())); }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
