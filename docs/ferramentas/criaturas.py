"""Gera modelo, animações e textura das criaturas. Rodar da raiz do projeto: python docs/ferramentas/criaturas.py

Medidas em pixels do jogo (16 = 1 bloco), y para cima, frente em -z. A textura de cada cubo é desenhada aqui, no
desdobramento padrão de caixa, então mudar uma medida não estraga a pintura.
"""
import json
import math
import random
from PIL import Image

from faces import clashes, quads

ASSETS = 'common/src/main/resources/assets/somnium/'

WOOL = [(188, 182, 214), (208, 203, 230), (226, 222, 242), (240, 238, 251), (252, 251, 255)]
SKIN = [(120, 108, 150), (136, 123, 167), (152, 139, 183), (168, 156, 198)]
FACE = [(74, 64, 104), (88, 77, 121), (102, 90, 138), (118, 106, 155)]
HORN = [(132, 108, 92), (166, 138, 112), (198, 172, 138), (224, 204, 168)]
GLOW = [(120, 226, 236), (196, 250, 252)]

LIT = 254  # opacidade que marca o pixel que brilha


class Creature:
    def __init__(self, name, width=64, height=64, bounds=(2, 2), gap=.013):
        self.gap = gap
        self.name, self.size, self.bounds = name, (width, height), bounds
        self.bones, self.animations = [], {}
        self.image = Image.new('RGBA', self.size, (0, 0, 0, 0))
        self.shelf = [0, 0, 0]
        self.random = random.Random(name)

    def bone(self, name, parent=None, pivot=(0, 0, 0), rotation=None):
        bone = {'name': name, 'pivot': list(pivot), 'cubes': []}
        if parent: bone['parent'] = parent
        if rotation: bone['rotation'] = list(rotation)
        self.bones.append(bone)
        return bone

    def cube(self, bone, origin, size, palette, paint=None, inflate=0, rotation=None, pivot=None):
        """`paint(face, x, y, w, h, cor)` devolve a cor final do pixel; None deixa transparente e opacidade LIT brilha no escuro."""
        w, h, d = (int(s) for s in size)  # como o jogo: menos de 1 pixel conta como 0, e a peça só tem frente e costas
        u, v = self._reserve(2 * (w + d), h + d)
        faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
                 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
        for face, (fx, fy, fw, fh) in faces.items():
            light = {'top': 1.2, 'bottom': -1.2}.get(face, 0)
            for y in range(fh):
                for x in range(fw):
                    slope = 0 if face in ('top', 'bottom') else 0.8 * (0.5 - (y + .5) / fh)
                    value = (len(palette) - 1) / 2 + light + slope + self.random.uniform(-.9, .9)
                    color = (*palette[min(max(round(value), 0), len(palette) - 1)], 255)
                    if paint: color = paint(face, x, y, fw, fh, color)
                    self.image.putpixel((fx + x, fy + y), color or (0, 0, 0, 0))
        cube = {'origin': list(origin), 'size': list(size), 'uv': [u, v]}
        # Uma folga por peça, menor que se possa ver: faces no mesmo plano piscariam.
        gap = self.gap * (sum(len(b['cubes']) for b in self.bones) % 11)
        if min(size) == 0: cube['origin'][size.index(0)] = round(origin[size.index(0)] + gap, 3)
        else: cube['inflate'] = round(inflate + gap, 3)
        if rotation: cube.update(rotation=list(rotation), pivot=list(pivot or [o + n / 2 for o, n in zip(origin, size)]))
        bone['cubes'].append(cube)

    def pair(self, left, right, origin, size, palette, paint=None, inflate=0, rotation=None, pivot=None):
        """O mesmo cubo dos dois lados do corpo, espelhado. `origin`, giro e eixo são os do lado +x."""
        self.cube(left, origin, size, palette, paint, inflate, rotation, pivot)
        x, y, z = rotation or (0, 0, 0)
        self.cube(right, (-origin[0] - size[0], origin[1], origin[2]), size, palette, paint, inflate, rotation and (x, -y, -z), pivot and (-pivot[0], pivot[1], pivot[2]))

    def _reserve(self, w, h):
        x, y, row = self.shelf
        if x + w > self.size[0]: x, y, row = 0, y + row, 0
        assert y + h <= self.size[1], f'{self.name}: a textura encheu'
        self.shelf = [x + w, y, max(row, h)]
        return x, y

    def animate(self, name, length, bones, loop=False):
        """`bones`: {osso: {'rotation'|'position'|'scale': {tempo: [x, y, z]}}}"""
        body = {'animation_length': length, 'bones': {b: {channel: {f'{t:.3f}': {'vector': value} for t, value in keys.items()} for channel, keys in channels.items()} for b, channels in bones.items()}}
        if loop: body['loop'] = True
        self.animations[name] = body

    def separate(self):
        """Afasta por pouco as faces que ficaram no mesmo plano: de longe, elas piscariam."""
        cubes = {(b['name'], i): c for b in self.bones for i, c in enumerate(b['cubes'])}
        for _ in range(12):
            moved = {b for _, _, _, b, _ in clashes(quads({'bones': self.bones}, self.image, {}))}
            if not moved: return
            for key in moved:
                cube = cubes[key]
                if min(cube['size']) == 0:
                    axis = cube['size'].index(0)
                    cube['origin'][axis] = round(cube['origin'][axis] + .08, 3)
                else: cube['inflate'] = round(cube.get('inflate', 0) + .07, 3)
        print(f'{self.name}: ainda há faces coladas')

    def save(self):
        self.separate()
        geometry = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
            'identifier': 'geometry.' + self.name, 'texture_width': self.size[0], 'texture_height': self.size[1],
            'visible_bounds_width': self.bounds[0], 'visible_bounds_height': self.bounds[1], 'visible_bounds_offset': [0, self.bounds[1] / 2, 0]}, 'bones': self.bones}]}
        write(f'geckolib/models/entity/{self.name}.geo.json', geometry)
        write(f'geckolib/animations/entity/{self.name}.animation.json', {'format_version': '1.8.0', 'animations': self.animations})
        self.image.save(f'{ASSETS}textures/entity/{self.name}.png')
        mask = Image.new('RGBA', self.size, (0, 0, 0, 0))
        for i, p in enumerate(self.image.get_flattened_data() if hasattr(self.image, 'get_flattened_data') else self.image.getdata()):
            if p[3] == LIT: mask.putpixel((i % self.size[0], i // self.size[0]), (*p[:3], 255))
        if mask.getbbox(): mask.save(f'{ASSETS}textures/entity/{self.name}_glowmask.png')


def write(path, data):
    import os
    os.makedirs(os.path.dirname(ASSETS + path), exist_ok=True)
    os.makedirs(ASSETS + 'textures/entity', exist_ok=True)
    with open(ASSETS + path, 'w', encoding='utf8', newline='\n') as out: json.dump(data, out, indent=1)


def swing(angle, length, axis=0):
    """Vai e volta uma vez, partindo do meio."""
    def at(value): return [value if i == axis else 0 for i in range(3)]
    return {0: at(0), length / 4: at(angle), length * 3 / 4: at(-angle), length: at(0)}


EGG = (2, 3, 4, 4, 5, 5, 6, 6, 6, 6, 5, 4)  # meia largura de cada linha, a partir da linha 3


def egg(name, base, marks, colors):
    """Ovo no padrão atual do jogo: a casca tem a cor da criatura e leva os traços dela. `marks` são 16 linhas; ponto mantém o que há embaixo.
    `base` vai do contorno ao brilho; `colors` dá a cor de cada letra."""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    inside = {(x, y + 3) for y, half in enumerate(EGG) for x in range(8 - half, 8 + half)}
    for x, y in inside:
        if any((x + dx, y + dy) not in inside for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))): tone = 0
        else: tone = min(max(round(3.4 - math.hypot(x - 5.6, y - 6.4) * .42), 1), len(base) - 1)
        im.putpixel((x, y), (*base[tone], 255))
    for y, row in enumerate(marks):
        assert len(row) == 16, f'{name}, linha {y}: {len(row)}'
        for x, c in enumerate(row):
            if c != '.': im.putpixel((x, y), (*colors[c][:3], 255))
    im.save(f'{ASSETS}textures/item/{name}_spawn_egg.png')


NIGHT = [(20, 18, 40), (30, 28, 58), (42, 39, 78), (58, 54, 102), (80, 75, 132)]
STAR = [(148, 156, 190), (186, 194, 222), (222, 228, 246), (250, 252, 255)]


def flaps(sign, wide, length, start=0):
    """Bater de asa em torno de z, para o osso do lado +x (sign 1) ou -x (-1)."""
    steps = 8
    return {'rotation': {round(length * i / steps, 3): [0, 0, round(sign * wide * math.sin(2 * math.pi * (i / steps + start)), 2)] for i in range(steps + 1)}}


def carved(palette, seed, cracks=0, moss=None):
    """Pedra esculpida: luz do alto à esquerda, quina clara, base escura e rachaduras contínuas em vez de ruído."""
    r = random.Random(seed)

    def paint(face, x, y, w, h, color):
        top = len(palette) - 1
        value = {'top': top - .6, 'bottom': .6, 'left': top - 2.6, 'back': top - 2.4}.get(face, top - 1.9)
        if face not in ('top', 'bottom'):
            value += .7 - 1.5 * (y + .5) / h
            if x == 0: value += .5
            if x == w - 1 and w > 2: value -= .8
            if y == h - 1: value -= .5
        if r.random() < .08: value += r.choice((-.6, .6))
        shade = (*palette[min(max(round(value), 0), top)], 255)
        if cracks and w > 3 and h > 4 and face not in ('top', 'bottom'):
            # Um raio que nasce na borda de cima e anda para o lado conforme desce; só cabe em peça larga.
            start = (seed + len(face) * 3) % w
            if y < h * 2 // 3 and x == start + (0, 0, 1, 1, 2, 1, 0, 0)[y % 8]: return (*palette[1 if y > h // 3 else 0], 255)
        if moss and y < 2 and (x * 3 + seed) % 5 > y + 1: return (*moss, 255)
        return shade
    return paint


def paralysis_sentinel():
    st = Creature('paralysis_sentinel', 128, 128, (3, 3), gap=0)
    CLAY = [(46, 41, 60), (82, 76, 98), (118, 112, 132), (152, 146, 164), (186, 181, 194), (222, 218, 226)]
    RAG = [(22, 18, 32), (34, 28, 48), (48, 40, 66), (66, 55, 88)]
    EYE, HOT = (176, 92, 255, LIT), (236, 206, 255, LIT)
    stone, broken = carved(CLAY, 3, 1), carved(CLAY, 8, 2)

    def face_paint(face, x, y, w, h, color):
        if face != 'front': return broken(face, x, y, w, h, color)
        # Olhos fundos, sem boca. A rachadura desce do olho esquerdo e brilha por dentro.
        if y in (3, 4) and x in (1, 4): return HOT if y == 3 else EYE
        if y in (2, 3, 4, 5) and x in (0, 1, 2, 3, 4, 5) and not (y == 2 and x in (2, 3)): return (*CLAY[0 if y < 5 else 1], 255)
        if (x, y) in ((4, 6), (4, 7), (3, 8), (3, 1), (2, 0)): return EYE if y > 5 else (*CLAY[0], 255)
        return stone(face, x, y, w, h, color)

    def chest(face, x, y, w, h, color):
        # Costelas esculpidas e o vazio onde estaria o coração.
        if face == 'front':
            if (x, y) in ((4, 3), (4, 4), (5, 4), (4, 5)): return EYE if (x, y) != (4, 4) else HOT
            if x in (3, 4, 5, 6) and 2 <= y <= 6 and abs(x - 4.5) + abs(y - 4) < 3: return (*CLAY[0], 255)
            if y % 2 == 0 and y > 1 and x not in (0, w - 1): return (*CLAY[1], 255)
        return stone(face, x, y, w, h, color)

    def rags(face, x, y, w, h, color):
        if face not in ('top', 'bottom') and y >= h - 4 and (x * 7 + w * 3) % 5 > h - 1 - y: return None
        fold = (x + x // 3 + (y > h // 2)) % 3
        return (*RAG[min(3, max(0, fold + (y < 2) - (y > h - 4)))], 255)

    root = st.bone('root')
    hips = st.bone('hips', 'root', (0, 17, 0))
    st.cube(hips, (-3, 15, -2), (6, 4, 4), CLAY, stone)
    st.cube(hips, (-3.4, 5, -2.5), (7, 12, 0), RAG, rags, rotation=(-5, 0, 0), pivot=(0, 17, -2.5))
    st.cube(hips, (-3.4, 3, 2.5), (7, 14, 0), RAG, rags, rotation=(7, 0, 0), pivot=(0, 17, 2.5))
    st.cube(hips, (-3.5, 16, -2.6), (7, 2, 5), RAG, rags)
    left_leg, right_leg = st.bone('left_leg', 'root', (2, 16, 0)), st.bone('right_leg', 'root', (-2, 16, 0))
    st.pair(left_leg, right_leg, (.7, 8, -1.5), (3, 9, 3), CLAY, broken)
    left_shin, right_shin = st.bone('left_shin', 'left_leg', (2.2, 8.5, 0)), st.bone('right_shin', 'right_leg', (-2.2, 8.5, 0))
    st.pair(left_shin, right_shin, (1.2, 1, -.8), (2, 8, 2), CLAY, stone)
    st.pair(left_shin, right_shin, (.8, 0, -2.4), (3, 1, 4), CLAY, stone)
    st.pair(left_shin, right_shin, (1, 7.4, -1.7), (2, 2, 1), CLAY, stone)

    body = st.bone('body', 'hips', (0, 18, 0), (14, 0, 0))
    st.cube(body, (-2, 18, -1.5), (4, 5, 3), CLAY, broken)
    st.cube(body, (-4.5, 22, -2.6), (9, 8, 5), CLAY, chest)
    for i, (y, size) in enumerate(((20, 2), (23, 3), (26, 4), (29, 3))):  # espinhos de pedra quebrada nas costas
        st.cube(body, (-.6, y, 1.6), (1.2, 2, size), CLAY, stone, rotation=(-28, (-9, 7, -5, 8)[i], 0), pivot=(0, y + 1, 1.6))
    # Ombros de alturas diferentes: o esquerdo inteiro, o direito quebrado.
    st.cube(body, (3.4, 27, -2.9), (4, 4, 6), CLAY, broken, rotation=(0, 0, -12))
    st.cube(body, (-6.8, 27.4, -2.4), (3, 3, 5), CLAY, broken, rotation=(0, 0, 18))
    st.cube(body, (4.2, 30.4, -1), (1, 4, 2), CLAY, stone, rotation=(0, 0, -20), pivot=(4.7, 30.4, 0))
    st.cube(body, (5.8, 30, .2), (1, 3, 2), CLAY, stone, rotation=(-14, 0, -34), pivot=(6.3, 30, 1))
    st.cube(body, (-5.2, 14, 2.9), (10, 16, 0), RAG, rags, rotation=(6, 0, 0), pivot=(0, 30, 2.9))
    st.cube(body, (-4.8, 28, -3), (10, 3, 6), RAG, rags, inflate=.3)

    neck = st.bone('neck', 'body', (0, 30, -1))
    st.cube(neck, (-1, 29, -2.4), (2, 4, 2), CLAY, broken, rotation=(18, 0, 0), pivot=(0, 30, -1))
    head = st.bone('head', 'neck', (0, 32, -2.4))
    st.cube(head, (-3, 31, -5.4), (6, 9, 5), CLAY, face_paint)
    st.cube(head, (-3.5, 37, -5.8), (7, 1, 3), CLAY, stone)
    st.cube(head, (-2, 30.2, -5), (4, 1, 3), CLAY, stone)
    # Crânio partido: os cacos de trás flutuam, separados da cabeça.
    shards = st.bone('shards', 'head', (0, 37, -1))
    for origin, size, turn in (((-3.4, 34, .3), (3, 4, 1), (10, 14, 6)), ((.6, 36, .6), (3, 5, 1), (16, -12, -8)), ((-2.4, 39.4, -1.6), (2, 2, 2), (20, 30, 12)), ((1.2, 40.6, -2.8), (1, 2, 1), (-10, 20, 24)), ((-.4, 33, 1.2), (2, 2, 1), (4, 0, 30))):
        st.cube(shards, origin, size, CLAY, broken, rotation=turn)

    left, right = st.bone('left_arm', 'body', (5.6, 28.5, 0)), st.bone('right_arm', 'body', (-5.6, 28.5, 0))
    st.pair(left, right, (4.6, 18.5, -1), (2, 11, 2), CLAY, broken)
    left_fore, right_fore = st.bone('left_forearm', 'left_arm', (5.6, 19, 0)), st.bone('right_forearm', 'right_arm', (-5.6, 19, 0))
    st.pair(left_fore, right_fore, (4.6, 18, -1), (2, 2, 2), CLAY, stone, inflate=.35)
    st.pair(left_fore, right_fore, (4.9, 8, -.7), (1.5, 11, 1.5), CLAY, stone)
    left_hand, right_hand = st.bone('left_hand', 'left_forearm', (5.6, 8.5, 0)), st.bone('right_hand', 'right_forearm', (-5.6, 8.5, 0))
    st.pair(left_hand, right_hand, (4.1, 5.6, -.6), (3, 3, 1), CLAY, stone)
    for i in range(4): st.pair(left_hand, right_hand, (4 + i * .85, (1.2, .4, .6, 1.6)[i], -.45), (1, (5, 6, 6, 5)[i], 1), CLAY, stone, inflate=-.12)

    # Parada: mãos nos olhos, como quem conta. Correndo: o rosto aparece e os braços alcançam.
    cover = {'left_arm': [-34, 0, 7], 'right_arm': [-34, 0, -7], 'left_forearm': [-137, 0, -24], 'right_forearm': [-137, 0, 24], 'left_hand': [8, 0, 0], 'right_hand': [8, 0, 0]}
    def lean(bone, *more): return [a + b for a, b in zip(cover[bone], more)]
    idle = {bone: {'rotation': {0: turn}} for bone, turn in cover.items()}
    idle['neck'] = {'rotation': {0: [16, 0, 0], 2.9: [16, 0, 0], 3: [13, 9, 5], 3.9: [13, 9, 5], 4: [16, 0, 0], 6: [16, 0, 0]}}
    idle['shards'] = {'position': {0: [0, 0, 0], 3: [0, .7, .3], 6: [0, 0, 0]}, 'rotation': {0: [0, 0, 0], 3: [0, 0, 5], 6: [0, 0, 0]}}
    idle['body'] = {'rotation': {0: [0, 0, 0], 3: [1.5, 0, 1], 6: [0, 0, 0]}}
    idle['left_leg'] = {'rotation': {0: [-4, 0, -2]}}; idle['right_leg'] = {'rotation': {0: [5, 0, 3]}}
    st.animate('idle', 6, idle, loop=True)
    st.animate('still', 1, {bone: {'rotation': {0: turn}} for bone, turn in {**cover, 'neck': [16, 0, 0], 'left_leg': [-4, 0, -2], 'right_leg': [5, 0, 3]}.items()}, loop=True)
    st.animate('run', .7, {'hips': {'rotation': {0: [16, 0, 0]}, 'position': {0: [0, -1, 0], .175: [0, .3, 0], .35: [0, -1, 0], .525: [0, .3, 0], .7: [0, -1, 0]}},
        'body': {'rotation': {0: [10, 6, 0], .35: [10, -6, 0], .7: [10, 6, 0]}}, 'neck': {'rotation': {0: [-32, 0, 0]}}, 'head': {'rotation': {0: [-8, 0, 6], .35: [-8, 0, -6], .7: [-8, 0, 6]}},
        'left_leg': {'rotation': {0: [44, 0, 0], .35: [-44, 0, 0], .7: [44, 0, 0]}}, 'right_leg': {'rotation': {0: [-44, 0, 0], .35: [44, 0, 0], .7: [-44, 0, 0]}},  # começa na passada aberta: é a pose em que ela aparece se foi vista só agora
        'left_shin': {'rotation': {0: [30, 0, 0], .175: [60, 0, 0], .35: [8, 0, 0], .525: [20, 0, 0], .7: [30, 0, 0]}}, 'right_shin': {'rotation': {0: [8, 0, 0], .175: [20, 0, 0], .35: [30, 0, 0], .525: [60, 0, 0], .7: [8, 0, 0]}},
        'left_arm': {'rotation': {0: [-112, -3, 0], .35: [-92, -10, 0], .7: [-112, -3, 0]}}, 'right_arm': {'rotation': {0: [-88, 10, 0], .35: [-110, 3, 0], .7: [-88, 10, 0]}},
        'left_forearm': {'rotation': {0: [-22, 0, 0]}}, 'right_forearm': {'rotation': {0: [-30, 0, 0]}}, 'left_hand': {'rotation': {0: [34, 0, 0]}}, 'right_hand': {'rotation': {0: [34, 0, 0]}},
        'shards': {'position': {0: [0, .4, 1.6]}}}, loop=True)
    st.animate('attack', .5, {'body': {'rotation': {0: [0, 0, 0], .12: [-16, 0, 0], .25: [24, 0, 0], .5: [0, 0, 0]}},
        'left_arm': {'rotation': {0: [-90, -16, 0], .12: [-168, 0, 16], .25: [-52, 22, 0], .5: [-90, -16, 0]}}, 'right_arm': {'rotation': {0: [-90, 16, 0], .12: [-168, 0, -16], .25: [-52, -22, 0], .5: [-90, 16, 0]}},
        'left_forearm': {'rotation': {0: [-24, 0, 0], .25: [-6, 0, 0], .5: [-24, 0, 0]}}, 'right_forearm': {'rotation': {0: [-24, 0, 0], .25: [-6, 0, 0], .5: [-24, 0, 0]}}})
    # Morre como estátua: os joelhos cedem e as partes caem separadas.
    st.animate('death', 1, {'hips': {'position': {0: [0, 0, 0], .35: [0, -9, 0], .5: [0, -12, 0]}, 'rotation': {0: [0, 0, 0], .5: [18, 0, 0], .8: [62, 0, 0]}},
        'left_leg': {'position': {0: [0, 0, 0], .4: [0, -8, 0]}, 'rotation': {0: [0, 0, 0], .4: [-70, 0, -12]}}, 'right_leg': {'position': {0: [0, 0, 0], .4: [0, -8, 0]}, 'rotation': {0: [0, 0, 0], .4: [-62, 0, 14]}},
        'left_shin': {'rotation': {0: [0, 0, 0], .4: [110, 0, 0]}}, 'right_shin': {'rotation': {0: [0, 0, 0], .4: [100, 0, 0]}},
        'head': {'position': {0: [0, 0, 0], .45: [0, 0, 0], .8: [3, -8, -4]}, 'rotation': {0: [0, 0, 0], .45: [0, 0, 0], .8: [40, 30, 60]}},
        'shards': {'position': {0: [0, 0, 0], .3: [0, 4, 3], .8: [0, -10, 6]}, 'scale': {0: [1, 1, 1], .5: [1, 1, 1], .9: [0, 0, 0]}},
        'left_arm': {'position': {0: [0, 0, 0], .5: [0, 0, 0], .9: [4, -6, 0]}, 'rotation': {0: [0, 0, 0], .9: [-80, 0, 40]}}, 'right_arm': {'position': {0: [0, 0, 0], .4: [0, 0, 0], .8: [-4, -6, 0]}, 'rotation': {0: [0, 0, 0], .8: [-70, 0, -50]}}})
    st.save()
    egg('paralysis_sentinel', [CLAY[0], *CLAY[1:]], [
        '................', '................', '................', '.........K......',
        '........K.......', '.........K......', '.....KKK..KKK...', '....KKHK..KHKK..',
        '....KKEK..KEKK..', '.........K......', '..kwk.kwk.kwk...', '..wCwCwCwCwCw...',
        '..rRrRrRRrRrRr..', '...RrRrRrRRrR...', '....r.r..r.r....', '................'], {'K': (30, 26, 40), 'H': HOT, 'E': EYE, 'w': CLAY[5], 'C': CLAY[1], 'k': CLAY[2], 'r': RAG[1], 'R': RAG[3]})


def out_back(face, x, y, w, h, side):
    """Distância até o corpo e até a borda da frente num plano de asa deitado; side 1 é o lado +x."""
    return (w - 1 - x if side > 0 else x), h - 1 - y


def web(palette, side, slopes, lit=None, seed=1):
    """Membrana de asa: dedos que se abrem do pulso, borda de trás recortada entre eles e tom que escurece junto ao osso."""
    r = random.Random(seed)

    def paint(face, x, y, w, h, color):
        if face not in ('top', 'bottom'): return None
        out, back = out_back(face, x, y, w, h, side)
        reach = min(abs(out - s * back) for s in slopes)
        if back > h - 1 - min(3, reach * .9): return None
        if reach < .6: return (*palette[-1], 255)
        if lit and r.random() < .05: return lit
        return (*palette[min(len(palette) - 2, 1 + (back > h // 3) + (back > h * 2 // 3))], 255)
    return paint


AMBER, FLAME = (255, 178, 74, LIT), (255, 232, 170, LIT)
BONE = [(92, 88, 116), (134, 130, 158), (176, 173, 196), (212, 210, 224), (240, 240, 246)]
BRASS = [(70, 46, 30), (112, 76, 38), (158, 114, 54), (200, 156, 82), (236, 204, 130)]


def abyssal_phantom():
    """Arraia de ossos do Abismo: a areia que ela cospe brilha entre as costelas e na ampulheta da cauda."""
    ph = Creature('abyssal_phantom', 128, 128, (4, 2))
    hide, bone, brass = carved(NIGHT, 5), carved(BONE, 7), carved(BRASS, 4)

    def ribs(face, x, y, w, h, color):
        if face in ('left', 'right', 'bottom') and x % 2 == 0: return bone(face, x, y, w, h, color)
        if face in ('left', 'right') and 0 < y: return AMBER if y > 1 else (*NIGHT[0], 255)
        return hide(face, x, y, w, h, color)

    def skull(face, x, y, w, h, color):
        if face == 'front' and y == 1 and x in (0, 1, w - 2, w - 1): return FLAME if x in (1, w - 2) else (*NIGHT[0], 255)
        if face in ('left', 'right') and y == 1 and x == (w - 1 if face == 'right' else 0): return AMBER
        return bone(face, x, y, w, h, color)

    def teeth(face, x, y, w, h, color):
        return bone(face, x, y, w, h, color) if face in ('front', 'left', 'right') and x % 2 == 0 else hide(face, x, y, w, h, color)

    def glass(face, x, y, w, h, color): return FLAME if (x + y) % 3 == 0 else AMBER

    root = ph.bone('root')
    body = ph.bone('body', 'root', (0, 5, 0))
    ph.cube(body, (-3.5, 3, -7), (7, 4, 7), NIGHT, ribs)
    ph.cube(body, (-2.5, 3.6, 0), (5, 3, 6), NIGHT, ribs)
    for i, z in enumerate((-6, -3, 0, 3)): ph.cube(body, (-.5, 6.2, z), (1, (3, 3, 2, 2)[i], 2), BONE, bone, rotation=(-32, 0, 0), pivot=(0, 6.5, z + 1))
    head = ph.bone('head', 'body', (0, 5.2, -7))
    ph.cube(head, (-3, 4, -12), (6, 3, 5), BONE, skull)
    ph.cube(head, (-2, 3.8, -15), (4, 2, 3), BONE, bone)
    ph.pair(head, head, (2.2, 6, -9.5), (1, 1, 6), BONE, bone, rotation=(20, 22, 0), pivot=(2.7, 6.5, -9.5))
    ph.pair(head, head, (2.6, 4.4, -8.5), (1, 1, 4), BONE, bone, rotation=(-6, 34, 0), pivot=(3, 5, -8.5))
    jaw = ph.bone('jaw', 'head', (0, 4, -8), (9, 0, 0))
    ph.cube(jaw, (-1.5, 2.8, -14), (3, 1, 6), NIGHT, teeth)
    sides = {}
    for side, name in ((1, 'left'), (-1, 'right')):
        at = lambda x, w: x if side > 0 else -x - w
        wing = sides[name] = ph.bone(name + '_wing', 'body', (3 * side, 6, -3))
        ph.cube(wing, (at(3, 11), 5.2, -5), (11, 2, 2), NIGHT, hide)
        ph.cube(wing, (at(3, 12), 6, -4), (12, 0, 12), NIGHT, web(NIGHT, side, (.25, .8, 1.6), (222, 228, 246, LIT), 3))
        tip = ph.bone(name + '_wing_tip', name + '_wing', (14 * side, 6, -4))
        ph.cube(tip, (at(13.6, 11), 5.5, -4.6), (11, 1, 1), BONE, bone)
        ph.cube(tip, (at(14, 11), 6, -4), (11, 0, 10), NIGHT, web(NIGHT, side, (.1, .7, 1.8), (222, 228, 246, LIT), 9))
        ph.cube(tip, (at(13.2, 1), 5, -7.4), (1, 1, 3), BONE, bone, rotation=(18, 0, 0))
    tail = ph.bone('tail', 'body', (0, 5, 6))
    ph.cube(tail, (-1.5, 4, 5.6), (3, 2, 6), NIGHT, ribs)
    mid = ph.bone('tail_mid', 'tail', (0, 5, 11.5))
    ph.cube(mid, (-.5, 4.4, 11.4), (1, 1, 7), BONE, bone)
    tip = ph.bone('tail_tip', 'tail_mid', (0, 5, 18))
    ph.cube(tip, (-2, 3, 18), (4, 4, 1), BRASS, brass)
    ph.cube(tip, (-1.5, 3.5, 19), (3, 3, 2), BRASS, glass)
    ph.cube(tip, (-.5, 4.5, 21), (1, 1, 1), BRASS, glass)
    ph.cube(tip, (-1.5, 3.5, 22), (3, 3, 2), BRASS, glass)
    ph.cube(tip, (-2, 3, 24), (4, 4, 1), BRASS, brass)

    ph.animate('fly', 2, {'left_wing': flaps(1, 24, 2), 'right_wing': flaps(-1, 24, 2), 'left_wing_tip': flaps(1, 30, 2, -.16), 'right_wing_tip': flaps(-1, 30, 2, -.16),
                          'body': {'position': {0: [0, 0, 0], .5: [0, -1.2, 0], 1.5: [0, 1.2, 0], 2: [0, 0, 0]}, 'rotation': swing(3, 2)},
                          'head': {'rotation': swing(-5, 2)}, 'jaw': {'rotation': {0: [0, 0, 0], 1: [7, 0, 0], 2: [0, 0, 0]}},
                          'tail': {'rotation': swing(9, 2)}, 'tail_mid': {'rotation': {0: [8, 0, 0], .5: [0, 0, 0], 1: [-8, 0, 0], 1.5: [0, 0, 0], 2: [8, 0, 0]}},
                          'tail_tip': {'rotation': {0: [0, 0, 0], 2: [0, 0, 180]}}}, loop=True)
    ph.animate('shoot', .6, {'head': {'rotation': {0: [0, 0, 0], .15: [-28, 0, 0], .3: [18, 0, 0], .6: [0, 0, 0]}, 'position': {0: [0, 0, 0], .15: [0, 0, 2], .3: [0, 0, -2], .6: [0, 0, 0]}},
                             'jaw': {'rotation': {0: [0, 0, 0], .15: [12, 0, 0], .3: [48, 0, 0], .6: [0, 0, 0]}}, 'tail': {'rotation': {0: [0, 0, 0], .15: [30, 0, 0], .3: [-14, 0, 0], .6: [0, 0, 0]}}})
    ph.animate('death', 1, {'root': {'rotation': {0: [0, 0, 0], 1: [40, 0, 160]}, 'position': {0: [0, 0, 0], .3: [0, 2, 0], 1: [0, -12, 0]}, 'scale': {0: [1, 1, 1], .6: [.95, .95, .95], 1: [.2, .2, .2]}},
                            'left_wing': {'rotation': {0: [0, 0, 0], .5: [0, 0, 78]}}, 'right_wing': {'rotation': {0: [0, 0, 0], .5: [0, 0, -78]}},
                            'tail_tip': {'position': {0: [0, 0, 0], 1: [0, -4, 10]}, 'rotation': {0: [0, 0, 0], 1: [0, 0, 400]}}})
    ph.save()
    egg('abyssal_phantom', [(10, 8, 24), *NIGHT[1:]], [
        '................', '...bb......bb...', '...bw......wb...', '...bw......wb...',
        '................', 'k......s.......k', 'nk............kn', 'nnk.KKK..KKK.knn',
        'nmnkKee..eeKknmn', 'nmn.........snmn', 'knk.bwwwwwwb.knk', '.k..wbwbbwbw..k.',
        '.....s..........', '..........s.....', '................', '................'], {'b': (118, 124, 156), 'w': STAR[2], 's': STAR[3], 'n': NIGHT[2], 'm': NIGHT[4], 'k': (10, 8, 24), 'K': (10, 8, 24), 'e': (150, 232, 240)})


def crawling_phantom():
    """Phantom de asas quebradas: anda nos pulsos, barriga no chão, quatro olhos na testa."""
    ph = Creature('crawling_phantom', 128, 128, (3, 2))
    HIDE = [(26, 20, 36), (42, 34, 54), (60, 50, 74), (80, 69, 96), (104, 92, 122)]
    CLAW = [(104, 92, 112), (150, 138, 156), (196, 186, 198), (228, 222, 226)]
    EYE, HOT = (228, 84, 122, LIT), (255, 190, 204, LIT)
    hide, claw = carved(HIDE, 6), carved(CLAW, 2)

    def back(face, x, y, w, h, color):
        # Costelas marcando a pele.
        if face in ('left', 'right') and x % 2 == 0 and y > 0: return (*HIDE[4 if y == 1 else 3], 255)
        if face == 'top' and y % 2 == 0 and x not in (w // 2, w // 2 - 1): return (*HIDE[2], 255)
        return hide(face, x, y, w, h, color)

    def brow(face, x, y, w, h, color):
        if face == 'front' and (x, y) in ((1, 1), (w - 2, 1)): return HOT
        if face == 'front' and (x, y) in ((0, 0), (w - 1, 0), (2, 2), (w - 3, 2)): return EYE
        return hide(face, x, y, w, h, color)

    def fangs(face, x, y, w, h, color):
        return claw(face, x, y, w, h, color) if face in ('front', 'left', 'right') and x % 2 else hide(face, x, y, w, h, color)

    root = ph.bone('root')
    body = ph.bone('body', 'root', (0, 3, 0))
    ph.cube(body, (-4, 1.6, -5), (8, 4, 6), HIDE, back)
    ph.cube(body, (-3, 1.4, 1), (6, 3, 6), HIDE, back)
    for i, z in enumerate((-4.4, -2, .6, 3)): ph.cube(body, (-.5, (5, 5, 4, 3.8)[i], z), (1, (3, 3, 2, 2)[i], 1), CLAW, claw, rotation=(-38, (8, -10, 6, -8)[i], 0), pivot=(0, 5, z + .5))
    head = ph.bone('head', 'body', (0, 3.2, -5))
    ph.cube(head, (-3, 2.2, -10), (6, 3, 5), HIDE, brow)
    ph.cube(head, (-2, 2, -12), (4, 2, 2), HIDE, fangs)
    ph.pair(head, head, (2.2, 4, -7.4), (1, 1, 5), CLAW, claw, rotation=(24, 26, 0), pivot=(2.7, 4.5, -7.4))
    jaw = ph.bone('jaw', 'head', (0, 2, -6), (8, 0, 0))
    ph.cube(jaw, (-2.5, .9, -11.4), (5, 1, 6), HIDE, fangs)
    for side, name in ((1, 'left'), (-1, 'right')):
        at = lambda x, w: x if side > 0 else -x - w
        wing = ph.bone(name + '_wing', 'body', (3.5 * side, 4.4, -3))
        turn, joint = (0, 0, -24 * side), (3.5 * side, 4.4, -3)
        ph.cube(wing, (at(3, 8), 3.6, -4), (8, 2, 2), HIDE, hide, rotation=turn, pivot=joint)
        ph.cube(wing, (at(3, 9), 4.6, -3), (9, 0, 10), HIDE, web(HIDE, side, (.2, .7, 1.7), None, 4), rotation=(-9, 0, -24 * side), pivot=joint)
        hand = ph.bone(name + '_hand', name + '_wing', (10 * side, 7.4, -3))
        ph.cube(hand, (at(9.2, 2), .8, -4), (2, 7, 2), HIDE, hide)
        ph.cube(hand, (at(9.7, 1), 7.4, -3.4), (1, 2, 1), CLAW, claw, rotation=(24, 0, 14 * side))  # osso exposto no cotovelo
        for i, spread in enumerate((-22, 0, 24)): ph.cube(hand, (at(9.7, 1), 0, -7.4), (1, 1, 4), CLAW, claw, rotation=(0, -spread * side, 0), pivot=(10.2 * side, .5, -3.4))
    tail = ph.bone('tail', 'body', (0, 2.6, 7))
    ph.cube(tail, (-1.5, 1.4, 6.8), (3, 2, 5), HIDE, back)
    tip = ph.bone('tail_tip', 'tail', (0, 2.2, 11.6))
    ph.cube(tip, (-.5, 1.6, 11.6), (1, 1, 7), CLAW, claw)

    ph.animate('idle', 3, {'body': {'scale': {0: [1, 1, 1], 1.5: [1.03, 1.07, 1.02], 3: [1, 1, 1]}}, 'head': {'rotation': {0: [0, 0, 0], 1: [0, 14, 4], 1.9: [0, -12, -3], 3: [0, 0, 0]}},
                           'jaw': {'rotation': {0: [0, 0, 0], 1.5: [9, 0, 0], 3: [0, 0, 0]}}, 'tail': {'rotation': swing(7, 3, 1)}, 'tail_tip': {'rotation': swing(12, 3, 1)}}, loop=True)
    ph.animate('crawl', .8, {'left_wing': {'rotation': {0: [0, 24, 0], .2: [0, 0, 12], .4: [0, -24, 0], .8: [0, 24, 0]}}, 'right_wing': {'rotation': {0: [0, 24, 0], .4: [0, -24, 0], .6: [0, 0, -12], .8: [0, 24, 0]}},
                             'left_hand': {'rotation': {0: [0, 0, 0], .2: [-30, 0, 0], .4: [0, 0, 0], .8: [0, 0, 0]}}, 'right_hand': {'rotation': {0: [0, 0, 0], .4: [0, 0, 0], .6: [-30, 0, 0], .8: [0, 0, 0]}},
                             'body': {'rotation': swing(7, .8, 1), 'position': {0: [0, 0, 0], .2: [0, .6, 0], .4: [0, 0, 0], .6: [0, .6, 0], .8: [0, 0, 0]}}, 'head': {'rotation': swing(-8, .8, 1)},
                             'tail': {'rotation': swing(-16, .8, 1)}, 'tail_tip': {'rotation': swing(-22, .8, 1)}}, loop=True)
    ph.animate('pounce', .6, {'left_wing': {'rotation': {0: [0, 0, 0], .15: [0, -30, 50], .35: [0, 35, 0], .6: [0, 0, 0]}}, 'right_wing': {'rotation': {0: [0, 0, 0], .15: [0, 30, -50], .35: [0, -35, 0], .6: [0, 0, 0]}},
                              'body': {'rotation': {0: [0, 0, 0], .15: [-18, 0, 0], .35: [10, 0, 0], .6: [0, 0, 0]}},
                              'head': {'rotation': {0: [0, 0, 0], .15: [-26, 0, 0], .35: [18, 0, 0], .6: [0, 0, 0]}}, 'jaw': {'rotation': {0: [0, 0, 0], .15: [46, 0, 0], .32: [46, 0, 0], .38: [0, 0, 0]}}})
    ph.animate('death', 1, {'root': {'scale': {0: [1, 1, 1], .4: [1.15, .7, 1.15], 1: [1.3, .05, 1.3]}}, 'left_wing': {'rotation': {0: [0, 0, 0], .4: [0, 20, -34]}}, 'right_wing': {'rotation': {0: [0, 0, 0], .4: [0, -20, 34]}},
                            'jaw': {'rotation': {0: [0, 0, 0], .3: [40, 0, 0]}}})
    ph.save()
    egg('crawling_phantom', [(14, 10, 22), *HIDE[1:]], [
        '................', '................', '................', '.......HH.......',
        '......h..h......', '.....h.HH.h.....', '......h..h......', '.....h....h.....',
        '...KKKKKKKKKK...', '...KreHHHHerK...', '...KKrrrrrrKK...', '.c...KKKKKK...c.',
        'cwk.wCwCwCwC.kwc', 'cw.c........c.wc', '.c.c........c.c.', '................'], {'H': HOT, 'h': HIDE[4], 'e': EYE, 'r': (150, 44, 78), 'K': (14, 10, 22), 'k': HIDE[0], 'c': CLAW[1], 'w': CLAW[3], 'C': CLAW[0]})


def distorted_vex():
    """Um Vex que a realidade cortou em dois e colou errado: metades desencontradas em volta de uma fenda acesa."""
    vex = Creature('distorted_vex', 64, 64, (2, 2))
    BODY = [(40, 24, 62), (66, 40, 94), (94, 60, 128), (126, 86, 164), (164, 122, 200)]
    RIFT = [(24, 128, 134), (54, 188, 184), (124, 238, 226), (222, 255, 250)]
    SPARK, CORE = (*RIFT[2], LIT), (*RIFT[3], LIT)
    skin = carved(BODY, 4)

    def core(face, x, y, w, h, color): return CORE if (x + y) % 2 == 0 else SPARK

    def torso(face, x, y, w, h, color):
        if face in ('front', 'back') and x == w // 2 + (0, -1, 0, 1)[y % 4]: return SPARK
        return skin(face, x, y, w, h, color)

    def half(eye):
        def paint(face, x, y, w, h, color):
            if face == 'front' and (x, y) in eye: return CORE
            if face == 'front' and any(abs(x - a) + abs(y - b) == 1 for a, b in eye): return (*BODY[0], 255)
            # A beirada do corte brilha por dentro.
            if face == 'front' and y == h - 1 and x % 2: return (*BODY[0], 255)
            return skin(face, x, y, w, h, color)
        return paint

    def crystal(face, x, y, w, h, color):
        if y >= h - 2 or x == 0: return CORE if y >= h - 1 else SPARK
        return (*RIFT[1 if (x + y) % 3 else 0], 255)

    def shard(face, x, y, w, h, color):
        # Losango comprido: ponta em cima e embaixo.
        away = abs(x - w // 2)
        if away and (y < 1 or y >= h - 2): return None
        return (CORE if y > h // 2 else SPARK) if not away else (*RIFT[1 if x else 0], 255)

    def tatter(face, x, y, w, h, color):
        return None if face not in ('top', 'bottom') and y >= h - 2 and (x + y) % 2 else skin(face, x, y, w, h, color)

    root = vex.bone('root')
    body = vex.bone('body', 'root', (0, 7, 0))
    vex.cube(body, (-1.5, 4, -1), (3, 4, 2), BODY, torso)
    vex.cube(body, (-1.1, .2, -1.4), (3, 4, 3), BODY, tatter, rotation=(8, 14, 0))
    vex.cube(body, (-.5, 3, -.5), (1, 2, 1), RIFT, core)
    head = vex.bone('head', 'body', (0, 8, 0))
    vex.cube(head, (-3.2, 8.4, -2.5), (3, 5, 5), BODY, half(((1, 2), (1, 3))), rotation=(0, 0, 5))
    vex.cube(head, (.3, 7.7, -2.1), (3, 5, 5), BODY, half(((1, 1),)), rotation=(0, -6, -7))
    vex.cube(head, (-.6, 9, -1.5), (1, 3, 3), RIFT, core)
    vex.cube(head, (-2.8, 13, -.6), (1, 3, 1), BODY, skin, rotation=(-14, 0, 14))
    vex.cube(head, (2, 12, -.4), (1, 2, 1), BODY, skin, rotation=(-14, 0, -26))
    shards = vex.bone('shards', 'head', (0, 13, 0))
    for origin, turn in (((-.2, 14, -.5), (20, 0, 40)), ((3.6, 12.6, 1), (0, 30, 24)), ((-4.6, 11.6, .6), (40, 0, -20))): vex.cube(shards, origin, (1, 1, 1), RIFT, core, rotation=turn)
    left, right = vex.bone('left_arm', 'body', (2, 7.5, 0)), vex.bone('right_arm', 'body', (-2, 7.5, 0))
    vex.cube(left, (1.6, 3, -.5), (1, 5, 1), BODY, skin, rotation=(0, 0, 10))
    # O braço direito cristalizou numa lasca maior que ele.
    vex.cube(right, (-3.8, 4, -1), (2, 4, 2), BODY, torso)
    vex.cube(right, (-3.4, -4, -1.6), (1, 9, 3), RIFT, crystal)
    vex.cube(right, (-4.4, 5.6, -.4), (1, 3, 1), RIFT, core, rotation=(0, 0, 34))
    left_wing, right_wing = vex.bone('left_wing', 'body', (.6, 7, 1)), vex.bone('right_wing', 'body', (-.6, 7, 1))
    for i, (length, turn) in enumerate(((9, -112), (7, -84), (5, -56))): vex.cube(left_wing, (-.9, 7 - length, 1.3 + i * .21), (3, length, 0), RIFT, shard, rotation=(0, 0, -turn), pivot=(.6, 7, 1))
    for i, (length, turn) in enumerate(((6, 104), (4, 66))): vex.cube(right_wing, (-2.1, 7 - length, 1.3 + i * .21), (3, length, 0), RIFT, shard, rotation=(0, 0, -turn), pivot=(-.6, 7, 1))

    beat = lambda sign, wide, length: {'rotation': {round(length * i / 4, 3): [0, sign * (25 + wide * (1, 0, -1, 0, 1)[i]), 0] for i in range(5)}}
    # O tremor não acompanha as asas: ele falha, como imagem com defeito.
    glitch = lambda length: {'position': {0: [0, 0, 0], length * .45: [0, 0, 0], length * .5: [.8, .3, 0], length * .6: [-.6, 0, .3], length * .65: [0, 0, 0], length: [0, 0, 0]}}
    vex.animate('fly', .8, {'left_wing': {'rotation': {round(i * .2, 1): [0, -(40 if i % 2 else 5), 0] for i in range(5)}}, 'right_wing': {'rotation': {round(i * .2, 1): [0, 40 if i % 2 else 5, 0] for i in range(5)}},
                            'body': {'rotation': {0: [12, 0, 0]}}, 'head': glitch(.8), 'right_arm': {'rotation': {0: [-8, 0, 0], .4: [6, 0, 0], .8: [-8, 0, 0]}}, 'shards': {'rotation': {0: [0, 0, 0], .8: [0, 120, 0]}}}, loop=True)
    vex.animate('charge', .2, {'left_wing': beat(-1, 35, .2), 'right_wing': beat(1, 35, .2), 'body': {'rotation': {0: [48, 0, 0]}}, 'head': {'rotation': {0: [-40, 0, 0]}}, 'right_arm': {'rotation': {0: [-126, 0, 0]}}, 'shards': {'position': {0: [0, 0, 2]}}}, loop=True)
    vex.animate('stunned', .4, {'root': {'rotation': {0: [78, 0, 0]}, 'position': {0: [0, 1.5, 5]}}, 'left_wing': {'rotation': {0: [0, -8, 20]}}, 'right_wing': {'rotation': {0: [0, 8, -20]}},
                                'head': {'rotation': {0: [0, 0, -7], .1: [0, 0, 7], .2: [0, 0, -7], .3: [0, 0, 7], .4: [0, 0, -7]}}, 'shards': {'position': {0: [0, 3, 0]}, 'rotation': {0: [0, 0, 0], .4: [0, 120, 0]}}}, loop=True)
    vex.animate('death', 1, {'root': {'scale': {0: [1, 1, 1], .3: [1.3, .8, 1.3], 1: [0, 0, 0]}}, 'head': {'position': {0: [0, 0, 0], 1: [0, 8, 0]}}, 'shards': {'scale': {0: [1, 1, 1], .5: [3, 3, 3], 1: [0, 0, 0]}}, 'right_arm': {'position': {0: [0, 0, 0], 1: [-6, 0, 0]}}})
    vex.save()
    egg('distorted_vex', [(28, 14, 46), *BODY[1:]], [
        '................', '.a............a.', '.ba..........ab.', 'acba........abca',
        '.acb...d...abca.', '..ac...cd..aca..', '...a....c...a...', '....KKK..KKK....',
        '....Kdc..cdK....', '.......dc.......', '......cd........', '.......cd.......',
        '........dc......', '.......cd.......', '................', '................'], {'a': RIFT[0], 'b': RIFT[1], 'c': RIFT[2], 'd': RIFT[3], 'K': (28, 14, 46)})


def pendulum_specter():
    """Relojoeiro sem rosto: mostrador no capuz, peito oco com o pêndulo aceso e uma engrenagem atrás como auréola."""
    sp = Creature('pendulum_specter', 128, 128, (3, 3))
    VEIL = [(20, 24, 44), (30, 38, 66), (44, 56, 92), (62, 78, 120), (88, 108, 154)]
    brass = carved(BRASS, 3)

    def cloth(face, x, y, w, h, color):
        if face == 'top': return (*VEIL[4], 255)
        if face == 'bottom': return (*VEIL[0], 255)
        fold = (0, 1, 2, 1, 0, 2, 3, 1)[(x + len(face)) % 8]
        return (*VEIL[max(0, min(4, fold + (y < 2) + (face == 'front') - (y > h * 2 // 3)))], 255)

    def rags(face, x, y, w, h, color):
        if face == 'bottom': return None
        if face != 'top' and y >= h - 6 and (x * 7 + w * 3) % 7 > h - 1 - y: return None
        return cloth(face, x, y, w, h, color)

    def hollow(face, x, y, w, h, color):
        # Por dentro do peito, a luz do pêndulo pinta o pano.
        if face == 'front': return (*BRASS[1 if abs(x - (w - 1) / 2) + abs(y - h * .6) / 2 < 3.4 else 0], 255)
        return cloth(face, x, y, w, h, color)

    def dial(face, x, y, w, h, color):
        cx, cy = x - (w - 1) / 2, y - (h - 1) / 2
        r = math.hypot(cx, cy)
        if face not in ('front', 'back'): return brass(face, x, y, w, h, color)
        if r > 5.6: return None
        if r > 4.4: return (*BRASS[4 if cx + cy < -3 else 1 if cx + cy > 3 else 3], 255)
        if face == 'back': return (*BRASS[1], 255)
        # Mostrador escuro com ponteiros acesos, parados em cinco para a meia-noite.
        if (abs(cx) < .8 and -3.6 < cy < .8) or (-3.2 < cx < .6 and abs(cx - cy) < .8 and cy < .6): return FLAME if r < 1 else AMBER
        if r > 3.6 and (x + y) % 2 == 0 and round(math.degrees(math.atan2(cy, cx))) % 30 < 12: return (*BRASS[3], 255)
        return (*VEIL[0 if cx + cy > -3 else 1], 255)

    def gear(face, x, y, w, h, color):
        cx, cy = x - (w - 1) / 2, y - (h - 1) / 2
        r, tooth = math.hypot(cx, cy), math.degrees(math.atan2(cy, cx)) % 45
        if r > 8.8 or r < 5.6 or (r > 7 and tooth > 22): return None
        return (*BRASS[4 if cx + cy < -4 else 1 if cx + cy > 4 or r < 6.2 else 2], 255)

    def bob(face, x, y, w, h, color):
        if face not in ('front', 'back'): return AMBER
        r = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2)
        return None if r > w / 2 else FLAME if r < 1.5 else AMBER

    root = sp.bone('root')
    body = sp.bone('body', 'root', (0, 18, 0))
    sp.cube(body, (-5, 11, 2), (10, 15, 1), VEIL, hollow)
    sp.pair(body, body, (3.2, 11, -3), (2, 15, 5), VEIL, cloth)
    sp.cube(body, (-6, 25, -3.5), (12, 3, 7), VEIL, cloth)
    sp.pair(body, body, (4.6, 25.4, -4), (4, 3, 8), VEIL, cloth, rotation=(0, 0, -20), pivot=(5, 27, 0))
    for y in (13, 17, 21): sp.pair(body, body, (.9, y, -3.3), (3, 1, 1), BRASS, brass, rotation=(0, 0, 14))  # costelas de latão
    robe = sp.bone('robe', 'body', (0, 12, 0))
    sp.cube(robe, (-4.5, 3, -2.5), (9, 9, 5), VEIL, rags)
    sp.cube(robe, (-5.5, 0, -3.4), (11, 13, 0), VEIL, rags, rotation=(-9, 0, 0), pivot=(0, 13, -3.4))
    sp.cube(robe, (-5.5, -1, 3), (11, 14, 0), VEIL, rags, rotation=(12, 0, 0), pivot=(0, 13, 3))
    sp.pair(robe, robe, (5, 0, -3), (0, 13, 6), VEIL, rags, rotation=(0, 0, 9), pivot=(5, 13, 0))
    head = sp.bone('head', 'body', (0, 28, 0), (6, 0, 0))
    sp.cube(head, (-6, 27.5, -2.6), (12, 12, 1), BRASS, dial)
    sp.cube(head, (-5, 28, -1.6), (10, 11, 5), VEIL, cloth)
    sp.cube(head, (-6, 38, -4), (12, 2, 7), VEIL, cloth)
    sp.cube(head, (-3.5, 39.4, -1), (7, 2, 5), VEIL, cloth, rotation=(-14, 0, 0))
    sp.pair(head, head, (5.3, 28, -3.6), (1, 11, 6), VEIL, rags)
    halo = sp.bone('halo', 'head', (0, 34, 4.4))
    sp.cube(halo, (-9, 25, 4.4), (18, 18, 0), BRASS, gear)
    pendulum = sp.bone('pendulum', 'body', (0, 25, 0))
    sp.cube(pendulum, (-.5, 15, -1), (1, 10, 1), BRASS, brass)
    sp.cube(pendulum, (-2.5, 11, -1.2), (5, 5, 1), BRASS, bob)
    left, right = sp.bone('left_arm', 'body', (7, 26, 0)), sp.bone('right_arm', 'body', (-7, 26, 0))
    sp.pair(left, right, (6, 15, -1.5), (3, 12, 3), VEIL, rags)
    sp.pair(left, right, (6.8, 11, -.5), (1, 6, 1), BRASS, brass)
    left_hand, right_hand = sp.bone('left_hand', 'left_arm', (7.3, 11, 0)), sp.bone('right_hand', 'right_arm', (-7.3, 11, 0))
    # Dedos como ponteiros de relógio.
    for i, length in enumerate((5, 7, 4)): sp.pair(left_hand, right_hand, (6.8, 11 - length, -1.6 + i * 1.2), (1, length, 1), BRASS, brass, inflate=-.15, rotation=((14, 0, -16)[i], 0, 0), pivot=(7.3, 11, -1.1 + i * 1.2))

    def swinging(length, turns):
        tick = {'rotation': {0: [0, 0, 24], length / 4: [0, 0, 0], length / 2: [0, 0, -24], length * 3 / 4: [0, 0, 0], length: [0, 0, 24]}}
        # A auréola anda aos trancos, um dente por batida.
        steps = {}
        for i in range(4): steps[round(length * i / 4, 3)] = [0, 0, turns * i * 45]; steps[round(length * (i / 4 + .19), 3)] = [0, 0, turns * i * 45]
        steps[length] = [0, 0, turns * 180]
        return {'pendulum': tick, 'halo': {'rotation': steps}, 'robe': {'rotation': swing(6, length, 0)}, 'body': {'position': {0: [0, 0, 0], length / 2: [0, 1.2, 0], length: [0, 0, 0]}},
                'head': {'rotation': {0: [0, 0, -5], length / 2: [0, 0, 5], length: [0, 0, -5]}}, 'left_arm': {'rotation': {0: [-34, 0, 7], length / 2: [-26, 0, 9], length: [-34, 0, 7]}},
                'right_arm': {'rotation': {0: [-8, 0, -7], length / 2: [-16, 0, -9], length: [-8, 0, -7]}}, 'left_hand': {'rotation': {0: [-24, 0, 0]}}}
    sp.animate('swing', 4, swinging(4, 1), loop=True)
    fast = swinging(1, 1); fast['left_arm'] = {'rotation': {0: [-128, 0, 14]}}; fast['right_arm'] = {'rotation': {0: [-128, 0, -14]}}
    sp.animate('swing_fast', 1, fast, loop=True)
    sp.animate('death', 1, {'root': {'scale': {0: [1, 1, 1], .5: [1, .8, 1], 1: [.6, .1, .6]}}, 'head': {'position': {0: [0, 0, 0], .4: [0, 3, 0], 1: [0, -14, -6]}, 'rotation': {0: [0, 0, 0], 1: [50, 0, 180]}},
                            'halo': {'position': {0: [0, 0, 0], 1: [0, 4, 12]}, 'rotation': {0: [0, 0, 0], 1: [0, 0, 540]}}, 'pendulum': {'position': {0: [0, 0, 0], .5: [0, -10, 0]}}})
    sp.save()
    egg('pendulum_specter', [(12, 14, 30), *VEIL[1:]], [
        '................', '................', '................', '................',
        '................', '.....abbbba.....', '....abwwwwba....', '...abwwKwwwba...',
        '...abwwKwwwba...', '...abwwKKKwba...', '...abwwwwwwba...', '....abwwwwba....',
        '.....aabbaa.....', '.......bd.......', '......bddb......', '.......bb.......'], {'a': BRASS[1], 'b': BRASS[3], 'd': BRASS[4], 'w': (232, 226, 206), 'K': (20, 24, 44)})


def cotton(palette, seed=0):
    """Nuvem: cachos redondos com luz em cima e sombra na barriga, em vez de listras."""
    def paint(face, x, y, w, h, color):
        top = len(palette) - 1
        value = top - .4 if face == 'top' else 0 if face == 'bottom' else top - .6 - 2 * (y + .5) / h
        cx, cy = (x + 2 * ((y + seed) // 4 % 2)) % 4, (y + seed) % 4
        if cy == 3 and cx in (1, 2): value -= 1.3
        elif cx == 3 and cy in (1, 2): value -= .9
        elif cy == 0 and cx in (0, 1): value += .8
        return (*palette[min(max(round(value), 0), top)], 255)
    return paint


def mist_ram():
    """Carneiro que é meio nuvem: chifres em espiral dourada, cara sonolenta e cascos que se desfazem em névoa."""
    ram = Creature('mist_ram', 128, 128, gap=.016)
    PUFF = [(150, 142, 190), (184, 177, 216), (212, 207, 234), (234, 231, 247), (252, 251, 255)]
    skin, dark, horn, puff = carved(SKIN, 3), carved(FACE, 5), carved(HORN, 2), cotton(PUFF)

    def hoof(face, x, y, w, h, color):
        if face == 'bottom': return None
        if y >= h - 2: return (*PUFF[3 - (x + y) % 2], 255) if (x + y) % 2 == 0 or y == h - 2 else None
        return dark(face, x, y, w, h, color)

    def face_paint(face, x, y, w, h, color):
        # Olhos semicerrados, um traço aceso sob a pálpebra, e bochecha rosada.
        if face in ('left', 'right'):
            fore = w - 1 - x if face == 'right' else x
            if y == 2 and fore in (1, 2): return (*FACE[0], 255)
            if y == 3 and fore in (1, 2): return (*GLOW[fore == 1], LIT)
            if y == 4 and fore in (0, 1): return (196, 136, 178, 255)
        if face == 'front' and x in (0, w - 1) and y in (2, 3): return (*GLOW[1], LIT) if y == 3 else (*FACE[0], 255)
        return dark(face, x, y, w, h, color)

    def nose(face, x, y, w, h, color):
        if face == 'front' and y == 1 and x in (0, w - 1): return (*FACE[0], 255)
        if face == 'front' and y == 0: return (196, 136, 178, 255)
        return dark(face, x, y, w, h, color)

    def rings(face, x, y, w, h, color):
        return (*HORN[1 if face == 'top' else 0], 255) if (x if face in ('left', 'right') else y) % 3 == 2 and face != 'front' else horn(face, x, y, w, h, color)

    ram.bone('root')
    body = ram.bone('body', 'root', (0, 11, 0))
    ram.cube(body, (-3.5, 8, -6.5), (7, 7, 13), SKIN, skin)
    wool = ram.bone('wool', 'body', (0, 11, 0))
    ram.cube(wool, (-5, 7.5, -7), (10, 9, 14), PUFF, puff)
    for origin, size in (((-4, 15.6, -7.6), (8, 3, 6)), ((-3, 16, -1), (6, 2, 6)), ((-4, 8.6, -9), (8, 7, 3)), ((-3.5, 9, 6), (7, 6, 2))): ram.cube(wool, origin, size, PUFF, puff)
    ram.pair(wool, wool, (4, 10, -7.4), (3, 5, 6), PUFF, puff)
    ram.pair(wool, wool, (3.8, 9, 0), (3, 6, 6), PUFF, cotton(PUFF, 2))
    ram.pair(wool, wool, (2.4, 6.4, -3), (3, 2, 5), PUFF, puff)
    tail = ram.bone('tail', 'body', (0, 14, 7))
    ram.cube(tail, (-1.5, 11.4, 6.6), (3, 4, 3), PUFF, puff)

    head = ram.bone('head', 'body', (0, 14, -7))
    ram.cube(head, (-2.5, 12, -13), (5, 6, 6), FACE, face_paint)
    ram.cube(head, (-2, 12, -15.4), (4, 3, 3), FACE, nose)
    ram.cube(head, (-3, 17, -12.6), (6, 2, 5), PUFF, puff)
    ram.cube(head, (-1.5, 18.4, -13), (3, 1, 3), PUFF, puff)
    ram.pair(head, head, (2.2, 14.6, -9), (4, 1, 2), FACE, dark, rotation=(0, 10, -24), pivot=(2.4, 15, -8))
    # Espiral de verdade: cada gomo gira em torno do mesmo eixo e abre para fora.
    left, right = ram.bone('left_horn', 'head', (2.5, 16, -9)), ram.bone('right_horn', 'head', (-2.5, 16, -9))
    for i in range(7):
        turn, size = math.radians(80 - i * 44), 2 if i < 5 else 1
        radius = 3.5 - i * .22
        y, z = 14.6 + radius * math.sin(turn), -8.6 - radius * math.cos(turn)
        ram.pair(left, right, (2.4 + i * .32, round(y - size / 2, 2), round(z - 1.5, 2)), (size, size, 3), HORN, rings, rotation=(round(math.degrees(turn) - 90, 1), 0, 0), pivot=(3 + i * .32, round(y, 2), round(z, 2)), inflate=.12 - i * .02)

    for name, x, z in (('left_front', .9, -6.1), ('right_front', -3.9, -6.1), ('left_back', .9, 2.6), ('right_back', -3.9, 2.6)):
        leg = ram.bone(name + '_leg', 'root', (x + 1.5, 8.5, z + 1.5))
        ram.cube(leg, (x, 0, z), (3, 9, 3), FACE, hoof)
        ram.cube(leg, (x, 6, z), (3, 3, 3), PUFF, puff, inflate=.4)

    ram.animate('idle', 4, {'wool': {'scale': {0: [1, 1, 1], 2: [1.025, 1.045, 1.02], 4: [1, 1, 1]}}, 'head': {'position': {0: [0, 0, 0], 2: [0, -.5, 0], 4: [0, 0, 0]}, 'rotation': {0: [0, 0, 0], 2: [5, 0, 0], 4: [0, 0, 0]}},
                            'tail': {'rotation': {0: [0, 0, 0], 2.6: [0, 0, 0], 2.8: [0, 16, 0], 3: [0, -16, 0], 3.2: [0, 12, 0], 3.4: [0, 0, 0], 4: [0, 0, 0]}}}, loop=True)
    ram.animate('walk', 1, {'left_front_leg': {'rotation': swing(28, 1)}, 'right_back_leg': {'rotation': swing(28, 1)}, 'right_front_leg': {'rotation': swing(-28, 1)}, 'left_back_leg': {'rotation': swing(-28, 1)},
                            'body': {'position': {0: [0, 0, 0], .25: [0, .7, 0], .5: [0, 0, 0], .75: [0, .7, 0], 1: [0, 0, 0]}, 'rotation': swing(2, 1, 2)},
                            'wool': {'scale': {0: [1, 1, 1], .25: [1.01, .97, 1.01], .5: [1, 1.03, 1], .75: [1.01, .97, 1.01], 1: [1, 1, 1]}},
                            'head': {'rotation': {0: [0, 0, 0], .25: [4, 0, 0], .5: [0, 0, 0], .75: [4, 0, 0], 1: [0, 0, 0]}}, 'tail': {'rotation': swing(12, 1, 1)}}, loop=True)
    down = {0: [0, 0, 0], .2: [0, -8, -2], 1.8: [0, -8, -2], 2: [0, 0, 0]}
    chew = {0: [0, 0, 0], .2: [42, 0, 0], **{round(.4 + i * .2, 2): [34 if i % 2 else 46, 0, 0] for i in range(7)}, 1.8: [42, 0, 0], 2: [0, 0, 0]}
    ram.animate('eat', 2, {'head': {'position': down, 'rotation': chew}})
    ram.animate('dissolve', .5, {'root': {'scale': {0: [1.6, .05, 1.6], .3: [.9, 1.12, .9], .5: [1, 1, 1]}}})
    ram.save()
    egg('mist_ram', [(118, 108, 164), *PUFF[1:]], [
        '................', '................', '................', '................',
        '.HHH........HHH.', 'HiiiH..ww..HiiiH', 'Hi.jiHwwwwHij.iH', 'Hij..Hffffhi.jiH',
        '.HiiiffffffiiiH.', '..HHHKcffcKHHH..', '.....fffffff....', '.....gFFFFg.....',
        '.....gFKKFg.....', '......gggg......', '................', '................'], {'H': HORN[0], 'h': HORN[0], 'i': HORN[2], 'j': HORN[3], 'w': PUFF[4], 'f': FACE[2], 'F': FACE[3], 'g': FACE[0], 'K': (40, 34, 60), 'c': (120, 226, 236)})


def sleepwalker():
    """Só o ovo: o modelo é feito no Blockbench (docs/modelos/sleepwalker.bbmodel)."""
    PJ = [(58, 66, 112), (78, 90, 142), (104, 120, 172), (138, 154, 200), (176, 190, 224)]
    SHEET = [(150, 148, 184), (186, 184, 214), (214, 212, 234), (236, 235, 248)]
    FLESH = [(128, 120, 158), (156, 148, 184), (184, 177, 208), (208, 202, 226)]
    egg('sleepwalker', PJ, [
        '................', '................', '................', '.........ss.....',
        '.......pps......', '......ppp.......', '.....ppppp......', '....wwwwwwww....',
        '....ffffffff....', '....fKKffKKf....', '....ffffffff....', '..wPwPwPwPwPw...',
        '..wPwPwPwPwPw...', '...wPwPwPwPw....', '................', '................'], {'s': STAR[3], 'p': PJ[1], 'w': SHEET[2], 'P': PJ[2], 'f': FLESH[2], 'K': FACE[0]})


def cloud_allay():
    """Allay feito de nuvem: topete fofo, bochechas rosadas, cachecol ao vento e asas de três penas."""
    allay = Creature('cloud_allay', 64, 64)
    SKY = [(84, 118, 184), (118, 156, 214), (154, 192, 236), (190, 220, 248), (226, 243, 254)]
    PUFF = [(158, 166, 212), (194, 200, 232), (220, 224, 244), (240, 241, 252), (255, 255, 255)]
    DAWN = [(196, 112, 168), (228, 148, 190), (248, 188, 212)]
    skin, puff, scarf = carved(SKY, 3), cotton(PUFF), carved(DAWN, 2)

    def eyes(face, x, y, w, h, color):
        if face == 'front' and x in (1, w - 2) and y in (2, 3): return (*(PUFF[4] if y == 2 else GLOW[0]), LIT)
        if face == 'front' and y == 4 and x in (0, w - 1): return (*DAWN[2], 255)
        return skin(face, x, y, w, h, color)

    def feather(face, x, y, w, h, color):
        if face not in ('front', 'back'): return None
        if (y == h - 1 and x != w // 2) or (y == 0 and x != w // 2): return None
        return (*PUFF[4 if x == w // 2 else 2 if y > h * 2 // 3 else 3], 255)

    def ribbon(face, x, y, w, h, color):
        return None if y == h - 1 and x == 0 else (*DAWN[1 + (y % 3 == 0) - (y > h - 3)], 255)

    def wisp(face, x, y, w, h, color):
        return None if face != 'top' and y == h - 1 and (x % 2 or face == 'bottom') else puff(face, x, y, w, h, color)

    allay.bone('root')
    body = allay.bone('body', 'root', (0, 6, 0))
    allay.cube(body, (-1.5, 4.5, -1), (3, 4, 2), SKY, skin)
    tail = allay.bone('tail', 'body', (0, 5, 0))
    allay.cube(tail, (-2.5, 3, -2), (5, 2, 4), PUFF, puff)
    allay.cube(tail, (-1.5, 1.2, -.9), (3, 2, 3), PUFF, puff)
    allay.cube(tail, (-.5, -.4, .6), (2, 2, 2), PUFF, wisp)
    allay.cube(body, (-2, 7.6, -1.5), (4, 1, 3), DAWN, scarf, inflate=.15)
    ends = allay.bone('scarf', 'body', (1, 8, 1.4), (24, 0, 0))
    # As duas pontas caem lado a lado, abertas, sem uma cobrir a outra.
    allay.cube(ends, (.1, 2.2, 1.9), (2, 6, 0), DAWN, ribbon, rotation=(0, 0, -7), pivot=(1, 8.2, 1.9))
    allay.cube(ends, (-1.7, 4.2, 2.2), (2, 4, 0), DAWN, ribbon, rotation=(0, 0, 11), pivot=(-.6, 8.2, 2.2))
    head = allay.bone('head', 'body', (0, 8.5, 0))
    allay.cube(head, (-2.5, 8.6, -2.5), (5, 5, 5), SKY, eyes)
    allay.cube(head, (-3, 12.4, -3), (6, 2, 6), PUFF, puff)
    allay.cube(head, (-1.6, 14, -2.2), (4, 2, 4), PUFF, puff)
    allay.cube(head, (.6, 15.4, -1), (2, 1, 2), PUFF, puff)
    allay.pair(head, head, (2.4, 10.8, -1), (1, 3, 3), PUFF, puff)
    left, right = allay.bone('left_arm', 'body', (1.5, 7.6, 0)), allay.bone('right_arm', 'body', (-1.5, 7.6, 0))
    allay.pair(left, right, (1.6, 3.8, -.5), (1, 4, 1), SKY, skin)
    left, right = allay.bone('left_wing', 'body', (2, 7, .8)), allay.bone('right_wing', 'body', (-2, 7, .8))
    # Cada pena começa fora do eixo: as dos dois lados nunca se cruzam nas costas.
    for i, (length, turn) in enumerate(((8, 118), (7, 88), (5, 58))): allay.pair(left, right, (.5, 6.2 - length, .5 + i * .3), (3, length, 0), PUFF, feather, rotation=(0, 0, turn), pivot=(2, 7, .8))

    def flap(sign, wide, length, times):
        step = length / times / 2
        return {'rotation': {round(i * step, 3): [0, sign * (wide if i % 2 else 8), 0] for i in range(times * 2 + 1)}}

    allay.animate('fly', 2, {'body': {'position': {0: [0, 0, 0], 1: [0, .9, 0], 2: [0, 0, 0]}, 'rotation': {0: [6, 0, 0], 1: [10, 0, 0], 2: [6, 0, 0]}},
                             'left_wing': flap(-1, 48, 2, 4), 'right_wing': flap(1, 48, 2, 4), 'tail': {'rotation': {0: [14, 0, 0], 1: [26, 0, 5], 2: [14, 0, 0]}},
                             'scarf': {'rotation': {0: [10, 0, 0], .5: [28, 0, 8], 1: [14, 0, 0], 1.5: [30, 0, -8], 2: [10, 0, 0]}},
                             'left_arm': {'rotation': {0: [10, 0, -12], 1: [18, 0, -18], 2: [10, 0, -12]}}, 'right_arm': {'rotation': {0: [10, 0, 12], 1: [18, 0, 18], 2: [10, 0, 12]}}}, loop=True)
    # Chamado do vento: braços para cima e um giro.
    allay.animate('call', 1, {'root': {'rotation': {0: [0, 0, 0], .8: [0, 360, 0], 1: [0, 360, 0]}, 'position': {0: [0, 0, 0], .4: [0, 3, 0], 1: [0, 0, 0]}}, 'scarf': {'rotation': {0: [0, 0, 0], .3: [60, 0, 0], .8: [60, 0, 0], 1: [0, 0, 0]}},
                              'left_arm': {'rotation': {0: [0, 0, 0], .2: [0, 0, -150], .8: [0, 0, -150], 1: [0, 0, 0]}}, 'right_arm': {'rotation': {0: [0, 0, 0], .2: [0, 0, 150], .8: [0, 0, 150], 1: [0, 0, 0]}}})
    allay.save()
    egg('cloud_allay', [(66, 92, 156), *SKY[1:]], [
        '.....pppppp.....', '....pwwwwwwp....', '...pwwwwwwwwp...', '...pwwqwwqwwp...',
        '....pq.pp.qp....', '................', '.p............p.', 'pwp..wK..Kw..pwp',
        'pwwp.cK..Kc.pwwp', '.pw..........wp.', '...r........r...', '..tsssssssssst..',
        '...ttttttsstt...', '.........sr.....', '.........st.....', '................'], {'w': PUFF[4], 'q': PUFF[2], 'p': PUFF[0], 'K': (52, 70, 128), 'c': GLOW[0], 'r': DAWN[2], 's': DAWN[1], 't': DAWN[0]})


def memory_firefly():
    """Enxame de vagalumes que carrega três lembranças: retratos quebrados girando no meio da luz."""
    swarm = Creature('memory_firefly', 64, 64)
    LIGHT = [(110, 206, 255), (186, 240, 255), (244, 254, 255)]
    MEMORY = [(170, 122, 250), (214, 180, 255), (250, 238, 255)]
    SHELL = [(38, 34, 74), (60, 54, 108), (90, 82, 150)]

    def glow(palette):
        def paint(face, x, y, w, h, color): return (*palette[2 if face == 'top' else 1 if (x + y) % 2 == 0 else 0], LIT)
        return paint

    def wing(face, x, y, w, h, color): return (*LIGHT[1], 255) if face in ('top', 'bottom') else None

    def portrait(kind):
        # Silhuetas simples: casa, pessoa e lua, dentro de uma moldura lascada.
        art = {'casa': ['.#.', '###', '#.#'], 'gente': ['.#.', '.#.', '###'], 'lua': ['.##', '#..', '.##']}[kind]

        def paint(face, x, y, w, h, color):
            if (x, y) in {'casa': ((4, 0), (4, 1)), 'gente': ((0, 4), (1, 4)), 'lua': ((4, 4), (0, 0))}[kind]: return None
            if x in (0, w - 1) or y in (0, h - 1): return (*MEMORY[1], LIT)
            return (*MEMORY[2], LIT) if art[y - 1][x - 1] == '#' else (*MEMORY[0], 255)
        return paint

    swarm.bone('root')
    spins = {}
    # Cada vagalume gira em volta do centro a seu tempo. As voltas são inteiras, para o laço não dar salto.
    for i in range(10):
        name, angle = f'fly{i}', swarm.random.uniform(0, 360)
        radius, height = round(swarm.random.uniform(3.5, 7.5), 2), round(1.5 + i * 1.35, 2)
        turns, bob = (1, 2, -1, -2)[i % 4], round(swarm.random.uniform(1, 2.5), 2)
        orbit = swarm.bone(name, 'root', (0, height, 0), (0, round(angle, 1), 0))
        light = MEMORY if i % 4 == 0 else LIGHT
        swarm.cube(orbit, (radius, height, -1), (1, 1, 1), SHELL, carved(SHELL, i))
        swarm.cube(orbit, (radius, height - .3, .1), (1, 1, 1), light, glow(light), inflate=.12 if i % 3 else .35)
        for side in (0, 1): swarm.cube(orbit, (radius + (.6 if side else -1.6), height + 1.15, -1.1), (2, 0, 1), LIGHT, wing, rotation=(0, 0, -32 if side else 32), pivot=(radius + .5, height + 1.15, -.6))
        spins[name] = {'rotation': {0: [0, 0, 0], 8: [0, 360 * turns, 0]}, 'position': {0: [0, 0, 0], 2: [0, bob, 0], 4: [0, 0, 0], 6: [0, -bob, 0], 8: [0, 0, 0]}}
    for i, (kind, x, y, z) in enumerate((('casa', -3, 8, 1), ('gente', 3, 5, -2), ('lua', 1, 11.5, 2))):
        name = 'memory' + str(i)
        frame = swarm.bone(name, 'root', (x, y, z), (0, i * 120, (-12, 10, 6)[i]))
        swarm.cube(frame, (x - 2.5, y - 2.5, z), (5, 5, 0), MEMORY, portrait(kind))
        spins[name] = {'rotation': {0: [0, 0, 0], 8: [0, (360, -360, 360)[i], 0]}, 'position': {0: [0, 0, 0], 2 + i: [0, 1, 0], 8: [0, 0, 0]}}
    swarm.animate('swarm', 8, spins, loop=True)
    swarm.save()
    egg('memory_firefly', [(18, 16, 40), (38, 34, 74), (56, 50, 104), (76, 68, 136), (100, 92, 166)], [
        '.....a....a.....', '......a..a......', '......a..a......', '................',
        '.ww..........ww.', 'wyyw.c....c.wyyw', 'wyzyw......wyzyw', '.wyzy......yzyw.',
        '..wyw......wyw..', '...bbbbbbbbbb...', '..bccccccccccb..', '..bcdddddddccb..',
        '..bcddddddcccb..', '...bccddccccb...', '....bbbbbbbb....', '................'], {'a': (90, 82, 150), 'w': (92, 150, 206), 'y': LIGHT[1], 'z': LIGHT[2], 'c': LIGHT[1], 'd': LIGHT[2], 'b': LIGHT[0]})


def windmill_sails():
    """Quatro pás de 9 blocos girando em torno do eixo. Uma só é desenhada; as outras repetem a textura dela."""
    sails = Creature('windmill_sails', 256, 128, (19, 19), gap=.02)
    BEAM = [(66, 57, 96), (82, 72, 115), (98, 88, 133), (120, 102, 164), (139, 121, 183)]
    CLOTH = [(166, 150, 206), (190, 176, 224), (214, 204, 240), (234, 228, 250), (248, 246, 255)]

    def cloth(row):
        def paint(face, x, y, w, h, color):
            if face not in ('front', 'back'): return None
            if (x if face == 'front' else w - 1 - x) in (0, w - 1) or y in (0, h - 1): return (*CLOTH[0], 255)
            # A ponta é rasgada, e uma costura clara desce no meio.
            if row == 3 and y < 5 and (x * 5) % 7 > y + 1: return None
            fold = (x // 3 + row) % 3
            return (*(CLOTH[4] if x == w // 2 else CLOTH[1 + fold]), 255)
        return paint

    root = sails.bone('root', pivot=(0, 8, 0))
    sails.cube(root, (-5, 3, -5), (10, 10, 4), BEAM, carved(BEAM, 2))
    sails.cube(root, (-3, 5, -7), (6, 6, 2), CLOTH, carved(CLOTH, 5))
    sails.cube(root, (-2, 6, -1), (4, 4, 9), BEAM, carved(BEAM, 4))
    first = sails.bone('blade0', 'root', (0, 8, 0))
    for i in range(4):
        y = 12 + i * 34
        sails.cube(first, (-1.5, y, -4), (3, 34, 3), BEAM, carved(BEAM, i + 6))
        sails.cube(first, (1.5, y + 2, -2.5), (18, 31, 0), CLOTH, cloth(i))
        for rung in (0, 1): sails.cube(first, (-3, y + 3 + rung * 16, -3), (23, 2, 1), BEAM, carved(BEAM, i * 2 + rung))
    for i in (1, 2, 3):
        blade = sails.bone(f'blade{i}', 'root', (0, 8, 0), (0, 0, 90 * i))
        blade['cubes'] = json.loads(json.dumps(first['cubes']))
    sails.animate('spin', 10, {'root': {'rotation': {0: [0, 0, 0], 10: [0, 0, 360]}}}, loop=True)
    sails.save()


def nightmare_weaver():
    """Entre Phantom esquelético e mariposa: um relógio bate dentro das costelas, e o que ele tece pende das asas."""
    w = Creature('nightmare_weaver', 512, 256, (10, 7))
    EYE, HOT = (176, 92, 255, LIT), (236, 206, 255, LIT)
    # Quase iguais na fase 1 e 2; na 3, as runas viram ouro e os fios viram azul.
    RUNE, THREAD = (178, 94, 254, LIT), (174, 90, 252, LIT)
    FUR = [(46, 38, 74), (66, 55, 102), (92, 78, 134), (124, 108, 168), (160, 144, 202)]
    hide, bone, brass, fur = carved(NIGHT, 5), carved(BONE, 7), carved(BRASS, 4), carved(FUR, 9)

    def hollow(face, x, y, w, h, color): return (*NIGHT[0 if (x + y) % 3 else 1], 255)

    def heart(face, x, y, w, h, color):
        if face not in ('front', 'back', 'left', 'right'): return AMBER
        middle = (w - 1) / 2
        return HOT if (x == round(middle) and y <= middle + .5) or (y == round(middle) and x >= middle) else brass(face, x, y, w, h, color) if x in (0, w - 1) or y in (0, h - 1) else EYE

    def skull(face, x, y, w, h, color):
        # Órbitas fundas que sobem para as têmporas.
        if face == 'front':
            side = min(x, w - 1 - x)
            if (side, y) in ((1, 3), (2, 3), (2, 4)): return HOT if (side, y) == (2, 3) else EYE
            if side in (0, 1, 2, 3) and 2 <= y <= 5 and (side, y) not in ((3, 2), (0, 5)): return (*NIGHT[0], 255)
        if face in ('left', 'right'):
            front = w - 1 - x if face == 'right' else x
            if y == 3 and front < 2: return EYE
            if y in (2, 3, 4) and front < 3: return (*NIGHT[0], 255)
        if face == 'top' and x in (w // 2, w // 2 - 1) and y % 3 != 1: return (*BONE[1], 255)
        return bone(face, x, y, w, h, color)

    def teeth(face, x, y, w, h, color):
        return bone(face, x, y, w, h, color) if face not in ('front', 'left', 'right') or y < h - 1 or x % 2 == 0 else None

    def tufts(face, x, y, w, h, color):
        if face not in ('top', 'bottom') and y >= h - 3 and (x * 5 + w) % 4 > h - 1 - y: return None
        return fur(face, x, y, w, h, color)

    def feather(face, x, y, w, h, color):
        """Antena de mariposa: haste no meio, farpas dos lados."""
        middle = w // 2
        if x == middle: return THREAD if y < 3 else (*BONE[2], 255)
        return (*FUR[3 if y < h // 2 else 2], 255) if y % 2 == 0 and abs(x - middle) <= min(middle, 1 + (h - y) // 3, 1 + y) else None

    def torn(side, slopes, seed, whole):
        """Asa inteira até `whole` da profundidade; daí para trás, só fios de comprimentos diferentes, de ponta acesa."""
        r = random.Random(seed); lengths = [r.uniform(whole + .08, 1) for _ in range(80)]
        def paint(face, x, y, w, h, color):
            if face not in ('top', 'bottom'): return None
            out, back = out_back(face, x, y, w, h, side)
            depth = back / h
            reach = min(abs(out - s * back) for s in slopes)
            rib = reach < .7
            edge = whole - .12 + .1 * math.sin(out * .9 + seed)
            if depth > edge:
                strand = (out * 7 + seed) % 5 in (0, 2) or rib
                if not strand or depth > lengths[out]: return None
                return THREAD if depth > lengths[out] - .1 or (out + back) % 9 == 0 else (*NIGHT[3], 255)
            if rib: return (*NIGHT[4], 255)
            # Olhos falsos de mariposa, no meio da asa.
            eye = math.hypot(out - w * .52, (back - h * .3) * 1.1)
            if eye < 1.6: return HOT
            if eye < 3: return (*NIGHT[0], 255)
            if eye < 4.2: return THREAD if (out + back) % 2 else (*FUR[3], 255)
            if back < 2: return (*FUR[2], 255)
            return (*NIGHT[min(3, int(depth * 3.2) + ((out + back * 2) % 7 == 0))], 255)
        return paint

    def runes(face, x, y, w, h, color):
        if face == 'front' and h > 2 and 1 < x < w - 2 and (x * 3 + y * 5) % 7 < 2: return RUNE
        return brass(face, x, y, w, h, color)

    root = w.bone('root')
    body = w.bone('body', 'root', (0, 20, 0))
    # Tórax: espinha, costelas soltas e o vazio com o relógio.
    w.cube(body, (-2, 25, -10), (4, 3, 20), BONE, bone)
    w.cube(body, (-4, 14, -7), (8, 11, 14), NIGHT, hollow)
    w.cube(body, (-2.5, 15.5, -9.4), (5, 5, 3), BRASS, heart)
    for i, z in enumerate((-9.5, -5.5, -1.5, 2.5, 6.5)):
        wide, deep = (7, 8, 8, 7, 5.5)[i], (12, 13, 13, 11, 9)[i]
        w.pair(body, body, (wide - 1, 25 - deep, z), (1, deep, 2), BONE, bone, rotation=(0, 0, -4))
        w.pair(body, body, (1.4, 24.6, z), (wide - 1, 1, 2), BONE, bone, rotation=(0, 0, -8), pivot=(1.4, 25, z))
        if i: w.pair(body, body, (2.2, 24.6 - deep, z), (wide - 3, 1, 2), BONE, bone, rotation=(0, 0, 14), pivot=(wide - 1, 25 - deep, z))
        w.cube(body, (-.5, 27.4, z), (1, (6, 7, 6, 5, 4)[i], 2), BONE, bone, rotation=(-34, (6, -5, 7, -6, 4)[i], 0), pivot=(0, 27.6, z + 1))
    # Gola de mariposa.
    w.cube(body, (-7, 20, -11), (14, 8, 5), FUR, tufts, rotation=(-14, 0, 0), pivot=(0, 27, -9))
    w.cube(body, (-8.5, 22, -8), (17, 8, 5), FUR, tufts, rotation=(-6, 0, 0), pivot=(0, 28, -6))
    w.pair(body, body, (5, 24, -8), (5, 5, 9), FUR, tufts, rotation=(0, 0, -18))

    neck = w.bone('neck', 'body', (0, 24, -10))
    w.cube(neck, (-1.5, 22.5, -14), (3, 3, 6), BONE, bone)
    head = w.bone('head', 'neck', (0, 24, -13))
    w.cube(head, (-5, 21, -22), (10, 8, 9), BONE, skull)
    w.cube(head, (-3, 20.6, -29), (6, 4, 7), BONE, bone)
    w.cube(head, (-2, 24.4, -27), (4, 2, 5), BONE, bone, rotation=(16, 0, 0))
    w.cube(head, (-2, 19.4, -29.2), (4, 2, 1), BONE, teeth)
    w.pair(head, head, (2.2, 19.2, -28), (1, 2, 7), BONE, teeth)
    w.pair(head, head, (3.4, 26, -16), (2, 2, 10), BONE, bone, rotation=(24, 16, 0), pivot=(4.4, 27, -16))
    w.pair(head, head, (4.2, 22, -15), (1, 2, 7), BONE, bone, rotation=(-6, 26, 0), pivot=(4.7, 23, -15))
    jaw = w.bone('jaw', 'head', (0, 21, -17), (8, 0, 0))
    w.cube(jaw, (-2.5, 18.6, -27), (5, 1, 10), NIGHT, hide)
    w.pair(jaw, jaw, (1.8, 19, -27), (1, 2, 6), BONE, bone)
    left_antenna, right_antenna = w.bone('left_antenna', 'head', (3, 29, -20), (-24, 0, -26)), w.bone('right_antenna', 'head', (-3, 29, -20), (-24, 0, 26))
    w.pair(left_antenna, right_antenna, (-.5, 28.5, -20), (7, 15, 0), BONE, feather)

    # Braços de fiandeira: dois pares, sempre meio dobrados.
    for i, (z, name) in enumerate(((-7, 'front'), (1, 'back'))):
        left, right = w.bone(f'left_{name}_arm', 'body', (6, 16, z), (0, (24, -18)[i], 34)), w.bone(f'right_{name}_arm', 'body', (-6, 16, z), (0, (-24, 18)[i], -34))
        w.pair(left, right, (5.2, 6, z - 1), (2, 11, 2), NIGHT, hide)
        w.pair(left, right, (4.8, 14, z - 1.4), (3, 3, 3), BONE, bone)
        lower_left, lower_right = w.bone(f'left_{name}_claw', f'left_{name}_arm', (6.2, 6.5, z), (-30, 0, -62)), w.bone(f'right_{name}_claw', f'right_{name}_arm', (-6.2, 6.5, z), (-30, 0, 62))
        w.pair(lower_left, lower_right, (5.7, -5, z - .5), (1, 12, 1), BONE, bone)
        w.pair(lower_left, lower_right, (5.7, -9, z - .5), (1, 4, 1), BONE, lambda face, x, y, w_, h, color: THREAD if y > 1 else (*BONE[3], 255), inflate=-.2)

    # Cauda que termina no fuso.
    tail = w.bone('tail', 'body', (0, 23, 9))
    w.cube(tail, (-2.5, 20, 8.4), (5, 5, 8), NIGHT, hide)
    w.cube(tail, (-1, 24, 9.4), (2, 2, 6), BONE, bone)
    mid = w.bone('tail_mid', 'tail', (0, 23, 16))
    w.cube(mid, (-1.5, 21, 16), (3, 3, 9), BONE, bone)
    tip = w.bone('tail_tip', 'tail_mid', (0, 22.5, 25))
    w.cube(tip, (-.5, 22, 24.6), (1, 1, 16), BONE, bone)
    w.cube(tip, (-2, 20.5, 27), (4, 4, 1), BRASS, brass)
    w.cube(tip, (-2.5, 20, 28.2), (5, 5, 6), FUR, lambda face, x, y, w_, h, color: THREAD if (x + y) % 3 == 0 else (*FUR[2 + (x + y) % 2], 255))
    w.cube(tip, (-2, 20.5, 34.4), (4, 4, 1), BRASS, brass)

    for side, name in ((1, 'left'), (-1, 'right')):
        at = lambda x, size: x if side > 0 else -x - size
        wing = w.bone(name + '_wing', 'body', (7 * side, 26, -4))
        w.cube(wing, (at(6, 33), 25, -11), (33, 3, 3), NIGHT, hide)
        w.cube(wing, (at(6, 33), 26.4, -9), (33, 0, 34), NIGHT, torn(side, (.12, .5, 1.1), 3, .66))
        w.cube(wing, (at(37, 4), 24.6, -12), (4, 4, 4), BONE, bone)
        w.cube(wing, (at(38, 1), 26, -19), (1, 1, 8), BONE, bone, rotation=(20, 0, 0), pivot=(at(38, 1), 26.5, -12))
        outer = w.bone(name + '_wing_tip', name + '_wing', (39 * side, 26, -10))
        w.cube(outer, (at(39, 30), 25.5, -10.6), (30, 2, 2), BONE, bone)
        w.cube(outer, (at(38.5, 31), 26.2, -9), (31, 0, 30), NIGHT, torn(side, (.1, .75, 1.7), 11, .56))
        w.cube(outer, (at(68, 7), 26, -10.4), (7, 1, 1), BONE, bone, rotation=(0, -38 * side, 0), pivot=(at(68, 0), 26.5, -10))
        hind = w.bone(name + '_hind_wing', 'body', (6 * side, 24, 4), (0, -26 * side, 0))
        w.cube(hind, (at(5, 28), 23.8, 1), (28, 0, 26), NIGHT, torn(side, (.2, .9), 19, .6))
        w.cube(hind, (at(5, 26), 23.2, .4), (26, 1, 1), BONE, bone)

    # Dois anéis de engrenagem partida; os vãos deixam ver que giram.
    for name, y, radius, count, gone, tilt in (('outer_ring', 18, 27, 14, (3, 4, 9), (14, 0, 10)), ('inner_ring', 20, 18, 10, (2, 7), (-16, 0, -12))):
        tilted = w.bone(name + '_tilt', 'root', (0, y, 0), tilt)
        ring = w.bone(name, name + '_tilt', (0, y, 0))
        long = 2 * radius * math.tan(math.pi / count)
        for i in range(count):
            if i in gone: continue
            turn = (0, i * 360 / count, 0)
            w.cube(ring, (-long / 2, y - 2, -radius - 1), (round(long), 4, 2), BRASS, runes, rotation=turn, pivot=(0, y, 0))
            w.cube(ring, (-1.5, y - 1.5, -radius - 4), (3, 3, 3), BRASS, brass, rotation=turn, pivot=(0, y, 0))

    def pose(**bones):
        """Uma pose parada. `wing` e afins valem para o lado esquerdo e se espelham no direito."""
        out = {}
        for name, turn in bones.items():
            if 'wing' in name: turn = (turn[0], turn[1], -turn[2])  # aqui, positivo ergue
            if name in ('wing', 'wing_tip', 'hind_wing', 'antenna', 'front_arm', 'back_arm', 'front_claw', 'back_claw'):
                out['left_' + name], out['right_' + name] = list(turn), [turn[0], -turn[1], -turn[2]]
            else: out[name] = list(turn)
        return out

    def breathe(poses, length, amount, extra=None):
        """Mantém a pose com um tremor ou respiro de `amount` graus."""
        out = {}
        for i, (name, turn) in enumerate(poses.items()):
            sign = -1 if name.startswith('right') else 1
            axis = 2 if 'wing' in name else 0
            keys = {}
            for step in range(5):
                now = list(turn); now[axis] += round(amount * sign * math.sin(math.pi * step / 2 + i * .4), 2); keys[length * step / 4] = now
            keys[length] = keys[0]
            out[name] = {'rotation': keys}
        for name, channels in (extra or {}).items(): out.setdefault(name, {}).update(channels)
        return out

    bob = lambda much, length: {'body': {'position': {0: [0, 0, 0], length / 4: [0, -much, 0], length * 3 / 4: [0, much, 0], length: [0, 0, 0]}}}
    fly = {'left_wing': flaps(1, 26, 1.6), 'right_wing': flaps(-1, 26, 1.6), 'left_wing_tip': flaps(1, 30, 1.6, -.17), 'right_wing_tip': flaps(-1, 30, 1.6, -.17),
           'left_hind_wing': flaps(1, 18, 1.6, -.1), 'right_hind_wing': flaps(-1, 18, 1.6, -.1), 'body': {**bob(2, 1.6)['body'], 'rotation': {0: [8, 0, 0], .8: [4, 0, 0], 1.6: [8, 0, 0]}},
           'head': {'rotation': {0: [-6, 0, 0], .8: [2, 0, 0], 1.6: [-6, 0, 0]}}, 'jaw': {'rotation': {0: [0, 0, 0], .8: [6, 0, 0], 1.6: [0, 0, 0]}},
           'tail': {'rotation': swing(9, 1.6)}, 'tail_mid': {'rotation': swing(-12, 1.6)}, 'tail_tip': {'rotation': {0: [0, 0, 0], 1.6: [0, 0, 360]}},
           'left_front_claw': {'rotation': swing(10, 1.6)}, 'right_front_claw': {'rotation': swing(-10, 1.6)}, 'left_back_claw': {'rotation': swing(-8, 1.6)}, 'right_back_claw': {'rotation': swing(8, 1.6)}}
    w.animate('fly', 1.6, fly, loop=True)
    # Agulhas e Teia: tudo aberto e erguido, o peito à mostra.
    w.animate('spread', .4, breathe(pose(wing=(0, 12, 26), wing_tip=(0, 10, 14), hind_wing=(0, 24, -14), body=(-34, 0, 0), head=(30, 0, 0), jaw=(16, 0, 0), front_arm=(-50, 0, 40), back_arm=(-30, 0, 36), front_claw=(20, 0, 40), back_claw=(20, 0, 40), tail=(30, 0, 0), tail_mid=(22, 0, 0)), .4, 2.5), loop=True)
    # Mergulho: recolhe-se em lança, a boca aberta.
    w.animate('scream', .3, breathe(pose(wing=(0, -62, 34), wing_tip=(0, -58, 8), hind_wing=(0, -40, 10), body=(18, 0, 0), neck=(-24, 0, 0), head=(-26, 0, 0), jaw=(46, 0, 0), antenna=(-30, 0, 0), front_arm=(40, 0, -20), back_arm=(40, 0, -20), tail=(-16, 0, 0)), .3, 2), loop=True)
    w.animate('dive', .3, breathe(pose(wing=(0, -58, 12), wing_tip=(0, -30, -6), hind_wing=(0, -44, 9), body=(26, 0, 0), head=(-20, 0, 0), jaw=(30, 0, 0), antenna=(-44, 0, 0), front_arm=(-70, 0, -14), back_arm=(50, 0, -16), front_claw=(26, 0, 48), tail=(-8, 0, 0), tail_mid=(-8, 0, 0)), .3, 1.5), loop=True)
    hover = {**fly}
    hover.update({'left_wing': flaps(1, 13, .8), 'right_wing': flaps(-1, 13, .8), 'left_wing_tip': flaps(1, 20, .8, -.2), 'right_wing_tip': flaps(-1, 20, .8, -.2), 'left_hind_wing': flaps(1, 10, .8), 'right_hind_wing': flaps(-1, 10, .8),
                  'body': {**bob(.7, .8)['body'], 'rotation': {0: [16, 0, 4], .4: [16, 0, -4], .8: [16, 0, 4]}}, 'head': {'rotation': {0: [26, 0, 8], .4: [26, 0, -8], .8: [26, 0, 8]}}, 'jaw': {'rotation': {0: [22, 0, 0]}},
                  'tail': {'rotation': {0: [-22, 0, 0]}}, 'tail_mid': {'rotation': {0: [-18, 0, 0]}}, 'tail_tip': {'rotation': {0: [0, 0, 0]}}})
    for name in ('left_front_claw', 'right_front_claw', 'left_back_claw', 'right_back_claw'): hover.pop(name)
    w.animate('hover', .8, hover, loop=True)
    w.animate('exhausted', 2.4, breathe(pose(wing=(0, 8, -30), wing_tip=(0, 0, -26), hind_wing=(0, 10, -34), body=(10, 0, 5), neck=(26, 0, 0), head=(30, 0, 10), jaw=(34, 0, 0), antenna=(40, 0, 10), front_arm=(-20, 0, 30), back_arm=(20, 0, 30), tail=(-34, 0, 0), tail_mid=(-20, 0, 0)), 2.4, 3.5), loop=True)
    # Troca de fase: fecha-se num casulo de asas enquanto os anéis disparam para fora e voltam.
    w.animate('transition', 2, breathe(pose(wing=(0, 58, -34), wing_tip=(0, 74, -10), hind_wing=(0, 40, -40), body=(30, 0, 0), neck=(30, 0, 0), head=(34, 0, 0), front_arm=(-40, 0, -24), back_arm=(-20, 0, -20), tail=(-50, 0, 0), tail_mid=(-50, 0, 0)), .5, 3,
        {'outer_ring_tilt': {'scale': {0: [1, 1, 1], 1: [1.35, 1.35, 1.35], 1.8: [1, 1, 1]}, 'rotation': {0: [0, 0, 0], 2: [180, 0, 180]}}, 'inner_ring_tilt': {'scale': {0: [1, 1, 1], 1: [1.6, 1.6, 1.6], 1.8: [1, 1, 1]}, 'rotation': {0: [0, 0, 0], 2: [-180, 0, -180]}}}), loop=True)
    # Morre desfiando: arqueia, os anéis se soltam, as asas cedem e o corpo se fecha no coração.
    death = {'body': {'rotation': {0: [0, 0, 0], .5: [-50, 0, 0], 1.6: [30, 0, 20], 3: [80, 0, 40]}, 'position': {0: [0, 0, 0], .5: [0, 5, 0], 1.6: [0, -4, 0], 3: [0, -16, 0]}},
             'root': {'scale': {0: [1, 1, 1], 2.3: [1, 1, 1], 3: [.05, .05, .05]}}, 'head': {'rotation': {0: [0, 0, 0], .5: [-40, 0, 0], 1.6: [40, 0, 20]}}, 'jaw': {'rotation': {0: [0, 0, 0], .4: [54, 0, 0], 2: [30, 0, 0]}},
             'outer_ring_tilt': {'scale': {0: [1, 1, 1], 1.5: [1.7, 1.7, 1.7], 2.4: [2, .2, 2]}, 'position': {0: [0, 0, 0], 1: [0, 4, 0], 2.4: [0, -16, 0]}, 'rotation': {0: [0, 0, 0], 2.4: [50, 0, -30]}},
             'inner_ring_tilt': {'scale': {0: [1, 1, 1], 1.2: [1.4, 1.4, 1.4], 2.4: [1.6, .2, 1.6]}, 'position': {0: [0, 0, 0], 2.4: [0, -14, 0]}, 'rotation': {0: [0, 0, 0], 2.4: [-60, 0, 40]}},
             'tail': {'rotation': {0: [0, 0, 0], .5: [50, 0, 0], 2: [-50, 0, 0]}}}
    for name, sign in (('left', 1), ('right', -1)):
        death[name + '_wing'] = {'rotation': {0: [0, 0, 0], .5: [0, 0, -50 * sign], 1.6: [0, -20 * sign, 50 * sign], 3: [0, -60 * sign, 80 * sign]}}
        death[name + '_wing_tip'] = {'rotation': {0: [0, 0, 0], .5: [0, 0, -24 * sign], 1.8: [0, 0, 50 * sign]}}
    w.animate('death', 3, death)
    for name, turn in (('gears_clockwise', -360), ('gears_counter', 360)): w.animate(name, 6, {'outer_ring': {'rotation': {0: [0, 0, 0], 6: [0, turn, 0]}}, 'inner_ring': {'rotation': {0: [0, 0, 0], 6: [0, turn, 0]}}}, loop=True)
    w.save()
    # A fase 3 é a mesma pele com as runas em ouro e os fios em azul.
    swap = {RUNE[:3]: (255, 206, 112), THREAD[:3]: (112, 208, 235)}
    for suffix in ('', '_glowmask'):
        im = Image.open(f'{ASSETS}textures/entity/nightmare_weaver{suffix}.png').convert('RGBA')
        im.putdata([(*swap.get(p[:3], p[:3]), p[3]) for p in (im.get_flattened_data() if hasattr(im, "get_flattened_data") else im.getdata())])
        im.save(f'{ASSETS}textures/entity/nightmare_weaver_collapse{suffix}.png')


if __name__ == '__main__':
    nightmare_weaver()
    windmill_sails()
    abyssal_phantom()
    crawling_phantom()
    distorted_vex()
    paralysis_sentinel()
    pendulum_specter()
    mist_ram()
    sleepwalker()
    cloud_allay()
    memory_firefly()
