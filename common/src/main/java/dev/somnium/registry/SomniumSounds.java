package dev.somnium.registry;

import java.util.HashMap;
import java.util.Map;

import dev.somnium.Somnium;
import dev.somnium.platform.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Os sons sem campo próprio, pelo nome que têm em {@code sounds.json}. */
public final class SomniumSounds {
    private static final String[] NAMES = {
        "ambient.broken_clock_abyss.additions",
        "ambient.broken_clock_abyss.loop",
        "ambient.cloudgrove.additions",
        "ambient.cloudgrove.loop",
        "ambient.paralysis_forest.additions",
        "ambient.paralysis_forest.loop",
        "ambient.spectral_lavender_fields.additions",
        "ambient.spectral_lavender_fields.loop",
        "block.awakening_portal.ambient",
        "entity.abyssal_phantom.ambient",
        "entity.abyssal_phantom.death",
        "entity.abyssal_phantom.hurt",
        "entity.abyssal_phantom.shoot",
        "music_disc.insomnia_box", "music_disc.manor",
        "entity.patched_bear.hum",
        "entity.patched_bear.mend",
        "entity.patched_bear.squeak",
        "entity.cloud_allay.ambient",
        "entity.cloud_allay.death",
        "entity.cloud_allay.hurt",
        "entity.crawling_phantom.death",
        "entity.crawling_phantom.hurt",
        "entity.crawling_phantom.pounce",
        "entity.distorted_vex.ambient",
        "entity.distorted_vex.death",
        "entity.distorted_vex.hurt",
        "entity.memory_firefly.ambient",
        "entity.mist_ram.ambient",
        "entity.mist_ram.death",
        "entity.mist_ram.hurt",
        "entity.nightmare_weaver.ambient",
        "entity.nightmare_weaver.death",
        "entity.nightmare_weaver.hurt",
        "entity.nightmare_weaver.vanish",
        "entity.nightmare_weaver.wake",
        "entity.paralysis_sentinel.ambient",
        "entity.paralysis_sentinel.death",
        "entity.paralysis_sentinel.hurt",
        "entity.pendulum_specter.ambient",
        "entity.pendulum_specter.death",
        "entity.pendulum_specter.hurt",
        "entity.pendulum_specter.pulse",
        "entity.sleepwalker.ambient",
        "entity.sleepwalker.death",
        "entity.sleepwalker.hurt",
        "entity.sleepwalker.wake",
        "entity.sleepwalker.truce",
        "entity.sleepless_ram.charge",
        "entity.sleepless_ram.death",
        "entity.sleepless_ram.hurt",
        "entity.sleepless_ram.reveal",
        "entity.sleepless_ram.truce",
        "entity.bark_eye.death",
        "entity.bark_eye.hurt",
        "entity.bark_eye.open",
        "entity.bark_eye.shoot",
        "entity.bark_eye.truce",
        "entity.cuckoo.ambient",
        "entity.cuckoo.death",
        "entity.cuckoo.hurt",
        "entity.cuckoo.pop",
        "entity.cuckoo.truce",
        "entity.cuckoo.warning",
        "entity.updraft.start",
        "item.astral_clock.use",
        "item.dream_hourglass.use",
        "item.return_pendulum.mark",
        "item.return_pendulum.rewind",
        "item.twilight_wings.launch",
        "music.dream",
        "music.nightmare",
        "music.boss",
        "block.giant_lamp.light",
        "block.giant_lamp.snuff",
        "block.music_box.wind",
        "entity.hideout.hold",
        "entity.hideout.shut",
        "entity.hideout.open",
        "entity.bogeyman.peek",
        "entity.bogeyman.step",
        "entity.bogeyman.lunge",
        "entity.bogeyman.leap",
        "entity.bogeyman.sweep",
        "entity.bogeyman.swipe",
        "entity.bogeyman.hands",
        "entity.bogeyman.breath",
        "entity.bogeyman.blow",
        "entity.bogeyman.hurt",
        "entity.bogeyman.dull",
        "entity.bogeyman.trapped",
        "entity.bogeyman.slip",
        "entity.bogeyman.death",
        "entity.hideout.creak",
        "entity.hideout.lid",
        "entity.bogeyman.grab",
        "entity.bogeyman.seize",
        "entity.bogeyman.reach",
        "entity.bogeyman.jack",
        "entity.bogeyman.jingle",
        "entity.bogeyman.spring",
        "entity.bogeyman.hover",
        "entity.bogeyman.hangers",
        "entity.bogeyman.throw",
        "entity.bogeyman.ceiling",
        "entity.bogeyman.fall",
        "entity.bogeyman.seek",
        "entity.bogeyman.giggle",
        "block.giant_lamp.chorus",
        "item.bogeyman_hanger.throw",
        "item.bogeyman_hanger.hit",
        "item.bogeyman_hanger.catch",
        "music.bogeyman",
    };
    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();

    private SomniumSounds() {}

    public static void register(Registrar registrar) {
        for (String name : NAMES) {
            var id = Somnium.id(name);
            EVENTS.put(name, registrar.register(BuiltInRegistries.SOUND_EVENT, id, () -> SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent of(String name) {
        SoundEvent event = EVENTS.get(name);
        if (event == null) throw new IllegalArgumentException("som não registrado: " + name);
        return event;
    }
}
