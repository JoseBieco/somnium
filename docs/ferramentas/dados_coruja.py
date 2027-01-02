"""Dados da Entrega 14: Coruja, Pena-de-sono, pelúcias e o aviso do Toque. Rodar da raiz do projeto: python docs/ferramentas/dados_coruja.py"""
import base64
import io
import json
import math

from PIL import Image

from alvorada import ASSETS, DATA, add_tag, drop, out, shaped
from criaturas import egg
from dados_despertador import TEX, edit
from texturas import pixels, save

import os
import re

SOUNDS = {
    'entity.pillow_owl.ambient': ('Coruja-Travesseiro pia', 'Pillow Owl hoots'), 'entity.pillow_owl.snore': ('Coruja-Travesseiro ronca', 'Pillow Owl snores'), 'entity.pillow_owl.warn': ('Coruja-Travesseiro avisa: perigo por perto', 'Pillow Owl warns: danger nearby'),
    'entity.pillow_owl.flap': ('Asas de pano batem', 'Cloth wings flap'), 'entity.pillow_owl.hurt': ('Coruja-Travesseiro se fere', 'Pillow Owl hurts'), 'entity.pillow_owl.death': ('Coruja-Travesseiro morre', 'Pillow Owl dies'),
    **{'block.plush.' + n: ('Pelúcia apita', 'Plush squeaks') for n in ('squeak', 'bogeyman', 'waker', 'weaver', 'ram', 'owl', 'sentinel')}}
TEXTS = {
    'entity.somnium_insomnia_plane.pillow_owl': ('Coruja-Travesseiro', 'Pillow Owl'), 'item.somnium_insomnia_plane.pillow_owl_spawn_egg': ('Ovo Gerador de Coruja-Travesseiro', 'Pillow Owl Spawn Egg'), 'item.somnium_insomnia_plane.slumber_feather': ('Pena-de-sono', 'Slumber Feather'),
    'somnium_insomnia_plane.pillow_owl.stays': ('A Coruja fica neste poleiro', 'The owl stays on this perch'), 'somnium_insomnia_plane.pillow_owl.follows': ('A Coruja vem com você', 'The owl comes with you'),
    'block.somnium_insomnia_plane.mist_ram_plush': ('Pelúcia de Carneiro de Névoa', 'Mist Ram Plush'), 'block.somnium_insomnia_plane.sentinel_plush': ('Pelúcia de Sentinela', 'Sentinel Plush'), 'block.somnium_insomnia_plane.owl_plush': ('Pelúcia de Coruja', 'Owl Plush'), 'block.somnium_insomnia_plane.weaver_plush': ('Pelúcia do Tecelão', 'Weaver Plush'),
    'somnium_insomnia_plane.waker.both_bells': ('Acerte os dois sinos!', 'Hit both bells!')}
TURNS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def model(name):
    """Do projeto do Blockbench para o formato de blocos do jogo."""
    project = json.load(open(f'docs/modelos/{name}.bbmodel', encoding='utf8'))
    size, elements = project['resolution']['width'], []
    for e in project['elements']:
        turned = [(axis, angle) for axis, angle in zip('xyz', e.get('rotation', (0, 0, 0))) if angle]
        assert len(turned) < 2, (name, e['name'])
        elements.append({'from': [round(v, 3) for v in e['from']], 'to': [round(v, 3) for v in e['to']], **({'rotation': {'axis': turned[0][0], 'angle': turned[0][1], 'origin': e['origin']}} if turned else {}),
            **({'light_emission': e['light_emission']} if e.get('light_emission') else {}), 'faces': {side: {'uv': [round(v * 16 / size, 4) for v in face['uv']], 'texture': '#0'} for side, face in e['faces'].items()}})
    with open(ASSETS + f'models/block/{name}.json', 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps({'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': {'0': 'somnium_insomnia_plane:block/' + name, 'particle': 'somnium_insomnia_plane:block/' + name}, 'elements': elements}, separators=(',', ':')) + '\n')
    image = Image.open(io.BytesIO(base64.b64decode(project['textures'][0]['source'].split(',')[1]))).convert('RGBA')
    if name == 'mist_ram_plush':  # pisca: o segundo quadro tem os olhos fechados
        shut, uv = image.copy(), next(e for e in project['elements'] if e['name'] == 'head')['faces']['north']['uv']
        x, y, w = int(uv[0]), int(uv[1]), int(uv[2] - uv[0])
        for i in range(w):
            for j in range(3): shut.putpixel((x + i, y + j), image.getpixel((x + 2, y + 2)))
        for i in (0, 1, w - 2, w - 1): shut.putpixel((x + i, y + 1), (36, 28, 56, 255))
        both = Image.new('RGBA', (size, size * 2)); both.paste(image, (0, 0)); both.paste(shut, (0, size)); image = both
        out(TEX + f'block/{name}.png.mcmeta', {'animation': {'height': size, 'width': size, 'frames': [{'index': 0, 'time': 90}, {'index': 1, 'time': 4}]}})
    image.save(TEX + f'block/{name}.png')


def plushes():
    for name in ('mist_ram_plush', 'sentinel_plush', 'sentinel_plush_hiding', 'owl_plush', 'owl_plush_peeking', 'weaver_plush'): model(name)
    turned = lambda name, y: {'model': 'somnium_insomnia_plane:block/' + name, **({'y': y} if y else {})}
    for name in ('mist_ram_plush', 'weaver_plush'): out(ASSETS + f'blockstates/{name}.json', {'variants': {f'facing={s}': turned(name, y) for s, y in TURNS.items()}})
    for name, pose in (('sentinel_plush', 'hiding'), ('owl_plush', 'peeking')): out(ASSETS + f'blockstates/{name}.json', {'variants': {f'facing={s},posed={str(p).lower()}': turned(f'{name}_{pose}' if p else name, y) for s, y in TURNS.items() for p in (False, True)}})
    names = ('mist_ram_plush', 'sentinel_plush', 'owl_plush', 'weaver_plush')
    for name in names: out(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:block/' + name}}); drop(name)
    add_tag('block/blocks_motion_no_leaves', *names)
    for name, item in (('mist_ram_plush', 'somnium_insomnia_plane:spectral_lavender'), ('sentinel_plush', 'somnium_insomnia_plane:wakefulness_essence'), ('owl_plush', 'minecraft:glow_berries')):
        shaped(name, 1, ['F', 'W', 'W'], 'somnium_insomnia_plane:slumber_feather', F='somnium_insomnia_plane:slumber_feather', W='somnium_insomnia_plane:dream_wool')
        def change(data): data['pattern'] = [' F ', 'WIW']; data['key']['I'] = item
        edit(DATA + f'somnium_insomnia_plane/recipe/{name}.json', change)


def owl():
    out(DATA + 'somnium_insomnia_plane/loot_table/entities/pillow_owl.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'somnium_insomnia_plane:slumber_feather'}]}], 'random_sequence': 'somnium_insomnia_plane:entities/pillow_owl'})
    def change(data):
        ambient = data['attributes']['minecraft:gameplay/natural_mob_spawns']['argument']['spawns_by_category']['ambient']
        ambient[:] = [e for e in ambient if e['type'] != 'somnium_insomnia_plane:pillow_owl'] + [{'type': 'somnium_insomnia_plane:pillow_owl', 'count': 1, 'weight': 3}]
    edit(DATA + 'somnium_insomnia_plane/worldgen/biome/cloudgrove.json', change)
    for name in ('pillow_owl_spawn_egg', 'slumber_feather'):
        out(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:item/' + name}}); out(ASSETS + f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'somnium_insomnia_plane:item/' + name}})
    egg('pillow_owl', [(120, 100, 160), (176, 160, 206), (206, 194, 224), (233, 226, 242), (250, 247, 253)], [
        '................', '................', '................', '................', '................', '....ll....ll....', '....ll....ll....', '....yy.bb.yy....',
        '....dd.bb.dd....', '................', '....pppppppp....', '....pppccppp....', '....pppppppp....', '................', '................', '................'],
        {'l': (168, 146, 207), 'y': (240, 204, 132), 'd': (84, 70, 122), 'b': (224, 138, 156), 'p': (201, 188, 224), 'c': (159, 184, 228)})
    save(pixels(['...........kkk..', '.........kkwwk..', '........kwwwpk..', '.......kwwpwpk..', '......kwwpwwk...', '.....kwwpwwpk...', '.....kwpwwwk....', '....kwwpwwpk....',
        '....kwpwwpk.....', '....kwpwwk......', '....kpwpk.......', '....kpkk........', '...kbk..........', '..kbk...........', '..kk............', '................'],
        {'k': (108, 90, 150), 'w': (240, 234, 248), 'p': (201, 188, 224), 'b': (159, 184, 228)}), 'item/slumber_feather')


def words():
    folder = ASSETS + 'sounds/'
    def change(data):
        for name in SOUNDS:
            kind, last = os.path.split(name.replace('.', '/'))
            files = sorted(f[:-4] for f in os.listdir(folder + kind) if re.fullmatch(last + r'\d?\.ogg', f))
            data[name] = {'subtitle': 'subtitles.somnium_insomnia_plane.plush' if '.plush.' in name else 'subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1], 'sounds': [f'somnium_insomnia_plane:{kind}/{f}' for f in files]}
    edit(ASSETS + 'sounds.json', change)
    for i, file in enumerate(('pt_br', 'en_us')):
        def change(data):
            data.update({k: v[i] for k, v in TEXTS.items()})
            data.update({'subtitles.somnium_insomnia_plane.plush' if '.plush.' in k else 'subtitles.somnium_insomnia_plane.' + k.split('.', 1)[1]: v[i] for k, v in SOUNDS.items()})
        edit(ASSETS + f'lang/{file}.json', change)


def halo():
    """O brilho em volta do sino: um anel dourado que se desfaz para os dois lados."""
    im = Image.new('RGBA', (32, 32))
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5) / 15.5
            ring = max(0, 1 - abs(d - .72) / .24) ** 1.5
            im.putpixel((x, y), (255, round(196 + 50 * ring), round(84 + 90 * ring), round(235 * ring if d <= 1 else 0)))
    im.save(TEX + 'entity/waker_bell_halo.png')


if __name__ == '__main__': plushes(); owl(); words(); halo()
