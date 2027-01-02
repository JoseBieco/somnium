package dev.somnium.test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.TreeSet;

import com.google.gson.JsonParser;
import dev.somnium.Somnium;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.attribute.EnvironmentAttributes;

public class SoundGameTest {
    @GameTest
    public void registroEArquivoCombinam(GameTestHelper helper) throws Exception {
        var registered = new TreeSet<String>();
        BuiltInRegistries.SOUND_EVENT.keySet().forEach(id -> { if (id.getNamespace().equals(Somnium.MOD_ID)) registered.add(id.getPath()); });
        try (var in = new InputStreamReader(Somnium.class.getResourceAsStream("/assets/somnium_insomnia_plane/sounds.json"), StandardCharsets.UTF_8)) {
            var json = JsonParser.parseReader(in).getAsJsonObject();
            for (var event : json.entrySet()) for (var sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                var name = net.minecraft.resources.Identifier.parse(sound.isJsonObject() ? sound.getAsJsonObject().get("name").getAsString() : sound.getAsString());
                helper.assertTrue(!name.getNamespace().equals(Somnium.MOD_ID) || Somnium.class.getResource("/assets/somnium_insomnia_plane/sounds/" + name.getPath() + ".ogg") != null, Component.literal(event.getKey() + " cita " + name));
            }
            helper.assertValueEqual(new TreeSet<>(json.keySet()), registered, Component.literal("eventos de som"));
        }
        helper.succeed();
    }

    /** Os sons do Tecelão já nascem graves. Tocados mais devagar, a morte acabaria depois de o corpo sumir. */
    @GameTest
    public void oTecelaoFalaNoTomGravado(GameTestHelper helper) {
        var boss = dev.somnium.registry.SomniumEntities.NIGHTMARE_WEAVER.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        float pitch = boss.getVoicePitch();
        helper.assertTrue(pitch > 0.75F && pitch < 1.25F, Component.literal("tom " + pitch));
        helper.succeed();
    }

    @GameTest
    public void cadaBiomaTemSomEMusica(GameTestHelper helper) {
        int[] found = {0};
        helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().filter(b -> b.key().identifier().getNamespace().equals(Somnium.MOD_ID)).forEach(biome -> {
            String name = biome.key().identifier().getPath(), track = biome.is(Somnium.NIGHTMARE) ? "music.nightmare" : "music.dream";
            var sounds = biome.value().getAttributes().applyModifier(EnvironmentAttributes.AMBIENT_SOUNDS, net.minecraft.world.attribute.AmbientSounds.EMPTY);
            var music = biome.value().getAttributes().applyModifier(EnvironmentAttributes.BACKGROUND_MUSIC, net.minecraft.world.attribute.BackgroundMusic.EMPTY);
            helper.assertTrue(sounds.loop().orElseThrow().value().location().equals(Somnium.id("ambient." + name + ".loop")), Component.literal(name + " sem ciclo"));
            helper.assertTrue(music.defaultMusic().orElseThrow().sound().value().location().equals(Somnium.id(track)) && !music.defaultMusic().orElseThrow().replaceCurrentMusic(), Component.literal(name + " com a música errada"));
            found[0]++;
        });
        helper.assertValueEqual(found[0], 4, Component.literal("biomas"));
        helper.succeed();
    }
}
