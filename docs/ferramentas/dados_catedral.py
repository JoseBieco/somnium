"""Dados da Catedral Parada: blocos, textos e o lugar dela no mundo.
Rodar da raiz do projeto: python docs/ferramentas/dados_catedral.py"""
import json
import math

from PIL import Image

from alvorada import ASSETS, item, model, out
from dados_despertador import edit

DATA, TAGS = 'common/src/main/resources/data/somnium/', 'common/src/main/resources/data/minecraft/tags/block/'
TEXTS = {'block.somnium.suspended_dust': ('Poeira Suspensa', 'Suspended Dust')}


def dust():
    """Poeira parada: grãos claros sobre um cinza lilás, sem direção."""
    image = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            speck = (math.sin(x * 12.9 + y * 78.2) * 43758.5) % 1
            soft = 6 * math.sin((x + 2 * y) * math.pi / 8) + 5 * math.sin((2 * x - y) * math.pi / 8)
            lift = 34 if speck > .93 else -14 if speck < .1 else (speck - .5) * 14
            image.putpixel((x, y), (*(max(0, min(255, round(c + soft + lift))) for c in (142, 131, 152)), 255))
    image.save(ASSETS + 'textures/block/suspended_dust.png')


def blocks():
    dust()
    name = 'suspended_dust'
    model(name, 'cube_all', all=name); item(name)
    out(ASSETS + f'blockstates/{name}.json', {'variants': {'': {'model': 'somnium:block/' + name}}})
    out(DATA + f'loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': 'somnium:' + name}], 'rolls': 1}], 'random_sequence': 'somnium:blocks/' + name})
    for tag in ('blocks_motion_no_leaves', 'mineable/shovel'):
        def change(data): data['values'] += [n for n in ('somnium:' + name,) if n not in data['values']]
        edit(TAGS + tag + '.json', change)
    out(DATA + f'recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': ['somnium:time_sand'] * 4 + ['somnium:slumber_feather'], 'result': {'id': 'somnium:' + name, 'count': 4}})
    with open(DATA + 'advancement/recipes/dream_journal.json', encoding='utf8') as f: out(DATA + f'advancement/recipes/{name}.json', json.loads(f.read().replace('dream_journal', name)))
    for i, file in enumerate(('pt_br', 'en_us')): edit(ASSETS + f'lang/{file}.json', lambda data: data.update({key: value[i] for key, value in TEXTS.items()}))


def world():
    sets = DATA + 'worldgen/structure_set/'
    out(DATA + 'worldgen/structure/still_cathedral.json', {'type': 'somnium:still_cathedral', 'biomes': 'somnium:broken_clock_abyss', 'spawn_overrides': {'monster': {'bounding_box': 'piece', 'spawns': []}}, 'step': 'top_layer_modification'})
    placement = json.load(open(sets + 'sand_castle.json', encoding='utf8'))['placement']
    placement.update(min_radius=1100, salt=1864218, spacing=16, separation=10, avoid=placement['avoid'] + [{'other_set': 'somnium:sand_castle', 'chunk_count': 8}])
    out(sets + 'still_cathedral.json', {'placement': placement, 'structures': [{'structure': 'somnium:still_cathedral', 'weight': 1}]})
    for name in ('dream_medium', 'dream_small', 'nightmare_medium', 'nightmare_small'):
        def change(data):
            avoid = data['placement']['avoid']
            if not any(a['other_set'] == 'somnium:still_cathedral' for a in avoid): avoid.append({'other_set': 'somnium:still_cathedral', 'chunk_count': 6})
        edit(sets + name + '.json', change)


if __name__ == '__main__': blocks(); world()
