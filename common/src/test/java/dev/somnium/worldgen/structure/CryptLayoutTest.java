package dev.somnium.worldgen.structure;

import static dev.somnium.worldgen.structure.CryptLayout.SIZE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

import org.junit.jupiter.api.Test;

import dev.somnium.worldgen.structure.CryptLayout.Spot;

class CryptLayoutTest {
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static void everySeed(BiConsumer<Long, CryptLayout> check) {
        for (long seed = 0; seed < 2000; seed++) check.accept(seed, CryptLayout.generate(seed * 7_919 - 5_000));
    }

    private static Set<Spot> flood(CryptLayout crypt, Spot from) {
        var seen = new HashSet<Spot>(Set.of(from));
        var queue = new ArrayDeque<Spot>(seen);
        while (!queue.isEmpty()) {
            Spot at = queue.poll();
            for (int[] side : SIDES) {
                Spot to = new Spot(at.x() + side[0], at.z() + side[1]);
                if (!crypt.isWall(to.x(), to.z()) && seen.add(to)) queue.add(to);
            }
        }
        return seen;
    }

    private static int free(CryptLayout crypt) {
        int free = 0;
        for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) if (!crypt.isWall(x, z)) free++;
        return free;
    }

    @Test
    void alcancavel() {
        everySeed((seed, crypt) -> {
            assertEquals(free(crypt), flood(crypt, crypt.entrance()).size(), "seed " + seed);
            for (int i = 0; i < SIZE; i++) assertTrue(crypt.isWall(i, 0) && crypt.isWall(0, i) && crypt.isWall(i, SIZE - 1) && crypt.isWall(SIZE - 1, i), "borda aberta, seed " + seed);
        });
    }

    @Test
    void salas() {
        everySeed((seed, crypt) -> {
            assertEquals(4, crypt.rooms().size());
            var quadrants = new HashSet<Integer>();
            for (var room : crypt.rooms()) {
                quadrants.add((room.x() < SIZE / 2 ? 0 : 1) + (room.z() < SIZE / 2 ? 0 : 2));
                int open = 0;
                for (int i = -1; i <= 5; i++) for (int j = -1; j <= 5; j++) {
                    boolean edge = i == -1 || j == -1 || i == 5 || j == 5;
                    if (!edge) assertTrue(!crypt.isWall(room.x() + i, room.z() + j), "parede na sala, seed " + seed);
                    else if (!crypt.isWall(room.x() + i, room.z() + j)) open++;
                }
                // Uma porta só, de 2 de largura.
                assertEquals(2, open, "seed " + seed);
            }
            assertEquals(4, quadrants.size(), "seed " + seed);
        });
    }

    /** Fora das salas, todo lugar cabe num quadrado livre de 2×2, e nenhum quadrado de 3×3 é livre. */
    @Test
    void corredores() {
        everySeed((seed, crypt) -> {
            for (int x = 1; x < SIZE - 2; x++) for (int z = 1; z < SIZE - 2; z++) {
                boolean open = true;
                for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) open &= !crypt.isWall(x + i, z + j);
                int px = x, pz = z;
                if (open) assertTrue(crypt.rooms().stream().anyMatch(r -> px >= r.x() && px <= r.x() + 2 && pz >= r.z() && pz <= r.z() + 2), "largo demais em " + x + ", " + z + ", seed " + seed);
                if (crypt.isWall(x, z)) continue;
                boolean fits = false;
                for (int i = -1; i <= 0; i++) for (int j = -1; j <= 0; j++)
                    fits |= !crypt.isWall(x + i, z + j) && !crypt.isWall(x + i + 1, z + j) && !crypt.isWall(x + i, z + j + 1) && !crypt.isWall(x + i + 1, z + j + 1);
                assertTrue(fits, "estreito em " + x + ", " + z + ", seed " + seed);
            }
        });
    }

    @Test
    void quantidades() {
        everySeed((seed, crypt) -> {
            assertTrue(crypt.sentinels().size() >= 4 && crypt.sentinels().size() <= 6);
            assertTrue(crypt.crawlers().size() >= 3 && crypt.crawlers().size() <= 5);
            var all = new HashSet<Spot>(crypt.sentinels());
            all.addAll(crypt.crawlers());
            assertEquals(crypt.sentinels().size() + crypt.crawlers().size(), all.size(), "dois no mesmo lugar");
            for (Spot mob : all) {
                assertTrue(Math.hypot(mob.x() - crypt.entrance().x(), mob.z() - crypt.entrance().z()) >= 8, "perto da entrada, seed " + seed);
                assertTrue(!crypt.isWall(mob.x(), mob.z()) && !crypt.isWall(mob.x() + 1, mob.z() + 1));
            }
            assertTrue(crypt.mist().size() >= 8, "só " + crypt.mist().size() + " de névoa, seed " + seed);
            for (Spot mist : crypt.mist()) assertTrue(!crypt.isWall(mist.x(), mist.z()));
        });
    }

    @Test
    void repete() {
        everySeed((seed, crypt) -> {
            var again = CryptLayout.generate(seed * 7_919 - 5_000);
            assertEquals(crypt.rooms(), again.rooms());
            assertEquals(crypt.mist(), again.mist());
            assertEquals(crypt.sentinels(), again.sentinels());
            for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) assertEquals(crypt.isWall(x, z), again.isWall(x, z));
        });
    }
}
