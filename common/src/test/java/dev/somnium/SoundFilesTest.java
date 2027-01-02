package dev.somnium;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class SoundFilesTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/somnium_insomnia_plane"), SOUNDS = ASSETS.resolve("sounds");
    private static final Pattern USED = Pattern.compile("SomniumSounds\\.of\\(\"([^\"]+)\"\\)");

    private static JsonObject json(Path path) throws IOException { return JsonParser.parseString(Files.readString(path)).getAsJsonObject(); }

    private static JsonObject events() throws IOException { return json(ASSETS.resolve("sounds.json")); }

    /** Os arquivos do mod, sem extensão, com barras normais. */
    private static Set<String> files() throws IOException {
        try (var paths = Files.walk(SOUNDS)) {
            return paths.filter(Files::isRegularFile).map(p -> SOUNDS.relativize(p).toString().replace('\\', '/').replace(".ogg", "")).collect(Collectors.toCollection(TreeSet::new));
        }
    }

    @Test
    void todoArquivoTemEventoETodoEventoTemArquivo() throws IOException {
        var cited = new TreeSet<String>();
        events().entrySet().forEach(event -> {
            for (var entry : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                String name = entry.isJsonPrimitive() ? entry.getAsString() : entry.getAsJsonObject().get("name").getAsString();
                assertTrue(name.startsWith("somnium_insomnia_plane:"), event.getKey() + " ainda usa um som do jogo: " + name);
                cited.add(name.substring("somnium_insomnia_plane:".length()));
            }
        });
        assertEquals(files(), cited);
    }

    @Test
    void oCodigoSoPedeSomQueExiste() throws IOException {
        var used = new TreeSet<String>();
        try (var paths = Files.walk(Path.of("src/main/java"))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) USED.matcher(Files.readString(path)).results().forEach(m -> used.add(m.group(1)));
        }
        assertTrue(used.size() > 25, "achou só " + used);
        used.removeAll(events().keySet());
        assertTrue(used.isEmpty(), "sem evento: " + used);
    }

    @Test
    void legendas() throws IOException {
        for (String code : List.of("pt_br", "en_us")) {
            var words = json(ASSETS.resolve("lang/" + code + ".json"));
            events().entrySet().forEach(event -> {
                if (event.getKey().matches("(ambient|music|music_disc)\\..*")) return;
                var subtitle = event.getValue().getAsJsonObject().get("subtitle");
                assertTrue(subtitle != null && words.has(subtitle.getAsString()), event.getKey() + " sem legenda em " + code);
            });
        }
    }

    @Test
    void creditos() throws IOException {
        String credits = Files.readString(Path.of("../docs/creditos-audio.md"));
        for (String file : files()) assertTrue(credits.contains("`" + file + "`"), "sem crédito: " + file);
    }

    /** O jogo só posiciona no espaço o que tem um canal. O 12º byte do cabeçalho Vorbis diz quantos são. */
    @Test
    void mono() throws IOException {
        for (String file : files()) {
            if (file.startsWith("music/") || file.startsWith("ambient/")) continue;
            byte[] head = Files.readAllBytes(SOUNDS.resolve(file + ".ogg"));
            int packet = 27 + head[26];
            assertEquals("vorbis", new String(head, packet + 1, 6, java.nio.charset.StandardCharsets.US_ASCII), file);
            assertEquals(1, head[packet + 11], file);
        }
    }
}
