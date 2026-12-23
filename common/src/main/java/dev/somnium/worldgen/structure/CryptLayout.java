package dev.somnium.worldgen.structure;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * O labirinto da Cripta, sem nada do jogo. 13×13 células de 2 blocos separadas por 1 de parede.
 * É uma árvore com alguns atalhos: todo lugar se alcança. As salas são folhas, com uma porta só.
 */
public final class CryptLayout {
    public static final int CELLS = 13, SIZE = CELLS * 3 + 1;
    private static final int MIDDLE = CELLS / 2, FREE_OF_MOBS = 8;
    private static final double SHORTCUTS = 0.1;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public record Spot(int x, int z) {}

    /** O canto de menor x e z do espaço de 5×5, e a direção em que fica a porta. */
    public record Room(int x, int z, int doorX, int doorZ) {}

    private final boolean[][] open = new boolean[SIZE][SIZE];
    private final int[][] room = new int[CELLS][CELLS];
    private final List<Room> rooms = new ArrayList<>();
    private final List<Spot> mist = new ArrayList<>(), sentinels = new ArrayList<>(), crawlers = new ArrayList<>();

    private CryptLayout() {}

    public static CryptLayout generate(long seed) {
        var random = new Random(seed);
        var layout = new CryptLayout();
        // Raro: as salas podem cercar um pedaço. Sorteia de novo com o mesmo gerador, e o resultado continua fixo.
        while (!layout.carve(random)) layout = new CryptLayout();
        return layout;
    }

    public boolean isWall(int x, int z) { return x < 0 || z < 0 || x >= SIZE || z >= SIZE || !open[x][z]; }

    /** O pé da escada. Ela sobe para z maior, por três blocos. */
    public Spot entrance() { return corner(MIDDLE, MIDDLE); }

    public List<Room> rooms() { return rooms; }

    public List<Spot> mist() { return mist; }

    /** O canto de menor x e z da célula onde o mob nasce. */
    public List<Spot> sentinels() { return sentinels; }

    public List<Spot> crawlers() { return crawlers; }

    private static Spot corner(int cellX, int cellZ) { return new Spot(cellX * 3 + 1, cellZ * 3 + 1); }

    private boolean carve(Random random) {
        var spots = new ArrayList<Spot>();
        for (int i = 0; i < 4; i++) {
            int x = random.nextInt(MIDDLE - 1) + (i % 2) * (MIDDLE + 1), z = random.nextInt(MIDDLE - 1) + (i / 2) * (MIDDLE + 1);
            spots.add(new Spot(x, z));
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) room[x + dx][z + dz] = i + 1;
        }
        // A célula ao sul da entrada é a escada: ninguém passa por ela.
        room[MIDDLE][MIDDLE + 1] = -1;
        for (int z = 0; z < 2 * 3 - 1; z++) for (int x = 0; x < 2; x++) open[entrance().x() + x][entrance().z() + z] = true;

        var depth = new int[CELLS][CELLS];
        var path = new ArrayDeque<Spot>();
        var sinceMist = new int[CELLS][CELLS];
        path.push(new Spot(MIDDLE, MIDDLE));
        depth[MIDDLE][MIDDLE] = 1;
        int seen = 1;
        while (!path.isEmpty()) {
            Spot at = path.peek();
            var next = new ArrayList<Spot>();
            for (int[] side : SIDES) {
                Spot to = new Spot(at.x + side[0], at.z + side[1]);
                if (corridor(to) && depth[to.x][to.z] == 0) next.add(to);
            }
            if (next.isEmpty()) { path.pop(); continue; }
            Spot to = next.get(random.nextInt(next.size()));
            depth[to.x][to.z] = depth[at.x][at.z] + 1;
            seen++;
            join(at, to);
            int since = sinceMist[at.x][at.z] + 1;
            if (since >= 5 + random.nextInt(4)) {
                for (Spot gap : gap(at, to)) mist.add(gap);
                since = 0;
            }
            sinceMist[to.x][to.z] = since;
            path.push(to);
        }
        if (seen != CELLS * CELLS - 4 * 4 - 1) return false;

        for (int i = 0; i < 4; i++) {
            Spot at = spots.get(i);
            var doors = new ArrayList<Spot[]>();
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) for (int[] side : SIDES) {
                Spot inside = new Spot(at.x + dx, at.z + dz), outside = new Spot(inside.x + side[0], inside.z + side[1]);
                if (corridor(outside)) doors.add(new Spot[] {inside, outside});
            }
            Spot[] door = doors.get(random.nextInt(doors.size()));
            Spot from = corner(at.x, at.z);
            for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) open[from.x + x][from.z + z] = true;
            join(door[0], door[1]);
            rooms.add(new Room(from.x, from.z, door[1].x - door[0].x, door[1].z - door[0].z));
        }

        var cells = new ArrayList<Spot>();
        for (int x = 0; x < CELLS; x++) for (int z = 0; z < CELLS; z++) {
            Spot at = new Spot(x, z), spot = corner(x, z);
            if (!corridor(at)) continue;
            for (Spot to : new Spot[] {new Spot(x + 1, z), new Spot(x, z + 1)}) if (corridor(to) && random.nextDouble() < SHORTCUTS) join(at, to);
            if (Math.hypot(spot.x - entrance().x, spot.z - entrance().z) >= FREE_OF_MOBS) cells.add(spot);
        }
        Collections.shuffle(cells, random);
        int first = 4 + random.nextInt(3), second = 3 + random.nextInt(3);
        sentinels.addAll(cells.subList(0, first));
        crawlers.addAll(cells.subList(first, first + second));
        return true;
    }

    private boolean corridor(Spot cell) { return cell.x >= 0 && cell.z >= 0 && cell.x < CELLS && cell.z < CELLS && room[cell.x][cell.z] == 0; }

    private void join(Spot a, Spot b) {
        for (Spot cell : new Spot[] {a, b}) for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) open[cell.x * 3 + 1 + x][cell.z * 3 + 1 + z] = true;
        for (Spot gap : gap(a, b)) open[gap.x][gap.z] = true;
    }

    /** Os dois blocos de parede entre duas células vizinhas. */
    private static Spot[] gap(Spot a, Spot b) {
        int x = Math.max(a.x, b.x) * 3, z = Math.max(a.z, b.z) * 3;
        return a.x != b.x ? new Spot[] {new Spot(x, z + 1), new Spot(x, z + 2)} : new Spot[] {new Spot(x + 1, z), new Spot(x + 2, z)};
    }
}
