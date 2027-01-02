"""Dados da Casa do Lago: o espelho d'água, os textos e o lugar dela no mundo.
Rodar da raiz do projeto: python docs/ferramentas/dados_casa_do_lago.py"""
import json
import math
import sys

from PIL import Image, ImageDraw

from alvorada import ASSETS, add_tag, drop, item, model, out, shaped
from dados_castelo import entry, pool
from dados_catedral import TURNS, book, turned
from dados_despertador import edit
from dados_pestana import model as exported, texture

DATA, TAGS = 'common/src/main/resources/data/somnium_insomnia_plane/', 'common/src/main/resources/data/minecraft/tags/block/'
PAGE, FACE = 'journal.somnium_insomnia_plane.mirror_house.', 'journal.somnium_insomnia_plane.the_double.'
JOURNAL = {
    PAGE + 'name': ['Casa do Lago', 'House on the Lake'],
    PAGE + 'quote': ['"A mesa estava posta para dois. Eu vim sozinho."', '"The table was set for two. I came alone."'],
    PAGE + 'tip': ['Mergulhe por baixo do convés: o fundo do lago é a mesma casa, de cabeça para baixo. A escada da varanda atravessa as duas.',
                   'Dive under the deck: the bottom of the lake is the same house, upside down. The porch ladder runs through both.'],
    FACE + 'quote': ['"Dormia tão bem que não tive coragem de me acordar."', '"I slept so well that I had not the heart to wake me."'],
    FACE + 'rule': ['Faça-o tropeçar em dois móveis.', 'Trip him on two pieces of furniture.'],
    FACE + 'tip': ['Solto, ele sente tudo: bata.', 'Once out, he feels it all: strike.']}
TEXTS = {'block.somnium_insomnia_plane.lake_mirror': ["Espelho d'Água", 'Water Mirror'], 'block.somnium_insomnia_plane.silver_frame': ['Moldura de Prata', 'Silver Frame'], 'block.somnium_insomnia_plane.pale_panel': ['Painel Claro', 'Pale Panel'], 'block.somnium_insomnia_plane.dusk_panel': ['Painel Escuro', 'Dusk Panel'],
    'block.somnium_insomnia_plane.house_prop': ['Móvel da Casa do Lago', 'Lake House Furniture'],
    'block.somnium_insomnia_plane.standing_mirror': ['Espelho de Pé', 'Standing Mirror'], 'block.somnium_insomnia_plane.standing_mirror.desc.1': ['Mostra quem chega perto, um instante depois', 'Shows whoever comes near, a moment late'],
    'block.somnium_insomnia_plane.double_plush': ['Pelúcia do Duplo', 'Double Plush'], 'block.somnium_insomnia_plane.double_plush.desc.1': ['Tem a cara de quem o venceu', 'Has the face of whoever defeated him'],
    'item.somnium_insomnia_plane.pocket_mirror': ['Espelho de Bolso', 'Pocket Mirror'], 'item.somnium_insomnia_plane.pocket_mirror.desc.1': ['Deixa o seu reflexo no lugar por 8 segundos', 'Leaves your reflection behind for 8 seconds'], 'item.somnium_insomnia_plane.pocket_mirror.desc.2': ['A maioria dos monstros vai atrás dele. Chefes, não', 'Most monsters go after it. Bosses do not'],
    'somnium_insomnia_plane.double.reward': ['O fecho da moldura guarda a sua parte. Toque nele.', 'The clasp of the frame holds your share. Touch it.'],
    'filled_map.somnium_insomnia_plane.mirror_house': ['Mapa da Casa do Lago', 'Lake House Map'], 'subtitles.somnium_insomnia_plane.plush.double': ['Pelúcia se repete', 'Plush repeats itself'], 'subtitles.somnium_insomnia_plane.pocket_mirror.use': ['Espelho de Bolso se abre', 'Pocket Mirror opens'],
    'advancements.somnium_insomnia_plane.self_control.title': ['Autocontrole', 'Self-Control'], 'advancements.somnium_insomnia_plane.self_control.description': ['Vença O Duplo', 'Defeat The Double'], **JOURNAL}


def mirror():
    """Prata clara e meio transparente, com um brilho em diagonal."""
    image = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            lift = 12 * math.sin((x + y) * math.pi / 8) + 5 * math.sin((x - 2 * y) * math.pi / 8)
            image.putpixel((x, y), (*(max(0, min(255, round(c + lift))) for c in (184, 190, 224)), 150))
    image.save(ASSETS + 'textures/block/lake_mirror.png')
    with open(ASSETS + 'models/block/solid_mist.json', encoding='utf8') as f: out(ASSETS + 'models/block/lake_mirror.json', json.loads(f.read().replace('solid_mist', 'lake_mirror')))
    out(ASSETS + 'blockstates/lake_mirror.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/lake_mirror'}}})
    for tag in ('dragon_immune', 'wither_immune', 'blocks_motion_no_leaves'):
        def change(data): data['values'] += [n for n in ('somnium_insomnia_plane:lake_mirror',) if n not in data['values']]
        edit(TAGS + tag + '.json', change)


def panel(name, tones):
    """Painel de parede: tábuas em pé, com moldura rebaixada."""
    image = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            inner = 3 <= x <= 12 and 3 <= y <= 12
            tone = 3 if (x == 0 or y == 0) else 0 if (x == 15 or y == 15) else 0 if inner and (x == 3 or y == 3) else 3 if inner and (x == 12 or y == 12) else 2 if inner and x % 4 != 3 else 1 if inner else 2 - ((x * 5 + y * 3) % 11 == 0)
            image.putpixel((x, y), (*tones[tone], 255))
    image.save(ASSETS + f'textures/block/{name}.png')
    model(name, 'cube_all', all=name)


def frame():
    """Prata em volta, e um vidro que deixa ver o outro lado."""
    image = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            tone = ((226, 232, 246), (185, 192, 216), (127, 136, 168))[edge] if edge < 3 else None
            if edge == 0 and (x == 15 or y == 15): tone = (127, 136, 168)
            if edge == 2 and (x == 13 or y == 13): tone = (226, 232, 246)
            image.putpixel((x, y), (*tone, 255) if tone else (190, 204, 236, 130 if (x + y) % 9 < 2 else 80))
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)): image.putpixel((x, y), (163, 123, 224, 255))
    image.save(ASSETS + 'textures/block/silver_frame.png')
    model('silver_frame', 'cube_all', all='silver_frame')


def crafted():
    ingot, names = 'somnium_insomnia_plane:lunarite_ingot', ('silver_frame', 'pale_panel', 'dusk_panel')
    frame(); panel('pale_panel', [(186, 176, 190), (208, 199, 206), (224, 216, 220), (240, 234, 238)]); panel('dusk_panel', [(42, 33, 52), (58, 46, 70), (70, 57, 84), (90, 75, 106)])
    for name in names:
        item(name); drop(name)
        out(ASSETS + f'blockstates/{name}.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/' + name}}})
    shaped('silver_frame', 8, ['PLP', 'PGP', 'PPP'], ingot, P='somnium_insomnia_plane:dream_planks', L=ingot, G='minecraft:glass')
    shaped('pale_panel', 8, ['PPP', 'PLP', 'PPP'], ingot, P='somnium_insomnia_plane:dream_planks', L=ingot)
    shaped('dusk_panel', 8, ['PPP', 'PLP', 'PPP'], ingot, P='somnium_insomnia_plane:paralysis_planks', L=ingot)
    add_tag('block/mineable/axe', *names, 'standing_mirror'); add_tag('block/blocks_motion_no_leaves', *names, 'standing_mirror', 'double_plush', 'house_prop')


def tables():
    s = 'somnium_insomnia_plane:'
    for name, chances in (('first', (1, 1, 1)), ('again', (.25, .25, .25))):
        out(DATA + f'loot_table/gameplay/the_double_{name}.json', {'type': 'minecraft:empty', 'pools': [pool(entry(s + n), c) for n, c in zip(('pocket_mirror', 'standing_mirror', 'double_plush'), chances)] + [pool(entry(s + 'lunarite_ingot', 2, 4)), pool(entry(s + 'umbrite_ingot', 2, 4))]})
    chest = lambda name, *pools: out(DATA + f'loot_table/chests/{name}.json', {'type': 'minecraft:chest', 'pools': list(pools), 'random_sequence': s + 'chests/' + name})
    chest('mirror_house_common', pool(entry(s + 'raw_lunarite', 2, 5)), pool(entry(s + 'pale_panel', 4, 10)), pool(entry('minecraft:lily_pad', 1, 4)), pool(entry(s + 'slumber_feather', 1, 2), .5), pool(entry('minecraft:glow_berries', 2, 4), .6))
    chest('mirror_house_rare', pool(entry(s + 'lunarite_ingot', 2, 4)), pool(entry(s + 'umbrite_ingot', 1, 3)), pool(entry(s + 'silver_frame', 2, 4)), pool(entry(s + 'stellar_membrane', 1, 2), .5), pool(entry(s + 'wakefulness_crystal'), .4), pool(book('awakening', 2), .35))
    for name in ('standing_mirror', 'double_plush'):
        what = {'type': 'minecraft:item', 'name': s + name}
        if name == 'standing_mirror': what['condition'] = {'type': 'minecraft:match_block', 'blocks': s + name, 'state': {'half': 'lower'}}
        else: what['modifier'] = [{'type': 'minecraft:copy_components', 'include': ['minecraft:profile'], 'source': 'block_entity'}]
        out(DATA + f'loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'rolls': 1, 'entries': [what]}], 'random_sequence': s + 'blocks/' + name})
    maze = json.load(open(DATA + 'loot_table/chests/lavender_maze.json', encoding='utf8'))
    guide = json.loads(json.dumps(next(p for p in maze['pools'] if p['entries'][0]['name'] == 'minecraft:filled_map')).replace('dawn_tower', 'mirror_house').replace('on_dawn_maps', 'on_lake_maps'))
    def change(data):
        data['type'] = 'minecraft:chest'  # o mapa precisa saber de onde procurar
        data['pools'] = [p for p in data['pools'] if p['entries'][0]['name'] != 'minecraft:filled_map'] + [guide]
    edit(DATA + 'loot_table/gameplay/false_clearing.json', change)
    out(DATA + 'tags/worldgen/structure/on_lake_maps.json', {'values': [s + 'mirror_house']})
    out(DATA + 'advancement/self_control.json', {'parent': 'somnium_insomnia_plane:root', 'display': {'icon': {'id': 'somnium_insomnia_plane:double_plush'}, 'title': {'translate': 'advancements.somnium_insomnia_plane.self_control.title'}, 'description': {'translate': 'advancements.somnium_insomnia_plane.self_control.description'}, 'frame': 'goal'},
        'criteria': {'done': {'trigger': 'somnium_insomnia_plane:double_defeated'}}, 'requirements': [['done']]})


def sounds():
    def change(data):
        data['block.plush.double'] = {'subtitle': 'subtitles.somnium_insomnia_plane.plush.double', 'sounds': ['somnium_insomnia_plane:block/plush/double']}
        data['item.pocket_mirror.use'] = {'subtitle': 'subtitles.somnium_insomnia_plane.pocket_mirror.use', 'sounds': ['somnium_insomnia_plane:item/pocket_mirror/use']}
        data['music.mirror_house'] = {'sounds': [{'name': 'somnium_insomnia_plane:music/mirror_house', 'stream': True}]}
    edit(ASSETS + 'sounds.json', change)
    lines = open('docs/creditos-audio.md', encoding='utf8').read()
    for new, old in (('block/plush/double', 'block/plush/waker'), ('music/mirror_house', 'music/waker')):
        if f'`{new}`' not in lines: lines = lines.replace(f'`{old}`', f'`{new}`, `{old}`', 1)
    if '`item/pocket_mirror/use`' not in lines: lines = lines.replace('**entity/waker:**', '**item/pocket_mirror:** `item/pocket_mirror/use`\n\n**entity/waker:**', 1)
    open('docs/creditos-audio.md', 'w', encoding='utf8', newline='\n').write(lines)


def modelled(folder):
    """Os modelos exportados do Blockbench. Na casa de baixo, o mesmo modelo de cabeça para baixo."""
    for name in ('standing_mirror', 'house_chair', 'set_place', 'used_place', 'made_bed', 'slept_bed'):
        texture(name)[1].save(ASSETS + f'textures/block/{name}.png')
        exported(folder, name, name)
    props = {'chair': 'house_chair', 'fallen_chair': 'house_chair', 'set_place': 'set_place', 'used_place': 'used_place', 'made_bed': 'made_bed', 'slept_bed': 'slept_bed'}
    def spun(prop, half, y):
        x = (90 if prop == 'fallen_chair' else 0) + (180 if half == 'top' else 0)
        y = (y + (180 if half == 'top' else 0)) % 360
        return {'model': 'somnium_insomnia_plane:block/' + props[prop], **({'x': x} if x else {}), **({'y': y} if y else {})}
    out(ASSETS + 'blockstates/house_prop.json', {'variants': {f'facing={s},half={h},prop={p}': spun(p, h, y) for s, y in TURNS for h in ('bottom', 'top') for p in props}})
    out(ASSETS + 'models/block/standing_mirror_top.json', {'textures': {'particle': 'somnium_insomnia_plane:block/standing_mirror'}})
    out(ASSETS + 'blockstates/standing_mirror.json', {'variants': {f'facing={s},half={h}': turned('standing_mirror' + ('_top' if h == 'upper' else ''), y) for s, y in TURNS for h in ('lower', 'upper')}})
    small = {'gui': {'rotation': [30, 225, 0], 'translation': [0, -3.5, 0], 'scale': [.42] * 3}, 'fixed': {'translation': [0, -4, 0], 'scale': [.45] * 3}, 'ground': {'translation': [0, 2, 0], 'scale': [.25] * 3},
             'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1, 0], 'scale': [.3] * 3}, 'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, -2, 0], 'scale': [.32] * 3}}
    out(ASSETS + 'models/item/standing_mirror.json', {'parent': 'somnium_insomnia_plane:block/standing_mirror', 'display': small})
    out(ASSETS + 'items/standing_mirror.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:item/standing_mirror'}})


def plush():
    wool = {'particle': 'minecraft:block/light_gray_wool'}
    out(ASSETS + 'models/block/double_plush.json', {'textures': wool})
    out(ASSETS + 'blockstates/double_plush.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/double_plush'}}})
    out(ASSETS + 'models/item/double_plush.json', {'parent': 'minecraft:block/block', 'textures': wool, 'gui_light': 'front'})
    out(ASSETS + 'items/double_plush.json', {'model': {'type': 'minecraft:special', 'base': 'somnium_insomnia_plane:item/double_plush', 'model': {'type': 'somnium_insomnia_plane:double_plush'}}})


def icon():
    image = Image.new('RGBA', (16, 16))
    ink, silver = (52, 50, 74), ((232, 238, 250), (185, 192, 216), (127, 136, 168))
    for x in range(16):
        for y in range(16):
            far, low = math.hypot(x - 6.5, y - 6.5), x + y - 13
            if far > 6.6: continue
            image.putpixel((x, y), (*(ink if far > 5.7 else silver[0 if low < -3 else 1 if low < 4 else 2] if far > 4.4 else (214, 230, 250) if (x - y) % 9 in (1, 2) else (146, 172, 218)), 255))
    for x in range(10, 16):
        for y in range(10, 16):
            if x + y > 21 and -2 <= x - y <= 1 and math.hypot(x - 6.5, y - 6.5) > 6.6: image.putpixel((x, y), (*(silver[1] if x - y == 0 else silver[2] if x - y == -1 else ink), 255) if x + y < 29 else (*ink, 255))
    image.putpixel((6, 1), (163, 123, 224, 255)); image.putpixel((7, 1), (163, 123, 224, 255))
    image.save(ASSETS + 'textures/item/pocket_mirror.png')
    out(ASSETS + 'items/pocket_mirror.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:item/pocket_mirror'}})
    out(ASSETS + 'models/item/pocket_mirror.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'somnium_insomnia_plane:item/pocket_mirror'}})


def shadow():
    """No Diário, antes de conhecê-lo: a silhueta de qualquer um, com uma rachadura."""
    image = Image.new('RGBA', (104, 102))
    pen, ink = ImageDraw.Draw(image), (58, 44, 78, 255)
    for box in ((41, 8, 62, 29), (41, 30, 62, 62), (30, 30, 40, 62), (63, 30, 73, 62), (41, 63, 51, 95), (52, 63, 62, 95)): pen.rectangle(box, fill=ink)
    pen.line([(47, 8), (52, 16), (48, 24), (55, 34), (50, 46), (57, 58)], fill=(150, 128, 190, 255), width=1)
    image.save(ASSETS + 'textures/gui/journal/shadow/the_double.png')


def texts():
    edit('docs/ferramentas/diario_textos.json', lambda data: data.update(JOURNAL))
    for i, file in enumerate(('pt_br', 'en_us')): edit(ASSETS + f'lang/{file}.json', lambda data: data.update({key: value[i] for key, value in TEXTS.items()}))


def world():
    sets = DATA + 'worldgen/structure_set/'
    out(DATA + 'worldgen/structure/mirror_house.json', {'type': 'somnium_insomnia_plane:mirror_house', 'biomes': ['somnium_insomnia_plane:spectral_lavender_fields', 'somnium_insomnia_plane:paralysis_forest'], 'spawn_overrides': {'monster': {'bounding_box': 'piece', 'spawns': []}}, 'step': 'top_layer_modification'})
    placement = json.load(open(sets + 'still_cathedral.json', encoding='utf8'))['placement']
    placement.update(min_radius=600, salt=1864219, spacing=10, separation=8, avoid=placement['avoid'] + [{'other_set': 'somnium_insomnia_plane:still_cathedral', 'chunk_count': 8}])
    out(sets + 'mirror_house.json', {'placement': placement, 'structures': [{'structure': 'somnium_insomnia_plane:mirror_house', 'weight': 1}]})
    for name in ('dream_medium', 'dream_small', 'nightmare_medium', 'nightmare_small'):
        def change(data):
            avoid = data['placement']['avoid']
            if not any(a['other_set'] == 'somnium_insomnia_plane:mirror_house' for a in avoid): avoid.append({'other_set': 'somnium_insomnia_plane:mirror_house', 'chunk_count': 6})
        edit(sets + name + '.json', change)


if __name__ == '__main__':
    mirror(); crafted(); tables(); plush(); icon(); shadow(); sounds(); texts(); world()
    if len(sys.argv) > 1: modelled(sys.argv[1])  # a pasta com os modelos exportados do Blockbench
