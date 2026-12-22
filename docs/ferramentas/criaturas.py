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

    def cube(self, bone, origin, size, palette, paint=None, inflate=0):
        """`paint(face, x, y, w, h, cor)` devolve a cor final do pixel; None deixa transparente."""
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


if __name__ == '__main__':
    mist_ram()
    cloud_allay()
    memory_firefly()
