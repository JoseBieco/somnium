"""Gera as texturas 16x16 dos blocos e itens. Rodar da raiz do projeto: python docs/ferramentas/texturas.py"""
import random
from PIL import Image

OUT = 'common/src/main/resources/assets/somnium/textures/'
WOOD = [(74, 60, 112), (94, 78, 136), (120, 102, 164), (139, 121, 183), (160, 143, 201)]
BARK = [(52, 44, 78), (66, 57, 96), (82, 72, 115), (98, 88, 133)]
DIRT = [(76, 71, 99), (86, 81, 110), (95, 90, 120), (108, 103, 134), (122, 117, 148)]
GRASS = [(112, 140, 172), (128, 155, 185), (143, 169, 196), (160, 186, 209), (182, 205, 222)]
STONE = [(140, 134, 162), (155, 149, 176), (169, 163, 189), (184, 178, 202)]
INSOMNIA = [(40, 33, 54), (56, 47, 72), (72, 61, 89), (90, 77, 108), (112, 97, 130)]
LEAF = [(150, 128, 190), (176, 154, 212), (200, 181, 230), (222, 208, 243), (240, 231, 252)]
CLOUD = [(206, 212, 234), (222, 227, 243), (236, 240, 250), (250, 251, 255)]
STEM = [(70, 104, 118), (92, 132, 142), (120, 160, 166)]
BLOOM = [(118, 84, 196), (150, 112, 226), (184, 150, 245), (220, 200, 255)]
SILVER = [(96, 100, 128), (150, 156, 184), (200, 206, 226), (240, 244, 255)]
GOLD = [(150, 112, 60), (206, 164, 92), (243, 214, 140)]
DEAD = [(20, 16, 28), (33, 27, 44), (47, 39, 61), (64, 54, 80), (86, 74, 104)]
EYE = [(74, 34, 122), (138, 70, 214), (190, 132, 255), (240, 222, 255)]
PALE = [(74, 66, 90), (112, 103, 128), (152, 143, 166), (196, 188, 206)]
WEB = [(104, 96, 128), (150, 142, 174), (198, 192, 216)]
GEAR = [(44, 42, 56), (68, 66, 84), (94, 92, 112), (124, 122, 144)]
SAND = [(150, 112, 66), (184, 142, 86), (212, 172, 112), (236, 206, 148)]
MIST = [(132, 120, 160), (164, 152, 190), (200, 190, 220)]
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
            if pal.get(ch): im.putpixel((x, y), rgba(pal[ch]))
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


def facets(pal, seed, cells=7):
    """Pedra lascada: cada célula é um plano, com quina clara do lado da luz e sombra do outro. Repete sem emenda."""
    r = random.Random(seed); im = new()
    points = [(r.uniform(0, 16), r.uniform(0, 16), r.choice((1, 2, 2, 3))) for _ in range(cells)]

    def owner(x, y):
        def far(p):
            dx, dy = abs(x - p[0]) % 16, abs(y - p[1]) % 16
            return min(dx, 16 - dx) ** 2 + (1.5 * min(dy, 16 - dy)) ** 2  # mais largo que alto, como camadas
        return min(points, key=far)
    for y in range(16):
        for x in range(16):
            cell = owner(x, y); tone = cell[2]
            if owner((x + 1) % 16, (y + 1) % 16) is not cell: tone = 0 if tone < 3 else 1
            elif owner((x - 1) % 16, (y - 1) % 16) is not cell: tone += 1
            elif r.random() < .1: tone += r.choice((-1, 1))
            im.putpixel((x, y), rgba(pal[max(0, min(len(pal) - 1, tone))]))
    return im


def shut_eye(im, line, lid):
    """Pálpebra fechada, com cílios para baixo."""
    for x, y in ((3, 7), (4, 8), (5, 9), (6, 9), (7, 9), (8, 9), (9, 9), (10, 9), (11, 8), (12, 7), (4, 10), (7, 11), (8, 11), (11, 10)): im.putpixel((x, y), rgba(line))
    for x, y in ((4, 6), (5, 7), (6, 8), (7, 8), (8, 8), (9, 8), (10, 7), (11, 6), (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6)): im.putpixel((x, y), rgba(lid))
    return im


def dead_bark():
    """Fibras torcidas, como músculo travado: feixes que ondulam juntos."""
    import math
    r = random.Random(61); im = new()
    beams = [(3, 1), (4, 0), (2, 1), (4, 1), (3, 0)]
    tones = [t for width, base in beams for t in [base + 2] + [base + 1] * (width - 2) + [0]]
    for y in range(16):
        shift = round(1.4 * math.sin(math.tau * y / 16))
        for x in range(16):
            tone = tones[(x + shift) % 16]
            if r.random() < .12: tone += r.choice((-1, 1))
            im.putpixel((x, y), rgba(DEAD[max(0, min(4, tone))]))
    return im


OPEN_EYE = ['................', '................', '................', '................', '....oooooooo....', '...okkkaakkko...', '..okkkabbakkko..', '..okkabccbakko..',
            '..okkabccbakko..', '..oLkkabbakkLo..', '...oLkkaakkLo...', '....oLLLLLLo....', '.....o.oo.o.....', '................', '................', '................']


def open_eye():
    im = dead_bark(); im.alpha_composite(pixels(OPEN_EYE, {'o': DEAD[0], 'k': (12, 8, 20), 'a': EYE[0], 'b': EYE[1], 'c': (12, 8, 20), 'L': DEAD[4]}))
    return im


def eye_light(): return pixels(OPEN_EYE, {'a': EYE[1], 'b': EYE[2]})


def dead_top():
    import math
    r = random.Random(9); im = new()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 6.6, y - 8.4
            ring = math.hypot(dx, dy) + .7 * math.sin(3 * math.atan2(dy, dx))
            tone = (4, 3, 2, 3)[int(ring * .9) % 4]
            if x in (0, 15) or y in (0, 15): tone = r.choice((0, 1, 1))
            if ring < 1.4: tone = 0
            if 0 < dx < 8 and abs(dy - dx * .35) < .6: tone = 0  # racha do cerne até a casca
            im.putpixel((x, y), rgba(DEAD[tone]))
    return im


def bevel(im, x0, y0, x1, y1, pal, seed):
    """Placa com quina clara em cima e à esquerda, sombra embaixo e à direita, e um lascado."""
    r = random.Random(seed)
    for y in range(y0, y1):
        for x in range(x0, x1):
            tone = 2 + (r.random() < .14) - (r.random() < .14)
            if y == y0 or x == x0: tone = 3 + (y == y0 and r.random() < .5)
            if y == y1 - 1 or x == x1 - 1: tone = 1
            im.putpixel((x % 16, y), rgba(pal[tone]))
    cx = r.choice((x0, x1 - 1)); im.putpixel((cx % 16, y1 - 1), rgba(pal[0]))
    return im


def polished():
    im = bevel(new(), 0, 0, 16, 16, INSOMNIA, 62)
    for i in range(4, 12):  # moldura rebaixada
        for p in ((i, 4), (4, i)): im.putpixel(p, rgba(INSOMNIA[1]))
        for p in ((i, 11), (11, i)): im.putpixel(p, rgba(INSOMNIA[3]))
    return im


def bricks():
    im = Image.new('RGBA', (16, 16), rgba((26, 20, 36)))
    for row, (y, start) in enumerate(((0, 0), (4, 4), (8, 0), (12, 4))):
        for k in range(2): bevel(im, start + k * 8, y, start + k * 8 + 7, y + 3, INSOMNIA, 63 + row * 2 + k)
    return im


def cobweb():
    """Teia rasgada: fios finos de um centro fora do meio, com arcos que cedem."""
    im = new(); cx, cy = 6, 6
    ends = [(0, 0), (8, 0), (15, 1), (15, 9), (13, 15), (6, 15), (0, 12), (0, 6)]

    def thread(a, b, color):
        n = max(abs(a[0] - b[0]), abs(a[1] - b[1]), 1)
        for i in range(n + 1): im.putpixel((round(a[0] + (b[0] - a[0]) * i / n), round(a[1] + (b[1] - a[1]) * i / n)), rgba(color))
    for ring, color in ((.8, WEB[0]), (.45, WEB[1])):
        spots = [(round(cx + (x - cx) * ring), round(cy + (y - cy) * ring)) for x, y in ends]
        for i, spot in enumerate(spots):
            if (i, ring) in ((3, .8), (6, .8)): continue  # rasgos
            other = spots[(i + 1) % 8]
            middle = (round((spot[0] + other[0]) / 2 * .85 + cx * .15), round((spot[1] + other[1]) / 2 * .85 + cy * .15))
            thread(spot, middle, color); thread(middle, other, color)
    for end in ends: thread((cx, cy), end, WEB[1])
    im.putpixel((cx, cy), rgba(WEB[2])); im.putpixel((3, 10), rgba(WEB[2])); im.putpixel((11, 4), rgba(WEB[2]))
    return im


def fingers():
    """Dedos Pálidos: uma mão de pedra saindo do chão."""
    return pixels(['................', '................', '................', '......d.........', '......cb..d.....', '...d..cb..cb....', '...cb.cb..cb....', '...cb.ca..cb.d..',
        '...ca.cb..ca.cb.', '...cb.cb..cb.cb.', '...cb.cb.cb..ca.', '....cbcbbcb.cb..', '....ccccccbccb..', '.....cbcccccb...', '.....bcccbcb....', '....abbbbbbba...'], dict(zip('abcd', PALE)))


SLEEPLESS = ['................', '................', '.....l.ll.l.....', '....llllllll....', '...lwwwaawwwl...', '..lwwwabbawwwl..', '..lwwabccbawwl..', '...lwwabbawwl...',
             '....lwwaawwl....', '.....llllll.....', '.......s........', '.......s........', '......s.........', '..s...s...s.....', '...ss.s.ss......', '....sssss.......']


def sleepless(light):
    if light: return pixels(SLEEPLESS, {'a': EYE[1], 'b': EYE[2]})
    return pixels(SLEEPLESS, {'l': DEAD[3], 'w': PALE[3], 'a': EYE[0], 'b': EYE[1], 'c': (18, 10, 28), 's': DEAD[2]})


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
    im = facets(INSOMNIA, 15)
    for x, y in ((2, 2), (9, 1), (5, 8), (11, 9), (1, 11)):  # lascas em pé, com a face clara à esquerda
        for dx, dy, tone in ((1, 0, 3), (0, 1, 3), (1, 1, 2), (2, 1, 1), (0, 2, 2), (1, 2, 2), (2, 2, 0), (1, 3, 1), (2, 3, 0)): im.putpixel((x + dx, y + dy), rgba(AWAKE[tone]))
        im.putpixel((x + 3, y + 2), rgba(INSOMNIA[0])); im.putpixel((x + 1, min(15, y + 4)), rgba(INSOMNIA[0]))
    return im


def mist(frames=16):
    """Fios de névoa que andam para o lado: uma tira de quadros para a animação do jogo."""
    import math
    strip = Image.new('RGBA', (16, 16 * frames))
    for f in range(frames):
        t = math.tau * f / frames
        for y in range(16):
            for x in range(16):
                u, v = math.tau * x / 16, math.tau * y / 16
                wave = math.sin(u + 2 * v + t) * .5 + math.sin(2 * v - u + 1.3 * math.sin(u - t)) * .6 + math.sin(3 * v + u + t + 2) * .3
                level = min(max((wave + 1.4) / 2.8, 0), 1)
                strip.putpixel((x, f * 16 + y), rgba(tuple(round(a + (b - a) * level) for a, b in zip(MIST[0], MIST[1])), 140 + round(level * 5) * 6))
    return strip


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
    save(noise(STONE, 14, clump=4), 'block/dream_stone'); save(facets(INSOMNIA, 15), 'block/insomnia_stone'); save(facets(INSOMNIA, 28), 'block/insomnia_stone_2'); save(shut_eye(facets(INSOMNIA, 15), INSOMNIA[0], INSOMNIA[3]), 'block/insomnia_stone_eye')
    save(leaves(), 'block/dream_leaves'); save(sapling(), 'block/dream_sapling'); save(noise(CLOUD, 17, clump=5), 'block/dense_cloud')
    save(lavender(), 'block/spectral_lavender')
    for i, n in enumerate(('bottom', 'middle', 'top')): save(giant(i), 'block/giant_spectral_lavender_' + n)
    save(door(True), 'block/dream_door_top'); save(door(False), 'block/dream_door_bottom'); save(door_item(), 'item/dream_door'); save(trapdoor(), 'block/dream_trapdoor')
    save(catcher(), 'block/dream_catcher'); save(bell(), 'item/spectral_hand_bell')

    save(shut_eye(dead_bark(), DEAD[0], DEAD[4]), 'block/paralysis_log_shut'); save(open_eye(), 'block/paralysis_log_open'); save(eye_light(), 'block/paralysis_log_eye_light')
    save(fingers(), 'block/pale_fingers'); save(sleepless(False), 'block/sleepless_eye'); save(sleepless(True), 'block/sleepless_eye_light')
    save(dead_bark(), 'block/paralysis_log'); save(dead_top(), 'block/paralysis_log_top'); save(planks(DEAD), 'block/paralysis_planks')
    save(polished(), 'block/polished_insomnia_stone'); save(bricks(), 'block/insomnia_bricks'); save(cobweb(), 'block/spectral_cobweb')
    save(gear(True), 'block/stone_gear_front'); save(gear(False), 'block/stone_gear_side'); save(ore(), 'block/wakefulness_ore'); save(crystal(), 'item/wakefulness_crystal')
    save(noise(SAND, 67, clump=2), 'block/time_sand'); save(mist(), 'block/solid_mist'); save(membrane(), 'item/stellar_membrane'); save(essence(), 'item/wakefulness_essence'); save(gear_item(), 'item/spectral_gear')


if __name__ == '__main__': main()
