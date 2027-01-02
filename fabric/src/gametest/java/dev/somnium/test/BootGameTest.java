package dev.somnium.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

public class BootGameTest {
    @GameTest
    public void modCarrega(GameTestHelper helper) {
        helper.assertTrue(FabricLoader.getInstance().isModLoaded("somnium_insomnia_plane"), "somnium não carregou");
        helper.succeed();
    }
}
