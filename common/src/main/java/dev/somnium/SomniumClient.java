package dev.somnium;

import dev.somnium.boss.client.NeedleRenderer;
import dev.somnium.boss.client.WeaverRenderer;
import dev.somnium.boss.client.WebRenderer;
import dev.somnium.entity.client.CloudAllayRenderer;
import dev.somnium.entity.client.CrawlingPhantomRenderer;
import dev.somnium.entity.client.CuckooBirdRenderer;
import dev.somnium.entity.client.MemoryFireflyRenderer;
import dev.somnium.entity.client.MistRamRenderer;
import dev.somnium.entity.client.NightmareRenderer;
import dev.somnium.entity.client.TruceRenderer;
import dev.somnium.entity.client.WindmillSailsRenderer;
import dev.somnium.platform.ClientRegistrar;
import dev.somnium.registry.SomniumEntities;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public final class SomniumClient {
    private SomniumClient() {}

    public static void init(ClientRegistrar registrar) {
        dev.somnium.journal.JournalItem.screen = dev.somnium.journal.client.JournalScreen::open;
        registrar.renderer(SomniumEntities.MIST_RAM, MistRamRenderer::new);
        registrar.renderer(SomniumEntities.CLOUD_ALLAY, CloudAllayRenderer::new);
        registrar.renderer(SomniumEntities.PILLOW_OWL, context -> new dev.somnium.entity.client.PillowOwlRenderer(context));
        registrar.renderer(SomniumEntities.PATCHED_BEAR, dev.somnium.entity.client.PatchedBearRenderer::new);
        registrar.renderer(SomniumEntities.MEMORY_FIREFLY, MemoryFireflyRenderer::new);
        registrar.renderer(SomniumEntities.UPDRAFT, NoopRenderer::new);
        registrar.renderer(SomniumEntities.SLEEPING_STATUE, dev.somnium.entity.client.SleepingStatueRenderer::new);
        registrar.renderer(SomniumEntities.WINDMILL_SAILS, WindmillSailsRenderer::new);
        registrar.renderer(SomniumEntities.RISING_BLOCK, FallingBlockRenderer::new);
        registrar.renderer(SomniumEntities.SAND_BOLT, ThrownItemRenderer::new);
        registrar.renderer(SomniumEntities.ABYSSAL_PHANTOM, context -> new NightmareRenderer<>(context, SomniumEntities.ABYSSAL_PHANTOM, 0.6F));
        registrar.renderer(SomniumEntities.DISTORTED_VEX, context -> new NightmareRenderer<>(context, SomniumEntities.DISTORTED_VEX, 0.3F));
        registrar.renderer(SomniumEntities.PARALYSIS_SENTINEL, context -> new NightmareRenderer<>(context, SomniumEntities.PARALYSIS_SENTINEL, 0.4F));
        registrar.renderer(SomniumEntities.PENDULUM_SPECTER, context -> new NightmareRenderer<>(context, SomniumEntities.PENDULUM_SPECTER, 0.4F));
        registrar.renderer(SomniumEntities.SLEEPLESS_RAM, context -> new TruceRenderer<>(context, SomniumEntities.SLEEPLESS_RAM, 0.6F));
        registrar.renderer(SomniumEntities.BARK_EYE, context -> new TruceRenderer<>(context, SomniumEntities.BARK_EYE, 0));
        registrar.renderer(SomniumEntities.EYE_TEAR, ThrownItemRenderer::new);
        registrar.renderer(SomniumEntities.CUCKOO, context -> new TruceRenderer<>(context, SomniumEntities.CUCKOO, 0.5F));
        registrar.renderer(SomniumEntities.CUCKOO_BIRD, CuckooBirdRenderer::new);
        registrar.renderer(SomniumEntities.SLEEPWALKER, context -> new TruceRenderer<>(context, SomniumEntities.SLEEPWALKER, 0.4F));
        registrar.renderer(SomniumEntities.NIGHTMARE_WEAVER, WeaverRenderer::new);
        registrar.renderer(SomniumEntities.WEAVER_CLONE, WeaverRenderer::new);
        registrar.renderer(SomniumEntities.INSOMNIA_NEEDLE, NeedleRenderer::new);
        registrar.renderer(SomniumEntities.TEMPORAL_WEB, WebRenderer::new);
        registrar.renderer(SomniumEntities.BOGEYMAN, dev.somnium.boss.client.BogeymanRenderer::new);
        registrar.renderer(SomniumEntities.HIDEOUT, dev.somnium.boss.client.HideoutRenderer::new);
        registrar.renderer(SomniumEntities.GRABBING_ARM, dev.somnium.boss.client.GrabbingArmRenderer::new);
        registrar.renderer(SomniumEntities.THROWN_HANGER, dev.somnium.boss.client.ThrownHangerRenderer::new);
        registrar.renderer(SomniumEntities.WAKER, dev.somnium.boss.client.WakerRenderer::new);
        registrar.renderer(SomniumEntities.THE_DOUBLE, dev.somnium.boss.client.DoubleRenderer::new);
        registrar.renderer(SomniumEntities.MIRROR_CHAIR, context -> new dev.somnium.boss.client.FurnitureRenderer(context, "mirror_chair"));
        registrar.renderer(SomniumEntities.MIRROR_TABLE, context -> new dev.somnium.boss.client.FurnitureRenderer(context, "mirror_table"));
        registrar.renderer(SomniumEntities.MIRROR_LAMP, context -> new dev.somnium.boss.client.FurnitureRenderer(context, "mirror_lamp"));
        registrar.renderer(SomniumEntities.MIRROR_HOLE, context -> new dev.somnium.boss.client.FurnitureRenderer(context, "mirror_hole"));
        registrar.renderer(SomniumEntities.GLASS_SHARD, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "glass_shard", 1));
        registrar.renderer(SomniumEntities.GLASS_HAND, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "glass_hand", 2));
        registrar.renderer(SomniumEntities.BLIND_WATCHMAKER, dev.somnium.boss.client.WatchmakerRenderer::new);
        registrar.renderer(SomniumEntities.LATE_HOUR, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "blind_watchmaker", 3));
        registrar.renderer(SomniumEntities.MASTER_GEAR, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "master_gear", 1));
        registrar.renderer(SomniumEntities.GREAT_PENDULUM, dev.somnium.boss.client.GreatPendulumRenderer::new);
        registrar.renderer(SomniumEntities.FLOOR_SPRING, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "floor_spring", 1));
        registrar.renderer(SomniumEntities.DRAWER_WATCH, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "drawer_watch", 1));
        registrar.renderer(SomniumEntities.BIG_PINCER, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "big_pincer", 12));
        registrar.renderer(SomniumEntities.SANDMAN, dev.somnium.boss.client.SandmanRenderer::new);
        registrar.renderer(SomniumEntities.SAND_SHEEP, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "sand_sheep"));
        registrar.renderer(SomniumEntities.WHIRLPOOL, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "whirlpool", 6));
        registrar.renderer(SomniumEntities.WEAVER_BELL, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "weaver_bell", 1));
        registrar.renderer(SomniumEntities.WEAVER_GEAR, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "master_gear", 1));
        registrar.renderer(SomniumEntities.WEAVER_TIDE, context -> new dev.somnium.boss.client.BossPropRenderer<dev.somnium.boss.awake.BorrowedPiece>(context, "sand_wave", 20).withScale(1.2F)); // o Mostrador é mais largo que o pátio
        registrar.renderer(SomniumEntities.SAND_WAVE, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "sand_wave", 16));
        registrar.renderer(SomniumEntities.WAKER_PART, dev.somnium.boss.client.WakerPartRenderer::new);
        registrar.renderer(SomniumEntities.CLOCK_HAND, dev.somnium.boss.client.ClockHandRenderer::new);
        registrar.renderer(SomniumEntities.WAKER_BIRD, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "cuckoo_bird"));
        registrar.renderer(SomniumEntities.ROLLING_GEAR, context -> new dev.somnium.boss.client.BossPropRenderer<>(context, "rolling_gear"));
        registrar.renderer(SomniumEntities.TOWER_GEAR, dev.somnium.entity.client.TowerGearRenderer::new);
        registrar.blockRenderer(dev.somnium.registry.SomniumBlocks.CLOCK_ENTITY, dev.somnium.client.ClockRenderer::new);
        registrar.blockRenderer(dev.somnium.registry.SomniumBlocks.STANDING_MIRROR_ENTITY, dev.somnium.client.StandingMirrorRenderer::new);
        registrar.blockRenderer(dev.somnium.registry.SomniumBlocks.DOUBLE_PLUSH_ENTITY, dev.somnium.client.DoublePlushRenderer::new);
        registrar.renderer(SomniumEntities.TOWER_PENDULUM, dev.somnium.entity.client.TowerPendulumRenderer::new);
        registrar.renderer(SomniumEntities.SHADOW_HAND, dev.somnium.boss.client.ShadowHandRenderer::new);
        registrar.renderer(SomniumEntities.CRAWLING_PHANTOM, CrawlingPhantomRenderer::new);
    }
}
