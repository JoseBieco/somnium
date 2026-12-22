"""Gera as texturas 16x16 dos blocos e itens. Rodar da raiz do projeto: python docs/ferramentas/texturas.py"""
import random
from PIL import Image

OUT = 'common/src/main/resources/assets/somnium/textures/'
WOOD = [(74, 60, 112), (94, 78, 136), (120, 102, 164), (139, 121, 183), (160, 143, 201)]
BARK = [(52, 44, 78), (66, 57, 96), (82, 72, 115), (98, 88, 133)]
DIRT = [(76, 71, 99), (86, 81, 110), (95, 90, 120), (108, 103, 134), (122, 117, 148)]
GRASS = [(112, 140, 172), (128, 155, 185), (143, 169, 196), (160, 186, 209), (182, 205, 222)]
STONE = [(140, 134, 162), (155, 149, 176), (169, 163, 189), (184, 178, 202)]
INSOMNIA = [(50, 42, 60), (62, 53, 74), (74, 63, 87), (90, 77, 104)]
LEAF = [(150, 128, 190), (176, 154, 212), (200, 181, 230), (222, 208, 243), (240, 231, 252)]
CLOUD = [(206, 212, 234), (222, 227, 243), (236, 240, 250), (250, 251, 255)]
STEM = [(70, 104, 118), (92, 132, 142), (120, 160, 166)]
BLOOM = [(118, 84, 196), (150, 112, 226), (184, 150, 245), (220, 200, 255)]
SILVER = [(96, 100, 128), (150, 156, 184), (200, 206, 226), (240, 244, 255)]
GOLD = [(150, 112, 60), (206, 164, 92), (243, 214, 140)]
DEAD = [(24, 21, 32), (34, 30, 44), (46, 41, 58), (60, 54, 74), (78, 71, 94)]
GEAR = [(44, 42, 56), (68, 66, 84), (94, 92, 112), (124, 122, 144)]
SAND = [(150, 112, 66), (184, 142, 86), (212, 172, 112), (236, 206, 148)]
MIST = [(150, 138, 176), (172, 160, 198), (196, 186, 218)]
AWAKE = [(38, 96, 120), (62, 150, 172), (112, 208, 214), (196, 246, 240)]


def rgba(c, a=255): return (*c, a)


def new(): return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def noise(pal, seed, weights=None, clump=2):
    """Manchas que se repetem sem emenda."""
    r = random.Random(seed)
    base = [[r.random() for _ in range(16)] for _ in range(16)]
    im = new()
    for y in range(16):
        for x in range(16):
            v = sum(base[(y + j) % 16][(x + i) % 16] for i in range(clump) for j in range(2)) / (clump * 2)
            v = min(max((v - .5) * 1.7 + .5, 0), .999)
            im.putpixel((x, y), rgba(pal[int(v * len(pal))]))
    return im


def save(im, name): im.save(OUT + name + '.png')


def planks(WOOD=WOOD):
    r = random.Random(3); im = new()
    for y in range(16):
        row = y // 4
        for x in range(16):
            c = 2 + r.choice([-1, 0, 0, 0, 1])
            if y % 4 == 3: c = 0
            elif y % 4 == 0: c = min(c + 1, 4)
            if x == (5, 13, 3, 10)[row] and y % 4 != 3: c = 0
            im.putpixel((x, y), rgba(WOOD[c]))
    return im


def bark(stripped):
    r = random.Random(7 if stripped else 5); pal = WOOD[1:] if stripped else BARK; im = new()
    cols = [r.randrange(len(pal)) for _ in range(16)]
    for x in range(16):
        c = cols[x]
        for y in range(16):
            if r.random() < .22: c = max(0, min(len(pal) - 1, c + r.choice([-1, 1])))
            im.putpixel((x, y), rgba(pal[c]))
    if not stripped:  # veios claros, como luz por baixo da casca
        for x, y0, n in ((3, 2, 5), (8, 8, 6), (13, 0, 4)):
            for y in range(y0, y0 + n): im.putpixel((x, y), rgba((176, 150, 226)))
    return im


def log_top(stripped):
    im = new()
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            c = WOOD[4 - int(d) % 2 - (1 if d < 2 else 0)]
            if d > 7: c = WOOD[1] if stripped else BARK[2]
            im.putpixel((x, y), rgba(c))
    return im


def grass_side():
    im = noise(DIRT, 11); g = noise(GRASS, 12); r = random.Random(13)
    for x in range(16):
        for y in range(r.choice([2, 3, 3, 4, 5])): im.putpixel((x, y), g.getpixel((x, y)))
    return im


def leaves():
    im = noise(LEAF, 21, clump=1); r = random.Random(22)
    # Os furos têm cor: no modo gráfico rápido o jogo ignora a transparência.
    for _ in range(26): im.putpixel((r.randrange(16), r.randrange(16)), (*LEAF[1], 0))
    return im


def pixels(rows, pal):
    im = new()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.': im.putpixel((x, y), rgba(pal[ch]))
    return im


def sapling():
    im = new(); r = random.Random(31)
    for y in range(8, 16): im.putpixel((7, y), rgba(WOOD[1])); im.putpixel((8, y), rgba(WOOD[3]))
    for y in range(1, 11):
        w = (2, 4, 5, 6, 6, 6, 5, 5, 3, 2)[y - 1]
        for x in range(8 - w, 8 + w):
            if r.random() < .82: im.putpixel((x, y), rgba(r.choice(LEAF[1:])))
    return im


def lavender():
    im = new(); r = random.Random(41)
    for cx, top in ((4, 5), (8, 1), (12, 4)):
        for y in range(top + 6, 16): im.putpixel((cx, y), rgba(STEM[r.randrange(3)]))
        for i, y in enumerate(range(top, top + 7)):
            for dx in ((0,) if i == 0 else (-1, 0, 1)):
                if dx == 0 or i % 2: im.putpixel((cx + dx, y), rgba(BLOOM[r.randrange(1, 4)]))
    for x, y in ((3, 13), (5, 12), (7, 12), (9, 13), (11, 12), (13, 13)): im.putpixel((x, y), rgba(STEM[2]))
    return im


def giant(part):
    im = new(); r = random.Random(50 + part)
    if part == 0:
        for y in range(16):
            for x in (7, 8): im.putpixel((x, y), rgba(STEM[(x + y) % 2 + (x == 8)]))
        for i in range(6):
            for s in (-1, 1):
                x = 7 + (s > 0) + s * (i + 1); y = 13 - i + (i > 3)
                im.putpixel((x, y), rgba(STEM[2])); im.putpixel((x, y + 1), rgba(STEM[0]))
        return im
    for y in range(16):
        for x in (7, 8): im.putpixel((x, y), rgba(STEM[1]))
        if part == 2 and y < 1: continue
        w = min(6, 1 + y // 2) if part == 2 else (6 if y < 12 else 5 - (y - 12))
        w = w - (1 if y % 4 == 3 else 0)
        for x in range(8 - w, 8 + w):
            edge = x in (8 - w, 7 + w)
            if y % 4 != 3 or not edge: im.putpixel((x, y), rgba(BLOOM[0 if y % 4 == 3 else r.randrange(1, 3) + (r.random() < .25)]))
    return im


def door(top):
    im = planks()
    for y in range(16):
        for x in (0, 15): im.putpixel((x, y), rgba(WOOD[0]))
    for x in range(16): im.putpixel((x, 0 if top else 15), rgba(WOOD[0]))
    if top:  # janela em arco
        for y in range(3, 13):
            for x in range(4, 12):
                if y == 3 and x in (4, 11): continue
                rim = x in (4, 11) or y in (3, 12)
                im.putpixel((x, y), rgba(WOOD[0]) if rim else (0, 0, 0, 0) if x != 7 and y != 8 else rgba(WOOD[1]))
    else:
        for y in (1, 2): im.putpixel((13, y), rgba(GOLD[2]))
    return im


def door_item():
    im = new(); t, b = door(True), door(False)
    full = Image.new('RGBA', (16, 32)); full.paste(t, (0, 0)); full.paste(b, (0, 16))
    im.paste(full.resize((8, 16), 0), (4, 0)); return im


def trapdoor():
    im = planks()
    for i in range(16):
        for p in ((i, 0), (i, 15), (0, i), (15, i)): im.putpixel(p, rgba(WOOD[0]))
    for y in (4, 5, 6, 9, 10, 11):
        for x in (3, 4, 5, 6, 9, 10, 11, 12): im.putpixel((x, y), (0, 0, 0, 0))
    return im


def catcher():
    import math
    im = new()
    for a in range(0, 360, 6):
        x = 7.5 + 5.2 * math.cos(math.radians(a)); y = 5.7 + 5.2 * math.sin(math.radians(a))
        im.putpixel((round(x), round(y)), rgba(BLOOM[3 if a % 24 < 12 else 1]))
    for t in range(-4, 5):
        for p in ((7 + t, 6), (7, 6 + t), (7 + t * 3 // 4, 6 + t * 3 // 4), (7 + t * 3 // 4, 6 - t * 3 // 4)):
            if 0 <= p[1] < 16 and im.getpixel(p)[3] == 0: im.putpixel(p, rgba(SILVER[2]))
    im.putpixel((7, 6), rgba(BLOOM[2]))
    for x, n in ((4, 3), (7, 5), (11, 3)):
        for i in range(n):
            y = 10 + i if x != 7 else 11 + i
            im.putpixel((x, y), rgba(SILVER[1] if i == 0 else LEAF[4 - i % 3]))
            if i > 0 and y < 15: im.putpixel((x + 1, y), rgba(LEAF[1]))
    return im


def bell():
    p = {'d': SILVER[0], 'm': SILVER[1], 'l': SILVER[2], 'w': SILVER[3], 'b': WOOD[1], 'B': WOOD[3], 'v': BLOOM[1], 'V': BLOOM[3], 'k': BARK[0]}
    return pixels(['................', '.......bB.......', '.......bB.......', '.......bB.......', '.......bB.......', '......kvVk......', '......dmld......',
        '.....dmlwmd.....', '.....dmlwmd.....', '.....dmlwmd.....', '....dvVlVvmd....', '....dmllwlmd....', '...dmmllwllmd...', '...dddddddddd...', '.......vV.......', '................'], p)


def dead_bark():
    r = random.Random(61); im = new()
    cols = [r.randrange(4) for _ in range(16)]
    for x in range(16):
        for y in range(16): im.putpixel((x, y), rgba(DEAD[max(0, min(3, cols[x] + r.choice([-1, 0, 0, 0, 1])))]))
    for x, y0, n in ((2, 9, 5), (6, 1, 6), (11, 6, 7), (14, 0, 4)):  # rachaduras fundas
        for y in range(y0, y0 + n): im.putpixel((x + (y % 3 == 0), y), rgba((12, 10, 18)))
    return im


def dead_top():
    im = new()
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)); im.putpixel((x, y), rgba(DEAD[1] if d > 7 else DEAD[4 - int(d) % 2 - (d < 2)]))
    return im


def polished():
    im = noise(INSOMNIA[1:3], 62, clump=4)
    for i in range(16):
        for p in ((i, 0), (0, i)): im.putpixel(p, rgba(INSOMNIA[3]))
        for p in ((i, 15), (15, i)): im.putpixel(p, rgba(INSOMNIA[0]))
    return im


def bricks():
    im = noise(INSOMNIA[1:4], 63, clump=3)
    for y in range(16):
        for x in range(16):
            if y % 8 == 7 or (x + (8 if y > 7 else 0)) % 16 == 7: im.putpixel((x, y), rgba((32, 26, 40)))
            elif y % 8 == 0: im.putpixel((x, y), rgba(INSOMNIA[3]))
    return im


def cobweb():
    import math
    im = new()
    for i in range(16):
        for p in ((i, i), (15 - i, i), (7, i), (i, 7)): im.putpixel(p, (*SILVER[2], 255))
    for rad in (3, 5.5, 7.5):
        for a in range(0, 360, 5):
            k = 1 - .16 * abs(math.sin(math.radians(a * 4)))
            x, y = round(7.5 + rad * k * math.cos(math.radians(a))), round(7.5 + rad * k * math.sin(math.radians(a)))
            if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), (*BLOOM[2 if a % 15 else 3], 255))
    return im


def gear(front):
    import math
    im = noise(GEAR[:2], 64)
    for y in range(16):
        for x in range(16):
            if front:
                d = math.hypot(x - 7.5, y - 7.5); a = math.atan2(y - 7.5, x - 7.5)
                if 2 < d < (7.6 if math.cos(a * 8) > 0 else 6): im.putpixel((x, y), rgba(GEAR[3 if d > 5 or d < 3 else 2]))
            elif x % 4 < 2: im.putpixel((x, y), rgba(GEAR[2 + (x % 4 == 0)]))
    return im


def ore():
    im = noise(INSOMNIA, 15, clump=4); r = random.Random(65)
    for cx, cy in ((3, 3), (11, 2), (7, 8), (2, 12), (12, 12)):
        for dx, dy, c in ((0, 0, 3), (1, 0, 2), (0, 1, 2), (-1, 0, 1), (0, -1, 1), (1, 1, 0), (r.choice([-1, 2]), r.choice([1, -1]), 1)):
            im.putpixel(((cx + dx) % 16, (cy + dy) % 16), rgba(AWAKE[c]))
    return im


def mist():
    im = noise(MIST, 66, clump=5); im.putalpha(150)
    return im


def crystal():
    p = {'a': AWAKE[0], 'b': AWAKE[1], 'c': AWAKE[2], 'd': AWAKE[3]}
    return pixels(['................', '........d.......', '.......dcb......', '.......dcb......', '......ddcbb.....', '......dccba.....', '...d..dccba.....', '..dcb.dccba..d..',
        '..dcb.dccba.dcb.', '..dcbadccba.dcb.', '..dcbadccbadcba.', '...cbadccbadcba.', '....badccbacba..', '.....aaccbaaa...', '.......aaa......', '................'], p)


def membrane():
    p = {'a': (30, 28, 58), 'b': (58, 54, 102), 'c': (96, 92, 150), 's': SILVER[2], 'w': (252, 252, 255)}
    return pixels(['................', '..........aaa...', '........aabbca..', '......aabbbsca..', '.....abbwbbbca..', '....abbbbbbba...', '...abcbbsbba....', '...abbbbbbba....',
        '..abbbswbbba....', '..abcbbbbba.....', '.abbbbbbsba.....', '.abbsbbbba......', '.abbbbbaa.......', '..abbaa.........', '...aa...........', '................'], p)


def essence():
    p = {"d": (104, 84, 30), "a": (196, 156, 60), "b": (238, 206, 112), "w": (255, 248, 214), "g": (214, 178, 96)}
    return pixels(['................', '.......g........', '......gbg.......', '......gbg.......', '.....gdbdg......', '.....dabad......', '....dabbbad.....', '...dabbwbbad....',
        '...dabwwwbad....', '..gdabbwbbadg...', '...dabbwbbad....', '....dabbbad.....', '.....ddddd......', '......ggg.......', '................', '................'], p)


def gear_item():
    p = {'d': (62, 74, 112), 'a': (92, 110, 156), 'b': (134, 156, 200), 'w': (196, 214, 242)}
    return pixels(['................', '......bb........', '..bb..bw..bb....', '..bwbbbbbbwb....', '...bbwwwbbb.....', '...bwbaabbb.....', '.bbbba..abbbb...', '.bwbb....abbd...',
        '.abbb....abbd...', '.aabbb..abbdd...', '...abbaabbd.....', '...abbbbbdd.....', '..abdaabddbd....', '..dd..ab..dd....', '......dd........', '................'], p)


VIGIL = {'o': (34, 36, 66), 'd': (58, 64, 108), 'm': (88, 98, 150), 'l': (134, 148, 200), 'w': (206, 216, 246), 'g': (196, 156, 60), 'y': (250, 222, 132), 's': (92, 74, 62), 'k': (58, 46, 40)}
VIGIL_ICONS = {
    'sword': ['.............ooo', '............olwo', '...........olwlo', '..........olwlo.', '.........olwlo..', '........olwlo...', '.......olwlo....', '..oo..olwlo.....', '..ogoolwlo......', '...ogymlo.......', '...oygyo........', '....osgyo.......', '...oskogo.......', '.ogsko.oo.......', '.oygo...........', '..oo............'],
    'pickaxe': ['.....ooooo......', '....olwwwloo....', '.....ooolwmgo...', '........ogymoo..', '........osyglmo.', '.......osk.oolwo', '......osko..olwo', '.....osko...olwo', '....osko....olwo', '...osko.....olwo', '..osko.......olo', '.osko.........o.', '.oko............', '..o.............', '................', '................'],
    'helmet': ['................', '................', '.....oooooo.....', '....olwwllmo....', '...olwlgyllmo...', '..olllgyygmmdo..', '..ollmgyygmmdo..', '..olmmmggmmddo..', '..olmooooooddo..', '..olmo....oddo..', '..ommo....oddo..', '..oggo....oggo..', '...oo......oo...', '................', '................', '................'],
    'chestplate': ['................', '.ooo........ooo.', 'olwloo....oollmo', 'olwllooooooolmmo', 'ogglwllgyllmmggo', '.oolllgyygmmdoo.', '...ollgyygmdo...', '...olllgymmdo...', '...ollmmmmddo...', '...olmmmmmddo...', '...ollmmmmddo...', '...ogggggggo....', '...olmmmmddo....', '....oooooooo....', '................', '................'],
    'leggings': ['................', '...oooooooooo...', '...oggyyyyggo...', '...olllmmmddo...', '...ollmmmmddo...', '...ollmoommdo...', '...ollmo.ommdo..', '...ollmo.ommdo..', '...olmmo.ommdo..', '...ogymo.ogydo..', '...olmmo.ommdo..', '...olmdo.omddo..', '...olmdo.omddo..', '...ooooo.ooooo..', '................', '................'],
    'boots': ['................', '................', '................', '..oooo....oooo..', '..ogyo....ogyo..', '..olmo....olmo..', '..olmo....olmo..', '..olmo....olmo..', '..olmdo..odlmo..', '.oolmdo..odlmoo.', 'olllmdo..odlmmdo', 'olmmmdo..odmmmdo', 'ogggggo..ogggggo', '.ooooo....ooooo.', '................', '................'],
}


def vigil_armor(legs):
    """Textura vestida, 64x32, no desenho de caixas do jogo."""
    im = Image.new('RGBA', (64, 32)); r = random.Random(71 if legs else 70)
    def box(x, y, w, h, d, top=0, bottom=None, edge=True):
        """Faces laterais de uma caixa em (x, y): direita, frente, esquerda, costas. Só as linhas de top a bottom."""
        bottom = h if bottom is None else bottom
        for i in range(2 * (w + d)):
            for j in range(top, bottom):
                c = 'mmdml'[r.randrange(5)]
                if edge and j in (top, bottom - 1): c = 'g' if (i + j) % 5 else 'y'
                elif i in (0, d, d + w, 2 * d + w): c = 'l'
                im.putpixel((x + i, y + d + j), rgba(VIGIL[c]))
        if top == 0:
            for i in range(w):
                for j in range(d): im.putpixel((x + d + i, y + j), rgba(VIGIL['lmmd'[r.randrange(4)]]))
    def gem(x, y):
        for dx, dy, c in ((0, -1, 'y'), (-1, 0, 'y'), (0, 0, 'w'), (1, 0, 'g'), (0, 1, 'g')): im.putpixel((x + dx, y + dy), rgba(VIGIL[c]))
    if legs:
        box(16, 16, 8, 12, 4, top=7); box(0, 16, 4, 12, 4, bottom=10)
        return im
    box(0, 0, 8, 8, 8)
    for x in range(9, 15):
        for y in range(12, 16): im.putpixel((x, y), (0, 0, 0, 0))
    gem(12, 10)
    box(16, 16, 8, 12, 4, bottom=11); gem(24, 23); gem(36, 23)
    box(40, 16, 4, 12, 4, bottom=6)
    box(0, 16, 4, 12, 4, top=7)
    for i in range(4):
        for j in range(4): im.putpixel((8 + i, 16 + j), rgba(VIGIL['d']))
    return im


def hourglass():
    p = {'k': (58, 46, 40), 'g': (196, 156, 60), 'y': (250, 222, 132), 'c': (150, 190, 214), 'w': (226, 242, 250), 's': SAND[2], 'd': SAND[1]}
    return pixels(['................', '...kkkkkkkkkk...', '...gyyyyyyygg...', '...kkkkkkkkkk...', '....cw....cc....', '....cwssssdc....', '.....cwssdc.....', '......cssc......',
        '......cs.c......', '.....cwsd.c.....', '....cw.sd..c....', '....cwsssddc....', '...kkkkkkkkkk...', '...gyyyyyyygg...', '...kkkkkkkkkk...', '................'], p)


def pendulum():
    p = {'k': (44, 46, 70), 'i': (120, 126, 150), 'd': (92, 110, 156), 'b': (134, 156, 200), 'g': (196, 156, 60), 'y': (250, 222, 132), 'w': (252, 248, 230)}
    return pixels(['..kk........kk..', '.ki..........ik.', '.ik..........ki.', '..ki........ik..', '...kik.gg.kik...', '.....kigygik....', '......kgyk......', '.......gy.......',
        '.......gy.......', '......dggd......', '.....dbbbbd.....', '....dbwwgwbd....', '....dbwggwbd....', '....dbwwwwbd....', '.....dbbbbd.....', '......dddd......'], p)


MANTLE = {'o': (120, 132, 170), 'd': (176, 188, 220), 'm': (212, 222, 242), 'l': (236, 242, 252), 'w': (255, 255, 255), 's': (62, 54, 104), 'v': (110, 98, 168), 'c': (112, 208, 214)}


def cloud_mantle():
    return pixels(['................', '....oo....oo....', '..oolwooooowoo..', '.olwllssssllwlo.', '.olwlsvccvslwmo.', 'olllmlsvvslmlmdo', 'olmmlwlsslwlmmdo', 'oldmolwllwlodmdo',
        '.oo.olllmlmo.oo.', '....ollmllmo....', '...olwlmlwmdo...', '...ollmmlmmdo...', '..olwlmdlwmddo..', '..olmdollmodmo..', '...oo.oddo.oo...', '.......oo.......'], MANTLE)


def cloud_mantle_worn():
    im = Image.new('RGBA', (64, 32)); r = random.Random(72)
    def box(x, y, w, h, d, bottom, top):
        for i in range(2 * (w + d)):
            edge = bottom - (0, 1, 2, 1)[i % 4]
            for j in range(edge):
                c = 'sv'[r.randrange(4) == 0] if j == 0 and top == 's' else 'd' if j >= edge - 1 else 'lwmlwl'[r.randrange(6)]
                im.putpixel((x + i, y + d + j), rgba(MANTLE[c]))
        for i in range(w):
            for j in range(d): im.putpixel((x + d + i, y + j), rgba(MANTLE[top if top == 's' else 'lw'[r.randrange(2)]]))
    box(16, 16, 8, 12, 4, 12, 's'); box(40, 16, 4, 12, 4, 7, 'l')
    for x, y, c in ((23, 20, 'c'), (24, 20, 'c'), (23, 21, 'v'), (24, 21, 'v')): im.putpixel((x, y), rgba(MANTLE[c]))
    return im


def main():
    save(cloud_mantle(), 'item/cloud_mantle'); save(cloud_mantle_worn(), 'entity/equipment/humanoid/cloud_mantle')
    save(hourglass(), 'item/dream_hourglass'); save(pendulum(), 'item/return_pendulum')
    for name, rows in VIGIL_ICONS.items(): save(pixels([row.ljust(16, '.')[:16] for row in rows], VIGIL), f'item/wakefulness_{name}')
    save(vigil_armor(False), 'entity/equipment/humanoid/wakefulness'); save(vigil_armor(True), 'entity/equipment/humanoid_leggings/wakefulness')
    save(planks(), 'block/dream_planks'); save(bark(False), 'block/dream_log'); save(bark(True), 'block/stripped_dream_log')
    save(log_top(False), 'block/dream_log_top'); save(log_top(True), 'block/stripped_dream_log_top')
    save(noise(DIRT, 11), 'block/dream_dirt'); save(noise(GRASS, 12), 'block/dream_grass_block_top'); save(grass_side(), 'block/dream_grass_block_side')
    save(noise(STONE, 14, clump=4), 'block/dream_stone'); save(noise(INSOMNIA, 15, clump=4), 'block/insomnia_stone')
    save(leaves(), 'block/dream_leaves'); save(sapling(), 'block/dream_sapling'); save(noise(CLOUD, 17, clump=5), 'block/dense_cloud')
    save(lavender(), 'block/spectral_lavender')
    for i, n in enumerate(('bottom', 'middle', 'top')): save(giant(i), 'block/giant_spectral_lavender_' + n)
    save(door(True), 'block/dream_door_top'); save(door(False), 'block/dream_door_bottom'); save(door_item(), 'item/dream_door'); save(trapdoor(), 'block/dream_trapdoor')
    save(catcher(), 'block/dream_catcher'); save(bell(), 'item/spectral_hand_bell')

    save(dead_bark(), 'block/paralysis_log'); save(dead_top(), 'block/paralysis_log_top'); save(planks(DEAD), 'block/paralysis_planks')
    save(polished(), 'block/polished_insomnia_stone'); save(bricks(), 'block/insomnia_bricks'); save(cobweb(), 'block/spectral_cobweb')
    save(gear(True), 'block/stone_gear_front'); save(gear(False), 'block/stone_gear_side'); save(ore(), 'block/wakefulness_ore'); save(crystal(), 'item/wakefulness_crystal')
    save(noise(SAND, 67, clump=2), 'block/time_sand'); save(mist(), 'block/solid_mist'); save(membrane(), 'item/stellar_membrane'); save(essence(), 'item/wakefulness_essence'); save(gear_item(), 'item/spectral_gear')


if __name__ == '__main__': main()
