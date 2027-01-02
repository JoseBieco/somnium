package dev.somnium;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** Lê os arquivos como texto: são objetos JSON planos, uma chave por linha. */
class TranslationsTest {
    private static final Path RESOURCES = Path.of("src/main/resources"), CODE = Path.of("src/main/java");
    private static final Pattern ENTRY = Pattern.compile("^\\s*\"([^\"]+)\": \"(.*)\",?$");
    private static final Pattern IN_CODE = Pattern.compile("translatable\\(\"([^\"]*somnium[^\"]*)\"[,)]"), IN_JSON = Pattern.compile("\"translate\"\\s*:\\s*\"([^\"]*somnium[^\"]*)\"");
    /** A dica precisa caber na tela pequena. */
    private static final int LONGEST_LINE = 56;
    private static final Map<String, Integer> DESCRIBED = Map.ofEntries(Map.entry("item.somnium_insomnia_plane.return_pendulum", 2), Map.entry("item.somnium_insomnia_plane.dream_hourglass", 2), Map.entry("item.somnium_insomnia_plane.spectral_hand_bell", 2),
        Map.entry("item.somnium_insomnia_plane.cloud_mantle", 1), Map.entry("item.somnium_insomnia_plane.twilight_wings", 2), Map.entry("item.somnium_insomnia_plane.astral_clock", 2), Map.entry("item.somnium_insomnia_plane.wakefulness_sword", 2), Map.entry("item.somnium_insomnia_plane.wakefulness_pickaxe", 1), Map.entry("item.somnium_insomnia_plane.wakefulness_axe", 1), Map.entry("item.somnium_insomnia_plane.wakefulness_shovel", 1), Map.entry("item.somnium_insomnia_plane.wakefulness_spear", 1),
        Map.entry("item.somnium_insomnia_plane.wakefulness_helmet", 2), Map.entry("item.somnium_insomnia_plane.wakefulness_chestplate", 1), Map.entry("item.somnium_insomnia_plane.wakefulness_leggings", 2), Map.entry("item.somnium_insomnia_plane.wakefulness_boots", 2), Map.entry("block.somnium_insomnia_plane.dream_catcher", 1));

    private static Map<String, String> language(String code) throws IOException {
        var texts = new TreeMap<String, String>();
        for (String line : Files.readAllLines(RESOURCES.resolve("assets/somnium_insomnia_plane/lang/" + code + ".json"))) {
            var entry = ENTRY.matcher(line);
            if (entry.matches()) assertEquals(null, texts.put(entry.group(1), entry.group(2)), "repetida em " + code + ": " + entry.group(1));
        }
        return texts;
    }

    @Test
    void osDoisIdiomasCombinam() throws IOException {
        var portuguese = language("pt_br");
        var english = language("en_us");
        assertTrue(portuguese.size() > 150);
        assertEquals(english.keySet(), portuguese.keySet());
        portuguese.forEach((key, text) -> {
            assertFalse(text.isBlank() || english.get(key).isBlank(), "vazia: " + key);
            assertEquals(holes(english.get(key)), holes(text), key);
        });
    }

    private static int holes(String text) { return text.split("%s", -1).length; }

    @Test
    void tudoOQueOModMostraTemTexto() throws IOException {
        var used = new TreeSet<String>();
        find(CODE, IN_CODE, used);
        find(RESOURCES.resolve("data"), IN_JSON, used);
        for (String ore : List.of("lunarite", "umbrite")) for (String piece : List.of("sword", "pickaxe", "axe", "shovel", "hoe", "spear", "helmet", "chestplate", "leggings", "boots")) used.add("item.somnium_insomnia_plane." + ore + "_" + piece + ".desc.1");
        for (String ore : List.of("lunarite", "umbrite")) used.add("item.somnium_insomnia_plane." + ore + "_axe.desc.2");
        for (String boss : List.of("music_box", "waker", "sandman")) for (String message : List.of("resting", "peaceful", "reward")) used.add("somnium_insomnia_plane." + boss + "." + message); // as que o BossHost monta
        DESCRIBED.forEach((item, lines) -> { for (int i = 1; i <= lines; i++) used.add(item + ".desc." + i); });
        for (String track : List.of("dream", "nightmare", "boss")) used.add("somnium_insomnia_plane.music." + track); // o jogo mostra em "tocando agora"
        assertTrue(used.size() > 40, "achou só " + used);
        for (String code : List.of("pt_br", "en_us")) {
            var missing = new TreeSet<>(used);
            missing.removeAll(language(code).keySet());
            assertTrue(missing.isEmpty(), code + " não tem " + missing);
        }
    }

    @Test
    void asDescricoesCabemNaTela() throws IOException {
        for (String code : List.of("pt_br", "en_us")) language(code).forEach((key, text) -> {
            if (key.contains(".desc.")) assertTrue(text.length() <= LONGEST_LINE, key + " em " + code + " tem " + text.length());
        });
    }

    private static void find(Path folder, Pattern pattern, TreeSet<String> found) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java") || f.toString().endsWith(".json")).toList()) {
                var match = pattern.matcher(Files.readString(file));
                while (match.find()) found.add(match.group(1));
            }
        }
    }
}
