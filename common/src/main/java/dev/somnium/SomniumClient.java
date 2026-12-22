package dev.somnium;

import dev.somnium.entity.client.CloudAllayRenderer;
import dev.somnium.entity.client.MemoryFireflyRenderer;
import dev.somnium.entity.client.MistRamRenderer;
import dev.somnium.platform.ClientRegistrar;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;

public final class SomniumClient {
    private SomniumClient() {}

    public static void init(ClientRegistrar registrar) {
        registrar.renderer(SomniumEntities.MIST_RAM, MistRamRenderer::new);
        registrar.renderer(SomniumEntities.CLOUD_ALLAY, CloudAllayRenderer::new);
        registrar.renderer(SomniumEntities.MEMORY_FIREFLY, MemoryFireflyRenderer::new);
        registrar.renderer(SomniumEntities.UPDRAFT, NoopRenderer::new);
        registrar.renderer(SomniumEntities.RISING_BLOCK, FallingBlockRenderer::new);
    }
}
