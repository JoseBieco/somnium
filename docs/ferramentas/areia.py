"""Texturas e dados dos blocos do Castelo de Areia. Rodar da raiz do projeto: python docs/ferramentas/areia.py"""
import math
import os
import random

from PIL import Image

from alvorada import ASSETS, DATA, add_tag, cut, drop, item, model, out, shaped
from texturas import bevel, new, rgba, save

GRAIN = [(192, 166, 114), (211, 189, 137), (224, 205, 155), (235, 219, 172), (247, 235, 198)]
WET = [(134, 104, 82), (152, 121, 94), (168, 136, 106), (182, 151, 119), (200, 171, 138)]
SHELL = [(196, 122, 130), (226, 160, 160), (244, 196, 186), (253, 224, 210), (255, 244, 232)]
ICE = [((214, 120, 132), (232, 148, 154), (246, 178, 178)), ((206, 170, 104), (228, 198, 134), (244, 220, 164)), ((108, 172, 170), (136, 198, 192), (170, 220, 212)), ((206, 170, 104), (228, 198, 134), (244, 220, 164))]


def grain(pal, seed):
    im, rng = new(), random.Random(seed)
    for y in range(16):
        for x in range(16): im.putpixel((x, y), rgba(pal[rng.choices((1, 2, 3, 4), (3, 9, 5, 1))[0]]))
    return im


def bricks():
    """Tijolos de forma: cada um com a quina clara e grãos soltos na junta."""
    im = grain(GRAIN[:1] + GRAIN[:4], 201)
    for row, start in enumerate((0, 4, 0, 4)):
        for k in range(2): bevel(im, start + k * 8, row * 4, start + k * 8 + 7, row * 4 + 3, GRAIN, 205 + row * 2 + k)
    return im


def molded():
    """Uma concha carimbada na areia, com a moldura da forma."""
    im = bevel(new(), 0, 0, 16, 16, GRAIN, 221)
    for y in range(2, 14):
        for x in range(2, 14):
            dx, dy = x - 7.5, 13 - y
            far, angle = math.hypot(dx, dy), math.degrees(math.atan2(dx, dy))
            rib = abs((angle + 96) % 32 - 16)
            if x in (2, 13) or y in (2, 13): tone = 0
            elif abs(angle) < 62 and far < 10.4: tone = 0 if far > 9.3 or rib > 13 else 4 if rib < 7 else 3
            else: tone = 1
            im.putpixel((x, y), rgba(GRAIN[tone]))
    return im


def wet():
    im = grain(WET, 231)
    for y in range(16):  # as ondas que a água deixou
        for x in range(16):
            wave = (y + round(1.4 * math.sin(x * math.pi / 8))) % 8
            if wave == 0: im.putpixel((x, y), rgba(WET[4]))
            elif wave == 1: im.putpixel((x, y), rgba(WET[0]))
    return im


def lamp():
    """Madrepérola em leque, com a luz saindo pelas estrias."""
    im = bevel(new(), 0, 0, 16, 16, SHELL, 241)
    for y in range(1, 15):
        for x in range(1, 15):
            dx, dy = x - 7.5, 14.5 - y
            far, angle = math.hypot(dx, dy), math.degrees(math.atan2(dx, dy))
            rib = abs((angle + 96) % 24 - 12)
            if far < 13.6: im.putpixel((x, y), rgba(SHELL[0] if far > 12.6 else (255, 250, 222) if rib < 5 and far > 2.5 else (255, 222, 168) if rib < 9 else SHELL[1]))
            else: im.putpixel((x, y), rgba(SHELL[2]))
    return im


def planks():
    """Palitos de sorvete lado a lado, tingidos, com a ponta redonda."""
    im = new()
    for i, (dark, mid, light) in enumerate(ICE):
        rng = random.Random(251 + i)
        for y in range(16):
            for k in range(4):
                x, end = i * 4 + k, (y + i * 5) % 16
                color = dark if k == 3 or end == 15 or end in (0, 14) and k in (0, 2) else light if k == 0 or rng.random() < .16 else mid
                im.putpixel((x, y), rgba(color))
    return im


def family():
    for folder in (ASSETS + 'blockstates', ASSETS + 'models/block', ASSETS + 'items', DATA + 'somnium_insomnia_plane/loot_table/blocks'):
        for file in os.listdir(folder):
            if file.startswith('insomnia_brick'):
                text = open(f'{folder}/{file}', encoding='utf8').read().replace('insomnia_brick', 'castle_sand_brick')
                with open(f'{folder}/{file.replace("insomnia_brick", "castle_sand_brick")}', 'w', encoding='utf8', newline='\n') as f: f.write(text)


def slide():
    """Quatro degraus de um quarto de bloco: o jogo não tem rampa. O lado de baixo é o norte."""
    faces = lambda z0, z1, high: {side: {'texture': '#all', 'uv': uv, **({'cullface': side} if cull else {})} for side, uv, cull in (
        ('north', [0, 16 - high, 16, 16], z0 == 0), ('south', [0, 16 - high, 16, 16], z1 == 16), ('up', [0, z0, 16, z1], False), ('down', [0, z0, 16, z1], True), ('east', [16 - z1, 16 - high, 16 - z0, 16], True), ('west', [z0, 16 - high, z1, 16], True))}
    out(ASSETS + 'models/block/castle_slide.json', {'parent': 'minecraft:block/block', 'textures': {'all': 'somnium_insomnia_plane:block/wet_castle_sand', 'particle': 'somnium_insomnia_plane:block/wet_castle_sand'},
        'elements': [{'from': [0, 0, i * 4], 'to': [16, i * 4 + 4, i * 4 + 4], 'faces': faces(i * 4, i * 4 + 4, i * 4 + 4)} for i in range(4)]})
    out(ASSETS + 'blockstates/castle_slide.json', {'variants': {f'facing={side}': {'model': 'somnium_insomnia_plane:block/castle_slide', **({'y': y} if y else {})} for side, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})


def main():
    cubes = {'molded_castle_sand': molded(), 'wet_castle_sand': wet(), 'shell_lamp': lamp(), 'popsicle_planks': planks()}
    save(bricks(), 'block/castle_sand_bricks')
    family()
    for name, image in cubes.items():
        save(image, 'block/' + name); model(name, 'cube_all', all=name); item(name); drop(name)
        out(ASSETS + f'blockstates/{name}.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/' + name}}})
    slide()

    s, sand = 'somnium_insomnia_plane:', 'minecraft:sand'
    shaped('castle_sand_bricks', 8, ['###', '#L#', '###'], s + 'spectral_lavender', **{'#': sand, 'L': s + 'spectral_lavender'})
    shaped('castle_sand_brick_stairs', 4, ['#  ', '## ', '###'], s + 'castle_sand_bricks', **{'#': s + 'castle_sand_bricks'})
    shaped('castle_sand_brick_slab', 6, ['###'], s + 'castle_sand_bricks', **{'#': s + 'castle_sand_bricks'})
    shaped('castle_sand_brick_wall', 6, ['###', '###'], s + 'castle_sand_bricks', **{'#': s + 'castle_sand_bricks'})
    shaped('molded_castle_sand', 1, ['#', '#'], s + 'castle_sand_bricks', **{'#': s + 'castle_sand_brick_slab'})
    shaped('wet_castle_sand', 8, ['###', '#P#', '###'], sand, **{'#': sand, 'P': 'minecraft:pink_petals'})
    shaped('shell_lamp', 4, [' # ', '#G#', ' # '], s + 'molded_castle_sand', **{'#': s + 'molded_castle_sand', 'G': 'minecraft:glowstone'})
    shaped('popsicle_planks', 4, ['///', '/L/', '///'], s + 'spectral_lavender', **{'/': 'minecraft:stick', 'L': s + 'spectral_lavender'})
    for name, count in (('castle_sand_brick_stairs', 1), ('castle_sand_brick_slab', 2), ('castle_sand_brick_wall', 1), ('molded_castle_sand', 1)): cut(name, 'castle_sand_bricks', count)

    dug = ('castle_sand_bricks', 'castle_sand_brick_stairs', 'castle_sand_brick_slab', 'castle_sand_brick_wall', 'molded_castle_sand', 'wet_castle_sand', 'shell_lamp', 'castle_slide')
    add_tag('block/mineable/shovel', *dug)
    add_tag('block/mineable/axe', 'popsicle_planks')
    add_tag('block/planks', 'popsicle_planks'); add_tag('item/planks', 'popsicle_planks')
    add_tag('block/blocks_motion_no_leaves', *dug, 'popsicle_planks', 'sand_pail', 'painted_parasol', 'sandman_plush', 'sandman_nightcap')
    for kind, name in (('stairs', 'castle_sand_brick_stairs'), ('slabs', 'castle_sand_brick_slab'), ('walls', 'castle_sand_brick_wall')): add_tag('block/' + kind, name); add_tag('item/' + kind, name)


if __name__ == '__main__': main()
