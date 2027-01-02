package dev.somnium.test;

import java.util.UUID;

import dev.somnium.entity.ParalysisSentinel;
import dev.somnium.journal.Journal;
import dev.somnium.journal.Journal.State;
import dev.somnium.journal.JournalWatch;
import dev.somnium.registry.SomniumEntities;
import dev.somnium.registry.SomniumItems;
import dev.somnium.travel.SomniumSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** O progresso do Diário: quando cada página se abre, e para quem. */
public class JournalGameTest {
    static State state(ServerPlayer player, String page) { return Journal.state(player.getStats(), Journal.page(page)); }

    /** Um jogador olhando para o sul e a criatura parada à frente dele. */
    private static ServerPlayer facing(GameTestHelper helper, Mob mob) {
        mob.setNoAi(true);
        mob.setNoGravity(true);
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        player.setNoGravity(true);
        return player;
    }

    private static void look(ServerPlayer player, int checks) { for (int i = 0; i < checks; i++) JournalWatch.look(player); }

    @GameTest
    public void olharUmSegundoAbreAPagina(GameTestHelper helper) {
        ParalysisSentinel sentinel = helper.spawn(SomniumEntities.PARALYSIS_SENTINEL, new Vec3(3.5, 1, 6.5));
        ServerPlayer player = facing(helper, sentinel);
        look(player, 2);
        helper.assertTrue(state(player, "paralysis_sentinel") == State.UNKNOWN, "abriu cedo demais");
        look(player, 1);
        helper.assertTrue(state(player, "paralysis_sentinel") == State.SEEN, "não abriu depois de 20 ticks");
        look(player, 6);
        helper.assertTrue(Journal.count(player.getStats(), Journal.page("paralysis_sentinel")) == 1, "a mesma criatura contou de novo");
        ServerPlayer other = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        helper.assertTrue(state(other, "paralysis_sentinel") == State.UNKNOWN, "o progresso passou para outro jogador");
        TestPlayers.leave(other);
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void paredeEDisfarceEscondem(GameTestHelper helper) {
        ParalysisSentinel sentinel = helper.spawn(SomniumEntities.PARALYSIS_SENTINEL, new Vec3(3.5, 1, 6.5));
        ServerPlayer player = facing(helper, sentinel);
        for (int x = 1; x < 6; x++) for (int y = 1; y < 5; y++) helper.setBlock(x, y, 4, Blocks.STONE);
        look(player, 4);
        helper.assertTrue(state(player, "paralysis_sentinel") == State.UNKNOWN, "viu através da parede");
        for (int x = 1; x < 6; x++) for (int y = 1; y < 5; y++) helper.setBlock(x, y, 4, Blocks.AIR);
        sentinel.setGuise(ParalysisSentinel.Guise.values()[1]);
        look(player, 4);
        helper.assertTrue(state(player, "paralysis_sentinel") == State.UNKNOWN, "o Diário entregou o disfarce");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void matarEstuda(GameTestHelper helper) {
        ParalysisSentinel sentinel = helper.spawn(SomniumEntities.PARALYSIS_SENTINEL, new Vec3(3.5, 1, 6.5));
        ServerPlayer player = facing(helper, sentinel);
        // Escrito direto, como num mundo da 1.1: o Diário ainda não existia quando o jogo contou.
        player.getStats().setValue(player, net.minecraft.stats.Stats.ENTITY_KILLED.get(SomniumEntities.CUCKOO), 1);
        helper.assertTrue(state(player, "cuckoo") == State.STUDIED, "a morte antiga não vale");
        sentinel.setHealth(1);
        sentinel.hurtServer(helper.getLevel(), player.damageSources().playerAttack(player), 50);
        helper.assertTrue(state(player, "paralysis_sentinel") == State.STUDIED, "derrotar não estudou");
        helper.assertTrue(Journal.latest(player.getStats()) == Journal.page("paralysis_sentinel"), "derrotar não é a página mais nova");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void tocarEstudaSoAmigavel(GameTestHelper helper) {
        var ram = helper.spawn(SomniumEntities.MIST_RAM, new Vec3(3.5, 1, 3.5));
        var sentinel = helper.spawn(SomniumEntities.PARALYSIS_SENTINEL, new Vec3(5.5, 1, 3.5));
        ServerPlayer player = facing(helper, ram);
        player.interactOn(ram, InteractionHand.MAIN_HAND, Vec3.ZERO);
        player.interactOn(sentinel, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(state(player, "mist_ram") == State.STUDIED, "tocar no Carneiro não estudou");
        helper.assertTrue(state(player, "paralysis_sentinel") == State.UNKNOWN, "tocar estudou um hostil");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void chefeEmQuatroPassos(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        var waker = Journal.page("waker");
        var stats = player.getStats();
        Journal.saw(player, waker);
        helper.assertTrue(Journal.state(stats, waker) == State.SEEN && !Journal.fought(stats, waker), "ver já contou como lutar");
        Journal.fight(player, waker);
        helper.assertTrue(Journal.fought(stats, waker) && !Journal.lost(stats, waker), "lutar já revelou a dica");
        Journal.lose(player, waker);
        helper.assertTrue(Journal.lost(stats, waker) && Journal.state(stats, waker) == State.SEEN, "perder estudou o chefe");
        Journal.study(player, waker);
        helper.assertTrue(Journal.state(stats, waker) == State.STUDIED, "vencer não estudou");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void vitoriaAntigaEntraAoAbrir(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        SomniumSavedData.get(helper.getLevel().getServer()).markVictory(id);
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5), id);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SomniumItems.DREAM_JOURNAL));
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(state(player, "nightmare_weaver") == State.STUDIED, "quem já venceu o Tecelão não o tem estudado");
        helper.assertTrue(state(player, "waker") == State.UNKNOWN, "abriu um chefe que ele nunca viu");
        TestPlayers.leave(player);
        helper.succeed();
    }

    private static long notes(TestPlayers.Listener player) { return player.heard.stream().filter(message -> message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text && text.getKey().equals("somnium_insomnia_plane.journal.new")).count(); }

    @GameTest
    public void avisoSoParaQuemCarrega(GameTestHelper helper) {
        var without = (TestPlayers.Listener) TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        var with = (TestPlayers.Listener) TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        with.getInventory().add(new ItemStack(SomniumItems.DREAM_JOURNAL));
        for (var player : new ServerPlayer[] {without, with}) {
            Journal.saw(player, Journal.page("mist_ram"));
            Journal.saw(player, Journal.page("mist_ram"));
        }
        helper.assertTrue(notes(without) == 0, "avisou quem não tem o Diário");
        helper.assertTrue(notes(with) == 1, "avisos: " + notes(with));
        helper.assertTrue(Journal.latest(with.getStats()) == Journal.page("mist_ram"), "não guardou a página mais nova");
        TestPlayers.leave(without);
        TestPlayers.leave(with);
        helper.succeed();
    }

    /** O que o Diário deste jogador sabe do chefe, para os testes das lutas. */
    /** O vulto de quem ainda não se conhece e o desenho de cada lugar: sem o arquivo, a página mostra o quadriculado rosa. */
    @GameTest
    public void todaPaginaTemDesenho(GameTestHelper helper) {
        var missing = Journal.PAGES.stream().map(page -> (page.kind() == Journal.Kind.PLACE ? "" : "shadow/") + page.name()).filter(name -> Journal.class.getResource("/assets/somnium_insomnia_plane/textures/gui/journal/" + name + ".png") == null).toList();
        helper.assertTrue(missing.isEmpty(), "sem desenho: " + missing);
        helper.succeed();
    }

    static String boss(ServerPlayer player, String name) {
        var stats = player.getStats();
        var page = Journal.page(name);
        return (Journal.fought(stats, page) ? "lutou, " : "") + (Journal.lost(stats, page) ? "perdeu, " : "") + Journal.state(stats, page);
    }

    /** Um Curral de verdade, com a estrutura gravada nos chunks como o jogo grava. */
    @GameTest(maxTicks = 200)
    public void entrarEAbrirOBau(GameTestHelper helper) {
        var plane = StructureSite.plane(helper);
        var start = StructureSite.build(helper, "empty_pen", 8);
        for (var pos : StructureSite.chunks(start)) {
            plane.structureManager().setStartForStructure(start.getStructure(), start, plane.getChunk(start.getChunkPos().x(), start.getChunkPos().z()));
            plane.structureManager().addReferenceForStructure(start.getStructure(), start.getChunkPos().pack(), plane.getChunk(pos.x(), pos.z()));
        }
        var barrel = StructureSite.find(plane, start, Blocks.BARREL).getFirst();
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        ServerPlayer second = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        try {
            for (ServerPlayer visitor : new ServerPlayer[] {player, second}) {
                visitor.setNoGravity(true);
                visitor.teleportTo(plane, barrel.getX() + 0.5, barrel.getY() + 1, barrel.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
            }
            for (int i = 0; i < 3; i++) JournalWatch.visit(player);
            helper.assertTrue(state(player, "empty_pen") == State.SEEN && Journal.count(player.getStats(), Journal.page("empty_pen")) == 1, "entrar: " + state(player, "empty_pen"));
            var menu = (net.minecraft.world.MenuProvider) plane.getBlockEntity(barrel);
            player.openMenu(menu);
            helper.assertTrue(state(player, "empty_pen") == State.STUDIED, "abrir o barril não estudou");
            player.closeContainer();
            helper.assertTrue(state(second, "empty_pen") == State.UNKNOWN, "estudou para quem não abriu");
            second.openMenu(menu);
            helper.assertTrue(state(second, "empty_pen") == State.STUDIED, "o barril já aberto não estudou para o segundo");
        } finally {
            TestPlayers.leave(player);
            TestPlayers.leave(second);
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    /** Só quem leva o Diário guarda a página, e ela não se gasta. */
    @GameTest
    public void paginaSolta(GameTestHelper helper) {
        ServerPlayer with = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5)), without = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        try {
            with.getInventory().add(new ItemStack(SomniumItems.DREAM_JOURNAL));
            var page = new ItemStack(SomniumItems.LOOSE_PAGE);
            page.set(SomniumItems.LOOSE_PAGE_NUMBER, 5);
            for (ServerPlayer reader : new ServerPlayer[] {with, without}) {
                reader.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, page.copy());
                SomniumItems.LOOSE_PAGE.use(reader.level(), reader, net.minecraft.world.InteractionHand.OFF_HAND);
            }
            helper.assertTrue(Journal.hasLoose(with.getStats(), 5) && !Journal.hasLoose(with.getStats(), 1), "a página 5 não foi guardada, ou outra foi");
            helper.assertTrue(with.getOffhandItem().is(SomniumItems.LOOSE_PAGE), "a página se gastou");
            helper.assertTrue(!Journal.hasLoose(without.getStats(), 5), "guardou sem Diário");
            helper.assertTrue(Journal.missingLoose(with.getStats()) == 1, "a primeira que falta é " + Journal.missingLoose(with.getStats()));
        } finally {
            TestPlayers.leave(with);
            TestPlayers.leave(without);
        }
        helper.succeed();
    }

    /** O golpe da página vem do atributo: tem de ser o que a areia fere. */
    @GameTest
    public void golpeDoAbissal(GameTestHelper helper) {
        double hit = net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier(dev.somnium.registry.SomniumEntities.ABYSSAL_PHANTOM).getBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        helper.assertTrue(hit == 5, "o Diário diria " + hit);
        helper.succeed();
    }

    /** Cada lugar do Diário existe no mundo, e cada lugar do mundo está no Diário. */
    @GameTest
    public void todosOsLugares(GameTestHelper helper) {
        var structures = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        structures.keySet().stream().filter(id -> id.getNamespace().equals("somnium_insomnia_plane")).forEach(id -> helper.assertTrue(Journal.page(id.getPath()) != null, "sem página: " + id));
        for (var page : Journal.PAGES) if (page.kind() == Journal.Kind.PLACE)
            helper.assertTrue(net.minecraft.locale.Language.getInstance().has("journal.somnium_insomnia_plane." + page.name() + ".name"), "sem nome: " + page.name());
        helper.assertTrue(Journal.PAGES.stream().filter(page -> page.kind() == Journal.Kind.PLACE).count() == 21, "não são 21 lugares");
        helper.assertTrue(Journal.PAGES.stream().filter(page -> page.kind() == Journal.Kind.CREATURE).count() == 14, "não são 14 criaturas");
        helper.succeed();
    }

    /** Quem perde sai da arena, e ela descarrega: a dica não pode esperar o altar dar a luta por perdida. */
    @GameTest
    public void derrotaNaHora(GameTestHelper helper) {
        var waker = Journal.page("waker");
        ServerPlayer dead = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5)), woken = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        ServerPlayer gone = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5)), winner = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        try {
            for (ServerPlayer player : new ServerPlayer[] {dead, woken, gone, winner}) {
                Journal.fight(player, waker);
                player.doTick();
                helper.assertTrue(!Journal.lost(player.getStats(), waker), "perdeu ainda lutando");
            }
            Journal.won(helper.getLevel(), java.util.List.of(winner.getUUID()), "waker");
            var plane = StructureSite.plane(helper);
            for (ServerPlayer player : new ServerPlayer[] {woken, winner}) {
                player.teleportTo(plane, 0.5, 200, 0.5, java.util.Set.of(), 0, 0, true);
                player.doTick();
            }
            dead.setHealth(0);
            dead.doTick();
            gone.disconnect();
            String got = Journal.lost(dead.getStats(), waker) + " " + Journal.lost(woken.getStats(), waker) + " " + Journal.lost(gone.getStats(), waker) + " " + Journal.lost(winner.getStats(), waker);
            helper.assertTrue(got.equals("true true true false"), "morto, acordado, saiu, venceu: " + got);
        } finally {
            for (ServerPlayer player : new ServerPlayer[] {dead, woken, gone, winner}) TestPlayers.leave(player);
        }
        helper.succeed();
    }

    /** Perder sem que o altar tenha contado a luta ainda abre a página. */
    @GameTest
    public void perderTambemAbre(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        Journal.lose(player, Journal.page("nightmare_weaver"));
        helper.assertTrue(state(player, "nightmare_weaver") == State.SEEN, "a página ficou em branco");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void morteAntigaNaoENovidade(GameTestHelper helper) {
        var player = (TestPlayers.Listener) TestPlayers.join(helper, new Vec3(3.5, 1, 1.5));
        player.getInventory().add(new ItemStack(SomniumItems.DREAM_JOURNAL));
        player.getStats().setValue(player, net.minecraft.stats.Stats.ENTITY_KILLED.get(SomniumEntities.CUCKOO), 1);
        Journal.saw(player, Journal.page("cuckoo"));
        helper.assertTrue(notes(player) == 0 && Journal.latest(player.getStats()) == null, "avisou de uma página que já estava completa");
        TestPlayers.leave(player);
        helper.succeed();
    }

    @GameTest
    public void rebanhoNaoAtrapalha(GameTestHelper helper) {
        var one = helper.spawn(SomniumEntities.MIST_RAM, new Vec3(1.5, 1, 6.5));
        var two = helper.spawn(SomniumEntities.MIST_RAM, new Vec3(5.5, 1, 6.5));
        two.setNoAi(true);
        ServerPlayer player = facing(helper, one);
        for (Mob ram : new Mob[] {one, two, one}) {
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, ram.getBoundingBox().getCenter());
            look(player, 1);
        }
        helper.assertTrue(state(player, "mist_ram") == State.SEEN, "o segundo Carneiro zerou o olhar");
        TestPlayers.leave(player);
        helper.succeed();
    }
}
