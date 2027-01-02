"""O Castelo de Areia e, sozinho, o Pátio do João Pestana (31 por 31), que os testes da luta usam.
No castelo, x e z contam do meio do pátio, e y do piso do térreo; a porta fica ao sul.
Rodar da raiz do projeto: python docs/ferramentas/castelo.py"""
import math

from estruturas import Model

HALF, WALL, HIGH, FOUNTAIN = 15, 17, 5, 8  # as medidas de CourtLayout.java
C = WALL + 2  # o meio
FLOOR, SOLID, CUT, CARVED, WET = 'mc:smooth_sandstone', 'castle_sand_bricks', 'mc:cut_sandstone', 'molded_castle_sand', 'wet_castle_sand'
PAIL = 14


def court(towers=True):
    m = Model(2 * C + 1, 11, 2 * C + 1)
    for x in range(2 * C + 1):
        for z in range(2 * C + 1):
            dx, dz = x - C, z - C
            if max(abs(dx), abs(dz)) > WALL: continue
            far = math.hypot(dx, dz)
            # ondas de areia riscadas com o ancinho em volta da Ampulheta
            m.set(x, 0, z, SOLID if abs((far + math.sin(math.atan2(dz, dx) * 4) * .7) % 4 - 2) < .55 else FLOOR)
            for y in range(1, 11): m.set(x, y, z, 'air')
    for i in range(-WALL, WALL + 1):
        for x, z in ((i, -WALL + 1), (i, WALL - 1), (-WALL + 1, i), (WALL - 1, i)):
            if max(abs(x), abs(z)) != WALL - 1: continue
            gate = z == WALL - 1 and abs(x) <= 2
            for y in range(1, HIGH + 1):
                if not gate or y == HIGH: m.set(C + x, y, C + z, CUT if y in (1, HIGH) else SOLID)
            if i % 4 in (0, 1): m.set(C + x, HIGH + 1, C + z, CUT)
    # quatro torres de forminha nos cantos: afinam para cima e têm ameias
    for sx in (-1, 1) if towers else ():
        for sz in (-1, 1):
            for y in range(1, 10):
                r = 2.6 - (y - 1) * .12
                for dx in range(-2, 3):
                    for dz in range(-2, 3):
                        x, z = sx * WALL + dx, sz * WALL + dz
                        if math.hypot(dx, dz) > r or max(abs(x), abs(z)) < WALL - 1 or max(abs(x), abs(z)) > C or abs(x) <= HALF and abs(z) <= HALF: continue
                        if y < 9 or (dx + dz) % 2 == 0: m.set(C + x, y, C + z, CARVED if y == 5 else CUT if y >= 8 else SOLID)
    for x in (-3, 3):  # o portão
        for y in range(1, HIGH + 2): m.set(C + x, y, C + WALL - 1, CARVED if y in (3, HIGH + 1) else CUT)
        m.set(C + x, HIGH + 2, C + WALL - 1, 'mc:lantern')
    for sx in (-1, 1):
        for sz in (-1, 1):
            x, z = C + sx * FOUNTAIN, C + sz * FOUNTAIN
            m.fill(x - 1, 1, z - 1, x + 1, 1, z + 1, FLOOR)
            m.set(x, 2, z, 'sand_fountain[water=full]')
    m.set(C, 1, C - PAIL, 'sand_pail[facing=south,open=false]')
    m.set(C, 1, C, 'sand_hub[facing=south]', {'id': 'somnium_insomnia_plane:sand_hub'})
    return m


WIDE, LONG, BACK = 29, 42, 4  # meia largura e meio comprimento da ilha; o meio dela fica 4 ao norte do pátio
YARD, BALCONY, TOP = 12, 28, 47  # o piso do pátio, a sacada e a ponta da concha
SHELL = -31  # o eixo da torre-concha
CREAM, PINK, LAMP, STICK = 'mc:white_terracotta', 'mc:pink_terracotta', 'shell_lamp', 'popsicle_planks'
STEP = 'castle_sand_brick_slab[type=bottom,waterlogged=false]'
BUCKETS = ((20, 19, 26, 5.8, 'red'), (-20, 19, 22, 5.8, 'cyan'), (20, -21, 23, 5.8, 'yellow'), (-20, -21, 30, 5.8, 'red'),
           (22, -1, 16, 3.4, None), (-22, -1, 18, 3.4, 'yellow'), (7, 21, 17, 3, 'cyan'), (-7, 21, 17, 3, 'red'))  # x, z, altura, raio e bandeira


class Castle(Model):
    def __init__(self): super().__init__(2 * WIDE + 1, 56, 2 * LONG + 1)

    def put(self, x, y, z, block, nbt=None): self.set(x + WIDE, y, z + LONG + BACK, block, nbt)

    def loot(self, x, y, z, name, facing): self.chest(x + WIDE, y, z + LONG + BACK, name, facing)

    def at(self, x, y, z): return self.get(x + WIDE, y, z + LONG + BACK)

    def box(self, x0, y0, z0, x1, y1, z1, block):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): self.put(x, y, z, block(x, y, z) if callable(block) else block)

    def disc(self, y, cx, cz, r, block, hole=-1.0):
        n = math.ceil(r) + 1
        for x in range(cx - n, cx + n + 1):
            for z in range(cz - n, cz + n + 1):
                d = math.hypot(x - cx, z - cz)
                if not hole < d <= r + .3: continue
                b = block(x - cx, z - cz) if callable(block) else block
                if b: self.put(x, y, z, b)


def turn(x, z): return math.degrees(math.atan2(z, x)) % 360


def beach(t):
    for x in range(-WIDE, WIDE + 1):
        for z in range(-LONG - BACK, LONG - BACK + 1):
            e = ((x / WIDE) ** 4 + ((z + BACK) / LONG) ** 4) ** .25
            if e <= .98: t.put(x, 0, z, 'dense_cloud' if e > .9 + .03 * math.sin(turn(x, z) / 7) else 'mc:smooth_sandstone' if e > .82 else 'mc:sand')
    t.box(-2, 0, 21, 2, 0, 37, lambda x, y, z: STICK)
    for x, z, colour in ((-3, 24, 'red'), (3, 28, 'cyan'), (-3, 32, 'yellow'), (3, 36, 'pink')):  # bandeirinhas de papel na ponte
        t.box(x, 1, z, x, 3, z, 'mc:birch_fence'); t.put(x, 4, z, f'mc:{colour}_wool')
    for i in range(9): t.put(7 + i + i // 3, 0, 34 - i - i % 2, WET)  # pegadas que somem no meio
    for y in range(1, 3): t.disc(y, -11, 31, 1.8 - y * .3, 'mc:light_blue_concrete')  # um balde virado
    for x, z in ((-7, 28), (12, 33), (-16, 27), (17, 27), (-22, 24), (22, -30), (-19, -34)): t.put(x, 0, z, LAMP); t.put(x + 1, 0, z, CARVED)


def body(t):
    """A base de forma de bolo: as salas são escavadas nela depois."""
    def side(x, y, z):
        edge = abs(x) == 21 or z in (-22, 20)
        return SOLID if not edge else CARVED if y == 6 and (x + z) % 4 == 0 else CUT if y in (1, 11) else 'mc:smooth_sandstone' if (x if z in (-22, 20) else z) % 4 == 0 else SOLID
    t.box(-21, 1, -22, 21, 11, 20, side)
    t.box(-21, 12, -22, 21, 12, 20, FLOOR)
    for i in range(-22, 22):
        for x, z in ((i, -22), (i, 20), (-21, i), (21, i)):
            if -21 <= x <= 21 and -22 <= z <= 20: t.put(x, 13, z, CUT); i % 4 in (0, 1) and t.put(x, 14, z, CUT)
    yard = court(False)
    for (x, y, z), block in yard.blocks.items():  # de costas: o portão do pátio olha para a concha
        if block != 'air': t.put(C - x, YARD + y, C - z, block.replace('facing=south', 'facing=north'), yard.nbt.get((x, y, z)))


def bucket(t, cx, cz, high, wide, colour):
    """Torre de forminha: caneluras, aro na boca, ameias e bandeira de papel."""
    for y in range(1, high + 1):
        r = wide - y * .045 + (.7 if y > high - 3 else 0)
        def of(x, z):
            wx, wz = cx + x, cz + z
            if abs(wx) <= HALF and abs(wz) <= HALF and y >= YARD: return None
            a, edge = turn(x, z) % 45, math.hypot(x, z) > r - 1.1
            if y == high: return CUT if edge and a < 24 else None
            if edge and 18 < a < 27 and y % 8 in (3, 4): return LAMP
            return CUT if y in (1, high - 3, high - 1) else 'mc:smooth_sandstone' if a < 8 or a > 37 else SOLID
        t.disc(y, cx, cz, r, of)
    if not colour: return
    for y in range(high, high + 5): t.put(cx, y, cz, 'mc:stripped_birch_log[axis=y]')
    for i in range(1, 4):
        for y in range(high + 3 - (i < 3), high + 5 - (i == 3)): t.put(cx + i, y, cz, f'mc:{colour}_wool')


def girth(y): return 1.5 + 8.5 * (1 - (max(0, min(y, TOP)) / TOP) ** 1.6)


def shell(t):
    for y in range(1, TOP + 1):
        r = girth(y)
        def of(x, z):
            band = (turn(x, z) / 360 + y / 7) % 1
            if math.hypot(x, z) > r + .3 and band > .35: return None
            return LAMP if .6 < band < .66 and y % 7 == 3 and math.hypot(x, z) > r - 1 else PINK if band < .35 else CREAM
        t.disc(y, 0, SHELL, r + .8, of)
        if y < BALCONY + 5:
            t.disc(y, 0, SHELL, r - 1.6, 'air')
            t.disc(y, 0, SHELL, 1.3, lambda x, z: LAMP if y % 5 == 3 and x and not z else CREAM)
    t.disc(0, 0, SHELL, 9, FLOOR)
    t.box(0, TOP + 1, SHELL, 0, TOP + 3, SHELL, 'mc:end_rod[facing=up]')


def tread(t, x, h, z, under=1):
    y = math.floor(h)
    for i in range(under): t.put(x, y - i, z, CREAM)
    if h > y: t.put(x, y + 1, z, STEP)


def climb(t):
    """Quatro voltas por dentro até a sacada e uma por fora, pela crista, até o pátio."""
    for x in range(-13, 14):
        for z in range(-13, 14):
            d, a = math.hypot(x, z), turn(x, z)
            for k in range(4):
                h = round(2 * 7 * (k + (a - 90) % 360 / 360)) / 2
                if h and 1.6 < d <= girth(h) - 1.3: tread(t, x, h, SHELL + z)
            if 90 <= a < 200 and 1.6 < d <= girth(BALCONY) - 1.3: t.put(x, BALCONY, SHELL + z, CREAM)
    for x in range(-13, 14):
        for z in range(-13, 14):
            d, down = math.hypot(x, z), (turn(x, z) - 110) % 360 / 340
            if down > 1: continue
            h = round(2 * (BALCONY - (BALCONY - YARD) * down)) / 2
            r = girth(h)
            if not r + .3 < d <= r + 4 or h == YARD: continue
            rail = d > r + 3
            for y in range(math.floor(h) + 1, math.floor(h) + 5):
                if t.at(x, y, SHELL + z) and d > r + .3: t.put(x, y, SHELL + z, 'air')
            tread(t, x, h, SHELL + z, 2)
            if rail and .06 < down < .9: t.put(x, math.floor(h) + 1, SHELL + z, PINK)
    for i in range(4): t.box(-3 + i // 2, BALCONY - i, SHELL + 5, 3 - i // 2, BALCONY - i, -20 - i, CREAM if i else PINK)
    for x in range(-3, 4):
        for z in range(-25, -19):
            if z == -20 or x == 3: t.put(x, BALCONY + 1, z, 'mc:birch_fence')
    t.box(-1, BALCONY + 1, SHELL + 3, 1, BALCONY + 3, -23, 'air')


def rooms(t):
    t.box(-2, 1, 18, 2, 6, 20, 'air')
    for x in (-3, 3): t.box(x, 1, 20, x, 7, 21, CARVED); t.put(x, 8, 21, LAMP)
    t.box(-3, 7, 21, 3, 7, 21, PINK)
    for x, colour in ((-2, 'red'), (-1, 'yellow'), (1, 'cyan'), (2, 'pink')): t.put(x, 6, 21, f'mc:{colour}_wool')
    t.box(-5, 1, 10, 5, 7, 18, 'air')
    t.box(-6, 1, 13, -6, 4, 15, 'air')
    t.box(-18, 1, 2, -7, 10, 18, 'air')  # Salão dos Baldes
    t.box(-14, 1, 1, -12, 4, 1, 'air')
    t.box(-18, 1, -18, -7, 10, 0, 'air')  # Galeria dos Guarda-chuvas
    t.box(-6, 1, -10, -6, 4, -8, 'air')
    t.box(-5, 1, -17, 8, 7, 8, 'air')  # Depósito de Sonhos
    t.box(-1, 1, SHELL + 7, 1, 4, -18, 'air')
    t.box(6, 1, 13, 9, 4, 15, 'air')  # o atalho: corredor e coluna de ar
    t.box(10, 1, -17, 12, 4, 15, 'air')
    t.box(10, 1, -20, 12, YARD, -18, 'air'); t.box(10, 0, -20, 12, 0, -18, 'dense_cloud')
    for x in range(9, 14):
        for z in range(-21, -16):
            if x in (9, 13) or z in (-21, -17): x != 9 and t.put(x, YARD + 1, z, 'mc:birch_fence')
    for x0, x1, z0, z1, y in ((-18, -7, 2, 18, 11), (-18, -7, -18, 0, 11), (-5, 8, -17, 8, 8), (-5, 5, 10, 18, 8), (10, 12, -16, 15, 5)):
        for x in range(x0 + 1, x1 + 1, 5):
            for z in range(z0 + 2, z1, 5): t.put(x, y, z, LAMP)
    for cx, cz, r, high, colour in ((-14, 12, 3, 7, 'red'), (-10, 6, 2, 4, 'cyan')):  # os baldes virados
        for y in range(1, high + 1): t.disc(y, cx, cz, r + (.7 if y == 1 else 0) - y * .06, 'mc:white_concrete' if y in (1, high - 1) else f'mc:{colour}_concrete', r - 1.4 if y < high else -1)
    t.box(-12, 1, 12, -10, 2, 12, 'air')
    # alguém morou no balde vermelho: cama, vela, janelinhas e o baú
    for i, part in enumerate(('foot', 'head')): t.put(-15, 1, 12 + i, f'nightmare_bed[facing=south,part={part}]')
    t.loot(-13, 1, 13, 'sand_castle_common', 'west'); t.put(-14, 1, 13, 'mc:pink_carpet')
    for x, z in ((-14, 9), (-14, 15), (-17, 12)): t.put(x, 3, z, 'mc:orange_stained_glass')
    t.put(-14, 6, 12, 'mc:lantern[hanging=true,waterlogged=false]'); t.put(-14, 7, 12, LAMP); t.put(-10, 4, 6, LAMP)
    t.disc(1, -17, 5, 1.6, 'mc:yellow_concrete'); t.disc(2, -17, 5, 1.2, 'mc:yellow_concrete')
    # Galeria: um sonho pintado dentro de cada guarda-chuva; o último, sobre a saída, é preto
    dreams = 0
    for z in (-1, -5, -9, -13, -17):
        for x in (-16, -12, -8):
            black = (x, z) == (-8, -9)
            for half, y in (('lower', 7), ('upper', 8)): t.put(x, y, z, f'gallery_parasol[dream={4 if black else dreams % 4},half={half}]')
            dreams += not black
    for z in range(-17, 0, 4): t.put(-19, 4, z, LAMP)
    # Depósito: estantes de potes com sonhos de areia; o do Relojoeiro está vazio
    colours = ('pink', 'light_blue', 'yellow', 'lime', 'purple', 'orange', 'white', 'cyan')
    for x, z0, z1 in ((-3, -5, 6), (4, -14, 6)):
        t.box(x, 1, z0, x, 1, z1, STICK); t.box(x, 3, z0, x, 3, z1, STICK); t.box(x, 5, z0, x, 5, z1, STICK)
        for z in range(z0, z1 + 1):
            for y in (2, 4): t.put(x, y, z, (LAMP if y == 4 else STICK) if (z - z0) % 4 == 0 else f'mc:{colours[(z * 3 + y + x) % 8]}_stained_glass')
    t.put(4, 2, -4, 'mc:glass')
    for z, name in ((5, 'sheep'), (1, 'kite'), (-4, 'watchmaker'), (-9, 'snow')):
        lines = [{'text': ''}, {'translate': 'somnium_insomnia_plane.sand_castle.jar.' + name}, {'text': ''}, {'text': ''}]
        t.put(3, 3, z, 'mc:birch_wall_sign[facing=west,waterlogged=false]', {'id': 'minecraft:sign', 'front_text': {'messages': lines, 'color': 'brown'}, 'is_waxed': 1})
    t.loot(7, 1, -16, 'sand_castle_rare', 'south')
    for x, z in ((-4, 7), (7, 7), (-4, -16)): t.put(x, 1, z, 'mc:barrel[facing=up,open=false]')


def slide(t):
    """Do terraço do portão à praia dos fundos, por baixo da crista da concha. Só se desce."""
    t.box(9, YARD + 1, -22, 13, YARD + 2, -22, 'air'); t.put(10, YARD + 1, -21, 'air')
    for x in (10, 11): t.put(x, YARD, -23, PINK); t.put(x, YARD + 1, -23, PINK)
    for i in range(12):
        z, y = -23 - i, YARD - i
        for x in (12, 13):
            if y > 1: t.box(x, 1, z, x, y - 1, z, SOLID)
            t.put(x, y, z, 'castle_slide[facing=north]')
            for up in range(1, 4): t.put(x, y + up, z, 'air')
        for x in (11, 14): t.box(x, 1, z, x, y, z, SOLID); t.put(x, y + 1, z, PINK)


def spade(t):
    """A pá de plástico, cravada do tamanho de uma árvore."""
    x, z, teal = 18, -34, 'mc:cyan_concrete'
    t.box(x - 3, 1, z, x + 3, 5, z, teal); t.box(x - 2, 6, z, x + 2, 6, z, teal)
    t.box(x, 7, z, x + 1, 34, z + 1, teal)
    t.box(x - 3, 35, z, x + 4, 42, z + 1, lambda px, y, pz: teal if y in (35, 36, 41, 42) or px in (x - 3, x - 2, x + 3, x + 4) else 'air')


def castle():
    t = Castle()
    beach(t); body(t)
    for b in BUCKETS: bucket(t, *b)
    shell(t); climb(t); rooms(t); slide(t); spade(t)
    return t


if __name__ == '__main__':
    court().save('sand_court')
    castle().save('sand_castle')
