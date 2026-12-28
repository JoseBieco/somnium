package dev.somnium.test;

import dev.somnium.Somnium;
import dev.somnium.falseawakening.FalseHeartBlockEntity;
import dev.somnium.falseawakening.Odd;
import dev.somnium.falseawakening.OddBlock;
import dev.somnium.journal.Journal;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.travel.DreamTransitions;
import dev.somnium.travel.SomniumSavedData.ReturnPoint;
import dev.somnium.travel.SomniumSavedData;
import dev.somnium.worldgen.structure.FalseClearingStructure;
import dev.somnium.worldgen.structure.ManorIslandPiece;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.phys.Vec3;

/** A Clareira falsa e os três quartos. As medidas contam do gramado sob o arco. */
public class FalseClearingGameTest {
    private static final String ID = "false_clearing";

    /** Uma Clareira falsa de pé e um jogador nela. */
    private record Site(ServerLevel plane, StructureStart start, FalseHeartBlockEntity heart, ServerPlayer player) {
        static Site open(GameTestHelper helper, int slot, Rotation door) {
            ServerLevel plane = StructureSite.plane(helper);
            BlockPos center = new BlockPos(16000 + slot * 160, 110, -12000);
            var start = new StructureStart(StructureSite.structure(plane, ID).value(), ChunkPos.containing(center), 0, new PiecesContainer(FalseClearingStructure.clearing(plane.getStructureTemplateManager(), center, door)));
            for (var chunk : StructureSite.chunks(start)) plane.getChunk(chunk.x(), chunk.z());
            long began = System.nanoTime();
            for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
            System.out.println("MEDE geração da Clareira falsa: " + (System.nanoTime() - began) / 1_000_000 + " ms em " + StructureSite.chunks(start).size() + " chunks");
            NightmareArena.await(plane, StructureSite.chunks(start).stream().map(ChunkPos::getWorldPosition).toArray(BlockPos[]::new));
            var heart = (FalseHeartBlockEntity) plane.getBlockEntity(center.below());
            heart.tick(plane);
            ServerPlayer player = TestPlayers.join(helper, new Vec3(1, 2, 1));
            player.hasChangedDimension();
            var site = new Site(plane, start, heart, player);
            site.stand(0, 1, 8);
            return site;
        }

        void stand(int x, int y, int z) {
            Vec3 feet = Vec3.atBottomCenterOf(heart.at(x, y, z));
            player.teleportTo(plane, feet.x, feet.y, feet.z, Set.of(), 0, 0, true);
            player.hasChangedDimension();
        }

        void solve(int room) { for (Odd odd : heart.wrong(room)) heart.touch(player, heart.in(room, odd.spots.getFirst())); }

        BlockPos where() { return player.blockPosition(); }

        void close() {
            TestPlayers.leave(player);
            StructureSite.release(plane, start);
        }
    }

    /** Do arco à saída nos quatro giros, sem quebrar nem pôr bloco. Antes de consertar, nenhum quarto deixa passar. */
    @GameTest(maxTicks = 400)
    public void percurso(GameTestHelper helper) {
        for (Rotation door : Rotation.values()) {
            var site = Site.open(helper, door.ordinal(), door);
            var heart = site.heart;
            try {
                helper.assertTrue(site.plane.getBlockState(heart.at(0, 1, 0)).is(SomniumBlocks.FALSE_AWAKENING_PORTAL) && site.plane.getBlockState(heart.at(0, 0, -5)).is(SomniumBlocks.DREAM_GRASS_BLOCK), door + ": arco ou gramado fora do lugar");
                for (int[] film : new int[][] {{1, 0}, {-13, -20}}) {
                    var box = site.plane.getBlockState(heart.at(0, film[0], film[1])).getShape(site.plane, BlockPos.ZERO).bounds();
                    boolean across = heart.at(1, 0, 0).getX() != heart.at(0, 0, 0).getX();
                    helper.assertTrue(across ? box.getXsize() == 1 : box.getZsize() == 1, door + ": película de perfil em " + java.util.Arrays.toString(film));
                }
                heart.fall(site.player);
                BlockPos wake = site.where();
                Vec3 look = site.player.getLookAngle(), north = Vec3.atLowerCornerOf(heart.at(0, 0, -1).subtract(heart.at(0, 0, 0)));
                helper.assertTrue(wake.equals(heart.at(2, -13, 13)) && look.dot(north) > 0.6, door + ": acordou em " + wake + ", olhando para " + look);
                Set<Odd> seen = EnumSet.noneOf(Odd.class);
                for (int room = 0; room < 3; room++) {
                    var wrong = heart.wrong(room);
                    helper.assertTrue(wrong.size() == room + 1 && java.util.Collections.disjoint(seen, wrong), door + ": quarto " + room + " com " + wrong + ", já vistos " + seen);
                    seen.addAll(wrong);
                    var walked = StructureSite.walk(site.plane, wake, site.start.getBoundingBox());
                    helper.assertTrue(!walked.contains(heart.at(0, -13, 10 - room * 10 - 6)) && !walked.contains(heart.at(0, 1, 8)), door + ": passa do quarto " + room + " sem consertar");
                    int here = room;
                    for (Odd odd : Odd.values()) helper.assertTrue(odd.spots.stream().anyMatch(spot -> StructureSite.reaches(walked, heart.in(here, spot))), door + ": não alcança " + odd + " no quarto " + room);
                    helper.assertTrue(!heart.isOpen(room), door + ": porta " + room + " já aberta");
                    site.solve(room);
                    helper.assertTrue(heart.isOpen(room), door + ": porta " + room + " não abriu");
                    for (int y = 0; y < 2; y++) site.plane.setBlock(heart.door(room).above(y), Blocks.AIR.defaultBlockState(), 2 | 16); // aberta, a folha ainda ocupa a beira do vão
                }
                var walked = StructureSite.walk(site.plane, wake, site.start.getBoundingBox());
                helper.assertTrue(walked.contains(heart.at(0, -13, -20)) && site.plane.getBlockState(heart.at(0, -13, -20)).is(SomniumBlocks.AWAKENING_PORTAL), door + ": não chega ao arco de verdade");
                helper.assertTrue(walked.contains(heart.at(-7, 1, -4)) && walked.contains(heart.at(0, 1, 8)), door + ": a escada não sai no gramado, de " + walked.size());
            } finally { site.close(); }
        }
        helper.succeed();
    }

    /** Errar muda o erro de lugar: nunca para o que se tocou, nem para o que outro quarto usa, nem para o já consertado. */
    @GameTest(maxTicks = 200)
    public void toqueErrado(GameTestHelper helper) {
        var site = Site.open(helper, 5, Rotation.NONE);
        var heart = site.heart;
        try {
            heart.fall(site.player);
            Set<Odd> done = EnumSet.noneOf(Odd.class);
            for (int room = 0; room < 3; room++) {
                boolean moved = false;
                for (int i = 0; i < 30; i++) {
                    var before = heart.wrong(room);
                    Odd right = java.util.Arrays.stream(Odd.values()).filter(odd -> !before.contains(odd) && odd != Odd.BED && odd != Odd.SHADOW).skip(i % 3).findFirst().orElseThrow();
                    heart.touch(site.player, heart.in(room, right.spots.getFirst()));
                    var after = heart.wrong(room);
                    var others = EnumSet.copyOf(done);
                    for (int other = room + 1; other < 3; other++) others.addAll(heart.wrong(other));
                    helper.assertTrue(after.size() == room + 1 && !after.contains(right) && java.util.Collections.disjoint(after, others), "quarto " + room + ": de " + before + " para " + after + " ao tocar " + right + "; ocupados " + others);
                    moved |= !after.equals(before);
                }
                helper.assertTrue(moved && !heart.isOpen(room), "o erro não saiu do lugar no quarto " + room);
                done.addAll(heart.wrong(room));
                site.solve(room);
            }
            helper.assertTrue(site.player.getHealth() == site.player.getMaxHealth(), "tocar feriu");
        } finally { site.close(); }
        helper.succeed();
    }

    /** Parado no quarto, a porta se abre em 2.400 ticks; vazios por 200, os quartos voltam ao começo, e o que se construiu fica. */
    @GameTest(maxTicks = 200)
    public void tempoEReinicio(GameTestHelper helper) {
        var site = Site.open(helper, 6, Rotation.NONE);
        var heart = site.heart;
        try {
            heart.fall(site.player);
            for (int i = 0; i < 2390; i++) heart.tick(site.plane);
            helper.assertTrue(!heart.isOpen(0), "abriu cedo");
            for (int i = 0; i < 10; i++) heart.tick(site.plane);
            helper.assertTrue(heart.isOpen(0) && !heart.isOpen(1), "a porta não abriu sozinha");
            BlockPos built = heart.in(0, new BlockPos(1, 1, 3));
            site.plane.setBlockAndUpdate(built, Blocks.GOLD_BLOCK.defaultBlockState());
            var tag = heart.saveWithoutMetadata(site.plane.registryAccess());
            var wrong = heart.wrong(1);
            heart.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, site.plane.registryAccess(), tag));
            helper.assertTrue(heart.wrong(1).equals(wrong) && heart.isOpen(0), "gravar e ler mudou os quartos");
            site.stand(0, 1, 8);
            for (int i = 0; i < 199; i++) heart.tick(site.plane);
            helper.assertTrue(heart.isOpen(0), "voltou ao começo cedo");
            heart.tick(site.plane);
            helper.assertTrue(!heart.isOpen(0) && heart.wrong(0).isEmpty() && heart.wrong(2).isEmpty() && site.plane.getBlockState(built).is(Blocks.GOLD_BLOCK), "não voltou ao começo, ou levou o que era do jogador");
        } finally { site.close(); }
        helper.succeed();
    }

    /** O baú do fim paga uma vez a cada um, só depois do terceiro quarto, e o de um quarto não estuda o lugar. */
    @GameTest(maxTicks = 200)
    public void premio(GameTestHelper helper) {
        var site = Site.open(helper, 9, Rotation.COUNTERCLOCKWISE_90);
        var heart = site.heart;
        ServerPlayer second = TestPlayers.join(helper, new Vec3(1, 2, 1));
        try {
            heart.fall(site.player);
            BlockPos chest = heart.at(4, -13, -18);
            helper.assertTrue(site.plane.getBlockState(chest).is(SomniumBlocks.FALSE_CHEST), "sem baú: " + site.plane.getBlockState(chest));
            Journal.Page page = Journal.page(ID);
            dev.somnium.journal.JournalWatch.onOpen(site.player, (net.minecraft.world.MenuProvider) site.plane.getBlockEntity(heart.in(0, new BlockPos(-4, 1, 4))));
            open(site.player, chest);
            helper.assertTrue(site.player.getInventory().isEmpty() && Journal.state(site.player.getStats(), page) == Journal.State.SEEN, "pagou ou estudou antes da hora");
            for (int room = 0; room < 3; room++) site.solve(room);
            open(site.player, chest);
            helper.assertTrue(prize(site.player), "prêmio: " + items(site.player));
            helper.assertTrue(Journal.state(site.player.getStats(), page) == Journal.State.STUDIED, "o baú não completou a página");
            site.player.getInventory().clearContent();
            heart.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, site.plane.registryAccess(), heart.saveWithoutMetadata(site.plane.registryAccess())));
            open(site.player, chest);
            helper.assertTrue(site.player.getInventory().isEmpty(), "pagou duas vezes");
            second.teleportTo(site.plane, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, Set.of(), 0, 0, true);
            open(second, chest);
            helper.assertTrue(prize(second), "o segundo ficou sem: " + items(second));
        } finally {
            TestPlayers.leave(second);
            site.close();
        }
        helper.succeed();
    }

    /** Contam a escada e o arco do fim, com os três quartos resolvidos. A cama, ou cavar até o corredor, não. */
    @GameTest(maxTicks = 200)
    public void aindaEstouSonhando(GameTestHelper helper) {
        var site = Site.open(helper, 13, Rotation.CLOCKWISE_90);
        var heart = site.heart;
        var log = new StringBuilder();
        try {
            int[][] stair = {{0, -13, -18}, {-7, -1, -7}, {-7, 1, -4}}, bed = {{0, -13, -18}, {0, -13, -8}, {0, 1, 8}};
            for (int[][] way : new int[][][] {stair, null, bed, stair, stair}) {
                if (log.toString().split(" ").length == 4) for (int room = 0; room < 3; room++) site.solve(room);
                if (way == null) heart.fall(site.player);
                else for (int[] at : way) {
                    site.stand(at[0], at[1], at[2]);
                    heart.tick(site.plane);
                }
                log.append(AdvancementGameTest.has(site.player, "still_dreaming")).append(' ');
            }
            AdvancementGameTest.forget(site.player, "still_dreaming");
            site.stand(0, -13, -20);
            for (int i = 0; i < 200 && site.player.level() == site.plane; i++) dev.somnium.travel.DreamTransitions.tick(site.player);
            log.append(site.player.level() != site.plane).append(' ').append(AdvancementGameTest.has(site.player, "still_dreaming"));
        } finally { site.close(); }
        helper.assertTrue(log.toString().equals("false false false false true true true"), "cavando, caindo, pela cama, cavando depois de cair, pela escada, acordou, pelo arco: " + log);
        helper.succeed();
    }

    /** Segurar o botão repete o toque a cada 4 ticks: o segundo não pode desfazer o primeiro. */
    @GameTest(maxTicks = 200)
    public void botaoPreso(GameTestHelper helper) {
        var site = Site.open(helper, 10, Rotation.NONE);
        var heart = site.heart;
        try {
            heart.fall(site.player);
            Odd first = heart.wrong(1).iterator().next();
            var rest = heart.wrong(1);
            rest.remove(first);
            BlockPos pos = heart.in(1, first.spots.getFirst()), bed = heart.in(0, Odd.BED.spots.getFirst());
            for (int i = 0; i < 3; i++) open(site.player, pos);
            helper.assertTrue(heart.wrong(1).equals(rest), "segurar mexeu nos erros: de " + rest + " para " + heart.wrong(1));
            BlockPos before = site.where();
            for (int i = 0; i < 4; i++) open(site.player, bed);
            helper.assertTrue(site.where().equals(before), "segurar na cama tirou do quarto: " + site.where());
        } finally { site.close(); }
        helper.succeed();
    }

    /** A porta não ouve redstone nem depende do chão, e um balde não apaga os objetos. */
    @GameTest(maxTicks = 200)
    public void quartoFirme(GameTestHelper helper) {
        var site = Site.open(helper, 11, Rotation.NONE);
        var heart = site.heart;
        try {
            BlockPos door = heart.door(2);
            site.plane.setBlockAndUpdate(door.offset(1, 0, 0), Blocks.REDSTONE_BLOCK.defaultBlockState());
            helper.assertTrue(!heart.isOpen(2), "a redstone abriu a porta");
            site.plane.setBlockAndUpdate(door.below(), Blocks.AIR.defaultBlockState());
            helper.assertTrue(site.plane.getBlockState(door).is(SomniumBlocks.FALSE_DOOR), "sem o chão, a porta sumiu");
            for (Odd odd : Odd.values()) helper.assertTrue(!site.plane.getBlockState(heart.in(0, odd.spots.getFirst())).canBeReplaced(net.minecraft.world.level.material.Fluids.WATER), "um balde apaga " + odd);
        } finally { site.close(); }
        helper.succeed();
    }

    /** Quem cai pelo arco nunca chega dentro de um bloco nem sobre um buraco. */
    @GameTest(maxTicks = 200)
    public void chegadaSegura(GameTestHelper helper) {
        var site = Site.open(helper, 12, Rotation.NONE);
        var heart = site.heart;
        try {
            BlockPos spot = heart.in(0, new BlockPos(2, 1, 3));
            site.plane.setBlockAndUpdate(spot.above(), Blocks.STONE.defaultBlockState());
            heart.fall(site.player);
            helper.assertTrue(free(site), "chegou dentro da pedra em " + site.where());
            for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-2, -2, -2), spot.offset(2, 2, 2))) site.plane.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            heart.fall(site.player);
            helper.assertTrue(free(site), "chegou sobre um buraco em " + site.where());
        } finally { site.close(); }
        helper.succeed();
    }

    private static boolean free(Site site) {
        BlockPos feet = site.where();
        return site.plane.noCollision(site.player) && site.plane.getBlockState(feet.below()).isFaceSturdy(site.plane, feet.below(), net.minecraft.core.Direction.UP);
    }

    /** Reiniciar os quartos não fecha o gramado sobre quem está na escada. */
    @GameTest(maxTicks = 200)
    public void escadaNaoSepulta(GameTestHelper helper) {
        var site = Site.open(helper, 14, Rotation.NONE);
        var heart = site.heart;
        try {
            for (int x = -8; x <= -7; x++) for (int z = -7; z <= -5; z++) site.plane.setBlockAndUpdate(heart.at(x, 0, z), Blocks.AIR.defaultBlockState());
            site.stand(-7, -1, -6);
            heart.tick(site.plane);
            helper.assertTrue(site.plane.getBlockState(heart.at(-7, 0, -6)).isAir(), "o gramado fechou sobre o jogador");
        } finally { site.close(); }
        helper.succeed();
    }

    private static void open(ServerPlayer player, BlockPos chest) {
        player.level().getBlockState(chest).useWithoutItem(player.level(), player, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(chest), net.minecraft.core.Direction.UP, chest, false));
    }

    private static java.util.List<net.minecraft.world.item.ItemStack> items(ServerPlayer player) { return player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).toList(); }

    private static boolean prize(ServerPlayer player) {
        int crystals = player.getInventory().countItem(dev.somnium.registry.SomniumItems.WAKEFULNESS_CRYSTAL);
        return crystals >= 2 && crystals <= 4 && items(player).stream().anyMatch(stack -> Integer.valueOf(9).equals(stack.get(dev.somnium.registry.SomniumItems.LOOSE_PAGE_NUMBER)));
    }

    /** O arco falso leva ao quarto e não toca no destino de volta nem na última Cama; o do fim acorda de verdade. */
    @GameTest(maxTicks = 200)
    public void travessia(GameTestHelper helper) {
        var site = Site.open(helper, 7, Rotation.CLOCKWISE_90);
        var data = SomniumSavedData.get(site.plane.getServer());
        var id = site.player.getUUID();
        try {
            var home = new ReturnPoint(Level.OVERWORLD, helper.absolutePos(new BlockPos(1, 1, 1)));
            data.setReturnPoint(id, home);
            data.setLastBed(id, new BlockPos(5, 90, 5));
            Journal.Page page = Journal.page(ID);
            dev.somnium.journal.JournalWatch.visit(site.player);
            helper.assertTrue(Journal.state(site.player.getStats(), page) == Journal.State.UNKNOWN, "o Diário entregou o truque no gramado");
            // Os dois arcos avisam a tela do mesmo jeito, e sair do vão desiste.
            var signs = new java.util.ArrayList<Integer>();
            for (int[] arch : new int[][] {{0, 1, 0}, {0, 1, 8}, {0, -13, -20}, {0, 1, 8}}) {
                site.stand(arch[0], arch[1], arch[2]);
                DreamTransitions.tick(site.player);
                var sign = site.player.getEffect(dev.somnium.registry.SomniumEffects.CROSSING);
                signs.add(sign == null ? -1 : sign.getAmplifier());
            }
            helper.assertTrue(signs.equals(java.util.List.of(1, -1, 1, -1)), "avisos dos arcos: " + signs);
            site.stand(0, 1, 0);
            for (int i = 0; i < DreamTransitions.CROSSING_TICKS; i++) DreamTransitions.tick(site.player);
            helper.assertTrue(site.player.getEffect(dev.somnium.registry.SomniumEffects.CROSSING).getAmplifier() == (DreamTransitions.LANDED | DreamTransitions.WAKING) && !site.player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS), "o arco falso não acorda como o de verdade");
            helper.assertTrue(site.where().equals(site.heart.at(2, -13, 13)) && site.player.level() == site.plane, "o arco falso levou a " + site.where());
            helper.assertTrue(data.returnPoint(id).equals(java.util.Optional.of(home)) && data.lastBed(id).equals(java.util.Optional.of(new BlockPos(5, 90, 5))), "mudou a volta ou a última Cama");
            helper.assertTrue(Journal.state(site.player.getStats(), page) == Journal.State.SEEN, "o Diário não reparou");

            // A cama pergunta, depois devolve ao gramado, e não conta como toque errado.
            BlockPos bed = site.heart.in(0, Odd.BED.spots.getFirst());
            if (site.heart.wrong(0).contains(Odd.BED)) site.heart.touch(site.player, bed);
            var before = site.heart.wrong(0);
            site.heart.touch(site.player, bed);
            helper.assertTrue(site.where().equals(site.heart.at(2, -13, 13)), "a cama não perguntou");
            site.heart.touch(site.player, bed);
            helper.assertTrue(site.where().equals(site.heart.at(0, 1, 8)) && site.heart.wrong(0).equals(before), "a cama não devolveu ao gramado: " + site.where());

            site.stand(0, -13, -20);
            for (int i = 0; i < DreamTransitions.CROSSING_TICKS; i++) DreamTransitions.tick(site.player);
            helper.assertTrue(site.player.level().dimension() == Level.OVERWORLD, "o arco de verdade não acordou");
        } finally { site.close(); }
        helper.succeed();
    }

    /** Só o que é da árvore; o relevo em volta varia. */
    private static net.minecraft.world.level.block.Block tree(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(SomniumBlocks.DREAM_LOG) || state.is(SomniumBlocks.DREAM_LEAVES) || state.is(SomniumBlocks.LIGHT_STRAND) ? state.getBlock() : Blocks.AIR;
    }

    /** Runas trocadas, árvores idênticas, Carneiro parado, e nenhum vagalume aponta para cá. */
    @GameTest(maxTicks = 200)
    public void osSinaisDaIlha(GameTestHelper helper) {
        var site = Site.open(helper, 8, Rotation.CLOCKWISE_180);
        var heart = site.heart;
        try {
            int leaves = 0;
            for (int x = -9; x <= 9; x++) for (int y = 1; y < 20; y++) for (int z = -9; z <= 9; z++) {
                var first = site.plane.getBlockState(heart.at(-14 + x, y, -14 + z));
                if (Math.abs(x) < 9 && Math.abs(z) < 9 && first.is(SomniumBlocks.DREAM_LEAVES)) leaves++;
                for (int[] tree : new int[][] {{14, -14}, {-14, 14}, {14, 14}}) helper.assertTrue(tree(site.plane.getBlockState(heart.at(tree[0] + x, y, tree[1] + z))) == tree(first), "árvores diferentes em " + x + ", " + y + ", " + z);
            }
            helper.assertTrue(leaves > 80, "árvore com " + leaves + " folhas");
            var rams = StructureSite.entities(site.plane, site.start, dev.somnium.entity.MistRam.class);
            helper.assertTrue(rams.size() == 1 && rams.getFirst().isNoAi() && rams.getFirst().isSilent(), "Carneiro: " + rams);
            var guided = site.plane.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getOrThrow(TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE, Somnium.id("firefly_targets")));
            helper.assertTrue(!guided.contains(StructureSite.structure(site.plane, ID)), "os vagalumes guiam até a Clareira falsa");
            for (Odd odd : Odd.values()) for (int part = 0; part < odd.spots.size(); part++) {
                var state = site.plane.getBlockState(heart.in(2, odd.spots.get(part)));
                helper.assertTrue(state.getBlock() instanceof OddBlock block && block.odd() == odd && state.getValue(OddBlock.PART) == part, odd + " fora do lugar: " + state);
            }
        } finally { site.close(); }
        helper.succeed();
    }

    /** Em terreno de verdade: a ilha cobre os quartos por todos os lados. */
    @GameTest(maxTicks = 400)
    public void quartosEnterrados(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        for (var start : StructureSite.build(helper, ID, plane.getSeed(), 0, 2)) {
            var island = (ManorIslandPiece) start.getPieces().getFirst();
            for (int x = -6; x <= 6; x++) for (int z = -21; z <= 16; z++) for (int y : new int[] {-15, -8}) {
                BlockPos pos = island.center().offset(new BlockPos(x, y, z).rotate(island.door()));
                helper.assertTrue(plane.getBlockState(pos).isSolidRender(), "quarto à mostra em " + x + ", " + y + ", " + z + ": " + plane.getBlockState(pos));
            }
            // Aberta como a de verdade: o relevo em volta não passa do gramado, salvo um morro ou outro.
            int high = 0;
            for (int turn = 0; turn < 36; turn++) {
                int x = island.center().getX() + (int) (32 * Math.cos(turn * Math.PI / 18)), z = island.center().getZ() + (int) (32 * Math.sin(turn * Math.PI / 18));
                if (plane.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 1 > island.center().getY() + 2) high++;
            }
            helper.assertTrue(high <= 6, "poço: " + high + " de 36 lados mais altos que o gramado em " + island.center());
            StructureSite.release(plane, start);
        }
        helper.succeed();
    }

    /** Seis mundos: a que distância do centro fica a mais próxima, e a de um viajante qualquer. */
    @GameTest(maxTicks = 400)
    public void distancia(GameTestHelper helper) {
        ServerLevel plane = StructureSite.plane(helper);
        var set = SpacingGameTest.set(plane, ID).value();
        var nearest = new ArrayList<Integer>();
        for (long seed = 1; seed <= 6; seed++) {
            var state = SpacingGameTest.state(plane, seed);
            var random = StructureSite.randomState(plane, seed);
            double best = 9999;
            for (int x = -150; x <= 150; x++) for (int z = -150; z <= 150; z++) {
                double away = Math.hypot(x * 16 + 8, z * 16 + 8);
                if (away >= best || !set.placement().isStructureChunk(state, x, z)) continue;
                var start = StructureSite.start(plane, ID, random, seed, new ChunkPos(x, z));
                if (start == null) continue;
                BlockPos at = ((ManorIslandPiece) start.getPieces().getFirst()).center();
                helper.assertTrue(Math.hypot(at.getX(), at.getZ()) >= 870, "perto do centro: " + at);
                best = Math.hypot(at.getX(), at.getZ());
            }
            nearest.add((int) best);
        }
        nearest.sort(null);
        System.out.println("MEDE Clareira falsa: a mais próxima do centro em seis mundos " + nearest);
        helper.assertTrue(nearest.getLast() < 2500, "longe demais: " + nearest);
        helper.succeed();
    }

    /** Sair pelo arco e cair de novo em seguida acha os quartos por resolver; com alguém lá dentro, ficam como estão. */
    @GameTest(maxTicks = 200)
    public void cairDeNovoRecomeca(GameTestHelper helper) {
        var site = Site.open(helper, 15, Rotation.NONE);
        var heart = site.heart;
        ServerPlayer second = TestPlayers.join(helper, new Vec3(1, 2, 1));
        try {
            heart.fall(site.player);
            for (int room = 0; room < 3; room++) site.solve(room);
            second.teleportTo(site.plane, heart.at(0, 1, 8).getX() + 0.5, heart.at(0, 1, 8).getY(), heart.at(0, 1, 8).getZ() + 0.5, Set.of(), 0, 0, true);
            heart.fall(second);
            boolean kept = heart.isOpen(0) && heart.isOpen(2);
            site.stand(0, 1, 8);
            BlockPos lawn = heart.at(0, 1, 8);
            second.teleportTo(site.plane, lawn.getX() + 0.5, lawn.getY(), lawn.getZ() + 0.5, Set.of(), 0, 0, true);
            heart.fall(site.player);
            helper.assertTrue(kept && !heart.isOpen(0) && !heart.isOpen(2) && heart.wrong(0).size() == 1 && heart.wrong(2).size() == 3, "com gente dentro " + kept + ", depois " + heart.wrong(0) + heart.wrong(2));
        } finally {
            TestPlayers.leave(second);
            site.close();
        }
        helper.succeed();
    }

    /** O servidor fechou no meio de um piscar: ao voltar, a luz acende. */
    @GameTest(maxTicks = 200)
    public void luzVoltaDepoisDeFechar(GameTestHelper helper) {
        var site = Site.open(helper, 16, Rotation.NONE);
        var heart = site.heart;
        try {
            heart.fall(site.player);
            BlockPos lamp = heart.in(0, new BlockPos(0, 5, 0));
            site.plane.setBlock(lamp, site.plane.getBlockState(lamp).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, false), 2 | 16);
            heart.tick(site.plane);
            helper.assertTrue(site.plane.getBlockState(lamp).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "o quarto ficou no escuro");
        } finally { site.close(); }
        helper.succeed();
    }

    /** Quem resolveu tudo e saiu do jogo no corredor ainda abre o baú ao voltar, mesmo com os quartos já no começo. Quem não resolveu, não. */
    @GameTest(maxTicks = 200)
    public void bauEsperaQuemSaiu(GameTestHelper helper) {
        var site = Site.open(helper, 17, Rotation.NONE);
        var heart = site.heart;
        ServerPlayer digger = TestPlayers.join(helper, new Vec3(1, 2, 1));
        try {
            BlockPos chest = heart.at(4, -13, -18);
            heart.fall(site.player);
            for (int room = 0; room < 3; room++) site.solve(room);
            site.stand(0, -13, -18);
            heart.tick(site.plane);
            site.stand(0, 1, 8);
            for (int i = 0; i < 200; i++) heart.tick(site.plane);
            heart.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, site.plane.registryAccess(), heart.saveWithoutMetadata(site.plane.registryAccess())));
            boolean shut = !heart.isOpen(2);
            digger.teleportTo(site.plane, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, Set.of(), 0, 0, true);
            open(digger, chest);
            site.stand(0, -13, -18);
            open(site.player, chest);
            helper.assertTrue(shut && !items(site.player).isEmpty() && items(digger).isEmpty(), "porta fechada " + shut + ", quem resolveu " + items(site.player) + ", quem cavou " + items(digger));
        } finally {
            TestPlayers.leave(digger);
            site.close();
        }
        helper.succeed();
    }

    /** A queda que abre a página conta como uma visita só. */
    @GameTest(maxTicks = 200)
    public void primeiraQuedaContaUma(GameTestHelper helper) {
        var site = Site.open(helper, 18, Rotation.NONE);
        try {
            for (var chunk : StructureSite.chunks(site.start)) {
                if (chunk.equals(site.start.getChunkPos())) site.plane.getChunk(chunk.x(), chunk.z()).setStartForStructure(site.start.getStructure(), site.start);
                site.plane.getChunk(chunk.x(), chunk.z()).addReferenceForStructure(site.start.getStructure(), site.start.getChunkPos().pack());
            }
            dev.somnium.journal.JournalWatch.visit(site.player);
            site.heart.fall(site.player);
            for (int i = 0; i < 3; i++) dev.somnium.journal.JournalWatch.visit(site.player);
            int seen = Journal.count(site.player.getStats(), Journal.page(ID));
            site.stand(0, 60, 0);
            dev.somnium.journal.JournalWatch.visit(site.player);
            site.heart.fall(site.player);
            dev.somnium.journal.JournalWatch.visit(site.player);
            int again = Journal.count(site.player.getStats(), Journal.page(ID));
            helper.assertTrue(seen == 1 && again == 2, "visitas: " + seen + ", e na volta " + again);
        } finally { site.close(); }
        helper.succeed();
    }
}
