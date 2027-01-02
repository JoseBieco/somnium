"""A Catedral Parada e, sozinha, a Rosácea Caída (27 por 27), que os testes da luta usam.
Na catedral, x e z contam do meio da ilha, e y do piso da nave; o adro fica ao sul.
Rodar da raiz do projeto: python docs/ferramentas/catedral.py"""
import math

from estruturas import Model

HALF, RIM, APEX = 13, 15, 27  # HALF é a medida de RoseLayout.java
C = RIM
SIGNS = ('sun', 'moon', 'eye')
STONE, CUT, CARVED = 'mc:deepslate_bricks', 'mc:polished_deepslate', 'mc:chiseled_deepslate'


def sign(x, z): return SIGNS[math.floor(math.degrees(math.atan2(z, x)) / 30) % 3]


def rose():
    m = Model(2 * RIM + 1, APEX + 3, 2 * RIM + 1)
    def put(x, y, z, block, nbt=None): m.set(x + C, y, z + C, block, nbt)
    for x in range(-RIM, RIM + 1):
        for z in range(-RIM, RIM + 1):
            edge = max(abs(x), abs(z))
            put(x, 0, z, f'rose_glass[lit=false,sign={sign(x, z)}]' if edge <= HALF else STONE)
            for y in range(1, 11): put(x, y, z, 'air')
            if edge == HALF + 1 and not (z > 0 and abs(x) <= 2):
                # a mureta do caixilho, quebrada em alguns pontos; nunca tão baixa que o empurrão jogue alguém fora
                broken = (x * 7 + z * 13) % 11 == 0
                for y in range(1, 3 if broken else 4): put(x, y, z, CARVED if y == 2 and (x + z) % 6 == 0 else CUT if y in (1, 3) else STONE)
    # quatro pilares nos cantos e duas ogivas cruzadas, de onde pende o pêndulo
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in range(1, 11):
                for dx, dz in ((0, 0), (1, 0), (0, 1), (1, 1)): put(sx * (HALF + 1 + dx), y, sz * (HALF + 1 + dz), CARVED if y in (4, 10) else STONE)
            last = 10
            for far in range(HALF, -1, -1):
                y = round(10 + (APEX - 10) * math.sqrt(1 - (far / (HALF + 1)) ** 2))
                for step in range(min(last, y), y + 1):
                    if (sx, sz) == (1, 1) and 4 <= far <= 6: continue  # um pedaço que a explosão levou
                    put(sx * far, step, sz * far, CUT if step == y else STONE)
                    if far: put(sx * far - sx, step, sz * far, CUT)
                last = y
    put(0, APEX + 1, 0, CARVED)
    for y in range(APEX - 3, APEX): put(0, y, 0, 'mc:iron_chain[axis=y,waterlogged=false]')
    for x in (-3, 3):
        for y in range(1, 5): put(x, y, HALF + 1, CARVED if y == 4 else CUT)
        put(x, 5, HALF + 1, 'mc:soul_lantern')
    put(0, 1, 0, 'watch_hub[facing=south]', {'id': 'somnium_insomnia_plane:watch_hub'})
    put(0, 1, -HALF - 1, 'watch_drawer[facing=south,open=false]')
    return m


WIDE, DEEP, TALL = 33, 8, 72  # meia largura, quanto o modelo desce abaixo do piso e quanto sobe
ROSE, ROSE_Z = 34, -8  # o piso da rosácea e o meio dela: as medidas de CathedralStructure.java
BELL_X, BELL_Z, BELFRY = -17, 8, 28  # o eixo da torre e o piso do campanário
SHAFT = (7, 10)  # o atalho
WALL, TRIM, ROOF, DUST, LIGHT = 'insomnia_bricks', 'polished_insomnia_stone', 'mc:deepslate_tiles', 'suspended_dust', 'lit_window'


def chance(x, y, z): return (math.sin(x * 12.9 + y * 78.2 + z * 37.7) * 43758.5) % 1


def masonry(x, y, z): return TRIM if y % 7 == 0 else WALL if chance(x, y, z) < .75 else STONE


def pane(x, z): return f'still_glass_{sign(x, z)}'


class Cathedral(Model):
    def __init__(self):
        super().__init__(2 * WIDE + 1, DEEP + TALL, 2 * WIDE + 1)
        self.steps = []  # os topos por onde se sobe

    def put(self, x, y, z, block, nbt=None): self.set(x + WIDE, y + DEEP, z + WIDE, block, nbt)

    def at(self, x, y, z): return self.get(x + WIDE, y + DEEP, z + WIDE)

    def drop(self, x, y, z): self.blocks.pop((x + WIDE, y + DEEP, z + WIDE), None)

    def box(self, x0, y0, z0, x1, y1, z1, block):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): self.put(x, y, z, block(x, y, z) if callable(block) else block)


def window(put, cx, cy, z, r):
    """Uma rosácea em pé, acesa."""
    for x in range(-r - 1, r + 2):
        for y in range(-r - 1, r + 2):
            far, turn = math.hypot(x, y), math.degrees(math.atan2(y, x)) % 30
            if far <= r + 1.2: put(cx + x, cy + y, z, TRIM if far > r - .2 else 'cathedral_tracery' if 2.2 < far < 3 or far > 3 and (turn < 3 or turn > 27) else LIGHT if far <= 2.2 else pane(x, y))


def nave():
    """A nave inteira, antes da explosão."""
    whole = {}
    def put(x, y, z, block): whole[x, y, z] = block
    for x in range(-11, 12):
        for z in range(-26, 15):
            if abs(x) == 11 or z in (-26, 14):
                for y in range(1, 20):
                    place = (z + 26) % 8
                    glass = abs(x) == 11 and place in (3, 4, 5) and 4 < y < 16 - (place != 4)
                    put(x, y, z, LIGHT if glass and chance(1, y // 3, z // 8) < .75 else pane(z % 8 - 4, y - 10) if glass else masonry(x, y, z))
            high = 20 + 12 - abs(x)
            if z in (-26, 14):
                for y in range(20, high): put(x, y, z, masonry(x, y, z))
            for y in (high, high - 1): put(x, y, z, ROOF)
    for z in range(-26, 15, 8):
        for side in (-1, 1):
            if side > 0 and -12 <= z <= 0 or side < 0 and z > 0: continue  # ali ficam a oficina e a torre
            for out in range(5):
                for y in range(1, 15 - out * 3): put(side * (12 + out), y, z, TRIM)
            for y in (16, 17): put(side * 12, y, z, CARVED)
    window(put, 0, 21, 15, 6)
    return whole


def burst(m, whole):
    """Os pedaços saem do meio em cubos de quatro e param no ar."""
    at, reach = (3, 24, -6), 21
    for (x, y, z), block in whole.items():
        cube = (x // 4, y // 4, z // 4)
        way = [4 * c + 2 - a for c, a in zip(cube, at)]
        far, luck = math.sqrt(sum(w * w for w in way)) + .1, chance(*cube)
        if far > reach:
            m.put(x, y, z, block)
            continue
        if luck < .42: continue
        push = (1 - far / reach) * 20 * (.6 + luck * .8)
        x, y, z = (round(p + w / far * push) for p, w in zip((x, y, z), way))
        y += round(12 * (1 - far / reach) * luck)
        if y < 18 and abs(x) < 11 and -26 < z < 14 or y < 4 or max(abs(x), abs(z)) > WIDE: continue
        if y >= ROSE - 3 and abs(x) <= 17 and -25 <= z <= 13: continue  # a rosácea fica limpa
        if y < TALL: m.put(x, y, z, block)


def ground(m):
    # a explosão levou a ponta da empena: por ela se chegaria à rosácea sem passar pelo campanário
    for x in range(-13, 14):
        for z in range(6, 18):
            for y in range(24, ROSE - 1):
                if z != 15: m.drop(x, y, z)
    m.box(-10, 0, -25, 10, 0, 13, lambda x, y, z: TRIM if (x + z) % 4 == 0 or (x - z) % 4 == 0 else WALL)
    m.box(-11, 0, -26, 11, 0, -26, WALL); m.box(-11, 0, 14, 11, 0, 14, WALL)
    for x in (-11, 11): m.box(x, 0, -26, x, 0, 14, WALL)
    m.box(-2, 0, 15, 2, 0, 31, lambda x, y, z: CUT if abs(x) == 2 else STONE)
    for x in range(-3, 4):
        for y in range(1, 9):
            if math.hypot(x, max(0, y - 5)) <= 3.3: m.drop(x, y, 14); m.drop(x, y, 15)
    # a fonte, com as gotas paradas
    for x in range(-4, 5):
        for z in range(-4, 5):
            far = math.hypot(x, z)
            if far <= 4.2: m.put(12 + x, 1, 23 + z, TRIM if far > 3 else 'mc:light_blue_stained_glass')
    m.box(12, 1, 23, 12, 4, 23, TRIM)
    for i in range(14):
        a, r = i * .9, 1.2 + i * .15
        m.put(12 + round(r * math.cos(a)), 6 - i // 4, 23 + round(r * math.sin(a)), 'mc:light_blue_stained_glass')
    m.box(-3, 1, -23, 3, 1, -21, TRIM); m.box(-1, 2, -22, 1, 2, -22, CARVED)


def crypt(m):
    m.box(-10, -8, -26, 10, -1, -3, STONE)
    m.box(-7, -6, -24, 7, -2, -13, 'air')
    for i in range(7):  # a escada, na ala oeste
        m.box(-9, -i, -4 - i, -7, 0, -4 - i, 'air')
        m.box(-9, -1 - i, -4 - i, -7, -1 - i, -4 - i, TRIM)
    m.box(-9, -6, -13, -7, -3, -11, 'air')
    for z in (-21, -17):
        for x in (-4, 4): m.box(x, -6, z, x, -2, z, TRIM)


def workshop(m):
    m.box(12, 0, -12, 23, 0, 0, 'mc:dark_oak_planks')
    m.box(12, 1, -12, 23, 7, 0, lambda x, y, z: masonry(x, y, z) if x == 23 or z in (-12, 0) else 'air')
    for z in range(-13, 2):
        y = 8 + 6 - abs(z + 6)
        for x in range(12, 25): m.put(x, y, z, ROOF)
        for y in range(8, y): m.put(23, y, z, WALL)
    for z in (-9, -3): m.box(23, 3, z, 23, 5, z, LIGHT)
    m.box(11, 1, -7, 11, 4, -5, 'air')


def tower(m):
    """A torre se partiu: o pé ficou, e o resto subiu e se inclinou."""
    r = 6
    def ring(y, dx, dz, block):
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if max(abs(x), abs(z)) == r:
                    b = block(x, z)
                    if b: m.put(BELL_X + dx + x, y, BELL_Z + dz + z, b)
    m.box(BELL_X - r, 0, BELL_Z - r, BELL_X + r, 0, BELL_Z + r, WALL)
    for y in range(1, 20):
        ring(y, 0, 0, lambda x, z: None if y > 12 + 7 * chance(x // 3, 1, z // 3) else LIGHT if y % 9 in (4, 5, 6) and 0 in (x, z) else masonry(x, y, z))
    m.box(-11, 1, 7, -11, 4, 9, 'air')
    for y in range(BELFRY - 5, BELFRY + 20):
        lean = round(max(0, y - BELFRY) * .12)
        def side(x, z):
            along = x if abs(z) == r else z
            if y < BELFRY and y < BELFRY - 5 * chance(x // 2, 2, z // 2): return None
            if BELFRY < y < BELFRY + 9 and abs(along) < 3: return None
            return TRIM if abs(x) == abs(z) or y in (BELFRY, BELFRY + 10) else LIGHT if y > BELFRY + 12 and along == 0 and y < BELFRY + 17 else masonry(x, y, z)
        ring(y, -2 - lean, lean, side)
    m.box(BELL_X - 2 - r + 1, BELFRY, BELL_Z - r + 1, BELL_X - 2 + r - 1, BELFRY, BELL_Z + r - 1, lambda x, y, z: TRIM if (x + z) % 3 else WALL)
    m.box(BELL_X - 8, BELFRY + 1, BELL_Z - 2, BELL_X - 8, BELFRY + 1, BELL_Z + 2, TRIM); m.box(BELL_X - 4, BELFRY + 1, BELL_Z - 6, BELL_X, BELFRY + 1, BELL_Z - 6, TRIM)  # parapeitos dos lados sem destroços
    for i in range(18):
        y, q, lean = BELFRY + 20 + i, r + 1 - i * .4, round((20 + i) * .12)
        for x in range(-r - 1, r + 2):
            for z in range(-r - 1, r + 2):
                if q - 1.2 < max(abs(x), abs(z)) <= q: m.put(BELL_X - 2 - lean + x, y, BELL_Z + lean + z, ROOF)


def climb(m):
    """Os destroços: sobem de um em um, com até dois blocos de vão. Uma volta e meia até o campanário, e de lá à rosácea."""
    spots, turn = [], -90.0
    while len(spots) < BELFRY - 3:
        x, z = round(7 * math.cos(math.radians(turn))), round(-5 + 13 * math.sin(math.radians(turn)))
        if not spots or max(abs(x - spots[-1][0]), abs(z - spots[-1][1])) >= 4: spots.append((x, z))
        turn += .5
    path = [(x, i + 2, z) for i, (x, z) in enumerate(spots + [(-9, 7)])]
    path += [(x, BELFRY + 1 + i, z) for i, (x, z) in enumerate(((-18, 17), (-14, 18), (-10, 18), (-6, 17), (-3, 14)))]
    for i, (cx, y, cz) in enumerate(path):
        for x in range(cx - 1, cx + 2):
            for z in range(cz - 1, cz + 2):
                for up in range(1, 6): m.drop(x, y + up, z)
                m.put(x, y, z, pane(cx, cz) if i % 3 == 1 else TRIM if i % 3 else WALL)
                m.steps.append((x, y, z))
                if i % 3 != 1 and chance(x, y, z) < .5: m.put(x, y - 1, z, STONE)
    # os vãos também ficam livres para a cabeça de quem salta
    for (ax, ay, az), (bx, by, bz) in zip(path, path[1:]):
        for t in range(9):
            x, z = round(ax + (bx - ax) * t / 8), round(az + (bz - az) * t / 8)
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    for up in range(1, 5):
                        if (x + dx, max(ay, by) + up, z + dz) not in m.steps: m.drop(x + dx, max(ay, by) + up, z + dz)


def arena(m):
    fallen = rose()
    for (x, y, z), block in fallen.blocks.items():
        x, z = x - C, z - C
        corner, porch = abs(x) >= HALF and abs(z) >= HALF, z == RIM and abs(x) <= 5
        if block == 'air' or y == 0 and max(abs(x), abs(z)) == RIM and not (corner or porch): continue  # sem beirada por fora da mureta
        m.put(x, ROSE + y, ROSE_Z + z, block, fallen.nbt.get((x + C, y, z + C)))
    for x in range(-HALF, HALF + 1):
        for z in range(-HALF, HALF + 1):
            for deep in range(1, 2 + int(3 * chance(x // 2, 5, z // 2) * (1 - max(abs(x), abs(z)) / 16))): m.put(x, ROSE - deep, ROSE_Z + z, masonry(x, ROSE - deep, z))
    for x in range(-5, 6):
        for z in range(8, 12):
            if abs(x) == 5 and z == 11: continue
            m.put(x, ROSE, z, TRIM); m.steps.append((x, ROSE, z))
    # a outra metade da rosácea ainda está em pé atrás dela: é o que se vê de longe
    window(lambda x, y, z, block: chance(x // 3, y // 3, 9) > .12 and m.put(x, y, z, block), 0, ROSE + 14, ROSE_Z - 17, 10)
    x, z = SHAFT
    for y in range(1, ROSE + 6):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if (x + dx, y, z + dz) not in m.steps and dx * dx + dz * dz < 6: m.drop(x + dx, y, z + dz)


def soften(m):
    """Poeira por cima de tudo o que fica embaixo dos destroços: quem cai não se fere."""
    for sx, sy, sz in m.steps:
        for x in range(sx - 3, sx + 4):
            for z in range(sz - 3, sz + 4):
                if any(m.at(x, y, z) for y in range(sy, sy + 3)): continue
                land = next((y for y in range(sy - 1, -DEEP, -1) if m.at(x, y, z) not in (None, 'air')), 0)
                if sy - land > 3: m.put(x, land, z, DUST)
    m.put(SHAFT[0], 0, SHAFT[1], DUST)


def prop(kind, facing): return f'still_prop[facing={facing},prop={kind}]'


def yard(m):
    """O adro: o bando de pombos que a explosão assustou, parado no meio do voo."""
    for i, (x, y, z) in enumerate(((-5, 3, 21), (-6, 4, 23), (-8, 5, 22), (-9, 7, 25), (-7, 8, 27), (-11, 9, 24), (5, 3, 27), (6, 5, 29), (4, 7, 25), (3, 10, 28), (-4, 11, 29), (13, 8, 28))):
        m.put(x, y, z, prop('pigeon', ('west', 'south', 'east', 'south')[i % 4]))
    for x in (-3, 3):
        for z in (23, 28): m.put(x, 1, z, TRIM); m.put(x, 2, z, 'still_candle')


def benches(m):
    """Bancos, velas e o lustre. Sobre a Poeira, onde se cai, não fica nada duro."""
    hard = lambda x, z: m.at(x, 0, z) not in (None, 'air', DUST) and all(m.at(x, y, z) in (None, 'air') for y in (1, 2))
    for z in range(-15, 13, 3):
        for side in (-1, 1):
            for x in range(3, 9):
                if hard(side * x, z) and hard(side * x, z - 1): m.put(side * x, 1, z, 'mc:dark_oak_stairs[facing=south,half=bottom,shape=straight]')
    for x, z in ((-9, -24), (9, -24), (-9, 12), (9, 13), (-10, 13), (10, 5)):
        if hard(x, z): m.put(x, 1, z, TRIM); m.put(x, 2, z, 'still_candle')
    for x in (-3, 0, 3): m.put(x, 2, -23, 'still_candle')
    # o lustre caía: parou a um bloco do chão
    m.put(0, 2, -5, 'brass_block')
    for x, z in ((1, 0), (-1, 0), (0, 1), (0, -1)): m.put(x, 2, -5 + z, 'brass_trim'); m.put(x, 3, -5 + z, 'still_candle')
    for y in range(3, 7): m.put(0, y, -5, 'mc:iron_chain[axis=y,waterlogged=false]')
    for x, y, z in ((-9, 1, 12), (9, 1, -23), (0, 1, 1)): m.entity(x + WIDE, y + DEEP, z + WIDE, 'cuckoo')


FULL = {(-8, -5, -16), (8, -6, -22), (8, -5, -15), (-4, -5, -25), (5, -6, -25), (-8, -5, -21)}  # as gavetas que ninguém abriu


def hours(m):
    """A Cripta das Horas: paredes de gavetas saqueadas. As poucas fechadas ainda têm algo."""
    walls = [(x, z, facing) for z in range(-24, -13) for x, facing in ((-8, 'east'), (8, 'west'))] + [(x, -25, 'south') for x in range(-7, 8)]
    for x, z, facing in walls:
        for y in range(-6, -2):
            full = (x, y, z) in FULL
            m.put(x, y, z, f'ticking_drawer[facing={facing},open={str(not full).lower()}]', {'id': 'somnium_insomnia_plane:furniture', 'LootTable': 'somnium_insomnia_plane:chests/still_cathedral_drawer'} if full else None)
    for x, z in ((-6, -23), (6, -23), (6, -14), (-3, -14)): m.put(x, -6, z, 'still_candle')
    m.put(0, -2, -19, 'mc:soul_lantern[hanging=true,waterlogged=false]')
    m.chest(WIDE, DEEP - 6, WIDE - 23, 'still_cathedral_common')
    m.entity(3 + WIDE, DEEP - 6, WIDE - 18, 'pendulum_specter')


def order(m):
    """A Oficina: a encomenda que falta terminar, e o café de três noites."""
    for z in range(-9, -2):
        m.put(22, 1, z, 'ticking_drawer[facing=west,open=false]' if z % 3 == 0 else 'mc:dark_oak_planks'); m.put(21, 1, z, 'mc:dark_oak_slab[type=top,waterlogged=false]')
    for z, what in ((-9, 'brass_lamp'), (-8, prop('coffee', 'west')), (-7, prop('coffee', 'north')), (-4, prop('steam', 'west')), (-3, 'still_candle')): m.put(22, 2, z, what)
    m.put(21, 2, -6, 'stone_gear[axis=y]'); m.put(20, 1, -6, 'mc:dark_oak_stairs[facing=west,half=bottom,shape=straight]')
    # o mostrador inacabado, na parede do fundo; dois pedaços ainda não foram postos
    for part in range(1, 10):
        if part not in (3, 8): m.put(17 + (part - 1) % 3, 3 - (part - 1) // 3, -11, f'clock_face[facing=south,part={part}]', {'id': 'somnium_insomnia_plane:clock', 'stopped': 655})
    for x, y in ((16, 1), (20, 1), (16, 2), (20, 2)): m.put(x, y, -11, TRIM)
    m.put(16, 3, -11, 'still_candle'); m.put(19, 1, -9, 'stone_gear[axis=y]'); m.put(15, 1, -11, 'brass_block'); m.put(14, 1, -11, 'clock_hand')
    m.chest(12 + WIDE, 1 + DEEP, WIDE - 11, 'still_cathedral_rare')
    for i, part in enumerate(('foot', 'head')): m.put(14 + i, 1, -1, f'nightmare_bed[facing=east,part={part}]')
    m.put(17, 1, -1, 'bedside_table[facing=north,open=false]'); m.put(17, 2, -1, 'still_candle')


def bells(m):
    """O campanário: o sino grande tombou de lado, e os dois pequenos rolaram."""
    cx, cy, cz = BELL_X - 6, BELFRY + 3, BELL_Z - 3
    for along in range(5):
        r = (2.4, 2.1, 1.6, 1.4, .6)[along]
        for y in range(-2, 3):
            for z in range(-2, 3):
                if r - 1.1 < math.hypot(y, z) <= r or along == 4 and (y, z) == (0, 0): m.put(cx + along, cy + y, cz + z, 'mc:waxed_copper_block' if along else 'mc:waxed_cut_copper')
    m.put(cx - 1, cy - 2, cz, 'brass_lamp')
    for x, z, facing in ((BELL_X + 2, BELL_Z - 4, 'north'), (BELL_X - 6, BELL_Z + 4, 'east')): m.put(x, BELFRY + 1, z, f'mc:bell[attachment=floor,facing={facing},powered=false]')
    for x, z in ((BELL_X + 2, BELL_Z + 4), (BELL_X - 7, BELL_Z)): m.put(x, BELFRY + 1, z, 'still_candle')


def cathedral():
    m = Cathedral()
    burst(m, nave())
    ground(m); crypt(m); workshop(m); tower(m); climb(m); arena(m); soften(m)
    yard(m); benches(m); hours(m); order(m); bells(m)
    return m


if __name__ == '__main__':
    rose().save('fallen_rose')
    cathedral().save('still_cathedral')
