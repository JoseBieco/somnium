package dev.somnium.test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import dev.somnium.Somnium;
import dev.somnium.entity.MemoryFirefly;
import dev.somnium.entity.Updraft;
import dev.somnium.entity.WindmillSails;
import dev.somnium.registry.SomniumBlocks;
import dev.somnium.registry.SomniumEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;

/** As estruturas num mundo de verdade: o servidor de GameTest nasce sem elas, então a busca, o mapa e a geração só se provam aqui. */
public class StructureClientTest implements FabricClientGameTest {
    /** Nome, distância da câmera e altura dela sobre o piso. */
    private static final Map<String, int[]> VIEWS = new LinkedHashMap<>();
    static {
        VIEWS.put("allay_gazebo", new int[] {13, 7});
        VIEWS.put("hanging_windmill", new int[] {26, 16});
        VIEWS.put("broken_dial", new int[] {24, 22});
        VIEWS.put("forgotten_observatory", new int[] {22, 13});
        VIEWS.put("paralysis_crypt", new int[] {40, 26});
        VIEWS.put("inverted_pendulum_tower", new int[] {36, 22});
        VIEWS.put("forgotten_bed", new int[] {7, 4});
        VIEWS.put("empty_pen", new int[] {11, 7});
        VIEWS.put("statue_circle", new int[] {6, 4});
        VIEWS.put("fallen_hand", new int[] {16, 8});
        VIEWS.put("cloud_nursery", new int[] {17, 10});
        VIEWS.put("lavender_maze", new int[] {24, 20});
        VIEWS.put("locked_room", new int[] {16, 9});
        VIEWS.put("watchmaker_workshop", new int[] {19, 10});
    }

    private static final List<String> INSIDE = List.of("locked_room", "watchmaker_workshop");

    private ClientGameTestContext client;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        world = context.worldBuilder().adjustSettings(settings -> settings.setGenerateStructures(true)).create();
        try {
            for (String rule : List.of("send_command_feedback false", "spawn_mobs false", "advance_time false")) world.getServer().runCommand("gamerule " + rule);
            client.getInput().pressKey(options -> options.keyToggleGui);
            map();
            var found = locate();
            views(found);
            if (System.getenv("SO_FOTO") != null) return;
            clean();
            spin(found.get("hanging_windmill"));
            climbBack(found.get("broken_dial"));
            firefly();
            half();
            var save = world.getWorldSave();
            world.close();
            world = save.open();
            whole();
        } finally {
            client.getInput().pressKey(options -> options.keyToggleGui);
            world.close();
        }
    }

    /** Vem antes de qualquer outra busca: é a primeira abertura de um baú num mundo novo. */
    private void map() {
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            BlockPos chest = new BlockPos(700, 110, -300);
            long start = System.nanoTime();
            var first = arenaMap(plane, chest);
            long ms = (System.nanoTime() - start) / 1_000_000;
            var second = arenaMap(plane, chest.east(3));
            System.out.println("ESTRUTURA mapa em " + ms + " ms, marca em " + (int) first.x() + ", " + (int) first.z());
            check(ms < 2000, "o mapa levou " + ms + " ms");
            check(first.x() == second.x() && first.z() == second.z(), "dois baús apontam para arenas diferentes");
            var placement = (ConcentricRingsStructurePlacement) plane.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Somnium.id("broken_dial"))).placement();
            double nearest = Double.MAX_VALUE;
            BlockPos arena = null;
            for (var chunk : plane.getChunkSource().getGeneratorState().getRingPositionsFor(placement)) {
                double distance = Math.hypot(chunk.getMiddleBlockX() - chest.getX(), chunk.getMiddleBlockZ() - chest.getZ());
                if (distance < nearest) { nearest = distance; arena = new BlockPos(chunk.getMiddleBlockX(), 100, chunk.getMiddleBlockZ()); }
            }
            check(Math.hypot(first.x() - arena.getX(), first.z() - arena.getZ()) <= 16, "o mapa marca " + first + ", e a arena mais próxima está em " + arena);
            plane.getChunk(arena);
            check(plane.getBlockState(arena).is(SomniumBlocks.DIAL_STONE) && plane.getBlockState(arena.above()).is(SomniumBlocks.WEAVER_ALTAR), "não há arena em " + arena);
        });
    }

    private static MapDecorations.Entry arenaMap(ServerLevel plane, BlockPos chest) {
        var table = plane.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Somnium.id("chests/forgotten_observatory")));
        var items = table.getRandomItems(new LootParams.Builder(plane).withParameter(LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(chest)).create(LootContextParamSets.CHEST));
        var maps = items.stream().filter(item -> item.is(Items.FILLED_MAP)).toList();
        check(maps.size() == 1, maps.size() + " mapas no baú");
        return maps.getFirst().get(DataComponents.MAP_DECORATIONS).decorations().values().iterator().next();
    }

    /** De longe as pás ainda aparecem, e giram. */
    private void spin(BlockPos windmill) {
        int before = client.computeOnClient(c -> c.options.renderDistance().get());
        client.runOnClient(c -> { c.options.renderDistance().set(8); c.options.broadcastOptions(); });
        world.getServer().runOnServer(server -> {
            ServerPlayer p = player(server);
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(plane, windmill.getX(), 218, windmill.getZ() + 100, java.util.Set.of(), 180, 0, true);
        });
        client.waitTicks(100);
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            // Sozinhas no alto, com só o céu atrás: nenhuma árvore na frente.
            var alone = SomniumEntities.WINDMILL_SAILS.create(plane, EntitySpawnReason.COMMAND);
            alone.snapTo(windmill.getX(), 220, windmill.getZ(), 0, 0);
            plane.addFreshEntity(alone);
        });
        client.waitTicks(20);
        long seen = client.computeOnClient(c -> java.util.stream.StreamSupport.stream(c.level.entitiesForRendering().spliterator(), false).filter(e -> e instanceof WindmillSails).count());
        check(seen >= 1, "o cliente a 100 blocos recebeu " + seen + " pás");
        int[] first = middle("pas_1");
        client.waitTicks(20);
        int[] second = middle("pas_2");
        int changed = 0;
        for (int i = 0; i < first.length; i++) if (Math.abs((first[i] >> 8 & 255) - (second[i] >> 8 & 255)) > 24) changed++;
        System.out.println("ESTRUTURA pás a 100 blocos: " + changed + " pontos mudaram");
        check(changed > 300, "as pás não giram ou não aparecem: " + changed);
        world.getServer().runOnServer(server -> server.getLevel(Somnium.INSOMNIA_PLANE).getEntitiesOfClass(WindmillSails.class, new AABB(windmill.atY(220)).inflate(20)).forEach(Entity::discard));
        client.runOnClient(c -> { c.options.renderDistance().set(before); c.options.broadcastOptions(); });
    }

    private int[] middle(String name) {
        try (var in = java.nio.file.Files.newInputStream(client.takeScreenshot(name)); NativeImage image = NativeImage.read(in)) {
            int size = image.getHeight() / 3, left = (image.getWidth() - size) / 2, top = (image.getHeight() - size) / 2;
            int[] pixels = new int[size * size];
            for (int i = 0; i < pixels.length; i++) pixels[i] = image.getPixel(left + i % size, top + i / size);
            return pixels;
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    /** Quem cai numa ilha volta ao piso, ou ao alto de um pilar, pela corrente, sem item nenhum. */
    private void climbBack(BlockPos arena) {
        var islands = new java.util.ArrayList<net.minecraft.world.phys.Vec3>();
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            for (var chunk : net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos((arena.getX() - 28) >> 4, (arena.getZ() - 28) >> 4), new net.minecraft.world.level.ChunkPos((arena.getX() + 28) >> 4, (arena.getZ() + 28) >> 4)).toList()) plane.getChunk(chunk.x(), chunk.z());
            player(server).teleportTo(plane, arena.getX(), arena.getY() + 2, arena.getZ() + 4, java.util.Set.of(), 0, 0, true);
        });
        client.waitTicks(40);
        world.getServer().runOnServer(server -> server.getLevel(Somnium.INSOMNIA_PLANE).getEntitiesOfClass(Updraft.class, new AABB(arena).inflate(30)).forEach(draft -> islands.add(draft.position())));
        check(islands.size() == 6, islands.size() + " correntes na arena");
        for (var island : islands) {
            world.getServer().runOnServer(server -> {
                ServerPlayer p = player(server);
                p.setGameMode(GameType.SURVIVAL);
                p.setHealth(20);
                float yaw = (float) Math.toDegrees(Math.atan2(arena.getZ() - island.z, arena.getX() - island.x)) - 90;
                p.teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), island.x, island.y, island.z, java.util.Set.of(), yaw, 0, true);
            });
            boolean up = false;
            for (int i = 0; i < 80 && !up; i++) { client.waitTicks(1); up = client.computeOnClient(c -> c.player.getY() > arena.getY() + 3); }
            check(up, "a corrente em " + island + " não levanta o jogador");
            client.getInput().holdKeyFor(options -> options.keyUp, 28);
            for (int i = 0; i < 120 && !client.computeOnClient(c -> c.player.onGround()); i++) client.waitTicks(1);
            client.waitTicks(5);
            world.getServer().runOnServer(server -> {
                ServerPlayer p = player(server);
                double distance = Math.hypot(p.getX() - arena.getX(), p.getZ() - arena.getZ());
                check(p.onGround() && distance < 18.6 && p.getY() > arena.getY() && p.getY() <= arena.getY() + 8 && p.getHealth() == 20, "da ilha " + island + " parou em " + p.position() + " com " + p.getHealth() + " de vida");
                p.setGameMode(GameType.SPECTATOR);
            });
        }
    }

    /** Com um Relógio na outra mão, perto do portal, o bando leva a um Gazebo ou Moinho. */
    private void firefly() {
        BlockPos[] target = {null};
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            ServerPlayer p = player(server);
            p.setGameMode(GameType.CREATIVE);
            p.teleportTo(plane, 40, 200, 0, java.util.Set.of(), 0, 0, true);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.setItemInHand(InteractionHand.OFF_HAND, Items.CLOCK.getDefaultInstance());
            long worst = 0;
            for (int i = 0; i < 8; i++) {
                BlockPos from = BlockPos.containing(Math.cos(i * 0.785) * 60, 100, Math.sin(i * 0.785) * 60);
                long start = System.nanoTime();
                plane.findNearestMapStructure(MemoryFirefly.TARGETS, from, 1, false);
                worst = Math.max(worst, System.nanoTime() - start);
            }
            System.out.println("ESTRUTURA pior busca do Vagalume: " + worst / 1_000_000 + " ms");
            check(worst < 100_000_000, "a busca do Vagalume levou " + worst / 1_000_000 + " ms");
            target[0] = plane.findNearestMapStructure(MemoryFirefly.TARGETS, p.blockPosition(), 1, false);
            var swarm = SomniumEntities.MEMORY_FIREFLY.create(plane, EntitySpawnReason.COMMAND);
            swarm.snapTo(43, 201, 3, 0, 0);
            plane.addFreshEntity(swarm);
        });
        check(target[0] != null, "nenhum Gazebo ou Moinho perto do portal");
        client.waitTicks(80);
        world.getServer().runOnServer(server -> {
            ServerPlayer p = player(server);
            double dx = target[0].getX() - p.getX(), dz = target[0].getZ() - p.getZ(), far = Math.hypot(dx, dz);
            System.out.println("ESTRUTURA Vagalume guia a " + (int) far + " blocos");
            var swarms = server.getLevel(Somnium.INSOMNIA_PLANE).getEntitiesOfClass(MemoryFirefly.class, p.getBoundingBox().inflate(30));
            check(swarms.stream().anyMatch(swarm -> (swarm.getX() - p.getX()) * dx / far + (swarm.getZ() - p.getZ()) * dz / far > 6), "o bando não aponta para " + target[0]);
            check(far <= 512, "destino a " + far);
            p.setItemInHand(InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        });
    }

    /** Na geração de verdade as árvores e as lagoas vêm depois: o que barra ou abre passagem tem de continuar igual ao modelo. */
    private void clean() {
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            var broken = new java.util.TreeMap<String, String>();
            for (String name : List.of("forgotten_bed", "empty_pen", "cloud_nursery", "lavender_maze", "statue_circle", "fallen_hand", "locked_room", "watchmaker_workshop")) {
                var structure = StructureSite.structure(plane, name);
                var seen = new java.util.HashSet<BlockPos>();
                int worst = 0, touched = 0;
                for (int i = 0; i < 24; i++) {
                    double far = 1400 + i % 3 * 500;
                    var near = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(structure), BlockPos.containing(Math.cos(i * 0.262) * far, 100, Math.sin(i * 0.262) * far), 40, false);
                    if (near == null || !seen.add(near.getFirst())) continue;
                    var start = plane.getChunk(near.getFirst().getX() >> 4, near.getFirst().getZ() >> 4).getStartForStructure(structure.value());
                    // A copa de fora entra pela borda: os vizinhos também têm de estar prontos.
                    var chunks = StructureSite.chunks(start);
                    for (var chunk : chunks) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) plane.getChunk(chunk.x() + x, chunk.z() + z);
                    var before = new java.util.HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
                    for (BlockPos pos : StructureSite.find(plane, start, state -> true)) before.put(pos, plane.getBlockState(pos));
                    for (var chunk : chunks) StructureSite.place(plane, start, chunk);
                    int different = 0;
                    var kinds = new java.util.TreeMap<String, Integer>();
                    for (var entry : before.entrySet()) {
                        var now = plane.getBlockState(entry.getKey());
                        if (entry.getValue().getCollisionShape(plane, entry.getKey()).isEmpty() != now.getCollisionShape(plane, entry.getKey()).isEmpty() || entry.getValue().getFluidState().isEmpty() != now.getFluidState().isEmpty()) {
                            different++;
                            kinds.merge(entry.getValue().getBlock().getDescriptionId() + ">" + now.getBlock().getDescriptionId(), 1, Integer::sum);
                        }
                    }
                    if (different > 0) {
                        touched++;
                        System.out.println("ESTRUTURA invasão em " + name + " " + start.getBoundingBox() + ": " + kinds);
                    }
                    worst = Math.max(worst, different);
                    StructureSite.release(plane, start);
                }
                System.out.println("ESTRUTURA invasão em " + name + ": " + touched + " de " + seen.size() + " lugares, até " + worst + " blocos");
                if (touched > 0) broken.put(name, touched + " de " + seen.size() + ", até " + worst);
            }
            check(broken.isEmpty(), "a natureza entrou em " + broken);
        });
    }

    private BlockPos seam;

    /** Gera só os chunks de um lado de um Observatório que cruza a divisa. */
    private void half() {
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            player(server).teleportTo(plane, 0.5, 220, 0.5, java.util.Set.of(), 0, 0, true);
            var structure = StructureSite.structure(plane, "forgotten_observatory");
            for (int i = 0; i < 8 && seam == null; i++) {
                var near = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(structure), BlockPos.containing(Math.cos(i * 0.785 + 2) * 900, 100, Math.sin(i * 0.785 + 2) * 900), 20, false);
                if (near == null) continue;
                BlockPos at = near.getFirst();
                var start = plane.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value());
                var box = start.getBoundingBox();
                int west = box.minX() >> 4, east = box.maxX() >> 4;
                if (west == east || plane.getChunkSource().getChunkNow(east, box.minZ() >> 4) != null) continue;
                // Um chunk pronto leva os vizinhos até a decoração; por isso o pedido fica um para fora.
                for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) plane.getChunk(west - 1, z);
                var other = plane.getChunk(east, box.minZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
                if (other.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES)) continue;
                seam = at;
                System.out.println("ESTRUTURA pela metade em " + box);
            }
            check(seam != null, "nenhum Observatório novo cruzando a divisa");
        });
    }

    private void whole() {
        world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            var structure = StructureSite.structure(plane, "forgotten_observatory");
            var start = plane.getChunk(seam.getX() >> 4, seam.getZ() >> 4).getStartForStructure(structure.value());
            check(start != null, "o Observatório sumiu ao reabrir");
            for (var chunk : StructureSite.chunks(start)) plane.getChunk(chunk.x(), chunk.z());
            check(StructureSite.find(plane, start, Blocks.CHEST).size() == 1, "baús: " + StructureSite.find(plane, start, Blocks.CHEST));
            var before = new java.util.HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
            for (BlockPos pos : StructureSite.find(plane, start, state -> true)) before.put(pos, plane.getBlockState(pos));
            for (var chunk : StructureSite.chunks(start)) StructureSite.place(plane, start, chunk);
            var missing = before.entrySet().stream().filter(e -> plane.getBlockState(e.getKey()).is(SomniumBlocks.INSOMNIA_BRICKS) || plane.getBlockState(e.getKey()).is(SomniumBlocks.DREAM_WOOL))
                .filter(e -> plane.getBlockState(e.getKey()) != e.getValue()).toList();
            check(missing.isEmpty(), "faltavam " + missing.size() + " blocos: " + missing.stream().limit(3).toList());
            StructureSite.release(plane, start);
        });
    }

    private static ServerPlayer player(MinecraftServer server) { return server.getPlayerList().getPlayers().getFirst(); }

    /** O que {@code /locate} faria: a primeira busca, sem nada gerado, e a estrutura tem de estar mesmo lá. */
    private Map<String, BlockPos> locate() {
        var found = new LinkedHashMap<String, BlockPos>();
        for (String name : VIEWS.keySet()) world.getServer().runOnServer(server -> {
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            long start = System.nanoTime();
            var nearest = plane.getChunkSource().getGenerator().findNearestMapStructure(plane, HolderSet.direct(StructureSite.structure(plane, name)), new BlockPos(0, 100, 0), 100, false);
            long ms = (System.nanoTime() - start) / 1_000_000;
            check(nearest != null, "/locate não acha " + name);
            BlockPos at = nearest.getFirst();
            System.out.println("ESTRUTURA " + name + " a " + (int) Math.hypot(at.getX(), at.getZ()) + " blocos, busca de " + ms + " ms");
            check(ms < 5000, name + " levou " + ms + " ms");
            var chunk = plane.getChunk(at.getX() >> 4, at.getZ() >> 4);
            var real = chunk.getStartForStructure(StructureSite.structure(plane, name).value());
            check(real != null && real.getBoundingBox().inflatedBy(24).isInside(at.atY(real.getBoundingBox().minY())), name + " não está em " + at);
            found.put(name, real.getBoundingBox().getCenter().atY(name.equals("broken_dial") ? 100 : real.getBoundingBox().minY()));
        });
        return found;
    }

    private void views(Map<String, BlockPos> found) {
        String only = System.getenv("SO_ESTRUTURA");
        for (var entry : VIEWS.entrySet()) {
            if (only != null && !only.contains(entry.getKey())) continue;
            BlockPos at = found.get(entry.getKey());
            int far = entry.getValue()[0], up = entry.getValue()[1];
            world.getServer().runOnServer(server -> {
                player(server).setGameMode(GameType.SPECTATOR);
                player(server).teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), at.getX(), at.getY() + 30, at.getZ(), java.util.Set.of(), 0, 90, true);
            });
            client.waitTicks(20);
            world.getConnection().waitForChunksRender();
            photo(entry.getKey(), "estrutura_", at, far, up);
            if (entry.getKey().equals("forgotten_observatory")) { // a frente, com as duas metades
                var door = world.getServer().computeOnServer(server -> BlockPos.betweenClosedStream(at.offset(-12, -12, -12), at.offset(12, 12, 12)).filter(pos -> server.getLevel(Somnium.INSOMNIA_PLANE).getBlockState(pos).is(Blocks.SOUL_LANTERN)).findFirst().orElseThrow().immutable());
                photo(entry.getKey(), "frente_", at, 20, 7, Math.atan2(door.getZ() - at.getZ(), door.getX() - at.getX()));
            }
            // Estes três têm de se ler de longe, com a névoa do bioma.
            if (List.of("paralysis_crypt", "hanging_windmill", "forgotten_observatory").contains(entry.getKey())) photo(entry.getKey(), "longe_", at, 60, 14);
            if (entry.getKey().equals("paralysis_crypt")) photo(entry.getKey(), "longe_boca_", at, 21, 6, Math.PI / 2);
            if (!INSIDE.contains(entry.getKey())) continue;
            world.getServer().runOnServer(server -> player(server).teleportTo(server.getLevel(Somnium.INSOMNIA_PLANE), at.getX() + 3.2, at.getY() + 2.2, at.getZ() + 3.2, java.util.Set.of(), 135, 15, true));
            client.waitTicks(40);
            client.takeScreenshot("dentro_" + entry.getKey());
        }
    }

    private void photo(String name, String prefix, BlockPos at, int far, int up) { photo(name, prefix, at, far, up, Double.NaN); }

    private void photo(String name, String prefix, BlockPos at, int far, int up, double from) {
        double pitch = Math.toDegrees(Math.atan2(up - far * 0.25, far));
        world.getServer().runOnServer(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            p.setGameMode(GameType.SPECTATOR);
            // O Moinho e o Rosto da Cripta se veem de frente; o resto, de quina.
            ServerLevel plane = server.getLevel(Somnium.INSOMNIA_PLANE);
            var sails = plane.getEntitiesOfClass(WindmillSails.class, new AABB(at).inflate(12, 24, 12));
            double angle = !Double.isNaN(from) ? from : name.equals("paralysis_crypt") ? Math.PI / 2 - 0.3 : sails.isEmpty() ? Math.PI / 4 : Math.atan2(sails.getFirst().getZ() - at.getZ() - 0.5, sails.getFirst().getX() - at.getX() - 0.5) + 0.35;
            p.teleportTo(plane, at.getX() + 0.5 + Math.cos(angle) * far, at.getY() + up, at.getZ() + 0.5 + Math.sin(angle) * far, java.util.Set.of(), (float) Math.toDegrees(angle) + 90, (float) pitch, true);
        });
        client.waitTicks(20);
        world.getConnection().waitForChunksRender();
        client.waitTicks(40);
        client.takeScreenshot(prefix + name);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
