package dev.somnium.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** As pálpebras com 0 a 4 grãos, e com os efeitos de distorção em zero. */
public class SandClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            for (String command : new String[] {"time set noon", "weather clear", "gamemode spectator @a", "execute as @a at @s run tp @s ~ ~12 ~ 0 25"}) world.getServer().runCommand(command);
            context.waitTicks(60);
            context.takeScreenshot("areia_0");
            for (int grains = 1; grains <= 4; grains++) {
                world.getServer().runCommand("effect give @a somnium_insomnia_plane:sand_in_eyes 60 " + (grains - 1) + " true");
                context.waitTicks(25);
                context.takeScreenshot("areia_" + grains);
            }
            context.runOnClient(mc -> mc.options.screenEffectScale().set(0.0));
            context.waitTicks(3);
            context.takeScreenshot("areia_conforto");
        }
    }
}
