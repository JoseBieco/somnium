package dev.somnium.registry;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.minecraft.advancements.triggers.PlayerTrigger;
import net.minecraft.core.registries.BuiltInRegistries;

/** Gatilhos de conquista para o que o jogo não percebe sozinho. */
public final class SomniumTriggers {
    public static PlayerTrigger NIGHTMARE_BED, CLOUD_LANDING, BELL_UPDRAFT, BELL_CLONES, VOID_RESCUE, ALTAR_WOKEN, WEAVER_DEFEATED, BOGEYMAN_DEFEATED, WAKER_DEFEATED, SANDMAN_DEFEATED, WATCHMAKER_DEFEATED, DOUBLE_DEFEATED, AWAKENED_DEFEATED, DEJA_VU, CLEAR_SIGHT, WOKEN, TRUCE, JOURNAL_COMPLETE, DREAM_EXIT, RAM_LEAP;

    private SomniumTriggers() {}

    public static void register(Registrar registrar) {
        NIGHTMARE_BED = trigger(registrar, "nightmare_bed");
        CLOUD_LANDING = trigger(registrar, "cloud_landing");
        BELL_UPDRAFT = trigger(registrar, "bell_updraft");
        BELL_CLONES = trigger(registrar, "bell_clones");
        VOID_RESCUE = trigger(registrar, "void_rescue");
        ALTAR_WOKEN = trigger(registrar, "altar_woken");
        WEAVER_DEFEATED = trigger(registrar, "weaver_defeated");
        BOGEYMAN_DEFEATED = trigger(registrar, "bogeyman_defeated");
        WAKER_DEFEATED = trigger(registrar, "waker_defeated");
        WATCHMAKER_DEFEATED = trigger(registrar, "watchmaker_defeated");
        DOUBLE_DEFEATED = trigger(registrar, "double_defeated");
        AWAKENED_DEFEATED = trigger(registrar, "awakened_defeated");
        DEJA_VU = trigger(registrar, "deja_vu");
        SANDMAN_DEFEATED = trigger(registrar, "sandman_defeated");
        CLEAR_SIGHT = trigger(registrar, "clear_sight");
        WOKEN = trigger(registrar, "woken");
        TRUCE = trigger(registrar, "truce");
        JOURNAL_COMPLETE = trigger(registrar, "journal_complete");
        DREAM_EXIT = trigger(registrar, "dream_exit");
        RAM_LEAP = trigger(registrar, "ram_leap");
    }

    private static PlayerTrigger trigger(Registrar registrar, String name) { return registrar.register(BuiltInRegistries.TRIGGER_TYPES, Somnium.id(name), PlayerTrigger::new); }
}
