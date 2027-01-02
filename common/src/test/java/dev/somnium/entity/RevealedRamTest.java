package dev.somnium.entity;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** Revelado, o Insone não volta a se disfarçar: parado ou andando, a boca fica aberta. */
class RevealedRamTest {
    @Test
    void mouthStaysOpen() throws IOException {
        var animations = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/somnium_insomnia_plane/geckolib/animations/entity/sleepless_ram.animation.json"))).getAsJsonObject().getAsJsonObject("animations");
        for (String name : new String[] {"idle_revealed", "walk_revealed"}) {
            assertTrue(animations.has(name) && animations.getAsJsonObject(name).get("loop").getAsBoolean(), name);
            var bones = animations.getAsJsonObject(name).getAsJsonObject("bones");
            for (var frame : bones.getAsJsonObject("jaw").getAsJsonObject("rotation").entrySet()) assertTrue(frame.getValue().getAsJsonObject().getAsJsonArray("vector").get(0).getAsDouble() >= 30, name + " fecha a boca");
            for (var frame : bones.getAsJsonObject("maw").getAsJsonObject("scale").entrySet()) assertTrue(frame.getValue().getAsJsonObject().getAsJsonArray("vector").get(0).getAsDouble() == 1, name + " esconde os dentes");
        }
    }
}
