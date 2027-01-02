"""Gera as texturas 16x16 dos blocos e itens. Rodar da raiz do projeto: python docs/ferramentas/texturas.py"""
import math
import os
import random
from PIL import Image, ImageDraw

OUT = 'common/src/main/resources/assets/somnium_insomnia_plane/textures/'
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


def icon():
    """Ícone do mod: um olho que não fecha, com um relógio no lugar da íris. De um lado o Sonho, do outro o Pesadelo."""
    n = 64
    im = Image.new('RGBA', (n, n))
    r = random.Random(4)
    day, night = [(151, 164, 234), (176, 178, 240), (206, 196, 246), (232, 216, 250)], [(20, 14, 34), (32, 22, 52), (48, 32, 72), (66, 42, 92)]
    for y in range(n):
        for x in range(n):
            edge = 32 + round(3 * math.sin(y * .35) + 1.5 * math.sin(y * .9))
            pal = day if x < edge else night
            im.putpixel((x, y), rgba(pal[min(3, int((y + (x * 7 + y * 3) % 5) / n * 3.7))]))
    for cx, cy, w in ((10, 14, 9), (21, 8, 6), (8, 52, 10), (22, 57, 8)):  # nuvens
        for y in range(-3, 3):
            for x in range(-w, w + 1):
                if (x / w) ** 2 + (y / 3) ** 2 < 1 and cx + x < 30: im.putpixel((max(0, cx + x), cy + y), rgba(CLOUD[3 if y < 0 else 1]))
    for _ in range(16): im.putpixel((r.randrange(38, 63), r.choice([*range(2, 17), *range(48, 62)])), rgba(EYE[r.choice((2, 3))]))
    for y in range(n):
        for x in range(n):
            dx, dy = x - 31.5, y - 31.5
            lid = 19 * (1 - (abs(dx) / 30) ** 1.9) if abs(dx) < 30 else -1
            far = math.hypot(dx, dy)
            if abs(dy) > lid + 2.6: continue
            if abs(dy) > lid: color = GOLD[1] if dx < 0 else EYE[1]
            elif abs(dy) > lid - 1.5: color = (60, 40, 92) if dx < 0 else (12, 8, 20)
            elif far > 17: color = (244, 240, 255) if far < 22 else (212, 204, 236)
            elif far > 15: color = GOLD[2 if dy < 0 else 1]
            elif far > 13.6: color = (52, 30, 84)
            else: color = EYE[2] if far > 12 else EYE[1] if far > 8 else (98, 48, 164) if far > 4.5 else (46, 20, 80)
            im.putpixel((x, y), rgba(color))
    for h in range(12):  # horas
        a = h * math.pi / 6
        for d in ((10.5, 11.5) if h % 3 == 0 else (11.5,)): im.putpixel((round(31.5 + d * math.sin(a)), round(31.5 - d * math.cos(a))), rgba(EYE[3]))
    for angle, size in ((-55, 6.5), (25, 9.5)):  # ponteiros
        a = math.radians(angle)
        for k in range(int(size * 2)):
            for off in (0, .8): im.putpixel((round(31.5 + k / 2 * math.sin(a) + off * math.cos(a)), round(31.5 - k / 2 * math.cos(a) + off * math.sin(a))), rgba(GOLD[2]))
    for x, y in ((25, 24), (26, 24), (25, 25)): im.putpixel((x, y), (255, 255, 255, 255))
    im.resize((256, 256), Image.NEAREST).save('common/src/main/resources/assets/somnium_insomnia_plane/icon.png')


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


def pixels(rows, pal):
    im = new()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if pal.get(ch): im.putpixel((x, y), rgba(pal[ch]))
    return im


def door_item():
    im = new(); t, b = door(True), door(False)
    full = Image.new('RGBA', (16, 32)); full.paste(t, (0, 0)); full.paste(b, (0, 16))
    im.paste(full.resize((8, 16), 0), (4, 0)); return im


def catcher():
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


def ore():
    im = facets(INSOMNIA, 15)
    for x, y in ((2, 2), (9, 1), (5, 8), (11, 9), (1, 11)):  # lascas em pé, com a face clara à esquerda
        for dx, dy, tone in ((1, 0, 3), (0, 1, 3), (1, 1, 2), (2, 1, 1), (0, 2, 2), (1, 2, 2), (2, 2, 0), (1, 3, 1), (2, 3, 0)): im.putpixel((x + dx, y + dy), rgba(AWAKE[tone]))
        im.putpixel((x + 3, y + 2), rgba(INSOMNIA[0])); im.putpixel((x + 1, min(15, y + 4)), rgba(INSOMNIA[0]))
    return im


def mist(frames=16):
    """Fios de névoa que andam para o lado: uma tira de quadros para a animação do jogo."""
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


VIGIL = {'o': (34, 36, 66), 'd': (58, 64, 108), 'm': (88, 98, 150), 'l': (134, 148, 200), 'w': (206, 216, 246), 'g': (196, 156, 60), 'y': (250, 222, 132), 's': (92, 74, 62), 'k': (58, 46, 40)}
VIGIL_ICONS = {
    'sword': ['.............ooo', '............olwo', '...........olwlo', '..........olwlo.', '.........olwlo..', '........olwlo...', '.......olwlo....', '..oo..olwlo.....', '..ogoolwlo......', '...ogymlo.......', '...oygyo........', '....osgyo.......', '...oskogo.......', '.ogsko.oo.......', '.oygo...........', '..oo............'],
    'pickaxe': ['.....ooooo......', '....olwwwloo....', '.....ooolwmgo...', '........ogymoo..', '........osyglmo.', '.......osk.oolwo', '......osko..olwo', '.....osko...olwo', '....osko....olwo', '...osko.....olwo', '..osko.......olo', '.osko.........o.', '.oko............', '..o.............', '................', '................'],
    'helmet': ['................', '................', '.....oooooo.....', '....olwwllmo....', '...olwlgyllmo...', '..olllgyygmmdo..', '..ollmgyygmmdo..', '..olmmmggmmddo..', '..olmooooooddo..', '..olmo....oddo..', '..ommo....oddo..', '..oggo....oggo..', '...oo......oo...', '................', '................', '................'],
    'chestplate': ['................', '.ooo........ooo.', 'olwloo....oollmo', 'olwllooooooolmmo', 'ogglwllgyllmmggo', '.oolllgyygmmdoo.', '...ollgyygmdo...', '...olllgymmdo...', '...ollmmmmddo...', '...olmmmmmddo...', '...ollmmmmddo...', '...ogggggggo....', '...olmmmmddo....', '....oooooooo....', '................', '................'],
    'leggings': ['................', '...oooooooooo...', '...oggyyyyggo...', '...olwlmmmmdo...', '...ollmmmmddo...', '...ollmoommdo...', '...olmdoolmdo...', '...olmo..olmo...', '...ollo..olmo...', '...ogyo..ogyo...', '...ollo..olmo...', '...olmo..omdo...', '...olmo..omdo...', '...oooo..oooo...', '................', '................'],
    'boots': ['................', '................', '................', '..oooo....oooo..', '..ogyo....ogyo..', '..olmo....olmo..', '..olmo....olmo..', '..olmo....olmo..', '..olmdo..odlmo..', '.oolmdo..odlmoo.', 'olllmdo..odlmmdo', 'olmmmdo..odmmmdo', 'ogggggo..ogggggo', '.ooooo....ooooo.', '................', '................'],
}


def vigil_armor(legs):
    """Textura vestida, 64x32, no desenho de caixas do jogo."""
    im = Image.new('RGBA', (64, 32))
    def box(x, y, w, h, d, top=0, bottom=None, edge=True):
        """Faces laterais de uma caixa em (x, y): direita, frente, esquerda, costas. Só as linhas de top a bottom."""
        bottom = h if bottom is None else bottom
        for i in range(2 * (w + d)):
            for j in range(top, bottom):
                c = 'l' if j - top < 2 else 'd' if j % 4 == 3 or j > bottom - 3 else 'm'  # placas sobrepostas
                if edge and j in (top, bottom - 1): c = 'g' if (i + j) % 5 else 'y'
                elif i in (0, d, d + w, 2 * d + w): c = 'l'
                im.putpixel((x + i, y + d + j), rgba(VIGIL[c]))
        if top == 0:
            for i in range(w):
                for j in range(d): im.putpixel((x + d + i, y + j), rgba(VIGIL['w' if i + j < 3 else 'l' if i + j < w else 'm']))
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


def cloud_mantle_worn():
    im = Image.new('RGBA', (64, 32))
    def box(x, y, w, h, d, bottom, top):
        for i in range(2 * (w + d)):
            edge = bottom - (0, 1, 2, 1)[i % 4]
            for j in range(edge):
                c = 'sv'[i % 4 == 0] if j == 0 and top == 's' else 'd' if j >= edge - 1 else 'wlmdml'[(i + j // 5) % 6]
                im.putpixel((x + i, y + d + j), rgba(MANTLE[c]))
        for i in range(w):
            for j in range(d): im.putpixel((x + d + i, y + j), rgba(MANTLE[top if top == 's' else 'lw'[(i + j) % 3 == 0]]))
    box(16, 16, 8, 12, 4, 12, 's'); box(40, 16, 4, 12, 4, 7, 'l')
    for x, y, c in ((23, 20, 'c'), (24, 20, 'c'), (23, 21, 'v'), (24, 21, 'v')): im.putpixel((x, y), rgba(MANTLE[c]))
    return im


STONES = [(118, 110, 142), (142, 135, 164), (163, 156, 184), (182, 176, 201), (206, 201, 222)]
FLEECE = [(178, 168, 212), (202, 194, 228), (222, 216, 240), (238, 234, 250), (252, 250, 255)]
VAPOR = [(176, 188, 224), (202, 212, 238), (222, 229, 246), (240, 243, 252), (255, 255, 255)]
CROWN = [(178, 138, 224), (204, 164, 240), (224, 190, 250), (240, 214, 255), (255, 240, 255)]
BLADE = [(74, 104, 148), (102, 136, 174), (134, 166, 196), (168, 196, 216), (208, 228, 238)]
RUNE, HALO = (255, 226, 150), (222, 164, 84)
CLOCK = [(58, 40, 32), (104, 72, 40), (156, 112, 54), (204, 160, 84), (240, 210, 136)]


def puffs(pal, seed, count, radius, gaps=False):
    """Bolas fofas que se sobrepõem, luz do alto à esquerda. Repete sem emenda; `gaps` fura onde nenhuma bola chega."""
    r = random.Random(seed); im = new()
    balls = [(r.uniform(0, 16), r.uniform(0, 16), radius * r.uniform(.75, 1.2)) for _ in range(count)]
    for y in range(16):
        for x in range(16):
            tone, inside = 0, False
            for cx, cy, size in balls:
                dx, dy = (x - cx + 8) % 16 - 8, (y - cy + 8) % 16 - 8
                d = math.hypot(dx, dy) / size
                if d <= 1: tone, inside = 2.6 - (dx + dy) / size * 1.5 - (1.2 if d > .82 and dx + dy > 0 else 0), True
            # O furo guarda a cor: no modo gráfico rápido o jogo ignora a transparência.
            im.putpixel((x, y), rgba(pal[max(0, min(len(pal) - 1, round(tone)))], 255 if inside or not gaps else 0))
    return im


def blades(im, pal, seed, count, low, high, base=16):
    """Folhas de capim que nascem em `base`: escuras no pé, claras na ponta."""
    r = random.Random(seed)
    for i in range(count):
        x, height, lean = (i * 16 / count + r.uniform(0, 1.6)) % 16, r.randint(low, high), r.uniform(-.35, .35)
        for k in range(height):
            t = k / max(1, height - 1)
            im.putpixel((int(x + lean * k * t) % 16, base - 1 - k), rgba(pal[min(len(pal) - 1, int(t * len(pal)))]))
    return im


def grass_top():
    im = puffs([(118, 151, 186), (128, 160, 192), (138, 170, 199), (148, 179, 205)], 12, 14, 4); r = random.Random(12)
    for _ in range(18):
        x, y, tone = r.randrange(16), r.randrange(16), r.choice((2, 3, 3))
        for k in range(r.choice((2, 3))): im.putpixel((x, (y + k) % 16), rgba(BLADE[max(0, tone - k)]))
    for x, y in ((3, 4), (12, 10), (7, 14)): im.putpixel((x, y), rgba(LEAF[3]))
    return im


def grass_side():
    im = facets(DIRT, 11, 10); r = random.Random(13)
    for x in range(16):
        deep = r.choice((3, 4, 4, 5, 6))
        for y in range(deep): im.putpixel((x, y), rgba(BLADE[4 if y == 0 and x % 3 else 3 if y < 2 else 2 if y < deep - 1 else 1]))
        im.putpixel((x, deep), rgba(DIRT[0]))
    return im


def boards(pal=WOOD):
    """Tábuas com veio contínuo, quina clara em cima e um nó em redemoinho."""
    r = random.Random(3); im = new()
    for row in range(4):
        joint = (5, 13, 3, 10)[row]; phase = r.uniform(0, 6)
        for y in range(4):
            for x in range(16):
                grain = math.sin(x * math.tau / 16 * 2 + phase + y * 1.9)
                tone = 0 if y == 3 else 3 if y == 0 else 2 + (grain > .55) - (grain < -.6)
                if x == joint and y < 3: tone = 0
                elif x == (joint + 1) % 16 and y < 3: tone = min(4, tone + 1)
                im.putpixel((x, row * 4 + y), rgba(pal[tone]))
    for dx, dy, tone in ((0, 0, 1), (1, 0, 1), (-1, 1, 1), (2, 1, 1), (0, 1, 0), (1, 1, 3)): im.putpixel((9 + dx, 5 + dy - 1), rgba(pal[tone]))
    return im


def dream_bark(pal, veins=False):
    """Casca em ondas que sobem juntas, como fumaça."""
    im = new()
    for y in range(16):
        for x in range(16):
            u = x + 1.5 * math.sin(math.tau * y / 16) + .6 * math.sin(math.tau * 2 * y / 16 + 1)
            ridge = (u / 16 * 5) % 1
            tone = 0 if ridge < .2 else len(pal) - 1 if ridge < .42 else 2 if ridge < .7 else 1
            if veins:
                if .2 > ridge and int(u / 16 * 5) % 5 in (1, 3) and (y + int(u)) % 16 in range(3, 12): im.putpixel((x, y), rgba((196, 226, 255) if y % 3 else (240, 250, 255)))
            else: im.putpixel((x, y), rgba(pal[tone]))
    return im


def rings(rim):
    im = new()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.2, y - 8
            d = math.hypot(dx, dy) + .5 * math.sin(3 * math.atan2(dy, dx))
            tone = 1 if d < 1.2 else 4 if int(d * .95) % 2 else 3
            im.putpixel((x, y), rgba(rim[(x + y) % 2 + 1] if max(abs(x - 7.5), abs(y - 7.5)) > 7 else WOOD[tone - (max(abs(x - 7.5), abs(y - 7.5)) > 6)]))
    return im


def sapling():
    p = {'k': BARK[0], 'B': WOOD[1], 'b': WOOD[3], '0': CROWN[0], '1': CROWN[1], '2': CROWN[2], '3': CROWN[3], '4': CROWN[4], 'l': (196, 226, 255)}
    return pixels(['................', '......3443......', '....23444332....', '...2344433321...', '..123433322211..', '..112222211110..', '.34431b1110.0...', '2443321b...443..', '1332211Bb.44321.', '.011100kbb33211.', '..l....kbB.110..', '..l.....kb..l...', '.......kbB......', '.......kbB......', '......kbbBk.....', '.....kbBkBbk....'], p)


def lavender():
    im = new()
    for cx, top, sway in ((4, 5, -1), (8, 0, 0), (12, 3, 1)):
        for y in range(top + 5, 16): im.putpixel((cx if y > top + 8 else cx + (sway if y < top + 7 else 0), y), rgba(STEM[1 if y % 3 else 2]))
        for i in range(8):
            x, y = cx + (sway if i < 5 else 0), top + i
            if i == 0: im.putpixel((x, y), rgba(BLOOM[3])); continue
            wide = i % 2 == 1
            im.putpixel((x, y), rgba(BLOOM[2 if wide else 0]))
            if wide:
                im.putpixel((x - 1, y), rgba(BLOOM[3])); im.putpixel((x + 1, y), rgba(BLOOM[1]))
                if y < 15: im.putpixel((x - 1, y + 1), rgba(BLOOM[1])); im.putpixel((x + 1, y + 1), rgba(BLOOM[0]))
    return blades(im, STEM, 42, 9, 2, 5)


def giant(part):
    im = new()
    for y in range(16):
        for x, tone in ((7, 2), (8, 0)): im.putpixel((x, y), rgba(STEM[tone]))
    if part == 0:
        for i in range(7):
            for side in (-1, 1):
                x, y = 7 + (side > 0) + side * (i + 1), 13 - i - (i < 4) + (i > 4) * 2
                im.putpixel((x, y), rgba(STEM[2])); im.putpixel((x, y + 1), rgba(STEM[1])); im.putpixel((x - side, y + 2), rgba(STEM[0]))
        return im
    # Andares de sinos: cada um avança sobre o de baixo e escurece na borda.
    for y in range(16):
        if part == 2 and y < 1: continue
        tier, within = divmod(y, 4)
        width = (2 + tier + within * .7) if part == 2 else 5 + within * .5 - max(0, y - 11) * .9
        for x in range(16):
            off = x - 7.5
            if abs(off) > width: continue
            tone = 3 if off < -width * .35 and within < 2 else 0 if within == 3 or off > width * .7 else 1 if off > width * .15 else 2
            if within == 3 and (x + tier) % 3 == 0: continue
            im.putpixel((x, y), rgba(BLOOM[tone]))
    return im


def tall_grass(bloom):
    im = blades(new(), BLADE, 81, 7, 6, 10); blades(im, BLADE[:4], 82, 6, 4, 7); blades(im, BLADE, 83, 4, 11, 14)
    if bloom:
        for x, y in ((4, 4), (11, 6), (8, 9)):
            for dx, dy, c in ((0, 0, (255, 240, 190)), (-1, 0, LEAF[4]), (1, 0, LEAF[2]), (0, -1, LEAF[4]), (0, 1, LEAF[2])): im.putpixel((x + dx, y + dy), rgba(c))
    return im


def strand():
    """Fio com contas de luz. Emenda em cima e embaixo."""
    im = new()
    for y in range(16): im.putpixel((8 if 3 < y < 11 else 7, y), rgba((150, 170, 226)))
    for x, y, big in ((7, 2, 0), (8, 6, 1), (8, 10, 0), (7, 13, 1)):
        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)): im.putpixel((x + dx, y + dy), rgba((176, 214, 255) if big else (198, 172, 250)))
        im.putpixel((x, y), rgba((255, 255, 255)))
        if big: im.putpixel((x - 1, y - 1), rgba((214, 236, 255)))
    return im


HAND = ['.......k........', '......kwk.......', '......kyk.......', '......kyk.......', '.....kybyk......', '.....kybbk......', '....kyk.kbk.....', '....kyk.kbk.....', '....kybkbak.....', '.....kybak......', '......kyak......', '......kyak......', '......kyak......', '.....kkyakk.....', '....sdkyaksd....', '...sddddddddd...']


def clock_hand(light):
    if light: return pixels([row if 0 < i < 4 else '' for i, row in enumerate(HAND)], {'w': (255, 244, 206), 'y': (255, 196, 96)})
    return pixels(HAND, {'k': CLOCK[0], 'a': CLOCK[1], 'b': CLOCK[2], 'y': CLOCK[3], 'w': CLOCK[4], 's': INSOMNIA[3], 'd': INSOMNIA[1]})


RUNES = (['..#..', '.###.', '#.#.#', '..#..', '..#..', '.#.#.', '#...#'], ['#...#', '.#.#.', '..#..', '.###.', '#...#', '#...#', '.###.'],
         ['.###.', '#....', '#.##.', '#...#', '.###.', '..#..', '..#..'], ['..#..', '.#.#.', '#...#', '#.#.#', '#...#', '.#.#.', '..#..'])


def rune(i):
    """Só os traços acesos."""
    im = new()
    for y, row in enumerate(RUNES[i]):
        for x, ch in enumerate(row):
            if ch == '#': im.putpixel((5 + x, 4 + y), rgba(RUNE if (x + y) % 3 else (255, 248, 220)))
    return im


def frame(i=None):
    """Pedra clara com cantoneiras de ouro e, no meio, o rebaixo da runa."""
    im = bevel(new(), 0, 0, 16, 16, STONES, 90)
    for cx, cy, sx, sy in ((0, 0, 1, 1), (15, 0, -1, 1), (0, 15, 1, -1), (15, 15, -1, -1)):
        for k in range(4):
            for p in ((cx + sx * k, cy), (cx, cy + sy * k)): im.putpixel(p, rgba(CLOCK[4 if sy > 0 else 2]))
        for k in range(1, 3): im.putpixel((cx + sx * k, cy + sy * (3 - k)), rgba(CLOCK[3 if sy > 0 else 1]))
    if i is None: return im
    light = rune(i)
    for y in range(15):
        for x in range(15):
            if light.getpixel((x, y))[3]:
                for dx, dy in ((0, 0), (-1, 0), (0, -1), (1, 0), (0, 1)): im.putpixel((x + dx, y + dy), rgba(STONES[0] if (dx, dy) != (0, 0) else HALO))
    return im


def portal(frames=32):
    """Redemoinho de aurora que sobe: lilás no fundo, ouro na crista."""
    strip = Image.new('RGBA', (16, 16 * frames)); stops = [(92, 72, 168), (146, 116, 218), (214, 178, 246), (255, 226, 176), (255, 250, 228)]
    for f in range(frames):
        t = math.tau * f / frames
        for y in range(16):
            for x in range(16):
                u, v = math.tau * x / 16, math.tau * y / 16
                # Cortinas verticais: seguem de um bloco para o outro, sem mancha que se repita.
                bent = u + .7 * math.sin(v + t) + .35 * math.sin(2 * v + 2 * t + 1)
                wave = .5 + .34 * math.sin(bent) + .16 * math.sin(2 * bent - t + 1) * math.cos(v + t)
                level = max(0, min(4, int(wave * 5)))
                strip.putpixel((x, f * 16 + y), rgba(stops[level], (150, 168, 190, 214, 232)[level]))
    return strip


def gear(front):
    """Metal velho: dentes grossos, furo no meio e luz de um lado só."""
    im = facets(GEAR[:3], 64, 6)
    for y in range(16):
        for x in range(16):
            if not front:
                band = (x + 1) % 4
                if band < 3: im.putpixel((x, y), rgba((CLOCK[3], CLOCK[2], CLOCK[1])[band] if y not in (0, 15) else CLOCK[0]))
                continue
            cx, cy = x - 7.5, y - 7.5; r, tooth = math.hypot(cx, cy), math.degrees(math.atan2(cy, cx)) % 45
            if r < 2.2 or r > (8 if 10 < tooth < 35 else 6): continue
            spoke = 3 < r < 5 and not (abs(cx) < 1 or abs(cy) < 1)
            im.putpixel((x, y), rgba(CLOCK[0] if spoke else CLOCK[4 if cx + cy < -5 else 3 if cx + cy < 0 else 2 if cx + cy < 6 else 1]))
    return im


def dunes():
    im = new(); r = random.Random(67)
    for y in range(16):
        for x in range(16):
            wave = (y + 1.4 * math.sin(math.tau * x / 16) + .7 * math.sin(math.tau * 2 * x / 16 + 2)) % 5.334
            im.putpixel((x, y), rgba(SAND[3 if wave < 1 else 2 if wave < 3 else 1 if wave < 4.4 else 0]))
    for x, y in ((2, 3), (11, 6), (6, 12), (14, 14)): im.putpixel((x, y), rgba((255, 240, 196)))
    return im


def round_window(im, cx, cy, r, pal):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d < r: im.putpixel((x, y), (0, 0, 0, 0))
            elif d < r + 1.1: im.putpixel((x, y), rgba(pal[4 if (x - cx) + (y - cy) < 0 else 0]))
    return im


def door(top):
    im = boards()
    for y in range(16):
        im.putpixel((0, y), rgba(WOOD[4])); im.putpixel((15, y), rgba(WOOD[0])); im.putpixel((1, y), rgba(WOOD[1])); im.putpixel((14, y), rgba(WOOD[1]))
    for x in range(16): im.putpixel((x, 0 if top else 15), rgba(WOOD[4 if top else 0]))
    if top:  # lua crescente recortada
        round_window(im, 7.5, 7.5, 4, WOOD)
        for y in range(16):
            for x in range(16):
                if math.hypot(x - 7.5, y - 7.5) < 4 and math.hypot(x - 9.6, y - 6.6) > 3.4: im.putpixel((x, y), rgba((255, 236, 176)))
    else:
        for y, c in ((1, 2), (2, 1), (3, 0)): im.putpixel((12, y), rgba(GOLD[c])); im.putpixel((13, y), rgba(GOLD[max(0, c - 1)]))
    return im


def trapdoor():
    im = round_window(boards(), 7.5, 7.5, 4, WOOD)
    for i in range(16):
        for p, c in (((i, 0), 4), ((0, i), 4), ((i, 15), 0), ((15, i), 0)): im.putpixel(p, rgba(WOOD[c]))
    for i in range(4, 12): im.putpixel((i, 7), rgba(WOOD[3])); im.putpixel((i, 8), rgba(WOOD[0])); im.putpixel((7, i), rgba(WOOD[3])); im.putpixel((8, i), rgba(WOOD[0]))
    return im


def bell():
    p = {'k': (40, 34, 62), 'b': WOOD[1], 'B': WOOD[4], 'd': SILVER[0], 'm': SILVER[1], 'l': SILVER[2], 'w': SILVER[3], 'v': BLOOM[1], 'V': BLOOM[3], 'g': GOLD[1], 'y': GOLD[2]}
    return pixels(['......kkk.......', '.....kBBbk......', '.....kBbbk......', '......kBk.......', '......kBk.......', '.....kVvvk......', '....kwlmmdk.....', '...kwllmmmdk....', '...kwllmmmdk....', '...kwllmmmdk....', '..kwlllmmmddk...', '..kVVvVvvVvvk...',
        '.kwlllmmmmmddk..', '.kkkkkygkkkkkk..', '.....kygk.......', '......kk........'], p)


def membrane():
    p = {'k': (16, 14, 32), 'a': (36, 32, 66), 'b': (60, 54, 108), 'n': (150, 150, 194), 's': (252, 252, 255)}
    return pixels(['............kk..', '..........kknsk.', '........kknnak..', '......kknnabbk..', '.....knnabbsbk..', '....knabnbbbk...', '...knabbnbsbk...', '...knabbbnbbk...', '..knasbbbnbk....', '..knabbsbbnk....', '..knabbbbbbk....', '..knbbsbbbk.....', '..knabbbkbk.....', '...kbbkkkk......', '...kkk..........', ''], p)


def essence():
    p = {'k': (92, 60, 24), 'd': (176, 124, 46), 'a': (222, 172, 74), 'b': (248, 214, 124), 'w': (255, 250, 226), 'e': (128, 84, 190), 'E': (42, 26, 70)}
    return pixels(['.......kk.......', '......kbak......', '......kbak......', '.....kwbaak.....', '.....kwbaak.....', '....kwbbaadk....', '...kwbbbaaadk...', '...kbbwwwwadk...', '..kbbwweewwadk..', '..kbwweEEewwdk..', '..kbbwweewwadk..', '...kbbwwwwadk...', '...kabbbaaadk...', '....kaaaaddk....', '.....kkkkkk.....', ''], p)


def gear_item():
    im = new(); pal = [(38, 48, 84), (70, 88, 136), (110, 134, 184), (156, 180, 220), (214, 230, 250)]
    def solid(x, y):
        cx, cy = x - 7.5, y - 7.5; r = math.hypot(cx, cy)
        return 2.4 < r < (7.2 if 9 < math.degrees(math.atan2(cy, cx)) % 45 < 36 else 5.4)
    for y in range(16):
        for x in range(16):
            s = x + y - 15
            if solid(x, y): im.putpixel((x, y), rgba(pal[4 if s < -6 else 3 if s < -1 else 2 if s < 5 else 1]))
            elif any(solid(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))): im.putpixel((x, y), rgba(pal[0]))
    return im


def cloud_mantle():
    return pixels(['.....kkkkkk.....', '....kssvvssk....', '...kwlsccslmk...', '..kwwlksskmmdk..', '..kwllmkkmmmdk..', '.kwwllmmmmmmddk.', '.kwllmlmmdmmddk.', '.kwllmlmmdmmddk.', 'kwwllmlmmdmmdddk', 'kwllmmlmmdmmdddk', 'kwllmlwmmdmmdddk', 'kwwlmlwmlmdmmddk', 'kwwwklwwmkdmmddk', '.kkwwkkwwlkmmdk.', '...kkk.kkkkkkk..', ''], {**MANTLE, 'k': (84, 94, 136)})


SLATE = [(30, 28, 42), (46, 44, 62), (62, 60, 82), (82, 80, 104), (108, 106, 132)]
BRASS = [(92, 62, 34), (146, 104, 54), (200, 152, 80), (242, 204, 126)]
AMBER = [(214, 132, 48), (255, 190, 92), (255, 236, 178)]


def dial(kind=None):
    """Pedra da arena: lajes largas; o desenho embutido muda por peça."""
    im = Image.new('RGBA', (16, 16), rgba(SLATE[0]))
    for i, box in enumerate(((0, 0, 9, 6), (10, 0, 15, 9), (0, 7, 5, 15), (6, 10, 15, 15), (6, 7, 9, 9))): bevel(im, *box, SLATE, 80 + i)
    for y in range(16):
        for x in range(16):
            cx, cy = x - 7.5, y - 7.5; r = math.hypot(cx, cy)
            if kind == 'ring' and y in (2, 3, 12, 13): im.putpixel((x, y), rgba(BRASS[{2: 3, 3: 1, 12: 2, 13: 0}[y]]))
            if kind == 'hand' and 1 < x < 14 and 1 < y < 14: im.putpixel((x, y), rgba(BRASS[3 if x + y < 9 else 2 if x + y < 19 else 1] if 2 < x < 13 and 2 < y < 13 else BRASS[0]))
            if kind == 'gear':
                tooth = math.degrees(math.atan2(cy, cx)) % 45
                if 2.4 < r < (7.6 if 10 < tooth < 35 else 6): im.putpixel((x, y), rgba(BRASS[3 if cx + cy < -4 else 2 if cx + cy < 4 else 1]))
            if kind == 'hour' and (x in (5, 10) or y in (2, 13)) and 5 <= x <= 10 and 2 <= y <= 13: im.putpixel((x, y), rgba(BRASS[1]))
    return im


def hour_light():
    """Um traço de hora aceso, partido por uma rachadura."""
    im = new()
    for y in range(3, 13):
        for x in range(6, 10):
            if (x, y) not in ((6, 7), (7, 7), (8, 8), (9, 8)): im.putpixel((x, y), rgba(AMBER[2 if x in (7, 8) and 4 < y < 11 else 1]))
    return im


def dial_light(kind):
    """A fase 3 acende o próprio desenho: ponteiro dourado, engrenagem azul, hora azul de miolo dourado."""
    if kind == 'hour':
        im = hour_light()
        for y in range(16):
            for x in range(16):
                if im.getpixel((x, y))[3]: im.putpixel((x, y), rgba(AMBER[2] if x in (7, 8) else AWAKE[3]))
        return im
    im, base, plain = new(), dial(kind), dial()
    for y in range(16):
        for x in range(16):
            c = base.getpixel((x, y))
            if c != plain.getpixel((x, y)): im.putpixel((x, y), rgba((AMBER if kind == 'hand' else AWAKE)[2 if sum(c[:3]) > 330 else 1]))
    return im


def altar(light):
    """Encaixe de ampulheta: dois triângulos que se tocam."""
    im = new() if light else dial()
    for y in range(3, 13):
        half = abs(y - 7.5) * .8 + .5
        for x in range(16):
            d = abs(x - 7.5)
            if d < half: im.putpixel((x, y), rgba(AMBER[1 if d > half - 1.4 else 2]) if light else rgba(BRASS[0]))
            elif not light and d < half + 1.2: im.putpixel((x, y), rgba(BRASS[2]))
    return im


def cocoon(light):
    """Fios enrolados em diagonal; por baixo, uma luz roxa respira nas frestas."""
    im = new(); silk = [(70, 56, 98), (112, 96, 146), (158, 144, 188), (206, 196, 226)]
    for y in range(16):
        for x in range(16):
            a, b = (x + 2 * y) % 8, (3 * x - y + 32) % 16
            gap = a == 0 and b in (3, 4, 5, 6)
            if light:
                if gap: im.putpixel((x, y), rgba(EYE[2] if b in (4, 5) else EYE[1]))
            else: im.putpixel((x, y), rgba(EYE[0] if gap else silk[3] if b == 0 else silk[2] if a in (2, 3) else silk[1] if a != 1 and a != 7 else silk[0]))
    return im


def needle():
    """Comprida em V: a ponta fica embaixo, para onde ela voa."""
    im = new()
    for y in range(16):
        half = 1 + min(y, 3) if y < 4 else max(0, 4 - (y - 4) * 4 // 11)
        for x in range(8 - half, 8 + half): im.putpixel((x, y), rgba(EYE[3] if x in (7, 8) else EYE[2] if y > 3 else EYE[1], 255 if x in (7, 8) else 200))
    im.putpixel((7, 15), rgba(EYE[3])); im.putpixel((8, 15), rgba(EYE[3]))
    return im


def temporal_web():
    """Repete em V: dois fios de borda e fios cruzados."""
    im = new()
    for y in range(16):
        for x in (1, 14): im.putpixel((x, y), rgba(EYE[3]))
        for x in (2, 13): im.putpixel((x, y), rgba(EYE[1], 130))
        a = abs(y - 7.5)
        for x in (int(7.5 - a * .7), int(8.5 + a * .7)): im.putpixel((x, y), rgba(EYE[2], 220))
    return im


DUSK = {'k': (22, 16, 38), 'n': (44, 34, 74), 'd': (74, 58, 118), 'm': (112, 88, 166), 'l': (156, 130, 208), 'g': BRASS[1], 'y': BRASS[2], 'Y': BRASS[3], 'e': EYE[2], 'E': EYE[3], 'a': AWAKE[2], 'A': AWAKE[3], 'w': PALE[3], 'p': PALE[2], 'q': PALE[1], 'o': AMBER[1]}


def spindle():
    """Fuso de osso com fio roxo enrolado e a ponta acesa."""
    return pixels(['.............kk.', '............kwwk', '...........kwpk.', '..........kgyk..', '.......kkkgYgk..', '......keEmkgk...', '.....kemlemk....', '....kelmmelk....', '....kmlemlmk....', '....klemlek.....', '...kgkmlek......', '..kgYgkkk.......', '..kygk..........', '.kpqk...........', 'kEqk............', 'keek............'], DUSK)


def disc():
    return pixels(['................', '................', '................', '.....kkkkkk.....', '...kkndddnnkk...', '..knddnnnnddnk..', '.knddnnyyYnnddk.', '.kndnnyeEeynndk.', '.kddnnyEkEynddk.', '.kndnngeEegnndk.', '.kkndnngggnndkk.', '..kknddnnnddkk..', '...kkkndddkkk...', '.....kkkkkk.....', '', ''], DUSK)


def astral_clock():
    """Meio dia, meio noite."""
    return pixels(['......kkkk......', '.....kgYYgk.....', '......kggk......', '....kkgyygkk....', '...kgyoonnygk...', '..kgooYonAnngk..', '..kyoYYonnnnyk..', '.kgooooonnnAngk.', '.kyooooEennnnyk.', '.kgoYooeennnngk.', '..kyoooonAnnyk..', '..kgoooonnnngk..', '...kgyoonnygk...', '....kkgyygkk....', '......kkkk......', ''], DUSK)


# Do osso à borda: noite, crepúsculo e o último sol.
SUNSET = [(30, 24, 58), (50, 38, 92), (82, 58, 140), (128, 80, 176), (196, 96, 160), (238, 138, 116), (255, 200, 120)]


def wings_item(broken=False):
    """Asas abertas, de pontas para cima."""
    half = ['........', '..kkk...', '.kwwqk..', 'kwqbbwk.', 'kvbbnbwk', 'kvvbnnbw', 'krvvbnnb', 'karvvbnk', 'kakrvvnk', '.k.karvk', '...kakrk', '....kkak', '......k.', '........', '........', '........']
    colors = {**DUSK, 'n': SUNSET[1], 'b': SUNSET[2], 'v': SUNSET[3], 'r': SUNSET[4], 'a': SUNSET[6], 'q': PALE[2]}
    im = pixels([row + row[::-1] for row in half], colors)
    if broken:
        for x, y in ((1, 5), (2, 7), (3, 6), (5, 9), (4, 9), (6, 11), (10, 6), (13, 6), (12, 7), (9, 10), (10, 10), (14, 4)): im.putpixel((x, y), (0, 0, 0, 0))
    return im


def wings_worn():
    """Folha de 64x64 do TwilightWingsModel: braço, antebraço e garra de osso, e as duas membranas, da borda da frente para a de trás."""
    im = Image.new('RGBA', (64, 64)); r = random.Random(5)

    def bones(x0, y0, w, h):
        for y in range(h):
            for x in range(w): im.putpixel((x0 + x, y0 + y), rgba(PALE[max(0, 3 - (x % 2) - (y > h * .7) - (y % 6 == 5))]))

    def color(depth, rib, x, y):
        """`depth` vai de 0, no osso, a 1, na borda."""
        if rib: return PALE[2 if depth < .55 else 1]
        if depth < .62 and (x * 7 + y * 13) % 29 == 0: return (236, 226, 255)  # estrelas
        return SUNSET[min(6, max(0, int(depth ** 1.25 * 7 + ((x + y) % 2) * .35)))]

    def membrane(x0, y0, w, h, paint):
        for y in range(h):
            for t in range(w):  # t: distância da borda da frente
                c = paint(t, y)
                if c: im.putpixel((x0 + w - 1 - t, y0 + y), rgba(c)); im.putpixel((x0 + w + t, y0 + y), rgba(c))

    # Quatro dedos saem do punho; entre um e outro a borda é recortada em arco.
    fingers = [(0, 21.5), (.42, 20), (.92, 17), (1.57, 14)]

    def outer(t, y):
        angle, far = math.atan2(t + .5, y + .5), math.hypot(t + .5, y + .5)
        for (a, la), (b, lb) in zip(fingers, fingers[1:]):
            if a <= angle <= b:
                f = (angle - a) / (b - a)
                edge = la + (lb - la) * f - 4.6 * math.sin(math.pi * f) ** .8
                if far > edge: return None
                near = min((angle - a), (b - angle)) * far
                return color(far / edge, near < .55 and far > 2, t, y)

    def inner(t, y):
        edge = 7 + 5 * (y / 11) ** 1.3 - 1.6 * math.sin(math.pi * y / 11)
        return None if t + .5 > edge else color((t + .5) / edge, abs(t - y * .75) < .6 and t > 1, t + 3, y)

    bones(0, 0, 8, 13); bones(10, 0, 4, 21); bones(16, 0, 4, 4)
    membrane(24, 0, 14, 21, outer); membrane(0, 24, 11, 12, inner)
    return im


def head_bone():
    im = noise([(134, 130, 158), (176, 173, 196), (194, 191, 210), (212, 210, 224)], 61, clump=4)
    for x, y in ((4, 1), (5, 2), (5, 3), (6, 4), (11, 9), (10, 10), (10, 11), (2, 12), (3, 13)): im.putpixel((x, y), rgba(PALE[0]))
    return im


def head_eye():
    return pixels([''.join('E' if abs(x - 7.5) + abs(y - 7.5) < 5 else 'e' for x in range(16)) for y in range(16)], DUSK)


# Lunarita: lisa, com meias-luas. Umbrita: angulosa, com veios vermelhos.
MINERAL = {
    'lunarite': {'o': (52, 62, 98), 'd': (104, 122, 168), 'm': (150, 172, 212), 'l': (194, 212, 238), 'w': (238, 246, 255), 'a': (72, 104, 190), 'A': (110, 158, 240), 's': (120, 102, 164), 'k': (62, 50, 96), 'S': (150, 132, 190)},
    'umbrite': {'o': (16, 9, 26), 'd': (40, 24, 58), 'm': (62, 38, 88), 'l': (94, 62, 126), 'w': (138, 100, 172), 'a': (170, 30, 52), 'A': (244, 78, 84), 's': (64, 54, 80), 'k': (33, 27, 44), 'S': (86, 74, 104)},
}
# m: metal, a e A: detalhe. O contorno e a luz saem da silhueta.
MINERAL_ICONS = {
    'lunarite': {
        'ingot': ['', '', '', '', '', '......mmmmm', '....mmmmmmmm', '..mmmmmmmmmmm', '..mmmmAAmmmmm', '..mmmAAmmmmmm', '..mmmmmmmmmm', '..mmmmmmmm', '..mmmmm'],
        'raw': ['', '', '......mmm', '....mmmmmm', '...mmmAAmmm', '..mmmAAmmmmm', '..mmmAmmmmmmm', '..mmmAAmmmmmm', '..mmmmAAmmmmm', '...mmmmmmmmm', '...mmmmmmmm', '.....mmmmm'],
    },
    'umbrite': {
        'ingot': ['', '', '', '', '', '......mmmmm', '....mmmmAmmm', '..mmmmmAAmmmm', '..mmmmAmmmmmm', '..mmAAmmmmmmm', '..mAmmmmmmm', '..mmmmmmmm', '..mmmmm'],
        'raw': ['', '.......m', '......mmm..m', '...m.mmAmmmm', '...mmmmAmmmm', '..mmmmAAmmmm', '..mmAmAmmmmmm', '...mAAmmmAmm', '..mmmAmmAAmmm', '..mmmmmmAmmm', '....mmmmmmm', '.....mm.mm'],
    },
}

# Um molde por peça, nas proporções dos itens do jogo; cada metal muda as cores e alguns pixels.
# o d m l w: metal, do contorno ao brilho. k s S: cabo. a A: detalhe.
GEAR_ROWS = {
    'helmet': [
        '................',
        '................',
        '................',
        '.....oooooo.....',
        '....owllllmo....',
        '...owlllllmmo...',
        '...owllmmmmmo...',
        '...ollmmmmmdo...',
        '...olmoooomdo...',
        '...olmoooomdo...',
        '...oldo..oddo...',
        '....oo....oo....',
        '................',
        '................',
        '................',
        '................',
    ],
    'chestplate': [
        '................',
        '................',
        '.oooo......oooo.',
        '.owllo....olmmo.',
        '.owlllooooolmdo.',
        '.ollmwlllllmddo.',
        '..oomwllllmmoo..',
        '...oowllllmmo...',
        '....ollllmmmo...',
        '....ollllmmdo...',
        '....olllmmmdo...',
        '....olmmmmddo...',
        '.....odddddo....',
        '......ooooo.....',
        '................',
        '................',
    ],
    'leggings': [
        '................',
        '................',
        '...oooooooooo...',
        '...owwllllllo...',
        '...owllmmmmdo...',
        '...owllmmmmdo...',
        '...owlmoolmdo...',
        '...owlmo.olmo...',
        '...ollmo.olmo...',
        '...ollmo.olmo...',
        '...ollmo.olmo...',
        '...olmdo.omdo...',
        '...olmdo.omdo...',
        '...ooooo.oooo...',
        '................',
        '................',
    ],
    'boots': [
        '................',
        '................',
        '................',
        '...oooo..oooo...',
        '...owlo..owlo...',
        '...owlo..owlo...',
        '...olmo..olmo...',
        '...olmo..olmo...',
        '..oollo..ollmo..',
        '.owllmo..olmmmo.',
        '.olmmdo..olmmdo.',
        '.oooooo..oooooo.',
        '................',
        '................',
        '................',
        '................',
    ],
    'sword': [
        '.............ooo',
        '............owlo',
        '...........owlmo',
        '..........owlmo.',
        '.........owlmo..',
        '........owlmo...',
        '..oo...owlmo....',
        '..olo.owlmo.....',
        '..odlowlmo......',
        '...odllmo.......',
        '...oodmo........',
        '..ksoddoo.......',
        '.kSsooldlo......',
        'okSk..oodo......',
        'olmo....oo......',
        '.oo.............',
    ],
    'pickaxe': [
        '................',
        '....oooooo......',
        '...owwlllmoko...',
        '....oooommsSko..',
        '.......okSsdo...',
        '........kSsmmo..',
        '.......kSskomo..',
        '......kSsk.olo..',
        '.....kSsk..olo..',
        '....kSsk...owo..',
        '...kSsk....owo..',
        '..kSsk......o...',
        '.kSsk...........',
        '.ksk............',
        '..k.............',
        '................',
    ],
    'axe': [
        '................',
        '.......ooo......',
        '......owllo.....',
        '.....owllmoko...',
        '....owllmmSsk...',
        '....ollmmSskmo..',
        '....oolmSskmmo..',
        '......ookskddo..',
        '......kSsoodo...',
        '.....kSsk..o....',
        '....kSsk........',
        '...kSsk.........',
        '..kSsk..........',
        '..ksk...........',
        '...k............',
        '................',
    ],
    'shovel': [
        '................',
        '...........ooo..',
        '.........oowllo.',
        '........owllmmo.',
        '........ollmmmo.',
        '........olmmddo.',
        '.........kmddo..',
        '........kSkoo...',
        '.......kSsk.....',
        '......kSsk......',
        '.....kSsk.......',
        '....kSsk........',
        '...kSsk.........',
        '..kSsk..........',
        '..ksk...........',
        '...k............',
    ],
    'hoe': [
        '................',
        '......oooo......',
        '.....owwllooko..',
        '......oolmmSsk..',
        '........okSsko..',
        '........kSskmo..',
        '.......kSskomo..',
        '......kSsk.oo...',
        '.....kSsk.......',
        '....kSsk........',
        '...kSsk.........',
        '..kSsk..........',
        '..ksk...........',
        '...k............',
        '................',
        '................',
    ],
    'spear': [
        '............oooo',
        '..........oowwlo',
        '.........owwllmo',
        '........owllmmo.',
        '........ollmmdo.',
        '.......oolmmdo..',
        '.......kSmmddo..',
        '......kSskoodo..',
        '.....kSsk..oo...',
        '....kSsk........',
        '...kSsk.........',
        '..kSsk..........',
        '.kaAk...........',
        'kaAk............',
        'kAk.............',
        '.k..............',
    ],
}
# x,y,cor sobre o molde. Lunarita: meia-lua. Umbrita: pontas curtas e veio vermelho. Vigília: encaixe de ouro.
GEAR_MARKS = {
    'lunarite': {
        'helmet': '8,4,a 7,5,a 8,5,A 7,6,a 8,6,A 8,7,a 9,7,a 9,4,a',
        'chestplate': '8,4,a 7,5,a 8,5,A 6,6,a 7,6,A 6,7,a 7,7,A 7,8,a 8,8,A 8,9,a 5,11,a 6,11,a 7,11,A 8,11,a 9,11,a 10,11,a',
        'leggings': '4,4,a 5,4,A 6,4,a 7,4,a 8,4,a 9,4,a 10,4,a 11,4,a 5,9,A 10,9,A',
        'boots': '4,4,A 5,4,a 10,4,A 11,4,a',
        'sword': '5,9,a 4,9,A 5,10,a 11,4,A 9,6,A 2,13,A',
        'pickaxe': '11,3,A 12,6,A',
        'axe': '7,4,A 6,5,A 7,6,A',
        'shovel': '10,4,A 10,5,A',
        'hoe': '10,3,A',
        'spear': '12,3,A 11,4,A 10,5,A',
    },
    'umbrite': {
        'helmet': '2,1,o 3,1,o 12,1,o 13,1,o 2,2,o 3,2,w 4,2,o 11,2,o 12,2,l 13,2,o 2,3,o 3,3,l 4,3,o 11,3,o 12,3,m 13,3,o 3,4,o 4,4,l 12,4,o 8,4,A 7,5,A 8,6,A 8,7,a 5,9,o 6,9,. 9,9,.',
        'chestplate': '1,1,o 0,2,o 1,2,w 2,2,l 14,1,o 13,2,m 14,2,l 15,2,o 8,5,A 7,6,A 7,7,A 8,8,A 8,9,a 7,10,a 5,8,a 8,12,o 8,13,.',
        'leggings': '7,3,A 8,3,A 9,3,a 5,7,A 5,8,A 4,9,a 10,8,A 11,9,a 5,13,. 6,12,o 6,13,. 9,12,o 9,13,.',
        'boots': '5,5,A 4,6,A 5,7,a 11,5,A 10,6,A 11,7,a 2,7,o 13,7,o 3,10,a 12,10,a',
        'sword': '12,2,A 11,3,A 11,4,a 9,5,A 8,6,A 8,7,a 6,8,A 11,1,o 12,1,l 8,4,o 9,4,l 12,6,. 1,13,A 2,13,a',
        'pickaxe': '7,2,A 8,3,A 12,6,A 12,7,A 11,9,a 4,1,o 3,2,. 4,2,l 3,1,. 4,3,o 14,8,o',
        'axe': '6,4,A 7,4,A 7,5,A 6,6,a 4,2,o 5,2,o 5,3,l 4,3,o 3,4,. 4,4,l',
        'shovel': '12,2,A 11,3,A 11,4,A 10,5,a 14,1,o 13,1,l 13,0,o',
        'hoe': '8,2,A 9,3,A 4,2,o 5,2,l 5,1,o 4,3,o 12,6,a',
        'spear': '13,2,A 12,3,A 12,4,a 10,5,A 10,6,a 8,3,o 9,3,l 9,2,o 8,4,o',
    },
    'wakefulness': {
        'axe': '8,6,a 9,6,A 9,7,a 3,11,a 4,11,A 3,12,a',
        'shovel': '9,6,a 10,6,A 9,7,a 3,12,a 4,12,A',
        'hoe': '10,4,a 11,4,A 11,5,a 3,11,a 4,11,A',
        'spear': '8,5,a 8,6,A 9,7,a',
    },
}


def gear_icon(kind, piece, pal):
    rows = [list(row) for row in GEAR_ROWS[piece]]
    for mark in GEAR_MARKS[kind].get(piece, '').split():
        x, y, c = mark.split(',')
        rows[int(y)][int(x)] = c
    return pixels([''.join(row) for row in rows], pal)


def mineral_icon(rows, pal):
    """Pinta uma silhueta: contorno escuro em volta, claro onde a luz bate (cima e esquerda), escuro do outro lado."""
    solid = {(x, y): c for y, row in enumerate(rows) for x, c in enumerate(row) if c != '.'}
    im = new()
    for (x, y), c in solid.items():
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p = (x + dx, y + dy)
            if p not in solid and 0 <= p[0] < 16 and 0 <= p[1] < 16: im.putpixel(p, rgba(pal['o' if c != 's' else 'k']))
    for (x, y), c in solid.items():
        lit, shaded = (x - 1, y) not in solid or (x, y - 1) not in solid, (x + 1, y) not in solid or (x, y + 1) not in solid
        if c == 'm': c = 'l' if lit and shaded else 'w' if lit and (x + y) % 3 == 0 else 'l' if lit else 'd' if shaded else 'm'
        im.putpixel((x, y), rgba(pal[c]))
    return im


def mineral_ore(kind):
    pal = MINERAL[kind]
    im = facets(STONES, 14, 8) if kind == 'lunarite' else facets(INSOMNIA, 15)
    shadow = STONES[0] if kind == 'lunarite' else INSOMNIA[0]
    moon = ((1, 0, 'w'), (2, 0, 'l'), (0, 1, 'w'), (1, 1, 'm'), (0, 2, 'l'), (1, 2, 'd'), (1, 3, 'm'), (2, 3, 'd'))
    shard = ((1, 0, 'w'), (0, 1, 'l'), (1, 1, 'A'), (2, 1, 'm'), (1, 2, 'a'), (2, 2, 'A'), (3, 2, 'o'), (2, 3, 'm'), (0, 2, 'm'))
    for x, y in ((2, 1), (10, 2), (6, 6), (12, 9), (2, 10), (8, 12)):
        chip = moon if kind == 'lunarite' else shard
        for dx, dy, _ in chip:
            if y + dy + 1 < 16: im.putpixel((x + dx, y + dy + 1), rgba(shadow))
        for dx, dy, c in chip: im.putpixel((x + dx, y + dy), rgba(pal[c]))
    return im


def mineral_block(kind):
    pal = MINERAL[kind]
    im = bevel(new(), 0, 0, 16, 16, [pal[c] for c in 'odmlw'], 71)
    if kind == 'lunarite':
        for y in range(16):
            for x in range(16):
                if math.hypot(x - 7.5, y - 7.5) < 4.6 and math.hypot(x - 9.6, y - 6.4) > 3.8: im.putpixel((x, y), rgba(pal['w' if x + y < 13 else 'A']))
    else:
        for x, y in ((3, 1), (4, 2), (4, 3), (5, 4), (6, 5), (6, 6), (7, 7), (8, 7), (9, 8), (9, 9), (10, 10), (11, 11), (11, 12), (12, 13), (10, 6), (11, 5), (12, 4), (5, 8), (4, 9), (3, 10)):
            im.putpixel((x, y), rgba(pal['A'])); im.putpixel((x, y + 1), rgba(pal['a']))
    return im


def mineral_raw_block(kind):
    pal = MINERAL[kind]
    im = facets([pal[c] for c in 'odmlw'], 83 if kind == 'lunarite' else 91, 9)
    r = random.Random(5)
    for _ in range(9 if kind == 'lunarite' else 14): im.putpixel((r.randrange(16), r.randrange(16)), rgba(pal[r.choice('aA')]))
    return im


# Ponta da lança na mão, 32x32, no canto de cima à esquerda, como o modelo do jogo espera.
SPEAR_HEAD = ['oooo......', 'owwloo....', 'owllmmoo..', 'olwllmmdoo', '.olwllmddo', '.olmwlmdo.', '..olmwlo..', '..ommdsSk.', '..oddokSsk', '...oo..kSs']


def spear_in_hand(pal, vein=''):
    im = Image.new('RGBA', (32, 32))
    for i in range(8, 31):
        grip = 15 <= i <= 20
        for x, y, c in ((i, i, 'A' if grip else 'S'), (i + 1, i, 'a' if grip else 's'), (i, i + 1, 'k')): im.putpixel((x, y), rgba(pal[c]))
    for x, y, c in ((30, 30, 'l'), (31, 30, 'm'), (30, 31, 'd'), (31, 31, 'o'), (29, 30, 'o')): im.putpixel((x, y), rgba(pal[c]))
    for y, row in enumerate(SPEAR_HEAD):
        for x, c in enumerate(row):
            if c != '.': im.putpixel((x, y), rgba(pal[c]))
    for mark in vein.split():
        x, y, c = mark.split(',')
        im.putpixel((int(x), int(y)), rgba(pal[c]))
    return im


# Armadura vestida. Cada linha é a volta inteira da peça: lado direito | frente | lado esquerdo | costas.
WORN = {
    'head': (0, 8, [
        'ddmmllll|lwwwwwwl|llllmmdd|dmllllmd',
        'dmmmmmll|mllllllm|llmmmmmd|dmmllmmd',
        'dmmmmmml|lmmllmml|lmmmmmmd|dmmllmmd',
        'odmmmmmm|loommool|mmmmmmdo|dmmmmmmd',
        'oddmmmml|m......m|lmmmmddo|dmmmmmmd',
        '.oddddmm|m......m|mmddddo.|oddmmddo',
        '..oooodm|m......m|mdoooo..|.oddddo.',
        '......oo|o......o|oo......|..oooo..']),
    'head_top': (8, 0, ['dmmllmmd', 'mmllllmm', 'mmllllmm', 'mmllllmm', 'mmlwwlmm', 'mllwwllm', 'mllwwllm', 'llwwwwll']),
    'body': (16, 20, [
        '.dd.|lw....wl|.dd.|lwl..lwl',
        'dmmd|lwl..lwl|dmmd|mllllllm',
        'dmmd|mllwwllm|dmmd|mllmmllm',
        'dmmd|mlllllmm|dmmd|dmmmmmmd',
        'dmmd|mlmddmld|dmmd|dmlmmlmd',
        'dmmd|dmmddmmd|dmmd|dmlmmlmd',
        'dddd|ddmddmdd|dddd|ddmmmmdd',
        'dmmd|dlllllmd|dmmd|dmllllmd',
        'dmmd|dmmmmmmd|dmmd|dmmmmmmd',
        'oddo|oddddddo|oddo|oddddddo',
        'dmmd|dlllllmd|dmmd|dmllllmd',
        'o..o|oddmmddo|o..o|oddddddo']),
    'arm': (40, 20, [
        'lwwl|lwll|dddd|llwl',
        'mllm|lllm|dddd|mllm',
        'dmmd|mmmd|oooo|dmmm',
        'oddo|oddo|....|oddo',
        'lmmm|mmmd|....|dmmm',
        'oddo|.oo.|....|.oo.']),
    'arm_top': (44, 16, ['lllm', 'lwlm', 'lwlm', 'lllm']),
    'boot': (0, 27, [
        'lwwl|lwwl|llll|lwwl',
        'dmmd|mmmm|dmmd|dmmd',
        'dmmd|mlmd|dmmd|dmmd',
        'mmml|lwll|mmmm|mmmm',
        'oddd|dddd|dddo|oooo']),
    'boot_sole': (8, 16, ['oooo'] * 4),
}
WORN_LEGS = {
    'body': (16, 27, [
        'lmml|lmmmmmml|lmml|lmmmmmml',
        'llll|llwwwwll|llll|llllllll',
        'mddm|mddllddm|mddm|mddddddm',
        'dmmd|dmmmmmmd|dmmd|dmmmmmmd',
        'dddd|dmddddmd|dddd|dddddddd']),
    'leg': (0, 20, [
        'mllm|llll|mmmm|mllm',
        'dmmd|lmmm|dmmd|dmmd',
        'dmmd|lmmd|dmmd|dmmd',
        'oddo|dmmd|oddo|dmmd',
        'mllm|lwwl|mmmm|dmmd',
        'dmmd|lmmm|dmmd|dmmd',
        'oddo|odmo|oddo|oddo',
        'dmmd|lmmd|dmmd|dmmd',
        'oddo|oddo|oddo|oddo']),
}
# x,y,cor na textura. A partir de x=32 em cima fica a segunda camada da cabeça, que dá relevo ao elmo.
WORN_MARKS = {
    # diadema de lua na testa, meia-lua no peito, debrum azul
    'lunarite': '41,8,w 46,8,l 41,9,w 42,9,l 45,9,l 46,9,m 42,10,w 43,10,w 44,10,l 45,10,m 43,11,A 44,11,a '
                '24,22,a 25,22,a 23,23,a 24,23,A 23,24,a 24,24,A 23,25,a 24,25,A 24,26,a 25,26,a '
                '20,29,a 21,29,a 22,29,a 23,29,A 24,29,A 25,29,a 26,29,a 27,29,a 32,29,a 33,29,a 34,29,a 35,29,a 36,29,a 37,29,a 38,29,a 39,29,a '
                '40,23,a 41,23,A 42,23,A 43,23,a 44,23,a 45,23,a 46,23,a 47,23,a 52,23,a 53,23,a 54,23,a 55,23,a '
                '0,28,a 1,28,A 2,28,A 3,28,a 4,28,a 5,28,A 6,28,A 7,28,a 8,28,a 9,28,a 10,28,a 11,28,a 12,28,a 13,28,a 14,28,a 15,28,a',
    # chifres curvos na segunda camada, veio aceso no peito, barras quebradas
    'umbrite': '40,8,w 41,8,w 40,9,w 41,9,l 40,10,l 46,8,w 47,8,w 47,9,w 46,9,l 47,10,l 43,10,A 44,11,A 43,9,a '
               '39,8,w 38,8,w 39,9,w 38,9,l 37,9,l 39,10,l 38,10,l 37,10,m 36,10,m 38,11,m '
               '48,8,w 49,8,w 48,9,w 49,9,l 50,9,l 48,10,l 49,10,l 50,10,m 51,10,m 49,11,m '
               '24,22,A 23,23,A 24,24,A 23,25,a 24,26,A 25,27,A 25,28,a 35,23,A 36,24,A 35,25,a 36,26,A 36,27,a '
               '21,31,. 24,31,. 26,31,. 33,31,. 36,31,. 38,31,. 41,21,A 42,22,A 41,23,a 41,25,. 43,25,. 45,25,o 52,25,. 55,25,. '
               '5,28,A 6,29,A 6,30,a',
}
WORN_LEGS_MARKS = {
    'lunarite': '23,28,A 24,28,A 5,25,A 6,25,A 1,25,a 2,25,a',
    'umbrite': '23,28,A 24,28,A 5,21,A 5,22,A 6,23,a 1,22,A 2,23,a 4,28,. 7,28,. 1,28,. 10,28,. 13,28,.',
}


def worn(parts, marks, pal):
    """Textura vestida, 64x32, no desenho de caixas do jogo."""
    im = Image.new('RGBA', (64, 32))
    for x0, y0, rows in parts.values():
        for y, row in enumerate(rows):
            for x, c in enumerate(row.replace('|', '').replace(' ', '')):
                if c != '.': im.putpixel((x0 + x, y0 + y), rgba(pal[c]))
    for mark in marks.split():
        x, y, c = mark.split(',')
        im.putpixel((int(x), int(y)), rgba(pal[c]) if c != '.' else (0, 0, 0, 0))
    return im


def minerals():
    for kind, pal in MINERAL.items():
        save(mineral_ore(kind), f'block/{kind}_ore'); save(mineral_block(kind), f'block/{kind}_block'); save(mineral_raw_block(kind), f'block/raw_{kind}_block')
        for name, rows in MINERAL_ICONS[kind].items(): save(mineral_icon(rows, pal), f'item/raw_{kind}' if name == 'raw' else f'item/{kind}_{name}')
        for piece in GEAR_ROWS: save(gear_icon(kind, piece, pal), f'item/{kind}_{piece}')
        save(spear_in_hand(pal, '3,3,A 4,4,A 4,5,a 5,6,A 6,6,a' if kind == 'umbrite' else ''), f'item/{kind}_spear_in_hand')
        save(worn(WORN, WORN_MARKS[kind], pal), f'entity/equipment/humanoid/{kind}'); save(worn(WORN_LEGS, WORN_LEGS_MARKS[kind], pal), f'entity/equipment/humanoid_leggings/{kind}')
    gold = VIGIL | {'a': VIGIL['g'], 'A': VIGIL['y'], 'S': (126, 102, 80)}
    for piece in ('axe', 'shovel', 'hoe', 'spear'): save(gear_icon('wakefulness', piece, gold), f'item/wakefulness_{piece}')
    save(spear_in_hand(gold), 'item/wakefulness_spear_in_hand')


# O Casarão dos Armários: as mesmas lãs desbotadas do Bicho-Papão.
PETROL = [(22, 40, 50), (32, 56, 66), (46, 76, 84), (66, 100, 104), (96, 132, 130)]
WINE = [(48, 20, 34), (74, 32, 48), (102, 48, 62), (134, 72, 80)]
MUSTARD = [(98, 68, 32), (142, 102, 48), (182, 140, 70), (214, 178, 106)]
PAPER = [(92, 88, 92), (116, 112, 110), (140, 136, 128), (164, 160, 146)]


def wallpaper(faded):
    """Listras de 4 com um losango miúdo na clara. O desbotado perde contraste e ganha manchas de umidade."""
    im = new(); dark, mid, light, gem = (PAPER[0], PAPER[1], PAPER[2], PAPER[3]) if faded else (PETROL[1], PETROL[2], PETROL[3], MUSTARD[2])
    for y in range(16):
        for x in range(16):
            col = x % 8
            color = dark if col in (0, 7) else mid if col in (1, 6) else light if col in (2, 5) else mid
            if col in (3, 4) and y % 8 in (3, 4): color = gem
            elif col in (2, 5) and y % 8 in (3, 4): color = dark
            elif col in (3, 4) and y % 8 in (2, 5): color = light
            im.putpixel((x, y), rgba(color))
    if faded:
        for cx, cy, r in ((5, 11, 2.8), (12, 3, 1.8)):
            for y in range(16):
                for x in range(16):
                    if math.hypot(x - cx, (y - cy) * .7) < r: im.putpixel((x, y), rgba(((78, 74, 74), (98, 92, 86), (118, 111, 100), (118, 111, 100))[PAPER.index(im.getpixel((x, y))[:3])]))
    return im


def lit_window(light=False):
    """Quatro vidros âmbar e uma cruz de madeira. A claridade é maior embaixo, como de vela."""
    im = new()
    for y in range(16):
        for x in range(16):
            frame = x in (0, 15) or y in (0, 15) or x in (7, 8) or y in (7, 8)
            if frame:
                if not light: im.putpixel((x, y), rgba(DEAD[3] if y in (0, 7) or x in (0, 7) else DEAD[1]))
            else: im.putpixel((x, y), rgba(AMBER[2] if y in (5, 6, 13, 14) and x % 8 in (3, 4) else AMBER[1] if y % 8 > 3 else AMBER[0]))
    return im


def patchwork():
    """Quatro retalhos: liso, xadrez, listra e bolinha. A linha clara corre por dentro da emenda."""
    im = new()
    for y in range(16):
        for x in range(16):
            u, v, which = x % 8, y % 8, (x // 8) + 2 * (y // 8)
            pal = (WINE, PETROL[1:], MUSTARD, PETROL)[which]
            tone = (2, 1 + (u // 2 + v // 2) % 2, 1 + (v % 4 < 2), 1 + (u in (2, 3) and v in (2, 3) or u in (5, 6) and v in (5, 6)) * 2)[which]
            if u == 7 or v == 7: tone = 0
            im.putpixel((x, y), rgba(PAPER[3] if (u == 0 and v % 3 == 1) or (v == 0 and u % 3 == 1) else pal[tone]))
    return im


GLYPHS = {'a': ('.##.', '#..#', '#..#', '####', '#..#', '#..#'), 'b': ('###.', '#..#', '###.', '#..#', '#..#', '###.'), 'z': ('####', '...#', '..#.', '.#..', '#...', '####'), 'question': ('.##.', '#..#', '...#', '..#.', '....', '..#.')}


def letter_block(kind):
    """Cubo de madeira clara com moldura pintada, uma cor por letra, e a tinta gasta nas quinas."""
    im = new(); pal = {'a': PETROL, 'b': WINE, 'z': MUSTARD, 'question': PETROL}[kind]; ink = {'a': WINE[2], 'b': PETROL[3], 'z': PETROL[1], 'question': MUSTARD[2]}[kind]
    for y in range(16):
        for x in range(16):
            rim, corner = min(x, y, 15 - x, 15 - y), min(x, 15 - x) + min(y, 15 - y)
            color = pal[1 if rim == 0 else 2] if rim < 2 else PAPER[3 if (x + y * 3) % 7 else 2]
            if corner < 2: color = PAPER[1]
            if rim == 2: color = PAPER[2]
            im.putpixel((x, y), rgba(color))
    for y, row in enumerate(GLYPHS[kind]):
        for x, mark in enumerate(row):
            if mark == '#': im.putpixel((6 + x, 5 + y), rgba(ink)); im.putpixel((5 + x, 5 + y), rgba(ink))
    return im


def giant_books():
    """Quatro lombadas do tamanho de gente sobre uma prateleira."""
    im = new(); at = 0
    for wide, top, pal in ((5, 1, WINE), (3, 3, MUSTARD), (4, 0, PETROL), (4, 2, PAPER)):
        for x in range(wide):
            for y in range(14):
                band = y in (top + 2, 11)
                color = DEAD[0] if y < top else pal[0] if x == wide - 1 else pal[-1] if band else pal[2 if x == 0 else 1]
                im.putpixel((at + x, y), rgba(color))
        at += wide
    for x in range(16):
        im.putpixel((x, 14), rgba(DEAD[3])); im.putpixel((x, 15), rgba(DEAD[1]))
    return im


def lamp_brass():
    im = new()
    for y in range(16):
        for x in range(16): im.putpixel((x, y), rgba(BRASS[0 if y in (0, 15) else 3 if x % 8 == 2 else 2 if x % 8 in (1, 3) else 1]))
    return im


def lamp_shade(lit, golden=False):
    """Pano plissado com barra. Aceso, a claridade vem de baixo; dourado, vem do pano todo."""
    im = new(); pal = [(255, 215, 94), (255, 233, 143), (255, 251, 214)] if golden else [AMBER[0], AMBER[1], AMBER[2]] if lit else [WINE[1], WINE[2], WINE[3]]
    for y in range(16):
        for x in range(16): im.putpixel((x, y), rgba(MUSTARD[1] if y in (0, 1) else pal[0] if x % 4 == 0 else pal[2] if x % 4 == 2 and (y > 7 or not lit) else pal[1]))
    return im


def music_box():
    """Madeira laqueada com moldura de latão e uma lua no meio."""
    im = new()
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            moon = math.hypot(x - 7.5, y - 8) < 3.6 and math.hypot(x - 9, y - 7) > 2.9
            im.putpixel((x, y), rgba(BRASS[1] if edge else BRASS[3] if moon else PETROL[1 if (y + x // 5) % 4 else 0]))
    return im


def hx(code): return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


def hanger():
    """O Cabide do Papão, na diagonal: o gancho de arame é o cabo, e a madeira curva abre para o alto."""
    im = new(); wood = [hx('#6b5747'), hx('#97826c'), hx('#c3ae92')]; wire = [hx('#6f7486'), hx('#aab0c2')]
    def line(a, b, color):
        n = max(abs(b[0] - a[0]), abs(b[1] - a[1]))
        for i in range(n + 1): im.putpixel((round(a[0] + (b[0] - a[0]) * i / n), round(a[1] + (b[1] - a[1]) * i / n)), rgba(color))
    line((4, 2), (13, 11), wood[0]); line((5, 2), (13, 10), wood[1])
    line((6, 8), (4, 2), wood[1]); line((7, 8), (5, 3), wood[2]); line((7, 9), (13, 11), wood[1]); line((8, 8), (13, 10), wood[2])
    line((5, 10), (3, 12), wire[1]); line((2, 12), (2, 14), wire[0]); line((3, 14), (4, 14), wire[1])
    im.putpixel((6, 9), rgba(BUTTON)); im.putpixel((7, 9), rgba(hx('#fff0c8'))); im.putpixel((6, 8), rgba(hx('#fff0c8'))); im.putpixel((7, 8), rgba(BUTTON))
    solid = {(x, y) for x in range(16) for y in range(16) if im.getpixel((x, y))[3]}
    for x, y in solid:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in solid and 0 <= x + dx < 16 and 0 <= y + dy < 16: im.putpixel((x + dx, y + dy), rgba(hx('#2a2028')))
    return im


BUTTON = hx('#ffb94f')


def courage():
    """Coragem: um botão aceso, com raios."""
    im = Image.new('RGBA', (18, 18))
    for y in range(18):
        for x in range(18):
            r, a = math.hypot(x - 8.5, y - 8.5), math.degrees(math.atan2(y - 8.5, x - 8.5)) % 45
            hole = (abs(x - 8.5) in (1.5,) and abs(y - 8.5) in (1.5,))
            if hole: color = hx('#6b3a1c')
            elif r < 4.2: color = hx('#ffe9a8') if x + y < 16 else hx('#ffcf6a')
            elif r < 5.4: color = hx('#e8963a') if x + y > 17 else hx('#ffc24d')
            elif 6.4 < r < 8.8 and (a < 11 or a > 34): color = hx('#ffd98a') if r < 7.6 else hx('#e8963a')
            else: continue
            im.putpixel((x, y), rgba(color))
    return im


def sleeve():
    """A manga do braço que sai da cama: listras de vinho e uma costura."""
    im = new(); pal = [hx('#4e273e'), hx('#632c3e'), hx('#7b3e47')]
    for y in range(16):
        for x in range(16):
            band = pal[0] if y % 8 < 3 else pal[1]
            im.putpixel((x, y), rgba(hx('#c0a580') if x == 8 and y % 4 < 2 else pal[2] if y % 8 == 3 and x % 3 else band))
    return im


def torn_wallpaper():
    """O papel desbotado, arrancado em duas tiras que deixam ver a tábua."""
    im, wood = wallpaper(True), planks(DEAD)
    left, right = (4, 4, 5, 5, 6, 5, 4, 3, 3, 2, 2, 3, 2, 1, 1, 0), (0, 0, 0, 1, 1, 2, 2, 4, 5, 5, 6, 7, 6, 6, 7, 7)
    for y in range(16):
        for x in range(16):
            a, b = left[y], 16 - right[y]
            if 0 < a and 1 <= x < 1 + a or x >= b: im.putpixel((x, y), wood.getpixel((x, y))[:3] + (255,))
            elif a and x == 1 + a or x == b - 1 and right[y]: im.putpixel((x, y), rgba(PAPER[3]))  # a beirada enrolada pega a luz
    return im


def tiles(light, dark, seed):
    """Quatro ladrilhos de 8 com rejunte, luz no alto à esquerda e uma quina lascada."""
    im = new()
    for y in range(16):
        for x in range(16):
            u, v, pal = x % 8, y % 8, light if (x // 8 + y // 8) % 2 == 0 else dark
            tone = 0 if u == 7 or v == 7 else 3 if u == 0 or v == 0 else 1 if (x * 5 + y * 3 + seed) % 11 == 0 else 2
            im.putpixel((x, y), rgba(pal[tone]))
    for x, y in ((8, 6), (9, 6), (8, 5), (6, 14)): im.putpixel((x, y), rgba(DEAD[1]))
    return im


def porcelain():
    """Azulejo branco com uma florzinha petróleo no encontro das quatro peças."""
    white = [(132, 134, 140), (176, 178, 180), (196, 198, 196), (218, 219, 212)]; im = tiles(white, white, 4)
    for cx, cy in ((3, 3), (11, 11)):
        for dx, dy in ((0, -1), (0, 1), (1, 0), (-1, 0)): im.putpixel((cx + dx, cy + dy), rgba(PETROL[3]))
        im.putpixel((cx, cy), rgba(MUSTARD[2]))
    return im


PICTURES = 6


def picture(which):
    """Quem morava aqui. Ninguém tem rosto."""
    im = new(); d = ImageDraw.Draw(im); box = lambda a, b, color: d.rectangle((*a, *b), fill=rgba(color))
    skin, night = PAPER[3], [(24, 26, 48), (38, 44, 72)]
    box((0, 0), (15, 15), PETROL[1] if which in (0, 2) else WINE[0] if which in (1, 5) else night[0])
    if which == 0:  # a dona da casa
        box((5, 4), (10, 6), WINE[1]); box((6, 5), (9, 9), skin); box((5, 5), (5, 10), WINE[1]); box((10, 5), (10, 10), WINE[1]); box((3, 11), (12, 13), WINE[2]); box((6, 10), (9, 10), PAPER[1]); box((7, 11), (8, 11), MUSTARD[3])
    elif which == 1:  # o de chapéu
        box((5, 3), (10, 5), DEAD[0]); box((4, 5), (11, 5), DEAD[3]); box((6, 6), (9, 9), skin); box((4, 10), (11, 13), DEAD[2]); box((7, 10), (8, 12), PAPER[2]); box((7, 11), (7, 11), WINE[3])
    elif which == 2:  # a criança e o ursinho
        box((5, 5), (8, 6), MUSTARD[1]); box((5, 7), (8, 9), skin); box((4, 10), (9, 13), PETROL[3]); box((10, 9), (12, 13), MUSTARD[2]); box((10, 8), (10, 8), MUSTARD[1]); box((12, 8), (12, 8), MUSTARD[1]); box((11, 10), (11, 10), DEAD[0])
    elif which == 3:  # a casa
        box((2, 11), (13, 13), PETROL[0]); box((5, 7), (10, 11), DEAD[3]); box((6, 5), (9, 6), WINE[1]); box((7, 4), (8, 4), WINE[1]); box((6, 8), (6, 9), AMBER[1]); box((9, 8), (9, 9), AMBER[0]); box((11, 3), (12, 4), PAPER[3]); box((3, 4), (3, 4), PAPER[2])
    elif which == 4:  # o armário entreaberto
        box((4, 3), (11, 13), PETROL[2]); box((4, 3), (11, 3), WINE[2]); box((7, 4), (9, 13), DEAD[0]); box((7, 7), (7, 7), AMBER[1]); box((9, 7), (9, 7), AMBER[1]); box((6, 8), (6, 8), MUSTARD[3]); box((2, 13), (13, 13), DEAD[1])
    else:  # a família, com um deles riscado
        for x, color in ((2, PETROL[2]), (6, WINE[2]), (10, MUSTARD[1])): box((x + 1, 6), (x + 2, 8), skin); box((x, 9), (x + 3, 13), color)
        for i in range(4): im.putpixel((10 + i, 5 + i), rgba(DEAD[0])); im.putpixel((13 - i, 5 + i), rgba(DEAD[0]))
    for i in range(16):  # moldura
        for x, y, tone in ((i, 0, 3), (0, i, 2), (i, 15, 1), (15, i, 1)): im.putpixel((x, y), rgba(MUSTARD[tone]))
        if 0 < i < 15:
            for x, y in ((i, 1), (1, i), (i, 14), (14, i)): im.putpixel((x, y), rgba(MUSTARD[0]))
    return im


def main():
    save(torn_wallpaper(), 'block/torn_wallpaper'); save(tiles([PAPER[0], PAPER[1], PAPER[2], PAPER[3]], DEAD[:4], 0), 'block/checkered_tiles'); save(porcelain(), 'block/porcelain_tiles')
    for i in range(PICTURES): save(picture(i), f'block/picture_{i}')
    os.makedirs(OUT + 'mob_effect', exist_ok=True); save(hanger(), 'item/bogeyman_hanger'); save(courage(), 'mob_effect/courage'); save(sleeve(), 'entity/grabbing_sleeve')
    save(wallpaper(False), 'block/striped_wallpaper'); save(wallpaper(True), 'block/faded_wallpaper'); save(lit_window(), 'block/lit_window'); save(patchwork(), 'block/patchwork')
    for kind in GLYPHS: save(letter_block(kind), f'block/letter_block_{kind}')
    save(giant_books(), 'block/giant_books')
    save(lamp_brass(), 'block/giant_lamp_brass'); save(lamp_shade(False), 'block/giant_lamp_shade'); save(lamp_shade(True), 'block/giant_lamp_shade_lit'); save(lamp_shade(True, True), 'block/giant_lamp_shade_golden'); save(music_box(), 'block/music_box')
    minerals()
    save(spindle(), 'item/weaver_spindle'); save(disc(), 'item/music_disc_insomnia'); save(astral_clock(), 'item/astral_clock'); save(wings_item(), 'item/twilight_wings'); save(wings_item(True), 'item/twilight_wings_broken')
    save(wings_worn(), 'entity/equipment/wings/twilight_wings'); save(head_bone(), 'block/weaver_head'); save(head_eye(), 'block/weaver_head_eye'); save(facets(DEAD, 62), 'block/weaver_head_hollow')
    for kind in ('hour', 'hand', 'gear'): save(dial_light(kind), f'block/dial_stone_{kind}_lit')
    save(needle(), 'entity/insomnia_needle'); save(temporal_web(), 'entity/temporal_web')
    save(dial(), 'block/dial_stone'); save(hour_light(), 'block/dial_stone_hour_light')
    for kind in ('ring', 'hour', 'hand', 'gear'): save(dial(kind), 'block/dial_stone_' + kind)
    save(altar(False), 'block/weaver_altar_top'); save(altar(True), 'block/weaver_altar_light'); save(cocoon(False), 'block/weaver_cocoon'); save(cocoon(True), 'block/weaver_cocoon_light')
    save(cloud_mantle(), 'item/cloud_mantle'); save(cloud_mantle_worn(), 'entity/equipment/humanoid/cloud_mantle')
    save(hourglass(), 'item/dream_hourglass'); save(pendulum(), 'item/return_pendulum')
    for name, rows in VIGIL_ICONS.items(): save(pixels([row.ljust(16, '.')[:16] for row in rows], VIGIL), f'item/wakefulness_{name}')
    save(vigil_armor(False), 'entity/equipment/humanoid/wakefulness'); save(vigil_armor(True), 'entity/equipment/humanoid_leggings/wakefulness')
    save(boards(), 'block/dream_planks'); save(dream_bark(BARK), 'block/dream_log'); save(dream_bark(BARK, True), 'block/dream_log_light'); save(dream_bark(WOOD[1:]), 'block/stripped_dream_log')
    save(rings(BARK), 'block/dream_log_top'); save(rings(WOOD), 'block/stripped_dream_log_top')
    save(facets(DIRT, 11, 10), 'block/dream_dirt'); save(grass_top(), 'block/dream_grass_block_top'); save(grass_side(), 'block/dream_grass_block_side')
    save(facets(STONES, 14, 8), 'block/dream_stone'); save(facets(INSOMNIA, 15), 'block/insomnia_stone'); save(facets(INSOMNIA, 28), 'block/insomnia_stone_2'); save(shut_eye(facets(INSOMNIA, 15), INSOMNIA[0], INSOMNIA[3]), 'block/insomnia_stone_eye')
    save(puffs(CROWN, 21, 44, 2.8, True), 'block/dream_leaves'); save(sapling(), 'block/dream_sapling'); save(puffs(VAPOR, 17, 9, 5.5), 'block/dense_cloud'); save(puffs(FLEECE, 18, 20, 3), 'block/dream_wool')
    save(lavender(), 'block/spectral_lavender')
    for i, n in enumerate(('bottom', 'middle', 'top')): save(giant(i), 'block/giant_spectral_lavender_' + n)
    save(door(True), 'block/dream_door_top'); save(door(False), 'block/dream_door_bottom'); save(door_item(), 'item/dream_door'); save(trapdoor(), 'block/dream_trapdoor')
    for i in range(4): save(frame(i), f'block/awakening_frame_{i}'); save(rune(i), f'block/awakening_rune_{i}')
    save(frame(), 'block/awakening_frame'); save(portal(), 'block/awakening_portal')
    save(strand(), 'block/light_strand'); save(tall_grass(False), 'block/dream_tall_grass'); save(tall_grass(True), 'block/dream_tall_grass_bloom')
    save(clock_hand(False), 'block/clock_hand'); save(clock_hand(True), 'block/clock_hand_light')
    save(catcher(), 'block/dream_catcher'); save(bell(), 'item/spectral_hand_bell')
    icon()

    save(shut_eye(dead_bark(), DEAD[0], DEAD[4]), 'block/paralysis_log_shut'); save(open_eye(), 'block/paralysis_log_open'); save(eye_light(), 'block/paralysis_log_eye_light')
    save(fingers(), 'block/pale_fingers'); save(sleepless(False), 'block/sleepless_eye'); save(sleepless(True), 'block/sleepless_eye_light')
    save(dead_bark(), 'block/paralysis_log'); save(dead_top(), 'block/paralysis_log_top'); save(planks(DEAD), 'block/paralysis_planks')
    save(polished(), 'block/polished_insomnia_stone'); save(bricks(), 'block/insomnia_bricks'); save(cobweb(), 'block/spectral_cobweb')
    save(gear(True), 'block/stone_gear_front'); save(gear(False), 'block/stone_gear_side'); save(ore(), 'block/wakefulness_ore'); save(crystal(), 'item/wakefulness_crystal')
    save(dunes(), 'block/time_sand'); save(mist(), 'block/solid_mist'); save(membrane(), 'item/stellar_membrane'); save(essence(), 'item/wakefulness_essence'); save(gear_item(), 'item/spectral_gear')


if __name__ == '__main__': main()
