"""Gera os três modelos da Torre da Alvorada. Rodar da raiz do projeto: python docs/ferramentas/torre.py
Planta de 47x47 com o eixo da torre na coluna 23 e a porta ao sul. Aqui x e z contam do eixo, e y do piso do térreo."""
import math
import random

from estruturas import Model, Single

HALF = 23
PIT, BRIDGE, CLOCKS, ARENA = 12, 20, 38, 50  # o bloco do piso de cada andar
CUTS = (0, 14, 38, 76)  # onde a torre se parte em três modelos
BASE_R, SHAFT_R, CLOCK_R, ARENA_R = 13, 10, 11.5, 13.4
STAIR_IN, STAIR_OUT = 6.4, 8.6  # a rampa em caracol, por dentro da parede do poço
PIVOT = 36  # onde o pêndulo se pendura
TURRET = -15  # o eixo do torreão, ao norte
WALL, PILLAR, DARK, TRIM, ROOF, LIGHT, BRASS = 'dawn_bricks', 'enamel_block', 'mc:pink_terracotta', 'brass_trim', 'mc:light_blue_terracotta', 'brass_lamp', 'brass_block'
RIB, GLASS, CHISEL = 'dawn_pillar[axis=y]', 'dawn_glass', 'chiseled_dawn_bricks'
STEP = 'dawn_brick_slab'


class Tower(Model):
    def __init__(self): super().__init__(47, CUTS[-1], 47)

    def put(self, x, y, z, block): self.set(x + HALF, y, z + HALF, block)

    def clock(self, x, y, z, facing, stopped, span=0, part=0):
        """Parado em {stopped} minutos até o Despertador acordar."""
        self.set(x + HALF, y, z + HALF, f'clock_face[facing={facing},part={part}]', {'id': 'somnium_insomnia_plane:clock', 'stopped': stopped, **({'span': Single(span)} if span else {})})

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
            if y0 <= y < y1: part.set(x, y - y0, z, block, self.nbt.get((x, y, z)))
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
            if a < 7 or a > 38: return RIB
            if windows and (y - y0) % 8 in (3, 4, 5) and 18 < a < 27: return LIGHT if (y - y0) % 8 == 4 else GLASS
            return CHISEL if windows and (y - y0) % 8 in (2, 6) and 18 < a < 27 else block
        t.ring(y, r, of, r - 1.7)


def dial(t, y, r, side, off, stopped=0):
    """Mostrador de fora: a borda e o fundo são blocos; os ponteiros, do Mostrador do meio, no tamanho do conjunto."""
    for a in range(-r, r + 1):
        for u in range(-r, r + 1):
            h = math.hypot(a, u)
            if h > r + .3: continue
            block = TRIM if h > r - .7 else PILLAR
            if block == PILLAR and (abs(a), abs(u)) in ((0, r - 1), (r - 1, 0)): block = DARK
            where = {'south': (a, y + u, off), 'north': (-a, y + u, -off), 'east': (off, y + u, -a), 'west': (-off, y + u, a)}[side]
            if a == u == 0: t.clock(*where, side, stopped, 2 * r + 1, 5)
            else: t.put(*where, block)


def bell(t, y, r, x):
    for i, k in enumerate((1, 1, .85, .75, .7, .55, .3)):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                d = math.hypot(dx, dz)
                if d <= r * k + .3 and (i > 5 or d > r * k - 1): t.put(x + dx, y + i, dz, BRASS)
    t.put(x, y - 1, 0, 'mc:black_concrete')


def shell(t):
    """Paredes, pisos e telhados."""
    t.ring(0, 15, TRIM); t.ring(0, 11.5, lambda x, z: BRASS if 5 < math.hypot(x, z) <= 6 else CHISEL if math.hypot(x, z) <= 1.5 else PILLAR if (x + z) % 2 else WALL)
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
            for z in zs: t.put(x, y, z, RIB if abs(x) == 4 else TRIM if y == 36 else (BRASS if x == 0 or y % 7 == 1 else GLASS) if z == max(zs) else 'air')
    t.ring(CLOCKS, 12.4, PILLAR)
    for y in range(CLOCKS + 1, ARENA - 1): t.ring(y, 10, 'air')
    wall(t, CLOCKS + 1, ARENA - 1, CLOCK_R, DARK, windows=False)
    t.ring(ARENA - 1, 12.4, TRIM)
    for side, stopped in (('south', 130), ('east', 465), ('west', 610)): dial(t, 44, 4, side, 12, stopped)


def arena(t):
    """O piso é um mostrador: aro, doze horas e o miolo."""
    def floor(x, z):
        d = math.hypot(x, z)
        if d > 11.6: return PILLAR
        if d > 10.7: return BRASS
        hour = (angle(x, z) + 15) % 30 - 15
        return DARK if d > 8 and abs(math.sin(math.radians(hour)) * d) < .8 else CHISEL if d < 2 else 'mc:smooth_sandstone'
    t.ring(ARENA, ARENA_R, floor)
    t.put(0, ARENA, 0, 'dawn_hub[facing=south]')
    for y in range(ARENA + 1, ARENA + 6): t.ring(y, 12.4, 'air')
    t.ring(ARENA + 1, ARENA_R, DARK, 12.4); t.ring(ARENA + 2, ARENA_R, STEP + '[type=bottom]', 12.4)
    for s in (-1, 1): t.box(s * 13, ARENA + 1, -1, s * 13, 66, 0, RIB)
    for x in range(-13, 14):
        h = 67 + round(math.sqrt(170 - x * x) * .35)
        t.put(x, h, -1, PILLAR); t.put(x, h, 0, PILLAR); t.put(x, h + 1, 0, ROOF)
        if abs(x) > 10: t.box(x, 67, -1, x, h, 0, PILLAR)
    for x in (-5, 5):
        bell(t, 62, 4, x)
        top = 67 + round(math.sqrt(170 - x * x) * .35)
        t.box(x, 69, 0, x, top - 1, 0, 'mc:iron_chain[axis=y]')


def chest(t):
    """O baú do prêmio, num nicho do parapeito, virado para o miolo."""
    t.put(0, ARENA, 14, PILLAR); t.put(0, ARENA + 1, 14, CHISEL); t.put(0, ARENA + 2, 14, STEP + '[type=bottom]')
    t.put(0, ARENA + 1, 13, 'dawn_chest[facing=north,open=false]'); t.put(0, ARENA + 2, 13, 'air')
    for x in (-1, 1): t.put(x, ARENA + 1, 13, TRIM); t.put(x, ARENA + 2, 13, LIGHT)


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
                    t.put(x, y, z, WALL)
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
                block = 'dense_cloud' if y == 0 and not edge else 'air' if not edge else RIB if abs(x) == abs(z) else TRIM if y in (11, CLOCKS, ARENA - 1, 56) else LIGHT if y % 8 == 5 and 0 in (x, z) and y < ARENA else WALL
                t.put(x, y, TURRET + z, block)
    for i in range(6): t.box(-4 + i, 57 + i * 2, TURRET - 4 + i, 4 - i, 58 + i * 2, TURRET + 4 - i, ROOF) if i < 4 else t.box(0, 57 + i * 2, TURRET, 0, 58 + i * 2, TURRET, BRASS)
    dial(t, 44, 3, 'north', 19, 305)
    for x, z in ROUND: t.put(x, CLOCKS, TURRET + z, PILLAR)
    for i in range(1, 13):
        (x, z), (px, pz) = ROUND[i], ROUND[i - 1]
        t.put(x, CLOCKS + i, TURRET + z, f'dawn_brick_stairs[facing={WAY[x - px, z - pz]}]')
        if i > 1: t.put(x, CLOCKS + i - 1, TURRET + z, PILLAR)
    for x, z in (*ROUND[13:], ROUND[0]): t.put(x, ARENA, TURRET + z, PILLAR)
    for y0, y1, z0, z1 in ((1, 3, -14, -11), (CLOCKS + 1, CLOCKS + 3, -12, -10), (ARENA + 1, ARENA + 3, -12, -12)): t.box(-1, y0, z0, 1, y1, z1, 'air')


def openings(t):
    t.box(-1, 1, 11, 1, 4, 13, 'air')
    for z in range(14, HALF + 1): t.box(-1, 0, z, 1, 0, z, WALL); t.put(0, 0, z, PILLAR)
    # A sacada do atalho, ao leste, logo depois da ponte.
    for x in range(10, 15):
        for z in range(-3, 4):
            if math.hypot(x, z) > SHAFT_R:
                t.put(x, 23, z, PILLAR)
                if abs(z) == 3 or x == 14 and abs(z) > 1: t.put(x, 24, z, 'dream_fence')  # o vão é por onde se sai da coluna de ar dos Allays
    t.box(8, 24, -1, 11, 26, 1, 'air')


def garden(t):
    """Lavanda em canteiros, o relógio de sol e os dois Allays que levam até a sacada."""
    rng = random.Random(41)
    for x in range(-22, 23):
        for z in range(-22, 23):
            d = math.hypot(x, z)
            if not 16.5 < d < 22 or abs(x) < 3 or abs(z) < 5 and x > 0 or z < -11 and abs(x) < 6 or math.hypot(x - 12, z - 15) < 4: continue
            bed = math.sin(angle(x, z) / 9) > -.2
            if bed and rng.random() < .55: t.put(x, 1, z, 'spectral_lavender' if rng.random() < .75 else 'dream_tall_grass')
    for z in (16, 20):
        for x in (-2, 2): t.put(x, 1, z, 'dawn_brick_wall[up=true]'); t.put(x, 2, z, LIGHT)
    for x in range(-2, 3):  # relógio de sol
        for z in range(-2, 3):
            if math.hypot(x, z) < 2.6: t.put(12 + x, 0, 15 + z, BRASS if math.hypot(x, z) > 1.9 else PILLAR)
    t.put(12, 1, 15, CHISEL); t.put(12, 2, 15, 'mc:lightning_rod[facing=up]')
    for z in (-1, 1): t.entity(HALF + 16, 2, HALF + z, 'cloud_allay')


INWARD = [(1, 0, 'west'), (-1, 0, 'east'), (0, 1, 'north'), (0, -1, 'south')]


def workshop(t):
    """Relojoaria: relógios de pé, cada um parado na sua hora, e o café da manhã posto para um."""
    for k, (a, tall, stopped) in enumerate(((20, 3, 95), (52, 2, 340), (128, 3, 512), (155, 2, 44), (232, 4, 655), (310, 3, 218), (338, 2, 471))):
        x, z = round(10.6 * math.cos(math.radians(a))), round(10.6 * math.sin(math.radians(a)))
        if ramp(x, z) and math.hypot(x, z) <= STAIR_OUT + 1: continue
        facing = max(INWARD, key=lambda w: w[0] * x + w[1] * z)[2]
        for y in range(1, tall): t.put(x, y, z, (RIB, 'stripped_dream_log[axis=y]')[k % 2])
        t.clock(x, tall, z, facing, stopped); t.put(x, tall + 1, z, (STEP, 'dream_slab')[k % 2] + '[type=bottom]')
    t.put(-4, 1, 4, 'dream_fence'); t.put(-4, 2, 4, 'dream_pressure_plate'); t.put(-3, 1, 4, 'dream_fence'); t.put(-3, 2, 4, 'mc:cake[bites=1]')
    t.put(-4, 1, 5, 'dream_stairs[facing=south]'); t.put(-5, 1, 4, 'dream_planks'); t.put(-5, 2, 4, 'mc:candle[candles=2,lit=true]')
    for x, z in ((-9, 4), (-8, 5)): t.put(x, 1, z, 'dream_planks'); t.put(x, 2, z, ('mc:flower_pot', 'mc:decorated_pot')[x == -8])
    t.chest(HALF - 9, 1, HALF + 1, 'dawn_tower_common', 'east'); t.put(-9, 1, -4, 'bedside_table[facing=east,open=false]'); t.put(-9, 2, -4, 'mc:candle[candles=1,lit=true]')
    for x in range(-3, 4):
        for z in range(-3, 4):
            if math.hypot(x, z) < 3.3 and (x, z) != (0, 0) and math.hypot(x, z) > 1.5: t.put(x, 1, z, 'mc:pink_carpet' if math.hypot(x, z) > 2.5 else 'mc:light_blue_carpet')
    for y in range(9, PIT): t.put(0, y, 0, 'mc:iron_chain[axis=y]')
    for x, z in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): t.put(x, 8, z, LIGHT if x or z else BRASS)


def engine(t):
    """Casa de máquinas: engrenagens encostadas atrás de cada mostrador e o eixo que segura o pêndulo."""
    def gear(x, y, z, size, speed, along): t.entity(HALF + x, y, HALF + z, 'tower_gear', size=Single(size), speed=Single(speed), Rotation=[Single(along), Single(0)])
    t.box(0, CLOCKS + 1, 0, 0, ARENA - 2, 0, 'brass_grate'); t.put(0, CLOCKS + 1, 0, BRASS); t.put(0, ARENA - 2, 0, BRASS); t.put(0, 43, 0, TRIM); t.put(0, 45, 0, TRIM)
    for s in (-1, 1): t.put(s, CLOCKS + 1, 0, 'dawn_brick_stairs[facing=%s]' % ('west' if s > 0 else 'east')); t.put(0, CLOCKS + 1, s, 'dawn_brick_stairs[facing=%s]' % ('north' if s > 0 else 'south'))
    for side, along in ((1, 90), (-1, 90)): gear(side, 44, 0, 3.2, side * 1.5, 0 if along == 90 else 90)
    gear(-3, 44, 9, 4, .9, 90); gear(1, 45, 9, 2, -1.8, 90); gear(3, 43, 9, 2.4, 1.5, 90)
    gear(-9, 44, 2, 4, -.9, 0); gear(-9, 45, -2, 2, 1.8, 0)
    gear(9, 44, 4, 3.2, 1.1, 0); gear(9, 45, 0, 2.4, -1.5, 0)
    for a in (40, 140, 215):
        x, z = round(9.4 * math.cos(math.radians(a))), round(9.4 * math.sin(math.radians(a)))
        t.put(x, CLOCKS + 1, z, BRASS); t.put(x, CLOCKS + 2, z, LIGHT); t.put(x, ARENA - 2, z, LIGHT)
    t.chest(HALF - 8, CLOCKS + 1, HALF - 3, 'dawn_tower_rare', 'east')
    t.put(-8, CLOCKS + 1, -2, 'mc:barrel[facing=up]'); t.put(-7, CLOCKS + 1, 5, 'brass_block'); t.put(-6, CLOCKS + 1, 6, 'brass_grate')


def tower():
    t = Tower()
    shell(t); climb(t); arena(t); turret(t); openings(t); garden(t); workshop(t); engine(t); chest(t)
    for i, part in enumerate(('head', 'foot')): t.put(-10, 1, -2 + i, f'nightmare_bed[facing=north,part={part}]')
    t.entity(HALF, PIVOT, HALF, 'tower_pendulum')
    return t


if __name__ == '__main__':
    t = tower()
    for name, y0, y1 in zip(('lower', 'middle', 'upper'), CUTS, CUTS[1:]): t.cut(name, y0, y1)
