"""Gera modelo, animações e textura das criaturas. Rodar da raiz do projeto: python docs/ferramentas/criaturas.py

Medidas em pixels do jogo (16 = 1 bloco), y para cima, frente em -z. A textura de cada cubo é desenhada aqui, no
desdobramento padrão de caixa, então mudar uma medida não estraga a pintura.
"""
import json
import math
import random
from PIL import Image

ASSETS = 'common/src/main/resources/assets/somnium/'

WOOL = [(188, 182, 214), (208, 203, 230), (226, 222, 242), (240, 238, 251), (252, 251, 255)]
SKIN = [(120, 108, 150), (136, 123, 167), (152, 139, 183), (168, 156, 198)]
FACE = [(74, 64, 104), (88, 77, 121), (102, 90, 138), (118, 106, 155)]
HORN = [(132, 108, 92), (166, 138, 112), (198, 172, 138), (224, 204, 168)]
GLOW = [(120, 226, 236), (196, 250, 252)]

LIT = 254  # opacidade que marca o pixel que brilha


class Creature:
    def __init__(self, name, width=64, height=64, bounds=(2, 2)):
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
        if inflate: cube['inflate'] = inflate
        if rotation: cube.update(rotation=list(rotation), pivot=list(pivot or [o + n / 2 for o, n in zip(origin, size)]))
        bone['cubes'].append(cube)

    def pair(self, left, right, origin, size, palette, paint=None, inflate=0):
        """O mesmo cubo dos dois lados do corpo. `origin` é o do lado +x."""
        self.cube(left, origin, size, palette, paint, inflate)
        self.cube(right, (-origin[0] - size[0], origin[1], origin[2]), size, palette, paint, inflate)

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

    def save(self):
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


def egg(name, base, spots):
    """Ovo de criatura, desenho próprio."""
    im, r = Image.new('RGBA', (16, 16), (0, 0, 0, 0)), random.Random(name)
    marks = [(r.randint(4, 11), r.randint(4, 12), r.choice((1, 1.5))) for _ in range(6)]
    for y in range(1, 15):
        for x in range(2, 14):
            ry, rx = (y - 8.5) / 6.2, (x - 7.5) / (4.9 if y > 8 else 4.9 - (8 - y) * .32)
            d = rx * rx + ry * ry
            if d > 1: continue
            palette = spots if any(math.hypot(x - mx, y - my) <= mr for mx, my, mr in marks) else base
            value = 1.6 - rx * .9 - ry * 1.1 - (1.2 if d > .74 else 0)
            im.putpixel((x, y), (*palette[min(max(round(value), 0), len(palette) - 1)], 255))
    im.save(f'{ASSETS}textures/item/{name}_spawn_egg.png')


def mist_ram():
    ram = Creature('mist_ram', 128, 64)

    def hoof(face, x, y, w, h, color):
        # As patas somem em névoa: a ponta perde pixels em xadrez.
        if face == 'bottom': return None
        if y >= h - 1: return color if (x + y) % 2 == 0 else None
        return color

    def fluff(face, x, y, w, h, color):
        # Cachos: sombra curta sob cada tufo.
        return (*WOOL[1], 255) if (x + 2 * (y // 3)) % 4 == 0 and y % 3 == 2 else color

    def face_paint(face, x, y, w, h, color):
        if face in ('left', 'right') and y == 2 and x == (w - 3 if face == 'right' else 2): return (*GLOW[1], 255)
        if face in ('left', 'right') and y == 2 and x == (w - 4 if face == 'right' else 3): return (*GLOW[0], 255)
        return color

    def nose(face, x, y, w, h, color):
        return (*FACE[0], 255) if face == 'front' and y == 1 and x in (0, w - 1) else color

    def rings(face, x, y, w, h, color):
        return (*HORN[0], 255) if (x + y) % 3 == 0 else color

    ram.bone('root')
    body = ram.bone('body', 'root', (0, 11, 0))
    ram.cube(body, (-4, 8, -7), (8, 7, 13), SKIN)
    wool = ram.bone('wool', 'body', (0, 11, 0))
    ram.cube(wool, (-5, 7.5, -7.5), (10, 9, 14), WOOL, fluff)
    ram.cube(wool, (-3.5, 16, -6), (7, 2, 10), WOOL, fluff)
    ram.pair(wool, wool, (4.5, 9.5, -5.5), (2, 5, 10), WOOL, fluff)
    ram.cube(wool, (-3.5, 8.5, -8.5), (7, 6, 2), WOOL, fluff)
    ram.cube(wool, (-3.5, 9.5, 5.5), (7, 6, 2), WOOL, fluff)
    tail = ram.bone('tail', 'body', (0, 14, 7))
    ram.cube(tail, (-1.5, 11, 6.5), (3, 4, 3), WOOL, fluff)

    head = ram.bone('head', 'body', (0, 14, -7))
    ram.cube(head, (-2.5, 12, -13), (5, 6, 6), FACE, face_paint)
    ram.cube(head, (-2, 12.2, -15.5), (4, 3, 3), FACE, nose)
    ram.cube(head, (-3, 16.8, -12.3), (6, 2, 5), WOOL, fluff)
    # Chifre em espiral: sobe da testa, desce por trás e volta para a frente.
    left, right = ram.bone('left_horn', 'head', (2.5, 17, -10)), ram.bone('right_horn', 'head', (-2.5, 17, -10))
    ram.pair(left, right, (2.2, 16.2, -11.2), (2, 2, 4), HORN, rings)
    ram.pair(left, right, (2.8, 13.2, -8.2), (2, 4, 2), HORN, rings)
    ram.pair(left, right, (3.4, 11.8, -11.1), (2, 2, 4), HORN, rings)
    ram.pair(left, right, (3.9, 12.8, -12.4), (1, 2, 2), HORN, rings)

    legs = {}
    for name, x, z in (('left_front', .9, -6.1), ('right_front', -3.9, -6.1), ('left_back', .9, 2.6), ('right_back', -3.9, 2.6)):
        legs[name] = ram.bone(name + '_leg', 'root', (x + 1.5, 8.5, z + 1.5))
        ram.cube(legs[name], (x, 0, z), (3, 9, 3), FACE, hoof)

    ram.animate('idle', 3, {'wool': {'scale': {0: [1, 1, 1], 1.5: [1.02, 1.035, 1.02], 3: [1, 1, 1]}},
                            'head': {'position': {0: [0, 0, 0], 1.5: [0, -.3, 0], 3: [0, 0, 0]}},
                            'tail': {'rotation': swing(6, 3, 2)}}, loop=True)
    ram.animate('walk', 1, {'left_front_leg': {'rotation': swing(26, 1)}, 'right_back_leg': {'rotation': swing(26, 1)},
                            'right_front_leg': {'rotation': swing(-26, 1)}, 'left_back_leg': {'rotation': swing(-26, 1)},
                            'body': {'position': {0: [0, 0, 0], .25: [0, .5, 0], .5: [0, 0, 0], .75: [0, .5, 0], 1: [0, 0, 0]}},
                            'tail': {'rotation': swing(12, 1, 2)}}, loop=True)
    down = {0: [0, 0, 0], .2: [0, -8, -2], 1.8: [0, -8, -2], 2: [0, 0, 0]}
    chew = {0: [0, 0, 0], .2: [42, 0, 0], **{round(.4 + i * .2, 2): [34 if i % 2 else 46, 0, 0] for i in range(7)}, 1.8: [42, 0, 0], 2: [0, 0, 0]}
    ram.animate('eat', 2, {'head': {'position': down, 'rotation': chew}})
    ram.animate('dissolve', .5, {'root': {'scale': {0: [1.6, .05, 1.6], .3: [.9, 1.12, .9], .5: [1, 1, 1]}}})
    ram.save()
    egg('mist_ram', WOOL, HORN)


def cloud_allay():
    allay = Creature('cloud_allay', 64, 64)
    SKY = [(140, 176, 222), (168, 200, 236), (196, 222, 246), (222, 240, 253)]

    def eyes(face, x, y, w, h, color):
        if face == 'front' and y in (2, 3) and x in (1, w - 2): return (*(GLOW[1] if y == 2 else GLOW[0]), 255)
        if face == 'front' and y == 4 and x in (0, w - 1): return (236, 178, 214, 255)
        return color

    def wing(face, x, y, w, h, color):
        # Pena de nuvem: larga em cima e recortada embaixo.
        if face not in ('front', 'back'): return None
        out = x if face == 'back' else w - 1 - x
        if side < 0: out = w - 1 - out
        if y > h - 1 - out // 2 or (y == 0 and out > w - 3): return None
        return (*SKY[1], 255) if y >= h - 2 - out // 2 else color

    def wisp(face, x, y, w, h, color):
        return None if face != 'top' and y == h - 1 and (x % 2 or face == 'bottom') else color

    root = allay.bone('root')
    body = allay.bone('body', 'root', (0, 6, 0))
    allay.cube(body, (-1.5, 4.5, -1), (3, 4, 2), SKY)
    allay.cube(body, (-2.5, 2.5, -2), (5, 3, 4), WOOL, wisp)
    allay.cube(body, (-1.5, .5, -1.2), (3, 2, 2), WOOL, wisp)
    head = allay.bone('head', 'body', (0, 8.5, 0))
    allay.cube(head, (-2.5, 8.5, -2.5), (5, 5, 5), SKY, eyes)
    allay.cube(head, (-3, 12.2, -3), (6, 2, 6), WOOL)
    allay.cube(head, (-1.5, 14, -1.8), (4, 1, 3), WOOL)
    left, right = allay.bone('left_arm', 'body', (1.5, 8, 0)), allay.bone('right_arm', 'body', (-1.5, 8, 0))
    allay.pair(left, right, (1.6, 4.2, -.5), (1, 4, 1), SKY)
    left, right = allay.bone('left_wing', 'body', (.6, 7.5, 1.3)), allay.bone('right_wing', 'body', (-.6, 7.5, 1.3))
    side = 1
    allay.cube(left, (.6, 3.5, 1.3), (6, 6, .1), WOOL, wing)
    side = -1
    allay.cube(right, (-6.6, 3.5, 1.3), (6, 6, .1), WOOL, wing)

    def flap(sign, wide, length, times):
        step = length / times / 2
        return {'rotation': {round(i * step, 3): [0, sign * (wide if i % 2 else 8), 0] for i in range(times * 2 + 1)}}

    allay.animate('fly', 2, {'body': {'position': {0: [0, 0, 0], 1: [0, .8, 0], 2: [0, 0, 0]}, 'rotation': {0: [6, 0, 0], 1: [9, 0, 0], 2: [6, 0, 0]}},
                             'left_wing': flap(-1, 48, 2, 4), 'right_wing': flap(1, 48, 2, 4),
                             'left_arm': {'rotation': {0: [10, 0, 12], 1: [18, 0, 18], 2: [10, 0, 12]}}, 'right_arm': {'rotation': {0: [10, 0, -12], 1: [18, 0, -18], 2: [10, 0, -12]}}}, loop=True)
    # Chamado do vento: braços para cima e um giro.
    allay.animate('call', 1, {'root': {'rotation': {0: [0, 0, 0], .8: [0, 360, 0], 1: [0, 360, 0]}, 'position': {0: [0, 0, 0], .4: [0, 3, 0], 1: [0, 0, 0]}},
                              'left_arm': {'rotation': {0: [0, 0, 0], .2: [0, 0, 150], .8: [0, 0, 150], 1: [0, 0, 0]}}, 'right_arm': {'rotation': {0: [0, 0, 0], .2: [0, 0, -150], .8: [0, 0, -150], 1: [0, 0, 0]}}})
    allay.save()
    egg('cloud_allay', WOOL, SKY)


def memory_firefly():
    swarm = Creature('memory_firefly', 32, 32)
    LIGHT = [(150, 226, 255), (190, 240, 255), (228, 250, 255), (255, 255, 255)]
    MEMORY = [(190, 150, 255), (212, 180, 255), (234, 214, 255), (255, 246, 255)]
    swarm.bone('root')
    spins = {}
    # Cada vagalume gira em volta do centro a seu tempo. As voltas são inteiras, para o laço não dar salto.
    for i in range(12):
        name, angle = f'fly{i}', swarm.random.uniform(0, 360)
        radius, height, size = swarm.random.uniform(2.5, 7.5), swarm.random.uniform(2, 14), 1 if i % 3 else 2
        turns, bob = (1, 2, -1, -2)[i % 4], swarm.random.uniform(1, 2.5)
        orbit = swarm.bone(name, 'root', (0, height, 0), (0, round(angle, 1), 0))
        swarm.cube(orbit, (round(radius, 2), round(height, 2), -size / 2), (size, size, size), MEMORY if i % 4 == 0 else LIGHT)
        spins[name] = {'rotation': {0: [0, 0, 0], 8: [0, 360 * turns, 0]},
                       'position': {0: [0, 0, 0], 2: [0, round(bob, 2), 0], 4: [0, 0, 0], 6: [0, round(-bob, 2), 0], 8: [0, 0, 0]}}
    swarm.animate('swarm', 8, spins, loop=True)
    swarm.save()
    egg('memory_firefly', [(38, 34, 74), (52, 46, 98), (68, 60, 122), (88, 80, 148)], LIGHT)


NIGHT = [(20, 18, 40), (30, 28, 58), (42, 39, 78), (58, 54, 102), (80, 75, 132)]
STAR = [(148, 156, 190), (186, 194, 222), (222, 228, 246), (250, 252, 255)]


def flaps(sign, wide, length, start=0):
    """Bater de asa em torno de z, para o osso do lado +x (sign 1) ou -x (-1)."""
    steps = 8
    return {'rotation': {round(length * i / steps, 3): [0, 0, round(sign * wide * math.sin(2 * math.pi * (i / steps + start)), 2)] for i in range(steps + 1)}}


def abyssal_phantom():
    ph = Creature('abyssal_phantom', 128, 64, (4, 2))

    def stars(face, x, y, w, h, color):
        return (*ph.random.choice(STAR[1:]), 255) if ph.random.random() < .06 else color

    def ribs(face, x, y, w, h, color):
        if face in ('left', 'right') and x % 3 == 1 and 0 < y: return (*STAR[1], 255)
        return stars(face, x, y, w, h, color)

    def face_paint(face, x, y, w, h, color):
        if face == 'front' and y == 1 and x in (1, 2, w - 3, w - 2): return (*GLOW[1], 255)
        if face == 'front' and y == h - 1 and x % 2: return (*STAR[2], 255)
        return color

    def membrane(face, x, y, w, h, color):
        # Dedos prateados e a borda de trás rasgada.
        if face not in ('top', 'bottom'): return color
        back = y if face == 'top' else h - 1 - y
        if back >= h - 2 and (x * 7 + 3) % 5 < (2 if back == h - 1 else 1): return None
        if x % 5 == 0 or back == 0: return (*STAR[0 if x % 5 == 0 else 1], 255)
        return stars(face, x, y, w, h, color)

    def sand(face, x, y, w, h, color):
        return color if ph.random.random() > .3 else None

    root = ph.bone('root')
    body = ph.bone('body', 'root', (0, 5, 0))
    ph.cube(body, (-3, 3, -7), (6, 4, 13), NIGHT, ribs)
    ph.cube(body, (-1, 7, -6), (2, 1, 11), STAR)
    head = ph.bone('head', 'body', (0, 5, -7))
    ph.cube(head, (-3.5, 3, -12), (7, 4, 5), NIGHT, face_paint)
    ph.cube(head, (-2.5, 2, -13), (5, 2, 5), STAR)
    ph.pair(head, head, (2.5, 6.5, -10), (1, 3, 1), STAR)
    left, right = ph.bone('left_wing', 'body', (3, 6, 0)), ph.bone('right_wing', 'body', (-3, 6, 0))
    ph.pair(left, right, (3, 5.5, -5), (12, 1, 11), NIGHT, membrane)
    left_tip, right_tip = ph.bone('left_wing_tip', 'left_wing', (15, 6, 0)), ph.bone('right_wing_tip', 'right_wing', (-15, 6, 0))
    ph.pair(left_tip, right_tip, (15, 5.6, -4), (11, 1, 8), NIGHT, membrane)
    tail = ph.bone('tail', 'body', (0, 5.5, 6))
    ph.cube(tail, (-1.5, 4.5, 6), (3, 2, 8), NIGHT, ribs)
    tip = ph.bone('tail_tip', 'tail', (0, 5.5, 14))
    ph.cube(tip, (-1, 5, 14), (2, 1, 8), STAR, sand)

    ph.animate('fly', 2, {'left_wing': flaps(1, 22, 2), 'right_wing': flaps(-1, 22, 2), 'left_wing_tip': flaps(1, 26, 2, -.15), 'right_wing_tip': flaps(-1, 26, 2, -.15),
                          'body': {'position': {0: [0, 0, 0], .5: [0, -1, 0], 1.5: [0, 1, 0], 2: [0, 0, 0]}},
                          'tail': {'rotation': swing(8, 2)}, 'tail_tip': {'rotation': swing(-12, 2)}}, loop=True)
    ph.animate('shoot', .6, {'head': {'rotation': {0: [0, 0, 0], .15: [-28, 0, 0], .3: [22, 0, 0], .6: [0, 0, 0]}, 'position': {0: [0, 0, 0], .15: [0, 0, 1.5], .3: [0, 0, -2], .6: [0, 0, 0]}}})
    ph.animate('death', 1, {'root': {'rotation': {0: [0, 0, 0], 1: [35, 0, 200]}, 'position': {0: [0, 0, 0], 1: [0, -10, 0]}, 'scale': {0: [1, 1, 1], .6: [.9, .9, .9], 1: [.2, .2, .2]}},
                            'left_wing': {'rotation': {0: [0, 0, 0], .5: [0, 0, 70]}}, 'right_wing': {'rotation': {0: [0, 0, 0], .5: [0, 0, -70]}}})
    ph.save()
    egg('abyssal_phantom', NIGHT, STAR)


def crawling_phantom():
    ph = Creature('crawling_phantom', 128, 64, (3, 2))
    HIDE = [(38, 32, 50), (50, 43, 64), (64, 56, 80), (80, 71, 98), (98, 88, 118)]
    CLAW = [(118, 108, 132), (156, 146, 168), (196, 188, 206)]
    EYE = [(214, 92, 122), (255, 150, 168)]

    def face_paint(face, x, y, w, h, color):
        if face == 'front' and y == 1 and x in (1, w - 2): return (*EYE[1], 255)
        if face == 'front' and y == 1 and x in (2, w - 3): return (*EYE[0], 255)
        return color

    def skin(face, x, y, w, h, color):
        if face in ('top', 'bottom') and x % 4 == 0: return (*HIDE[0], 255)
        return color

    def torn(face, x, y, w, h, color):
        if face not in ('top', 'bottom'): return color
        back = y if face == 'top' else h - 1 - y
        if back == h - 1 and x % 3: return None
        return skin(face, x, y, w, h, color)

    root = ph.bone('root')
    body = ph.bone('body', 'root', (0, 3, 0))
    ph.cube(body, (-4, 1.5, -5), (8, 3, 12), HIDE, skin)
    ph.cube(body, (-1.5, 4, -4), (3, 1, 9), HIDE)
    head = ph.bone('head', 'body', (0, 3, -5))
    ph.cube(head, (-3, 1.2, -10), (6, 3, 5), HIDE, face_paint)
    ph.cube(head, (-2.5, .4, -10.5), (5, 1, 5), CLAW)
    left, right = ph.bone('left_wing', 'body', (4, 4, -3)), ph.bone('right_wing', 'body', (-4, 4, -3))
    ph.pair(left, right, (4, 3.4, -4), (7, 1, 9), HIDE, torn)
    left_hand, right_hand = ph.bone('left_hand', 'left_wing', (11, 4, -3)), ph.bone('right_hand', 'right_wing', (-11, 4, -3))
    ph.pair(left_hand, right_hand, (10, 0, -4), (2, 4, 2), HIDE)
    ph.pair(left_hand, right_hand, (10, 0, -6), (2, 1, 2), CLAW)
    tail = ph.bone('tail', 'body', (0, 3, 7))
    ph.cube(tail, (-1.5, 1.8, 7), (3, 2, 9), HIDE, skin)

    ph.animate('idle', 3, {'body': {'scale': {0: [1, 1, 1], 1.5: [1.02, 1.06, 1.02], 3: [1, 1, 1]}}, 'tail': {'rotation': swing(4, 3, 1)}}, loop=True)
    ph.animate('crawl', .8, {'left_wing': {'rotation': swing(22, .8, 1)}, 'right_wing': {'rotation': swing(22, .8, 1)}, 'body': {'rotation': swing(5, .8, 1)},
                             'left_hand': {'position': {0: [0, 0, 0], .2: [0, 1.5, 0], .4: [0, 0, 0], .8: [0, 0, 0]}}, 'right_hand': {'position': {0: [0, 0, 0], .4: [0, 0, 0], .6: [0, 1.5, 0], .8: [0, 0, 0]}},
                             'tail': {'rotation': swing(-14, .8, 1)}}, loop=True)
    ph.animate('pounce', .6, {'left_wing': {'rotation': {0: [0, 0, 0], .15: [0, -30, 55], .35: [0, 35, 10], .6: [0, 0, 0]}}, 'right_wing': {'rotation': {0: [0, 0, 0], .15: [0, 30, -55], .35: [0, -35, -10], .6: [0, 0, 0]}},
                              'head': {'rotation': {0: [0, 0, 0], .15: [-30, 0, 0], .35: [20, 0, 0], .6: [0, 0, 0]}}})
    ph.animate('death', 1, {'root': {'scale': {0: [1, 1, 1], .4: [1.15, .7, 1.15], 1: [1.3, .05, 1.3]}}, 'left_wing': {'rotation': {0: [0, 0, 0], .4: [0, 20, -8]}}, 'right_wing': {'rotation': {0: [0, 0, 0], .4: [0, -20, 8]}}})
    ph.save()
    egg('crawling_phantom', HIDE, EYE)


def distorted_vex():
    vex = Creature('distorted_vex', 64, 64, (2, 2))
    BODY = [(74, 44, 104), (98, 58, 134), (124, 78, 164), (154, 106, 192)]
    RIFT = [(66, 214, 206), (140, 246, 232), (214, 255, 250)]

    def rift(face, x, y, w, h, color):
        # A rachadura luminosa desce em zigue-zague pela frente e pelas costas.
        if face in ('front', 'back') and x == w // 2 + (1 if y // 2 % 2 else -1): return (*RIFT[1], 255)
        return color

    def face_paint(face, x, y, w, h, color):
        if face == 'front' and ((x == 1 and y in (2, 3)) or (x == w - 2 and y == 1)): return (*RIFT[2], 255)
        if face == 'front' and y == h - 1 and 0 < x < w - 1: return (*BODY[0], 255)
        return color

    def tatter(face, x, y, w, h, color):
        return None if face not in ('top', 'bottom') and y == h - 1 and x % 2 else color

    def torn_wing(face, x, y, w, h, color):
        if face in ('left', 'right', 'front', 'back') and (x * 5 + y * 3) % 11 == 0: return None
        return (*RIFT[0], 200) if (x + y) % 4 == 0 else (*color[:3], 200)

    root = vex.bone('root')
    body = vex.bone('body', 'root', (0, 7, 0))
    vex.cube(body, (-1.5, 3, -1), (3, 5, 2), BODY, rift)
    vex.cube(body, (-2, .5, -1.5), (4, 3, 3), BODY, tatter)
    head = vex.bone('head', 'body', (0, 8, 0))
    # A cabeça foi partida e as duas metades não se encaixam mais.
    vex.cube(head, (-2.5, 8, -2.5), (5, 5, 5), BODY, face_paint)
    vex.cube(head, (.6, 13.2, -1.8), (2.6, 1, 3.6), BODY)
    vex.cube(head, (2.6, 10, -.5), (1, 5, 1), RIFT)
    left, right = vex.bone('left_arm', 'body', (2, 7.5, 0)), vex.bone('right_arm', 'body', (-2, 7.5, 0))
    vex.cube(left, (1.5, 3.5, -.5), (1, 4, 1), BODY)
    vex.cube(right, (-3, 0, -1), (1.5, 8, 2), BODY, rift)
    vex.cube(right, (-3.2, -2, -.5), (2, 2, 1), RIFT)
    left_wing, right_wing = vex.bone('left_wing', 'body', (.6, 7, 1)), vex.bone('right_wing', 'body', (-.6, 7, 1))
    vex.cube(left_wing, (.6, 3, 1), (7, 6, .4), BODY, torn_wing)
    vex.cube(right_wing, (-4.6, 5, 1), (4, 4, .4), BODY, torn_wing)

    beat = lambda sign, wide, length: {'rotation': {round(length * i / 4, 3): [0, sign * (25 + wide * (1, 0, -1, 0, 1)[i]), 0] for i in range(5)}}
    vex.animate('fly', .4, {'left_wing': beat(-1, 30, .4), 'right_wing': beat(1, 30, .4), 'body': {'rotation': {0: [12, 0, 0]}}}, loop=True)
    vex.animate('charge', .2, {'left_wing': beat(-1, 35, .2), 'right_wing': beat(1, 35, .2), 'body': {'rotation': {0: [48, 0, 0]}}, 'head': {'rotation': {0: [-40, 0, 0]}}, 'right_arm': {'rotation': {0: [-120, 0, 0]}}}, loop=True)
    vex.animate('stunned', .4, {'root': {'rotation': {0: [78, 0, 0]}, 'position': {0: [0, 1.5, 5]}}, 'left_wing': {'rotation': {0: [0, -8, 20]}}, 'right_wing': {'rotation': {0: [0, 8, -20]}},
                                'head': {'rotation': {0: [0, 0, -7], .1: [0, 0, 7], .2: [0, 0, -7], .3: [0, 0, 7], .4: [0, 0, -7]}}}, loop=True)
    vex.animate('death', 1, {'root': {'scale': {0: [1, 1, 1], .3: [1.3, .8, 1.3], 1: [0, 0, 0]}}, 'head': {'position': {0: [0, 0, 0], 1: [0, 8, 0]}}, 'right_arm': {'position': {0: [0, 0, 0], 1: [-6, 0, 0]}}})
    vex.save()
    egg('distorted_vex', BODY, RIFT)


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
    st = Creature('paralysis_sentinel', 128, 128, (3, 3))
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
    egg('paralysis_sentinel', CLAY[1:], RAG)


def pendulum_specter():
    sp = Creature('pendulum_specter', 128, 128, (2, 3))
    VEIL = [(34, 44, 74), (46, 60, 96), (62, 80, 122), (84, 106, 150)]
    BRASS = [(104, 74, 34), (150, 110, 50), (192, 148, 74), (226, 188, 112)]
    DIAL = [(214, 208, 188), (232, 227, 210), (244, 240, 228)]

    def folds(face, x, y, w, h, color):
        if face in ('top', 'bottom'): return color
        return (*VEIL[(x + (x // 3) + y // 7) % 4], 235)

    def rags(face, x, y, w, h, color):
        if face not in ('top', 'bottom') and y >= h - 5 and (x * 7 + w) % 5 > h - 1 - y: return None
        return folds(face, x, y, w, h, color)

    def dial(face, x, y, w, h, color):
        if face not in ('front', 'back'): return (*BRASS[1], 255)
        cx, cy = x - (w - 1) / 2, y - (h - 1) / 2
        r = math.hypot(cx, cy)
        if r > 5.4: return None
        if r > 4.3: return (*BRASS[2 if cx + cy < 0 else 0], 255)
        # Ponteiros parados em 11h50 e as quatro marcas.
        if face == 'front' and ((abs(cx) < .8 and -4 < cy < .6) or (-3 < cx < .6 and abs(cx - cy) < .8 and cy < .6)): return (*VEIL[0], 255)
        if r > 3.4 and (abs(cx) < .8 or abs(cy) < .8): return (*BRASS[0], 255)
        return (*DIAL[1], 255)

    def bob(face, x, y, w, h, color):
        if face in ('front', 'back') and math.hypot(x - (w - 1) / 2, y - (h - 1) / 2) > w / 2: return None
        return color

    root = sp.bone('root')
    body = sp.bone('body', 'root', (0, 18, 0))
    # O peito é oco: o pêndulo balança entre as costas e as duas abas da frente.
    sp.cube(body, (-5, 10, 2), (10, 16, 1), VEIL, folds)
    sp.pair(body, body, (3, 10, -3), (2, 16, 5), VEIL, folds)
    sp.cube(body, (-6, 25, -3.5), (12, 3, 7), VEIL, folds)
    robe = sp.bone('robe', 'body', (0, 11, 0))
    sp.cube(robe, (-5.5, 1, -3.5), (11, 10, 7), VEIL, rags)
    head = sp.bone('head', 'body', (0, 28, 0))
    sp.cube(head, (-6, 27.5, -2), (12, 12, 3), DIAL, dial)
    sp.cube(head, (-5, 36, -1.5), (10, 5, 4.5), VEIL, folds)
    sp.pair(head, head, (4.6, 29, -1), (1.5, 9, 4), VEIL, folds)
    pendulum = sp.bone('pendulum', 'body', (0, 25, 0))
    sp.cube(pendulum, (-.5, 14, -.5), (1, 11, 1), BRASS)
    sp.cube(pendulum, (-2.5, 10, -1), (5, 5, 1.6), BRASS, bob)
    left, right = sp.bone('left_arm', 'body', (6, 26, 0)), sp.bone('right_arm', 'body', (-6, 26, 0))
    sp.pair(left, right, (5.5, 15, -1.5), (3, 12, 3), VEIL, rags)
    sp.pair(left, right, (6.25, 11.5, -.75), (1.5, 4, 1.5), BRASS)

    def swinging(length):
        tick = {'rotation': {0: [0, 0, 24], length / 2: [0, 0, -24], length: [0, 0, 24]}}
        return {'pendulum': tick, 'robe': {'rotation': swing(5, length, 1)}, 'body': {'position': {0: [0, 0, 0], length / 2: [0, 1, 0], length: [0, 0, 0]}},
                'head': {'rotation': {0: [0, 0, -4], length / 2: [0, 0, 4], length: [0, 0, -4]}}, 'left_arm': {'rotation': {0: [-12, 0, 6]}}, 'right_arm': {'rotation': {0: [-12, 0, -6]}}}
    sp.animate('swing', 4, swinging(4), loop=True)
    sp.animate('swing_fast', 1, swinging(1), loop=True)
    sp.animate('death', 1, {'root': {'scale': {0: [1, 1, 1], 1: [.6, .1, .6]}}, 'head': {'rotation': {0: [0, 0, 0], 1: [0, 0, 360]}}, 'pendulum': {'position': {0: [0, 0, 0], .5: [0, -8, 0]}}})
    sp.save()
    egg('pendulum_specter', VEIL, BRASS)


if __name__ == '__main__':
    abyssal_phantom()
    crawling_phantom()
    distorted_vex()
    paralysis_sentinel()
    pendulum_specter()
    mist_ram()
    cloud_allay()
    memory_firefly()
