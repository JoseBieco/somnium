"""Dados do Castelo de Areia: prêmios, baús, mapa, conquistas, sons, textos e os modelos do Blockbench.
Rodar da raiz do projeto: python docs/ferramentas/dados_castelo.py <pasta com as exportações>"""
import json
import math
import os
import random
import sys

from PIL import Image

from alvorada import ASSETS, DATA, drop, out
from dados_despertador import edit
from dados_pestana import TEX, model, texture
from texturas import pixels, save

TURNS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
SOUNDS = {'block.plush.sandman': ('Pelúcia boceja', 'Plush yawns'), 'block.sand_pail.open': ('Baldinho solta o prêmio', 'Sand pail spills its prize')}
TEXTS = {
    'block.somnium_insomnia_plane.castle_sand_bricks': ('Tijolos de Areia de Castelo', 'Castle Sand Bricks'), 'block.somnium_insomnia_plane.castle_sand_brick_stairs': ('Escada de Tijolos de Areia de Castelo', 'Castle Sand Brick Stairs'),
    'block.somnium_insomnia_plane.castle_sand_brick_slab': ('Laje de Tijolos de Areia de Castelo', 'Castle Sand Brick Slab'), 'block.somnium_insomnia_plane.castle_sand_brick_wall': ('Muro de Tijolos de Areia de Castelo', 'Castle Sand Brick Wall'),
    'block.somnium_insomnia_plane.molded_castle_sand': ('Areia de Castelo Moldada', 'Molded Castle Sand'), 'block.somnium_insomnia_plane.wet_castle_sand': ('Areia de Castelo Molhada', 'Wet Castle Sand'), 'block.somnium_insomnia_plane.shell_lamp': ('Luminária de Concha', 'Shell Lamp'),
    'block.somnium_insomnia_plane.popsicle_planks': ('Tábuas de Palito', 'Popsicle Planks'), 'block.somnium_insomnia_plane.castle_slide': ('Escorregador de Areia', 'Sand Slide'), 'block.somnium_insomnia_plane.sand_pail': ('Baldinho Gigante', 'Giant Sand Pail'),
    'block.somnium_insomnia_plane.painted_parasol': ('Guarda-sol do Pestana', "Sandman's Parasol"), 'block.somnium_insomnia_plane.painted_parasol.desc.1': ('Um toque troca o sonho pintado por dentro', 'A touch changes the dream painted inside'),
    'block.somnium_insomnia_plane.gallery_parasol': ('Guarda-chuva da Galeria', 'Gallery Umbrella'), 'block.somnium_insomnia_plane.sandman_nightcap': ('Gorro de Dormir', 'Nightcap'), 'block.somnium_insomnia_plane.sandman_plush': ('Pelúcia do João Pestana', 'Sandman Plush'),
    'item.somnium_insomnia_plane.sand_pouch': ('Saco de Areia', 'Sand Pouch'), 'item.somnium_insomnia_plane.sand_pouch.desc.1': ('Põe um monstro para dormir, a até 8 blocos', 'Puts a monster to sleep, up to 8 blocks away'),
    'item.somnium_insomnia_plane.sand_pouch.desc.2': ('O golpe que o acorda dói o dobro', 'The hit that wakes it hurts twice as much'), 'somnium_insomnia_plane.sand_pouch.nothing': ('Ninguém para adormecer aí', 'No one to put to sleep there'),
    'filled_map.somnium_insomnia_plane.sand_castle': ('Mapa do Castelo de Areia', 'Sand Castle Map'),
    'somnium_insomnia_plane.sand_castle.jar.sheep': ('Carneirinhos', 'Little Sheep'), 'somnium_insomnia_plane.sand_castle.jar.kite': ('Pipa', 'Kite'), 'somnium_insomnia_plane.sand_castle.jar.watchmaker': ('Relojoeiro', 'Watchmaker'), 'somnium_insomnia_plane.sand_castle.jar.snow': ('Neve', 'Snow'),
    'somnium_insomnia_plane.sandman.nothing': ('Não há nada seu aqui', 'Nothing here is yours'), 'somnium_insomnia_plane.sandman.reward': ('O baldinho do pátio tombou. A sua parte está lá.', 'The pail in the courtyard has tipped over. Your share is inside.'),
    'advancements.somnium_insomnia_plane.sweet_dreams.title': ('Bons Sonhos', 'Sweet Dreams'), 'advancements.somnium_insomnia_plane.sweet_dreams.description': ('Vença o João Pestana e deixe-o dormir de verdade', 'Defeat the Sandman and let him truly sleep'),
    'advancements.somnium_insomnia_plane.clear_sight.title': ('Lave Esse Rosto', 'Wash That Face'), 'advancements.somnium_insomnia_plane.clear_sight.description': ('Ganhe Olhos Limpos com 4 grãos de areia nos olhos', 'Gain Clear Eyes with 4 grains of sand in your eyes')}
JOURNAL = {
    'journal.somnium_insomnia_plane.sandman.quote': ('"Todos dormem quando ele passa. Menos ele."', '"Everyone sleeps when he passes. Everyone but him."'),
    'journal.somnium_insomnia_plane.sandman.rule': ('Lave o rosto nas fontes. Com 5 grãos nos olhos, você cochila.', 'Wash your face in the fountains. At 5 grains, you doze off.'),
    'journal.somnium_insomnia_plane.sandman.tip': ('Lave com 3 ou 4 grãos e bata mais forte. Do guarda-chuva, dê a volta.', 'Wash at 3 or 4 grains to hit harder. Go around the umbrella.')}


def sounds():
    def change(data):
        for name in SOUNDS: data[name] = {'subtitle': 'subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1], 'sounds': ['somnium_insomnia_plane:' + name.replace('.', '/')]}
        data['music.sand_castle'] = {'sounds': [{'name': 'somnium_insomnia_plane:music/sand_castle', 'stream': True}]}
    edit(ASSETS + 'sounds.json', change)
    lines = open('docs/creditos-audio.md', encoding='utf8').read()
    if '**block/sand_pail:**' not in lines: lines = lines.replace('**entity/waker:**', '**block/sand_pail:** `block/sand_pail/open`\n\n**entity/waker:**').replace('`block/plush/waker`', '`block/plush/sandman`, `block/plush/waker`', 1)
    if '`music/sand_castle`' not in lines: lines = lines.replace('`music/sandman`', '`music/sand_castle`, `music/sandman`', 1)
    open('docs/creditos-audio.md', 'w', encoding='utf8', newline='\n').write(lines)


def texts():
    edit('docs/ferramentas/diario_textos.json', lambda data: data.update({key: list(value) for key, value in JOURNAL.items()}))
    for i, file in enumerate(('pt_br', 'en_us')):
        def change(data):
            for key, value in {**TEXTS, **JOURNAL}.items(): data[key] = value[i]
            for name, value in SOUNDS.items(): data['subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1]] = value[i]
        edit(ASSETS + f'lang/{file}.json', change)


def entry(name, low=1, high=1): return {'type': 'minecraft:item', 'name': name, **({'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]} if high > 1 else {})}


def pool(item, chance=1.0): return {**({'condition': {'type': 'minecraft:random_chance', 'chance': chance}} if chance < 1 else {}), 'rolls': 1, 'entries': [item]}


def loot():
    s = 'somnium_insomnia_plane:'
    for name, chances in (('first', (1, 1, 1, 1)), ('again', (.25, .25, .1, .25))):
        out(DATA + f'somnium_insomnia_plane/loot_table/gameplay/sandman_{name}.json', {'type': 'minecraft:empty', 'pools': [pool(entry(s + n), c) for n, c in zip(('sand_pouch', 'painted_parasol', 'sandman_nightcap', 'sandman_plush'), chances)]
            + [pool(entry(s + 'lunarite_ingot', 4, 8)), pool(entry(s + 'slumber_feather', 3, 6))]})
    chest = lambda name, *pools: out(DATA + f'somnium_insomnia_plane/loot_table/chests/{name}.json', {'type': 'minecraft:chest', 'pools': list(pools), 'random_sequence': s + 'chests/' + name})
    chest('sand_castle_common', pool(entry(s + 'castle_sand_bricks', 8, 20)), pool(entry(s + 'popsicle_planks', 4, 12)), pool(entry('minecraft:nautilus_shell', 1, 2), .5), pool(entry(s + 'spectral_lavender', 2, 6)), pool(entry('minecraft:cookie', 2, 6)), pool(entry(s + 'lunarite_ingot', 1, 2), .6))
    chest('sand_castle_rare', pool(entry(s + 'lunarite_ingot', 2, 5)), pool(entry(s + 'slumber_feather', 1, 3)), pool(entry(s + 'shell_lamp', 2, 4)), pool(entry('minecraft:heart_of_the_sea'), .1), pool(entry(s + 'stellar_membrane', 1, 2), .5),
          pool({'type': 'minecraft:item', 'name': 'minecraft:book', 'modifier': [{'type': 'minecraft:set_enchantments', 'enchantments': {'somnium_insomnia_plane:cloud_step': 1}}]}, .35))
    maze = json.load(open(DATA + 'somnium_insomnia_plane/loot_table/chests/lavender_maze.json', encoding='utf8'))
    guide = json.loads(json.dumps(next(p for p in maze['pools'] if p['entries'][0]['name'] == 'minecraft:filled_map')).replace('dawn_tower', 'sand_castle').replace('on_dawn_maps', 'on_castle_maps'))
    def change(data): data['pools'] = [p for p in data['pools'] if p['entries'][0]['name'] != 'minecraft:filled_map'] + [guide]
    edit(DATA + 'somnium_insomnia_plane/loot_table/chests/cloud_nursery.json', change)
    out(DATA + 'somnium_insomnia_plane/tags/worldgen/structure/on_castle_maps.json', {'values': [s + 'sand_castle']})


def advancements():
    for name, icon, trigger, parent in (('sweet_dreams', 'sandman_plush', 'sandman_defeated', 'root'), ('clear_sight', 'sand_pouch', 'clear_sight', 'sweet_dreams')):
        out(DATA + f'somnium_insomnia_plane/advancement/{name}.json', {'parent': 'somnium_insomnia_plane:' + parent, 'display': {'icon': {'id': 'somnium_insomnia_plane:' + icon}, 'title': {'translate': f'advancements.somnium_insomnia_plane.{name}.title'}, 'description': {'translate': f'advancements.somnium_insomnia_plane.{name}.description'}, 'frame': 'goal' if parent == 'root' else 'task'},
            'criteria': {'done': {'trigger': 'somnium_insomnia_plane:' + trigger}}, 'requirements': [['done']]})


def pouch():
    """Um saquinho de pano remendado, amarrado, com areia escapando pela boca."""
    return pixels(['................', '......sss.......', '.....sySys......', '....kssysk......', '.....kbbk.......', '....rrrrrr......', '.....kbbkr......', '....kblbbk.r....', '...kbllbbbk.....', '..kbllbbbbdk....', '..kblbppbbdk....', '..kbbbppbddk....', '..kbbbbbbddk.s..', '...kbbbdddk.sys.', '....kkkkkk.sysys', '................'],
        {'k': (52, 46, 78), 'b': (92, 100, 158), 'l': (134, 146, 200), 'd': (68, 72, 122), 'p': (214, 130, 146), 'r': (232, 206, 150), 's': (226, 204, 166), 'y': (250, 236, 206), 'S': (255, 246, 224)})


def dream(which):
    """O que há pintado por dentro do pano, 48 por 48: o mar de nuvens, os carneirinhos, o barco de papel, a cidade de brinquedo e o preto."""
    skies = (((38, 44, 92), (122, 96, 158)), ((250, 190, 170), (255, 232, 196)), ((52, 118, 142), (150, 214, 208)), ((92, 72, 138), (240, 160, 152)), ((14, 11, 20), (24, 19, 34)))
    im, rng, n = Image.new('RGBA', (48, 48)), random.Random(300 + which), 48
    low, high = skies[which]
    def dot(x, y, c):
        if 0 <= x < n and 0 <= y < n: im.putpixel((round(x), round(y)), (*c, 255))
    def blob(cx, cy, rx, ry, c, shade=None):
        for y in range(n):
            for x in range(n):
                d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
                if d <= 1: dot(x, y, shade if shade and y > cy + ry * .25 else c)
    for y in range(n):
        for x in range(n):
            t = min(1, max(0, (y + (x * 5 + y * 3) % 4 - 1.5) / 47)); t = round(t * 7) / 7
            dot(x, y, tuple(round(a + (b - a) * t) for a, b in zip(low, high)))
    if which in (0, 3):
        for _ in range(26): dot(rng.randrange(n), rng.randrange(26), (255, 240, 200))
    if which == 0:
        blob(34, 13, 7, 7, (255, 244, 214)); blob(37, 11, 6, 6, (52, 52, 104))
        for cx, cy, r in ((6, 36, 9), (18, 39, 10), (32, 36, 9), (43, 40, 9), (24, 44, 14), (5, 46, 9)): blob(cx, cy, r, r * .6, (232, 220, 246), (186, 170, 220))
    elif which == 1:
        blob(10, 10, 5, 5, (255, 246, 206))
        for y in range(38, 48):
            for x in range(n): dot(x, y, (142, 188, 134) if (x + y) % 5 else (170, 210, 150))
        for x in range(3, 47, 7):
            for y in range(32, 42): dot(x, y, (150, 104, 84)); dot(x + 1, y, (184, 134, 102))
        for y in (34, 38):
            for x in range(1, 47): dot(x, y, (184, 134, 102))
        for cx, cy in ((13, 33), (25, 20), (38, 30)):
            blob(cx, cy, 5, 3.4, (255, 252, 244), (222, 210, 220)); blob(cx + 5, cy - 1, 1.8, 1.8, (74, 60, 80))
            for k in (-2, 2): dot(cx + k, cy + 4, (74, 60, 80)); dot(cx + k, cy + 5, (74, 60, 80))
    elif which == 2:
        for y in range(30, 48):
            for x in range(n):
                if y >= 30 + 1.6 * math.sin(x / 3.2): dot(x, y, (70, 150, 170) if (y + round(1.6 * math.sin(x / 3.2))) % 5 else (190, 236, 230))
        for k in range(8):
            for x in range(12 + k, 37 - k): dot(x, 25 + k, (255, 252, 240) if x < 24 else (226, 214, 214))
        for k in range(14):
            for x in range(24 - k // 2, 25 + k // 2): dot(x, 11 + k, (255, 252, 240) if x < 24 else (222, 206, 214))
        blob(40, 9, 4, 4, (255, 236, 176))
    elif which == 3:
        for x, w, top, c in ((2, 7, 26, (206, 92, 104)), (10, 6, 20, (236, 188, 106)), (17, 8, 29, (104, 170, 172)), (26, 6, 16, (222, 128, 146)), (33, 7, 24, (140, 128, 196)), (41, 6, 28, (236, 188, 106))):
            for y in range(top, 48):
                for px in range(x, x + w): dot(px, y, tuple(v * 78 // 100 for v in c) if px == x + w - 1 else c)
            for y in range(top + 3, 46, 5):
                for px in range(x + 1, x + w - 2, 3): dot(px, y, (255, 240, 180)); dot(px, y + 1, (255, 220, 140))
            for k in range(w // 2 + 1):
                for px in range(x + k, x + w - k): dot(px, top - 1 - k, tuple(v * 62 // 100 for v in c))
    else:
        for x in (17, 30):  # dois olhos quase fechados
            for k in range(-3, 4): dot(x + k, 25 + (abs(k) < 2), (226, 204, 166))
        for _ in range(9): dot(rng.randrange(n), rng.randrange(30, 48), (70, 58, 60))
    return im


def parasol(folder):
    """Junta as faces que se veem numa folha pequena; a de baixo do pano é o sonho."""
    data = json.load(open(f'{folder}/painted_parasol.json', encoding='utf8'))
    project, image = texture('painted_parasol')
    sheet, x, y, row = Image.new('RGBA', (256, 128)), 0, 0, 0
    parts, pieces = [], []
    for name, e in zip((c['name'] for c in project['elements']), data['elements']):
        faces = {}
        for side, face in e['faces'].items():
            if side == 'down' and name.endswith('navy'):
                if name == 'rim_navy': faces[side] = {'uv': [0, 0, 16, 16], 'texture': '#dream'}
                continue
            u0, v0, u1, v1 = (round(v * size / 16) for v, size in zip(face['uv'], (*image.size, *image.size)))
            piece = image.crop((min(u0, u1), min(v0, v1), max(u0, u1), max(v0, v1)))
            faces[side] = {'texture': '#0', **({'rotation': face['rotation']} if 'rotation' in face else {})}
            pieces.append((piece, faces[side], u0 > u1, v0 > v1))
        parts.append({'from': e['from'], 'to': e['to'], 'faces': faces})
    for piece, face, across, over in sorted(pieces, key=lambda one: -one[0].height):
        if x + piece.width > 256: x, y, row = 0, y + row, 0
        assert y + piece.height <= 128
        sheet.paste(piece, (x, y)); row = max(row, piece.height)
        u, v = [x / 16, (x + piece.width) / 16], [y / 8, (y + piece.height) / 8]
        x += piece.width
        if across: u.reverse()
        if over: v.reverse()
        face['uv'] = [u[0], v[0], u[1], v[1]]
    sheet.save(TEX + 'block/painted_parasol.png')
    cloth = {'ambientocclusion': False, 'parent': 'minecraft:block/block', 'textures': {'0': 'somnium_insomnia_plane:block/painted_parasol', 'particle': 'somnium_insomnia_plane:block/painted_parasol', 'dream': 'somnium_insomnia_plane:block/parasol_dream_0'}}
    small = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -2, 0], 'scale': [.25] * 3}, 'fixed': {'translation': [0, -3, 0], 'scale': [.25] * 3}, 'ground': {'translation': [0, 2, 0], 'scale': [.15] * 3},
             'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2, 0], 'scale': [.25] * 3}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 1, 0], 'scale': [.25] * 3}}
    def write(name, body):
        with open(ASSETS + f'models/block/{name}.json', 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(body, separators=(',', ':')) + '\n')
    write('painted_parasol_0', {**cloth, 'elements': parts})
    write('painted_parasol_pole', {k: v for k, v in cloth.items() if k != 'textures'} | {'textures': {k: v for k, v in cloth['textures'].items() if k != 'dream'}, 'elements': [{**parts[5], 'to': [9, 16, 9]}]})
    write('painted_parasol_item', {'parent': 'somnium_insomnia_plane:block/painted_parasol_0', 'display': small})
    for i in range(5):
        dream(i).save(TEX + f'block/parasol_dream_{i}.png')
        if i: write(f'painted_parasol_{i}', {'parent': 'somnium_insomnia_plane:block/painted_parasol_0', 'textures': {'dream': f'somnium_insomnia_plane:block/parasol_dream_{i}'}})
    for name in ('painted_parasol', 'gallery_parasol'):
        out(ASSETS + f'blockstates/{name}.json', {'variants': {f'dream={i},half={half}': {'model': 'somnium_insomnia_plane:block/painted_parasol_' + (str(i) if half == 'upper' else 'pole')} for i in range(5) for half in ('upper', 'lower')}})
    out(ASSETS + 'items/painted_parasol.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:block/painted_parasol_item'}})


def blocks(folder):
    parasol(folder)
    for name in ('sand_pail', 'sandman_nightcap', 'sandman_plush'): texture(name)[1].save(TEX + f'block/{name}.png')
    turned = lambda target, y: {'model': 'somnium_insomnia_plane:block/' + target, **({'y': y} if y else {})}
    model(folder, 'sand_pail', 'sand_pail', lambda part: not part.endswith('_o')); model(folder, 'sand_pail', 'sand_pail_open', lambda part: part.endswith('_o'))
    out(ASSETS + 'blockstates/sand_pail.json', {'variants': {f'facing={s},open={o}': turned('sand_pail' + ('_open' if o == 'true' else ''), y) for s, y in TURNS.items() for o in ('false', 'true')}})
    for name in ('sandman_nightcap', 'sandman_plush'):
        model(folder, name, name)
        out(ASSETS + f'blockstates/{name}.json', {'variants': {f'facing={s}': turned(name, y) for s, y in TURNS.items()}})
        out(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:block/' + name}}); drop(name)

    path = ASSETS + 'models/block/sandman_nightcap.json'  # na cabeça, a borda do gorro fica na testa
    data = json.load(open(path, encoding='utf8'))
    data['display'] = {'head': {'translation': [0, 9, 0]}}
    with open(path, 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(data, separators=(',', ':')) + '\n')


if __name__ == '__main__':
    sounds(); texts(); loot(); advancements(); save(pouch(), 'item/sand_pouch')
    out(ASSETS + 'items/sand_pouch.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:item/sand_pouch'}})
    out(ASSETS + 'models/item/sand_pouch.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'somnium_insomnia_plane:item/sand_pouch'}})
    drop('painted_parasol')
    path = DATA + 'somnium_insomnia_plane/loot_table/blocks/painted_parasol.json'  # só a metade de baixo solta o item
    edit(path, lambda data: data['pools'][0]['entries'][0].update({'condition': {'type': 'minecraft:match_block', 'blocks': 'somnium_insomnia_plane:painted_parasol', 'state': {'half': 'lower'}}}))
    if len(sys.argv) > 1: blocks(sys.argv[1])
