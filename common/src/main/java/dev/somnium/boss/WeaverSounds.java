package dev.somnium.boss;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.boss.FightRules.Attack;
import dev.somnium.platform.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Cada aviso do Tecelão tem o seu som, com legenda. */
public final class WeaverSounds {
    /** Volume que leva um aviso à arena inteira. */
    public static final float ARENA = 3;
    public static final Map<Attack, SoundEvent> WARNING = new EnumMap<>(Attack.class);
    public static SoundEvent TICK, HEARTBEAT, HOVER;

    private WeaverSounds() {}

    public static void register(Registrar registrar) {
        for (Attack attack : Attack.values()) WARNING.put(attack, sound(registrar, attack.name().toLowerCase(Locale.ROOT)));
        TICK = sound(registrar, "tick");
        HEARTBEAT = sound(registrar, "heartbeat");
        HOVER = sound(registrar, "hover");
    }

    private static SoundEvent sound(Registrar registrar, String name) {
        var id = Somnium.id("entity.nightmare_weaver." + name);
        return registrar.register(BuiltInRegistries.SOUND_EVENT, id, () -> SoundEvent.createVariableRangeEvent(id));
    }
}
