"""Gera os três modelos da Torre da Alvorada. Rodar da raiz do projeto: python docs/ferramentas/torre.py
Planta de 47x47 com o eixo da torre na coluna 23 e a porta ao sul. Aqui x e z contam do eixo, e y do piso do térreo."""
import math

from estruturas import Model

HALF = 23
PIT, BRIDGE, CLOCKS, ARENA = 12, 20, 38, 50  # o bloco do piso de cada andar
CUTS = (0, 14, 38, 76)  # onde a torre se parte em três modelos
BASE_R, SHAFT_R, CLOCK_R, ARENA_R = 13, 10, 11.5, 13.4
STAIR_IN, STAIR_OUT = 6.4, 8.6  # a rampa em caracol, por dentro da parede do poço
PIVOT = 36  # onde o pêndulo se pendura
TURRET = -15  # o eixo do torreão, ao norte
WALL, PILLAR, DARK, TRIM, ROOF, LIGHT, BRASS = 'mc:white_terracotta', 'mc:smooth_quartz', 'mc:pink_terracotta', 'mc:cut_sandstone', 'mc:light_blue_terracotta', 'mc:ochre_froglight', 'mc:waxed_cut_copper'
STEP = 'mc:smooth_quartz_slab'


class Tower(Model):
    def __init__(self): super().__init__(47, CUTS[-1], 47)

    def put(self, x, y, z, block): self.set(x + HALF, y, z + HALF, block)

    def at(self, x, y, z): return self.get(x + HALF, y, z + HALF)

    def box(self, x0, y0, z0, x1, y1, z1, block): self.fill(x0 + HALF, y0, z0 + HALF, x1 + HALF, y1, z1 + HALF, block)

    def ring(self, y, r, block, hole=-1.0):
        for x in range(-HALF, HALF + 1):
            for z in range(-HALF, HALF + 1):
                d = math.hypot(x, z)
                if hole < d <= r + .3: self.put(x, y, z, block(x, z) if callable(block) else block)

    def cut(self, name, y0, y1):
        part = Model(47, y1 - y0, 47)
        for (x, y, z), block in self.blocks.items():
            if y0 <= y < y1: part.set(x, y - y0, z, block)
        part.entities = [((x, y - y0, z), nbt) for (x, y, z), nbt in self.entities if y0 <= y < y1]
        part.save('dawn_tower/' + name)


def angle(x, z): return math.degrees(math.atan2(z, x)) % 360


def ramp(x, z):
    """As alturas (do bloco do piso, em meios blocos) por onde a rampa passa nesta coluna: volta e um quarto até a ponte, outra tanto até a Casa de máquinas."""
    a, found = angle(x, z), []
    for start, low, high in ((0, 0, BRIDGE), (270, BRIDGE, CLOCKS)):
        for turn in (a, a + 360, a + 720):
            t = (turn - start) / 450
            if 0 <= t <= 1: found.append(round(2 * (low + t * (high - low))) / 2)
    return found


def wall(t, y0, y1, r, block, windows=True):
    for y in range(y0, y1):
        def of(x, z):
            a = angle(x, z) % 45
            if a < 7 or a > 38: return PILLAR
            return LIGHT if windows and (y - y0) % 8 in (3, 4, 5) and 18 < a < 27 else block
        t.ring(y, r, of, r - 1.7)


def dial(t, y, r, side, off):
    for a in range(-r, r + 1):
        for u in range(-r, r + 1):
            h = math.hypot(a, u)
            if h > r + .3: continue
            block = BRASS if h > r - .7 else PILLAR
            if block == PILLAR and ((a == 0 and 0 <= u < r - 1) or (u == 0 and 0 <= a < r - 2)): block = 'mc:black_concrete'
            elif block == PILLAR and (abs(a), abs(u)) in ((0, r - 1), (r - 1, 0)): block = DARK
            t.put(*{'south': (a, y + u, off), 'north': (-a, y + u, -off), 'east': (off, y + u, -a), 'west': (-off, y + u, a)}[side], block)


def bell(t, y, r, x):
    for i, k in enumerate((1, 1, .85, .75, .7, .55, .3)):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                d = math.hypot(dx, dz)
                if d <= r * k + .3 and (i > 5 or d > r * k - 1): t.put(x + dx, y + i, dz, BRASS)
    t.put(x, y - 1, 0, 'mc:black_concrete')


def shell(t):
    """Paredes, pisos e telhados."""
    t.ring(0, 15, TRIM); t.ring(0, 11.5, 'mc:smooth_sandstone')
    for y in range(1, PIT): t.ring(y, 12, 'air')
    wall(t, 1, 11, BASE_R, WALL)
    t.ring(11, 14, PILLAR, STAIR_OUT)
    for i, r in enumerate((13, 12, 11)): t.ring(PIT + i, r, ROOF, SHAFT_R)
    for y in range(PIT, CLOCKS): t.ring(y, STAIR_OUT, 'air')
    wall(t, PIT, CLOCKS, SHAFT_R, WALL)
    t.ring(PIT, STAIR_IN, 'dense_cloud')
    # A vidraça do pêndulo.
    for x in range(-4, 5):
        for y in range(16, 37):
            zs = [z for z in range(6, 12) if STAIR_OUT < math.hypot(x, z) <= SHAFT_R + .3]
            for z in zs: t.put(x, y, z, PILLAR if abs(x) == 4 or y == 36 else 'mc:pink_stained_glass' if z == max(zs) else 'air')
    t.ring(CLOCKS, 12.4, PILLAR)
    for y in range(CLOCKS + 1, ARENA - 1): t.ring(y, 10, 'air')
    wall(t, CLOCKS + 1, ARENA - 1, CLOCK_R, DARK, windows=False)
    t.ring(ARENA - 1, 12.4, BRASS)
    for side in ('south', 'east', 'west'): dial(t, 44, 4, side, 12)


def arena(t):
    """O piso é um mostrador: aro, doze horas e o miolo."""
    def floor(x, z):
        d = math.hypot(x, z)
        if d > 11.6: return PILLAR
        if d > 10.7: return BRASS
        hour = (angle(x, z) + 15) % 30 - 15
        return DARK if d > 8 and abs(math.sin(math.radians(hour)) * d) < .8 else 'mc:smooth_sandstone'
    t.ring(ARENA, ARENA_R, floor)
    t.put(0, ARENA, 0, 'dawn_hub[facing=south]')
    for y in range(ARENA + 1, ARENA + 6): t.ring(y, 12.4, 'air')
    t.ring(ARENA + 1, ARENA_R, DARK, 12.4); t.ring(ARENA + 2, ARENA_R, STEP + '[type=bottom]', 12.4)
    for s in (-1, 1): t.box(s * 13, ARENA + 1, -1, s * 13, 66, 0, PILLAR)
    for x in range(-13, 14):
        h = 67 + round(math.sqrt(170 - x * x) * .35)
        t.put(x, h, -1, PILLAR); t.put(x, h, 0, PILLAR); t.put(x, h + 1, 0, ROOF)
        if abs(x) > 10: t.box(x, 67, -1, x, h, 0, PILLAR)
    for x in (-5, 5):
        bell(t, 62, 4, x)
        top = 67 + round(math.sqrt(170 - x * x) * .35)
        t.box(x, 69, 0, x, top - 1, 0, 'mc:iron_chain[axis=y]')


def climb(t):
    """A rampa, a ponte sob o pêndulo e os vãos por onde ela passa."""
    for x in range(-9, 10):
        for z in range(-9, 10):
            d = math.hypot(x, z)
            if STAIR_IN < d <= STAIR_OUT:
                for h in ramp(x, z):
                    y = math.floor(h)
                    if y >= CLOCKS - 4: t.put(x, CLOCKS, z, 'air')
                    if h == 0: continue
                    if h > y: t.put(x, y + 1, z, STEP + '[type=bottom]')
                    t.put(x, y, z, PILLAR)
    for x in range(-9, 10):  # o corrimão da parte de baixo, onde ainda não há nuvem para aparar
        for z in range(-9, 10):
            if STAIR_IN - 1 < math.hypot(x, z) <= STAIR_IN:
                h = min(ramp(x, z))
                if 1 <= h < PIT - 1: t.put(x, math.ceil(h), z, PILLAR); t.put(x, math.ceil(h) + 1, z, 'dream_fence')
    t.box(-1, BRIDGE, -8, 1, BRIDGE, 8, PILLAR)
    for z in range(-5, 6): t.put(-1, BRIDGE, z, TRIM); t.put(1, BRIDGE, z, TRIM)
    for x in range(-7, 8):  # a beira do vão, na Casa de máquinas
        for z in range(-7, 8):
            if STAIR_IN - 1 < math.hypot(x, z) <= STAIR_IN and any(CLOCKS - 4 <= h < CLOCKS - .5 for h in ramp(x, z)): t.put(x, CLOCKS + 1, z, 'dream_fence')


ROUND = [(0, 2), (-1, 2), (-2, 2), (-2, 1), (-2, 0), (-2, -1), (-2, -2), (-1, -2), (0, -2), (1, -2), (2, -2), (2, -1), (2, 0), (2, 1), (2, 2), (1, 2)]
WAY = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}


def turret(t):
    """A coluna de ar no miolo e, em volta dele, o último lance da escada."""
    for y in range(0, 57):
        for x in range(-3, 4):
            for z in range(-3, 4):
                edge = max(abs(x), abs(z)) == 3
                block = 'dense_cloud' if y == 0 and not edge else 'air' if not edge else PILLAR if abs(x) == abs(z) or y in (11, CLOCKS, ARENA - 1, 56) else LIGHT if y % 8 == 5 and 0 in (x, z) and y < ARENA else WALL
                t.put(x, y, TURRET + z, block)
    for i in range(6): t.box(-4 + i, 57 + i * 2, TURRET - 4 + i, 4 - i, 58 + i * 2, TURRET + 4 - i, ROOF) if i < 4 else t.box(0, 57 + i * 2, TURRET, 0, 58 + i * 2, TURRET, BRASS)
    dial(t, 44, 3, 'north', 19)
    for x, z in ROUND: t.put(x, CLOCKS, TURRET + z, PILLAR)
    for i in range(1, 13):
        (x, z), (px, pz) = ROUND[i], ROUND[i - 1]
        t.put(x, CLOCKS + i, TURRET + z, f'mc:smooth_quartz_stairs[facing={WAY[x - px, z - pz]}]')
        if i > 1: t.put(x, CLOCKS + i - 1, TURRET + z, PILLAR)
    for x, z in (*ROUND[13:], ROUND[0]): t.put(x, ARENA, TURRET + z, PILLAR)
    for y0, y1, z0, z1 in ((1, 3, -14, -11), (CLOCKS + 1, CLOCKS + 3, -12, -10), (ARENA + 1, ARENA + 3, -12, -12)): t.box(-1, y0, z0, 1, y1, z1, 'air')


def openings(t):
    t.box(-1, 1, 11, 1, 4, 13, 'air')
    for z in range(14, HALF + 1): t.box(-1, 0, z, 1, 0, z, TRIM)
    # A sacada do atalho, ao leste, logo depois da ponte.
    for x in range(10, 15):
        for z in range(-3, 4):
            if math.hypot(x, z) > SHAFT_R:
                t.put(x, 23, z, PILLAR)
                if x == 14 or abs(z) == 3: t.put(x, 24, z, 'dream_fence')
    t.box(8, 24, -1, 11, 26, 1, 'air')


def tower():
    t = Tower()
    shell(t); climb(t); arena(t); turret(t); openings(t)
    for i, part in enumerate(('head', 'foot')): t.put(-10, 1, -2 + i, f'nightmare_bed[facing=north,part={part}]')
    t.entity(HALF, PIVOT, HALF, 'tower_pendulum')
    return t


if __name__ == '__main__':
    t = tower()
    for name, y0, y1 in zip(('lower', 'middle', 'upper'), CUTS, CUTS[1:]): t.cut(name, y0, y1)
