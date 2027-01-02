package dev.somnium.test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.google.gson.JsonParser;
import dev.somnium.Somnium;
import dev.somnium.item.OreGear;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

/** Uma partida inteira, conferida nos dados: a cada passo só vale o que já dá para conseguir. */
public class ProgressionGameTest {
    private static final Pattern ID = Pattern.compile("\"#?somnium_insomnia_plane:([a-z_/]+)\""), DROP = Pattern.compile("\"name\"\\s*:\\s*\"([a-z_]+:[a-z_]+)\"");

    /** O que cada gerador escrito em código coloca, e a rocha de cada lado; os dados só citam o nome dele. Os testes de geração provam que nascem. */
    private static final Map<String, List<String>> FROM_CODE = Map.of("dream_tree", List.of("dream_log", "dream_leaves", "light_strand"), "cloud_rim", List.of("dense_cloud"), "giant_gear", List.of("stone_gear"),
        "mist_band", List.of("solid_mist"), "paralysis_tree", List.of("paralysis_log", "paralysis_branch", "spectral_cobweb"));

    private final Map<String, String> files = new LinkedHashMap<>();
    private final Set<Item> have = new HashSet<>();
    private final List<String> steps = new ArrayList<>();

    @GameTest(maxTicks = 200)
    public void caminhoCompleto(GameTestHelper helper) throws IOException {
        var server = helper.getLevel().getServer();
        for (String folder : new String[] {"worldgen", "loot_table", "recipe"})
            for (var file : server.getResourceManager().listResources(folder, id -> id.getNamespace().equals(Somnium.MOD_ID) && id.getPath().endsWith(".json")).entrySet())
                try (var in = file.getValue().openAsReader()) { files.put(file.getKey().getPath().replace(".json", ""), in.lines().collect(Collectors.joining("\n"))); }

        // Tudo o que é do jogo base vale: a Superfície e o Nether estão abertos.
        BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft")).forEach(have::add);

        explore("Sonho", List.of("cloudgrove", "spectral_lavender_fields"));
        gather("Gazebo e Moinho", table -> table.equals("chests/allay_gazebo") || table.equals("chests/hanging_windmill") || table.equals("shearing/mist_ram"));
        have.addAll(List.of(SomniumBlocks.STRIPPED_DREAM_LOG.asItem(), SomniumBlocks.STRIPPED_DREAM_WOOD.asItem())); // machado no tronco: WoodGameTest
        craft(helper);
        need(helper, "voltar sem o ritual", SomniumBlocks.NIGHTMARE_BED.asItem());
        need(helper, "subir com os Allays", SomniumItems.SPECTRAL_HAND_BELL);
        for (var pieces : List.of(OreGear.LUNARITE.tools(), OreGear.LUNARITE.armor())) need(helper, "ter o primeiro equipamento", pieces.toArray(Item[]::new));

        explore("Pesadelo", List.of("paralysis_forest", "broken_clock_abyss"));
        craft(helper);
        // Sem abrir um baú sequer: a sorte não pode trancar o caminho.
        need(helper, "forjar o equipamento", WakefulnessGameTest.all().toArray(Item[]::new));
        for (var pieces : List.of(OreGear.UMBRITE.tools(), OreGear.UMBRITE.armor())) need(helper, "se equipar no Pesadelo", pieces.toArray(Item[]::new));
        need(helper, "despertar o Tecelão", SomniumItems.DREAM_HOURGLASS);
        gather("baús", table -> table.startsWith("chests/"));

        gather("Tecelão", table -> table.startsWith("gameplay/weaver") || table.equals("entities/nightmare_weaver"));
        have.addAll(List.of(SomniumItems.WEAVER_SPINDLE, SomniumItems.MUSIC_DISC_INSOMNIA, SomniumBlocks.WEAVER_HEAD.asItem(), SomniumBlocks.WEAVER_PLUSH.asItem())); // o altar entrega na primeira vitória: WeaverRewardGameTest
        gather("Bicho-Papão", table -> table.startsWith("gameplay/bogeyman"));
        gather("Despertador", table -> table.startsWith("gameplay/waker"));
        gather("João Pestana", table -> table.startsWith("gameplay/sandman"));
        gather("Relojoeiro Cego", table -> table.startsWith("gameplay/blind_watchmaker"));
        gather("O Duplo", table -> table.startsWith("gameplay/the_double"));
        gather("Tecelão Desperto", table -> table.startsWith("gameplay/awakened_weaver"));
        have.add(SomniumItems.PATCHED_BEAR); // mora no Hall do Casarão: ManorGameTest e PatchedBearGameTest
        craft(helper);
        need(helper, "gastar o Fuso", SomniumItems.ASTRAL_CLOCK, SomniumItems.TWILIGHT_WINGS);

        var orphans = new TreeSet<String>();
        for (Item item : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(Somnium.MOD_ID) && !(item instanceof SpawnEggItem) && !have.contains(item)) orphans.add(id.getPath());
        }
        System.out.println("CAMINHO " + String.join("\nCAMINHO ", steps));
        helper.assertTrue(orphans.isEmpty(), "sem origem: " + orphans);
        helper.succeed();
    }

    /** Blocos e criaturas que estes biomas citam, direta ou indiretamente, e o que eles deixam. */
    private void explore(String where, List<String> biomes) {
        var seen = new HashSet<String>();
        var queue = new ArrayList<>(biomes.stream().map(name -> "worldgen/biome/" + name).toList());
        var found = new HashSet<>(List.of(where.equals("Sonho") ? "dream_stone" : "insomnia_stone"));
        while (!queue.isEmpty()) {
            String text = files.get(queue.removeLast());
            if (text == null) continue;
            var match = ID.matcher(text);
            while (match.find()) if (seen.add(match.group(1))) {
                found.add(match.group(1));
                found.addAll(FROM_CODE.getOrDefault(match.group(1), List.of()));
                for (String kind : new String[] {"placed_feature/", "feature/"}) queue.add("worldgen/" + kind + match.group(1));
            }
        }
        gather(where, table -> (table.startsWith("blocks/") || table.startsWith("entities/")) && found.contains(table.substring(table.indexOf('/') + 1)));
    }

    private void gather(String where, Predicate<String> tables) {
        var news = new TreeSet<String>();
        files.forEach((name, text) -> {
            if (!name.startsWith("loot_table/") || !tables.test(name.substring("loot_table/".length()))) return;
            var match = DROP.matcher(text);
            while (match.find()) {
                Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(match.group(1)));
                if (have.add(item)) news.add(match.group(1).substring(match.group(1).indexOf(':') + 1));
            }
        });
        steps.add(where + ": " + news);
    }

    /** Faz tudo o que der, até não sair mais nada novo. */
    private void craft(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager();
        var made = new ArrayList<String>();
        boolean again = true;
        while (again) {
            again = false;
            for (var file : files.entrySet()) {
                if (!file.getKey().startsWith("recipe/")) continue;
                var recipe = recipes.byKey(ResourceKey.create(Registries.RECIPE, Somnium.id(file.getKey().substring("recipe/".length())))).orElseThrow().value();
                var result = JsonParser.parseString(file.getValue()).getAsJsonObject().get("result");
                if (result == null) continue; // enfeite de armadura: não faz item novo
                Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(result.isJsonObject() ? result.getAsJsonObject().get("id").getAsString() : result.getAsString()));
                if (have.contains(item) || recipe.placementInfo().ingredients().isEmpty() || !recipe.placementInfo().ingredients().stream().allMatch(part -> have.stream().anyMatch(owned -> part.test(new ItemStack(owned))))) continue;
                have.add(item);
                made.add(BuiltInRegistries.ITEM.getKey(item).getPath());
                again = true;
            }
        }
        steps.add("  dá para fazer: " + made);
    }

    private void need(GameTestHelper helper, String why, Item... items) {
        for (Item item : items) helper.assertTrue(have.contains(item), "não dá para " + why + ": falta " + item + ". Até aqui: " + steps);
    }
}
