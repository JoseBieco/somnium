"""Dados da Casa do Lago: o espelho d'água, os textos e o lugar dela no mundo.
Rodar da raiz do projeto: python docs/ferramentas/dados_casa_do_lago.py"""
import json
import math

from PIL import Image

from alvorada import ASSETS, out
from dados_despertador import edit

DATA, TAGS = 'common/src/main/resources/data/somnium/', 'common/src/main/resources/data/minecraft/tags/block/'
PAGE = 'journal.somnium.mirror_house.'
JOURNAL = {
    PAGE + 'name': ['Casa do Lago', 'House on the Lake'],
    PAGE + 'quote': ['"A mesa estava posta para dois. Eu vim sozinho."', '"The table was set for two. I came alone."'],
    PAGE + 'tip': ['Mergulhe por baixo do convés: o fundo do lago é a mesma casa, de cabeça para baixo. A escada da varanda atravessa as duas.',
                   'Dive under the deck: the bottom of the lake is the same house, upside down. The porch ladder runs through both.']}
TEXTS = {'block.somnium.lake_mirror': ["Espelho d'Água", 'Water Mirror'], **JOURNAL}


def mirror():
    """Prata clara e meio transparente, com um brilho em diagonal."""
    image = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            lift = 12 * math.sin((x + y) * math.pi / 8) + 5 * math.sin((x - 2 * y) * math.pi / 8)
            image.putpixel((x, y), (*(max(0, min(255, round(c + lift))) for c in (184, 190, 224)), 150))
    image.save(ASSETS + 'textures/block/lake_mirror.png')
    with open(ASSETS + 'models/block/solid_mist.json', encoding='utf8') as f: out(ASSETS + 'models/block/lake_mirror.json', json.loads(f.read().replace('solid_mist', 'lake_mirror')))
    out(ASSETS + 'blockstates/lake_mirror.json', {'variants': {'': {'model': 'somnium:block/lake_mirror'}}})
    for tag in ('dragon_immune', 'wither_immune', 'blocks_motion_no_leaves'):
        def change(data): data['values'] += [n for n in ('somnium:lake_mirror',) if n not in data['values']]
        edit(TAGS + tag + '.json', change)


def texts():
    edit('docs/ferramentas/diario_textos.json', lambda data: data.update(JOURNAL))
    for i, file in enumerate(('pt_br', 'en_us')): edit(ASSETS + f'lang/{file}.json', lambda data: data.update({key: value[i] for key, value in TEXTS.items()}))


def world():
    sets = DATA + 'worldgen/structure_set/'
    out(DATA + 'worldgen/structure/mirror_house.json', {'type': 'somnium:mirror_house', 'biomes': ['somnium:spectral_lavender_fields', 'somnium:paralysis_forest'], 'spawn_overrides': {'monster': {'bounding_box': 'piece', 'spawns': []}}, 'step': 'top_layer_modification'})
    placement = json.load(open(sets + 'still_cathedral.json', encoding='utf8'))['placement']
    placement.update(min_radius=600, salt=1864219, spacing=10, separation=8, avoid=placement['avoid'] + [{'other_set': 'somnium:still_cathedral', 'chunk_count': 8}])
    out(sets + 'mirror_house.json', {'placement': placement, 'structures': [{'structure': 'somnium:mirror_house', 'weight': 1}]})
    for name in ('dream_medium', 'dream_small', 'nightmare_medium', 'nightmare_small'):
        def change(data):
            avoid = data['placement']['avoid']
            if not any(a['other_set'] == 'somnium:mirror_house' for a in avoid): avoid.append({'other_set': 'somnium:mirror_house', 'chunk_count': 6})
        edit(sets + name + '.json', change)


if __name__ == '__main__': mirror(); texts(); world()
