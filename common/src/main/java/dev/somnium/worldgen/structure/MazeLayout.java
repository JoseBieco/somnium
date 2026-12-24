package dev.somnium.worldgen.structure;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;

/** O desenho do Labirinto de Lavanda, sem nada do jogo. Corredores e paredes de 1 bloco: uma árvore, então toda célula se alcança. */
public final class MazeLayout {
    public static final int SIZE = 25, CENTER = SIZE / 2, ENTRANCE = 1;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final boolean[][] open = new boolean[SIZE][SIZE];

    private MazeLayout() {}

    public static MazeLayout generate(long seed) {
        var layout = new MazeLayout();
        layout.carve(new Random(seed));
        // A praça do baú, e a porta no lado sul.
        for (int x = CENTER - 1; x <= CENTER + 1; x++) for (int z = CENTER - 1; z <= CENTER + 1; z++) layout.open[x][z] = true;
        layout.open[ENTRANCE][SIZE - 1] = true;
        return layout;
    }

    public boolean isWall(int x, int z) { return x < 0 || z < 0 || x >= SIZE || z >= SIZE || !open[x][z]; }

    /** As células ficam nas coordenadas ímpares; entre duas vizinhas há um bloco de parede, que se abre ao passar. */
    private void carve(Random random) {
        var path = new ArrayDeque<int[]>();
        path.push(new int[] {ENTRANCE, SIZE - 2});
        open[ENTRANCE][SIZE - 2] = true;
        while (!path.isEmpty()) {
            int[] at = path.peek();
            var next = new ArrayList<int[]>();
            for (int[] side : SIDES) {
                int x = at[0] + side[0] * 2, z = at[1] + side[1] * 2;
                if (x > 0 && z > 0 && x < SIZE && z < SIZE && !open[x][z]) next.add(side);
            }
            if (next.isEmpty()) {
                path.pop();
                continue;
            }
            int[] side = next.get(random.nextInt(next.size()));
            open[at[0] + side[0]][at[1] + side[1]] = true;
            int[] to = {at[0] + side[0] * 2, at[1] + side[1] * 2};
            open[to[0]][to[1]] = true;
            path.push(to);
        }
    }
}
