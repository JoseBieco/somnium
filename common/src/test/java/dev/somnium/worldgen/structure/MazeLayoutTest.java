package dev.somnium.worldgen.structure;

import java.util.ArrayDeque;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MazeLayoutTest {
    private static boolean[][] reached(MazeLayout maze) {
        var seen = new boolean[MazeLayout.SIZE][MazeLayout.SIZE];
        var queue = new ArrayDeque<int[]>();
        seen[MazeLayout.ENTRANCE][MazeLayout.SIZE - 1] = true;
        queue.add(new int[] {MazeLayout.ENTRANCE, MazeLayout.SIZE - 1});
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = at[0] + side[0], z = at[1] + side[1];
                if (maze.isWall(x, z) || seen[x][z]) continue;
                seen[x][z] = true;
                queue.add(new int[] {x, z});
            }
        }
        return seen;
    }

    private static String drawing(MazeLayout maze) {
        var text = new StringBuilder();
        for (int z = 0; z < MazeLayout.SIZE; z++) for (int x = 0; x < MazeLayout.SIZE; x++) text.append(maze.isWall(x, z) ? '#' : ' ');
        return text.toString();
    }

    @Test
    void sempreSeChegaAoCentroEATodaCelula() {
        for (long seed = 0; seed < 1000; seed++) {
            var maze = MazeLayout.generate(seed);
            var seen = reached(maze);
            assertTrue(seen[MazeLayout.CENTER][MazeLayout.CENTER], "centro fechado na semente " + seed);
            for (int x = 1; x < MazeLayout.SIZE; x += 2) for (int z = 1; z < MazeLayout.SIZE; z += 2) assertTrue(seen[x][z], x + ", " + z + " isolado na semente " + seed);
        }
    }

    @Test
    void soUmaAberturaNaBorda() {
        for (long seed = 0; seed < 1000; seed++) {
            var maze = MazeLayout.generate(seed);
            int gaps = 0, last = MazeLayout.SIZE - 1;
            for (int i = 0; i <= last; i++) for (int[] at : new int[][] {{i, 0}, {i, last}, {0, i}, {last, i}}) if (!maze.isWall(at[0], at[1])) gaps++;
            assertEquals(1, gaps);
            assertFalse(maze.isWall(MazeLayout.ENTRANCE, last));
        }
    }

    @Test
    void fixoPelaSementeEVariado() {
        var all = new HashSet<String>();
        for (long seed = 0; seed < 1000; seed++) {
            String drawing = drawing(MazeLayout.generate(seed));
            assertEquals(drawing, drawing(MazeLayout.generate(seed)));
            all.add(drawing);
        }
        assertTrue(all.size() > 900, "só " + all.size() + " desenhos");
    }
}
