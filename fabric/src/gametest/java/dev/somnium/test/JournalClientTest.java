package dev.somnium.test;

import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;
import dev.somnium.Somnium;
import dev.somnium.journal.Journal;
import dev.somnium.journal.client.JournalScreen;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** O Diário aberto de verdade: o que chega do servidor, o teclado, o Narrador, o tamanho dos textos e as fotos. */
public class JournalClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        language("pt_br");
        try (var world = context.worldBuilder().create()) {
            for (String rule : new String[] {"spawn_mobs false", "send_command_feedback false"}) world.getServer().runCommand("gamerule " + rule);
            world.getServer().runOnServer(server -> {
                var plane = server.getLevel(Somnium.INSOMNIA_PLANE);
                BlockPos floor = new BlockPos(0, 220, 900);
                for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-8, 0, -8), floor.offset(8, 0, 8))) plane.setBlockAndUpdate(pos, SomniumBlocks.DREAM_GRASS_BLOCK.defaultBlockState());
                var player = server.getPlayerList().getPlayers().getFirst();
                player.teleportTo(plane, 0.5, 221, 900.5, Set.of(), 0, 0, true);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.DREAM_JOURNAL));
            });
            context.waitTicks(40);

            // Nada descoberto: nem o nome nem o Narrador contam.
            open();
            photo("desconhecida");
            String blank = narration();
            check(!blank.contains("Carneiro") && blank.contains("desconhecida"), "o Narrador entrega a página: " + blank);
            close();

            progress(world, "paralysis_sentinel", "saw");
            open();
            String seen = narration();
            check(seen.contains("Sentinela") && !seen.contains("40") && !seen.contains("Essência"), "vista mostra demais ou de menos: " + seen);
            photo("vista");
            close();

            progress(world, "paralysis_sentinel", "study");
            progress(world, "dawn_tower", "study");
            progress(world, "waker", "saw");
            progress(world, "waker", "fight");
            open();
            String boss = narration();
            check(boss.contains("600") && !boss.contains("DOIS"), "lutar uma vez mostra: " + boss);
            photo("chefe_lutado");
            close();
            progress(world, "waker", "lose");
            progress(world, "waker", "study");
            open();
            check(narration().contains("DOIS"), "vencer não mostra a regra");
            photo("chefe_vencido");
            // Só com o teclado: Chefes, Lugares, Criaturas, e a página seguinte.
            press(InputConstants.KEY_UP);
            check(narration().contains("Torre da Alvorada"), "a seta para cima não levou aos Lugares: " + narration());
            photo("lugar");
            press(InputConstants.KEY_UP);
            check(narration().contains("Sentinela"), "não voltou à Sentinela: " + narration());
            photo("estudada");
            context.getInput().pressKey(InputConstants.KEY_RIGHT);
            context.waitTicks(3);
            context.takeScreenshot("diario_virando");
            context.waitTicks(10);
            check(narration().contains("11"), "não virou: " + narration());
            press(InputConstants.KEY_DOWN);
            press(InputConstants.KEY_DOWN);
            press(InputConstants.KEY_DOWN);
            photo("pistas");
            press(InputConstants.KEY_E);
            check(context.computeOnClient(mc -> mc.gui.screen() == null), "a tecla do inventário não fechou");

            // Tudo descoberto, nos dois idiomas: nenhum texto passa da página, e cada criatura se desenha.
            for (Journal.Page page : Journal.PAGES) progress(world, page.name(), "study");
            for (String language : new String[] {"pt_br", "en_us"}) {
                language(language);
                open();
                String overflow = context.computeOnClient(mc -> JournalScreen.overflow(mc.font, mc.player.getStats()));
                check(overflow.isEmpty(), language + " não cabe: " + overflow);
                close();
            }
            open();
            // As fotos de que saem os vultos.
            for (Journal.Page page : Journal.PAGES) {
                if (page.kind() == Journal.Kind.PLACE) continue;
                int index = Journal.PAGES.stream().filter(other -> other.kind() == page.kind()).toList().indexOf(page);
                context.runOnClient(mc -> ((JournalScreen) mc.gui.screen()).show(page.kind().ordinal(), index));
                context.waitTicks(3);
                context.takeScreenshot("vulto_" + page.name());
            }
            close();
        }
    }

    private static void check(boolean good, String message) { if (!good) throw new AssertionError(message); }

    private void language(String code) {
        client.runOnClient(mc -> {
            mc.getLanguageManager().setSelected(code);
            mc.options.languageCode = code;
        });
        var done = client.computeOnClient(mc -> mc.reloadResourcePacks());
        client.waitFor(mc -> done.isDone() && mc.gui.overlay() == null, 2400);
    }

    private void open() {
        client.getInput().pressKey(options -> options.keyUse);
        client.waitFor(mc -> mc.gui.screen() instanceof JournalScreen);
        client.waitTicks(12);
    }

    private void close() {
        client.setScreen(() -> null);
        client.waitTicks(5);
    }

    private void press(int key) {
        client.getInput().pressKey(key);
        client.waitTicks(9);
    }

    private void photo(String name) { client.takeScreenshot("diario_" + name); }

    private String narration() { return client.computeOnClient(mc -> mc.gui.screen().getNarrationMessage().getString()); }

    private static void progress(TestSingleplayerContext world, String name, String step) {
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var page = Journal.page(name);
            switch (step) {
                case "saw" -> Journal.saw(player, page);
                case "fight" -> Journal.fight(player, page);
                case "lose" -> Journal.lose(player, page);
                default -> Journal.study(player, page);
            }
        });
    }
}
