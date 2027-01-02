"""Texturas e dados dos blocos da Alvorada e do Latão. Rodar da raiz do projeto: python docs/ferramentas/alvorada.py"""
import json
import math
import os
import random

from PIL import Image

from texturas import BRASS, bevel, new, rgba, save

ASSETS, DATA = 'common/src/main/resources/assets/somnium_insomnia_plane/', 'common/src/main/resources/data/'
BRICK = [(190, 142, 146), (220, 178, 170), (236, 202, 188), (248, 224, 208), (255, 240, 226)]
JOINT = (164, 118, 132)
ENAMEL = [(204, 192, 178), (230, 220, 204), (243, 236, 220), (252, 248, 236), (255, 253, 246)]
ROSE, SKY, INK = (206, 100, 124), (112, 140, 198), (54, 44, 66)
METAL = [BRASS[0], (120, 82, 42), BRASS[1], BRASS[2], BRASS[3]]


def bricks():
    im = Image.new('RGBA', (16, 16), rgba(JOINT))
    for row, start in enumerate((0, 4, 0, 4)):
        for k in range(2): bevel(im, start + k * 8, row * 4, start + k * 8 + 7, row * 4 + 3, BRICK, 163 + row * 2 + k)
    return im


def chiseled():
    """Um sol nascendo atrás do horizonte."""
    im = bevel(new(), 0, 0, 16, 16, BRICK, 171)
    for y in range(2, 14):
        for x in range(2, 14):
            d, ray = math.hypot(x - 7.5, y - 11), math.degrees(math.atan2(11 - y, x - 7.5)) % 30
            color = JOINT if x in (2, 13) or y in (2, 13) else BRICK[0] if y > 11 else BRASS[3] if d < 3 else BRASS[2] if d < 4 else BRICK[4] if 11 < ray < 19 and d < 9 else BRICK[1]
            im.putpixel((x, y), rgba(color))
    return im


def pillar(top):
    im = new()
    for y in range(16):
        for x in range(16):
            r = max(abs(x - 7.5), abs(y - 7.5))
            color = (BRICK[3] if r > 7 else JOINT if r > 6 else BRICK[2] if r > 3 else ROSE if r > 2 else BRICK[4]) if top else JOINT if x in (0, 15) else BRICK[(1, 3, 4, 2)[x % 4]] if y not in (0, 15) else BRICK[2]
            im.putpixel((x, y), rgba(color))
    return im


def glass():
    im = new()
    for y in range(16):
        for x in range(16):
            edge, t = x in (0, 15) or y in (0, 15), y / 15
            tint = tuple(round(a + (b - a) * t) for a, b in zip((178, 196, 240), (255, 196, 190)))
            im.putpixel((x, y), rgba(BRICK[3], 230) if edge else rgba((255, 255, 255), 170) if x + y in (7, 8, 11) and 1 < x < 9 else rgba(tint, 96))
    return im


def enamel(): return bevel(new(), 0, 0, 16, 16, ENAMEL, 176)


def dial(size):
    """Mostrador: aro de latão, esmalte, doze marcas. Os ponteiros são do jogo."""
    im, mid = Image.new('RGBA', (size, size)), (size - 1) / 2
    ground = enamel()
    for y in range(size):
        for x in range(size):
            d, a = math.hypot(x - mid, y - mid) / (size / 2), math.degrees(math.atan2(x - mid, mid - y)) % 360
            near = abs((a + 15) % 30 - 15) * math.radians(1) * d * size / 2
            quarter = round(a / 30) % 3 == 0
            if d > .99: color = BRICK[2]
            elif d > .87: color = METAL[4 if x + y < size * .8 else 3 if x + y < size * 1.15 else 2]
            elif d > .82: color = METAL[0]
            elif d > (.58 if quarter else .68) and near < (.9 if quarter and size > 16 else .6): color = ROSE if quarter else SKY
            elif d < .1: color = METAL[2]
            else: color = ground.getpixel((2 + x % 12, 2 + y % 12))[:3]
            im.putpixel((x, y), rgba(color))
    return im


def metal():
    """Chapa escovada com um rebite em cada canto."""
    im, rng = bevel(new(), 0, 0, 16, 16, METAL, 180), random.Random(180)
    for y in range(1, 15):
        x = 1
        while x < 15:
            run, tone = rng.randint(3, 8), rng.choice((2, 3, 3, 3, 4) if y < 8 else (2, 2, 3, 3))
            for k in range(x, min(15, x + run)): im.putpixel((k, y), rgba(METAL[tone]))
            x += run
    for x in (2, 13):
        for y in (2, 13): im.putpixel((x, y), rgba(METAL[4])); im.putpixel((x, y + 1), rgba(METAL[0]))
    return im


def trim():
    im = bevel(new(), 0, 0, 16, 16, METAL, 181)
    for i in range(16):
        for a, b, tone in ((3, 4, 0), (4, 4, 4), (11, 11, 0), (12, 11, 4)):
            if 3 <= i <= 12: im.putpixel((i, a), rgba(METAL[tone])); im.putpixel((a, i), rgba(METAL[tone]))
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)): im.putpixel((x, y), rgba(METAL[0]))
    return im


def grate():
    im = new()
    for y in range(16):
        for x in range(16):
            u, v = (x + y) % 8, (x - y) % 8
            if x in (0, 15) or y in (0, 15): im.putpixel((x, y), rgba(METAL[3]))
            elif u < 2 or v < 2: im.putpixel((x, y), rgba(METAL[4 if u == 0 or v == 0 else 1]))
    return im


def lamp():
    im = trim()
    for y in range(3, 13):
        for x in range(3, 13):
            d = max(abs(x - 7.5), abs(y - 7.5))
            im.putpixel((x, y), rgba(METAL[1] if x in (7, 8) and d > 2 or y in (7, 8) and d > 2 else (255, 250, 224) if d < 2 else (255, 226, 150) if d < 4 else (250, 192, 96)))
    return im


def hand():
    im = new()
    for y in range(16):
        for x in range(16): im.putpixel((x, y), rgba(INK if (x + y) % 7 else (78, 66, 92)))
    return im


def out(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(value, indent=2, ensure_ascii=False) + '\n')


def item(name, model=None): out(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'somnium_insomnia_plane:block/{model or name}'}})


def model(name, parent, **textures): out(ASSETS + f'models/block/{name}.json', {'parent': 'minecraft:block/' + parent, 'textures': {k: 'somnium_insomnia_plane:block/' + v for k, v in textures.items()}})


def drop(name):
    out(DATA + f'somnium_insomnia_plane/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'somnium_insomnia_plane:' + name}]}], 'random_sequence': 'somnium_insomnia_plane:blocks/' + name})


def recipe(name, needs, body):
    out(DATA + f'somnium_insomnia_plane/recipe/{name}.json', body)
    out(DATA + f'somnium_insomnia_plane/advancement/recipes/{name}.json', {'parent': 'minecraft:recipes/root', 'criteria': {
        'has_item': {'conditions': {'items': [{'items': needs}]}, 'trigger': 'minecraft:inventory_changed'},
        'has_the_recipe': {'conditions': {'recipes': 'somnium_insomnia_plane:' + name}, 'trigger': 'minecraft:recipe_unlocked'}},
        'requirements': [['has_the_recipe', 'has_item']], 'rewards': {'recipes': ['somnium_insomnia_plane:' + name]}})


def shaped(name, count, pattern, needs, **key):
    recipe(name, needs, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': key, 'pattern': pattern, 'result': {'count': count, 'id': 'somnium_insomnia_plane:' + name}})


def cut(name, source, count=1):
    recipe(f'{name}_from_{source}_stonecutting', 'somnium_insomnia_plane:' + source, {'type': 'minecraft:stonecutting', 'ingredient': 'somnium_insomnia_plane:' + source, 'result': {'count': count, 'id': 'somnium_insomnia_plane:' + name}})


def add_tag(path, *names):
    path = DATA + f'minecraft/tags/{path}.json'
    tag = json.load(open(path, encoding='utf8')) if os.path.exists(path) else {'values': []}
    tag['values'] += [v for v in ('somnium_insomnia_plane:' + n for n in names) if v not in tag['values']]
    out(path, tag)


def family():
    """Escada, laje e muro saem dos Tijolos de Insônia, com o nome trocado."""
    for folder in (ASSETS + 'blockstates', ASSETS + 'models/block', ASSETS + 'items', DATA + 'somnium_insomnia_plane/loot_table/blocks'):
        for file in os.listdir(folder):
            if file.startswith('insomnia_brick'):
                text = open(f'{folder}/{file}', encoding='utf8').read().replace('insomnia_brick', 'dawn_brick')
                with open(f'{folder}/{file.replace("insomnia_brick", "dawn_brick")}', 'w', encoding='utf8', newline='\n') as f: f.write(text)


def main():
    save(bricks(), 'block/dawn_bricks'); save(chiseled(), 'block/chiseled_dawn_bricks'); save(pillar(False), 'block/dawn_pillar'); save(pillar(True), 'block/dawn_pillar_top')
    save(glass(), 'block/dawn_glass'); save(enamel(), 'block/enamel_block'); save(dial(16), 'block/clock_face_0'); save(hand(), 'block/clock_hands')
    save(metal(), 'block/brass_block'); save(trim(), 'block/brass_trim'); save(grate(), 'block/brass_grate'); save(lamp(), 'block/brass_lamp')
    big = dial(48)
    for i in range(9): save(big.crop((i % 3 * 16, i // 3 * 16, i % 3 * 16 + 16, i // 3 * 16 + 16)), f'block/clock_face_{i + 1}')

    family()
    cubes = ('chiseled_dawn_bricks', 'dawn_glass', 'enamel_block', 'brass_block', 'brass_trim', 'brass_grate', 'brass_lamp')
    for name in cubes: model(name, 'cube_all', all=name); out(ASSETS + f'blockstates/{name}.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/' + name}}}); item(name); drop(name)
    model('dawn_pillar', 'cube_column', end='dawn_pillar_top', side='dawn_pillar'); model('dawn_pillar_horizontal', 'cube_column_horizontal', end='dawn_pillar_top', side='dawn_pillar')
    out(ASSETS + 'blockstates/dawn_pillar.json', {'variants': {'axis=x': {'model': 'somnium_insomnia_plane:block/dawn_pillar_horizontal', 'x': 90, 'y': 90}, 'axis=y': {'model': 'somnium_insomnia_plane:block/dawn_pillar'}, 'axis=z': {'model': 'somnium_insomnia_plane:block/dawn_pillar_horizontal', 'x': 90}}})
    item('dawn_pillar'); drop('dawn_pillar')
    turns = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    for i in range(10): model(f'clock_face_{i}', 'orientable', front=f'clock_face_{i}', side='enamel_block', top='enamel_block')
    out(ASSETS + 'blockstates/clock_face.json', {'variants': {f'facing={side},part={i}': {'model': f'somnium_insomnia_plane:block/clock_face_{i}', **({'y': y} if y else {})} for side, y in turns.items() for i in range(10)}})
    item('clock_face', 'clock_face_0'); drop('clock_face')

    s = 'somnium_insomnia_plane:'
    shaped('dawn_bricks', 8, ['###', '#L#', '###'], s + 'dream_stone', **{'#': s + 'dream_stone', 'L': s + 'spectral_lavender'})
    shaped('dawn_brick_stairs', 4, ['#  ', '## ', '###'], s + 'dawn_bricks', **{'#': s + 'dawn_bricks'})
    shaped('dawn_brick_slab', 6, ['###'], s + 'dawn_bricks', **{'#': s + 'dawn_bricks'})
    shaped('dawn_brick_wall', 6, ['###', '###'], s + 'dawn_bricks', **{'#': s + 'dawn_bricks'})
    shaped('chiseled_dawn_bricks', 1, ['#', '#'], s + 'dawn_bricks', **{'#': s + 'dawn_brick_slab'})
    shaped('dawn_pillar', 2, ['#', '#'], s + 'dawn_bricks', **{'#': s + 'dawn_bricks'})
    for name, count in (('dawn_brick_stairs', 1), ('dawn_brick_slab', 2), ('dawn_brick_wall', 1), ('chiseled_dawn_bricks', 1), ('dawn_pillar', 1)): cut(name, 'dawn_bricks', count)
    shaped('dawn_glass', 8, ['###', '#L#', '###'], s + 'spectral_lavender', **{'#': 'minecraft:glass', 'L': s + 'spectral_lavender'})
    recipe('enamel_block', s + 'dream_stone', {'type': 'minecraft:smelting', 'cookingtime': 200, 'experience': 0.1, 'ingredient': s + 'dream_stone', 'result': {'id': s + 'enamel_block'}})
    shaped('clock_face', 9, ['###', '#G#', '###'], s + 'spectral_gear', **{'#': s + 'enamel_block', 'G': s + 'spectral_gear'})
    shaped('brass_block', 2, ['CG', 'GC'], 'minecraft:copper_block', C='minecraft:copper_block', G='minecraft:glowstone_dust')
    shaped('brass_trim', 4, ['##', '##'], s + 'brass_block', **{'#': s + 'brass_block'})
    shaped('brass_grate', 4, [' # ', '# #', ' # '], s + 'brass_block', **{'#': s + 'brass_block'})
    shaped('brass_lamp', 4, [' # ', '#G#', ' # '], s + 'brass_block', **{'#': s + 'brass_block', 'G': 'minecraft:glowstone'})
    cut('brass_trim', 'brass_block'); cut('brass_grate', 'brass_block', 4)

    solid = ('dawn_bricks', 'dawn_brick_stairs', 'dawn_brick_slab', 'dawn_brick_wall', 'chiseled_dawn_bricks', 'dawn_pillar', 'enamel_block', 'clock_face', 'brass_block', 'brass_grate', 'brass_trim', 'brass_lamp')
    add_tag('block/mineable/pickaxe', *solid)
    add_tag('block/blocks_motion_no_leaves', *solid, 'dawn_glass', 'dawn_hub', 'dawn_chest', 'alarm_clock', 'waker_plush')
    for kind, name in (('stairs', 'dawn_brick_stairs'), ('slabs', 'dawn_brick_slab'), ('walls', 'dawn_brick_wall')): add_tag('block/' + kind, name); add_tag('item/' + kind, name)


if __name__ == '__main__': main()
