"""Dados do Tecelão Desperto: prêmios, disco, molde de armadura, estátuas da Clareira, página do Diário e textos.
Rodar da raiz do projeto: python docs/ferramentas/dados_desperto.py [cabeça exportada do Blockbench.json]"""
import json
import random
import sys

from PIL import Image

from alvorada import ASSETS, add_tag, drop, out
from dados_castelo import entry, pool
from dados_catedral import TURNS, turned
from dados_despertador import edit

DATA, s = 'common/src/main/resources/data/somnium_insomnia_plane/', 'somnium_insomnia_plane:'
TEMPLATE, PAGE = 'hour_thread_armor_trim_smithing_template', 'journal.somnium_insomnia_plane.awakened_weaver.'
JOURNAL = {
    PAGE + 'quote': ['"Ele abriu os olhos. Eram os nossos."', '"He opened his eyes. They were ours."'],
    PAGE + 'rule': ['Ele usa os pesadelos dos outros. Responda como respondeu a eles.', "He borrows the others' nightmares. Answer as you answered them."],
    PAGE + 'tip': ['Não tema a Volta: o Eco que ela deixa luta por você.', 'Do not fear the Turn: the Echo it leaves fights for you.'],
    PAGE + 'letter': ['"Devolvi as horas. Pode dormir."', '"I gave the hours back. You may sleep."'],
    'journal.somnium_insomnia_plane.clue.6': ['O Tecelão só dormia. Vença os outros cinco e toque o altar agachado, com uma Ampulheta na mão.', 'The Weaver was only asleep. Defeat the other five, then touch the altar while sneaking, Hourglass in hand.']}
TEXTS = {'block.somnium_insomnia_plane.awakened_weaver_head': ['Cabeça do Tecelão Desperto', "Awakened Weaver's Head"], 'item.somnium_insomnia_plane.music_disc_vigil': ['Disco Musical', 'Music Disc'], 'jukebox_song.somnium_insomnia_plane.vigil': ['Somnium - Vigília', 'Somnium - Vigil'],
    'item.somnium_insomnia_plane.' + TEMPLATE: ['Molde Fio de Hora', 'Hour Thread Armor Trim'], 'trim_pattern.somnium_insomnia_plane.hour_thread': ['Enfeite Fio de Hora', 'Hour Thread Armor Trim'], 'entity.somnium_insomnia_plane.sleeping_statue': ['Estátua Adormecida', 'Sleeping Statue'],
    'advancements.somnium_insomnia_plane.wide_awake.title': ['Bem Acordado', 'Wide Awake'], 'advancements.somnium_insomnia_plane.wide_awake.description': ['Vença o Tecelão Desperto, tendo vencido todos os outros', 'Defeat the Awakened Weaver, having beaten all the others'],
    'somnium_insomnia_plane.weaver.end.1': ['Os fios se soltam, um por um. São horas, e cada uma procura o seu dono.', 'The threads come loose, one by one. They are hours, each looking for its owner.'],
    'somnium_insomnia_plane.weaver.end.2': ['"Alguém me pediu mais tempo. Eu só não soube quando parar."', '"Someone asked me for more time. I just never knew when to stop."'],
    'somnium_insomnia_plane.weaver.end.3': ['Numa oficina, longe daqui, um relógio volta a andar.', 'In a workshop, far from here, a clock starts to run again.'],
    'somnium_insomnia_plane.weaver.end.4': ['Na Clareira, os cinco se deitaram. Desta vez, não é preciso acordar ninguém.', 'In the Clearing, the five have lain down. This time, no one needs waking.'],
    'somnium_insomnia_plane.weaver.end.5': ['"Obrigado. Agora vá dormir."', '"Thank you. Now go to sleep."'], **JOURNAL}


def tables():
    head, template, disc = (entry(s + n) for n in ('awakened_weaver_head', TEMPLATE, 'music_disc_vigil'))
    out(DATA + 'loot_table/gameplay/awakened_weaver_first.json', {'type': 'minecraft:empty', 'pools': [pool(template), pool(head), pool(disc)]})
    out(DATA + 'loot_table/gameplay/awakened_weaver_again.json', {'type': 'minecraft:empty', 'pools': [pool(template, .25), pool(head, .1)]})
    drop('awakened_weaver_head')
    add_tag('block/blocks_motion_no_leaves', 'awakened_weaver_head'); add_tag('item/enchantable/equippable', 'awakened_weaver_head')
    text = lambda part: {'translate': f'advancements.somnium_insomnia_plane.wide_awake.{part}'}
    out(DATA + 'advancement/wide_awake.json', {'parent': 'somnium_insomnia_plane:insomnia_end', 'display': {'icon': {'id': s + 'awakened_weaver_head'}, 'title': text('title'), 'description': text('description'), 'frame': 'challenge'}, 'criteria': {'done': {'trigger': 'somnium_insomnia_plane:awakened_defeated'}}, 'requirements': [['done']]})


def disc():
    out(DATA + 'jukebox_song/vigil.json', {'comparator_output': 14, 'description': {'translate': 'jukebox_song.somnium_insomnia_plane.vigil'}, 'length_in_seconds': 114.2, 'sound_event': 'somnium_insomnia_plane:music_disc.vigil'})
    def change(data):
        data['music_disc.vigil'] = {'sounds': [{'name': 'somnium_insomnia_plane:records/vigil', 'stream': True}]}
        data['music.awakened_weaver'] = {'sounds': [{'name': 'somnium_insomnia_plane:music/awakened_weaver', 'stream': True}]}
    edit(ASSETS + 'sounds.json', change)
    # O disco de sempre, com o vinil claro e o olho aberto em ouro.
    old = Image.open(ASSETS + 'textures/item/music_disc_insomnia.png').convert('RGBA')
    for x in range(16):
        for y in range(16):
            r, g, b, a = old.getpixel((x, y))
            if a and 4 <= x <= 11 and 5 <= y <= 11 and r + g + b > 330: old.putpixel((x, y), (min(255, r + 40), min(255, round(g * .9) + 50), round(b * .55), a))
            elif a and r + g + b > 90: old.putpixel((x, y), (min(255, round(r * 1.5) + 24), min(255, round(g * 1.4) + 18), min(255, round(b * 1.25) + 22), a))
    old.save(ASSETS + 'textures/item/music_disc_vigil.png')
    flat('music_disc_vigil')
    lines = open('docs/creditos-audio.md', encoding='utf8').read()
    for new, old in (('music/awakened_weaver', 'music/waker'), ('records/vigil', 'records/insomnia')):
        if f'`{new}`' not in lines: lines = lines.replace(f'`{old}`', f'`{new}`, `{old}`', 1)
        assert f'`{new}`' in lines, new
    open('docs/creditos-audio.md', 'w', encoding='utf8', newline='\n').write(lines)


def flat(name):
    out(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': s + 'item/' + name}})
    out(ASSETS + f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': s + 'item/' + name}})


GREY = [(224,) * 3, (192,) * 3, (160,) * 3, (128,) * 3, (96,) * 3, (64,) * 3]


def trim():
    """Um fio que dá voltas no corpo, com um olho no peito e outro na testa. Só os oito cinzas que o jogo troca pela cor do metal."""
    def sheet(legs):
        image = Image.new('RGBA', (64, 32))
        def dot(x, y, tone): image.putpixel((x, y), (*GREY[tone], 255))
        def thread(x0, y0, w, rows):
            for row, rise in rows:
                for x in range(w):
                    y = row + (x * rise // max(1, w - 1) if rise else 0)
                    dot(x0 + x, y0 + y, (0, 1, 1, 2)[x % 4])
                    if (x0 + x) % 4 == 3: dot(x0 + x, y0 + y + 1, 4)
        def eye(x, y):
            for dx, dy, tone in ((1, 0, 1), (2, 0, 1), (0, 1, 1), (3, 1, 2), (1, 1, 5), (2, 1, 5), (1, 2, 3), (2, 2, 3)): dot(x + dx, y + dy, tone)
        if legs:
            thread(16, 20, 24, [(9, 0)])           # cintura
            for x in range(16): dot(x, 20 + (x * 3 + 2) % 8, x % 3); dot(x, 21 + (x * 3 + 2) % 8, 4)
        else:
            thread(0, 8, 32, [(1, 0)]); eye(10, 10)                                                    # cabeça
            for x, y in ((9, 3), (14, 3), (11, 1), (12, 1), (11, 5), (12, 5)): dot(x, y, 2)
            thread(16, 20, 24, [(2, 0), (9, 0)]); eye(22, 24)                                           # peito
            for x in (20, 21, 26, 27): dot(x, 25, 3)
            for x in range(16): dot(40 + x, 20 + x * 7 // 15, x % 3); dot(40 + x, 21 + x * 7 // 15, 4)  # o fio sobe pelo braço
            thread(0, 20, 16, [(8, 0)])                                                                 # bota
        return image
    for folder, legs in (('humanoid', False), ('humanoid_leggings', True)):
        path = ASSETS + f'textures/trims/entity/{folder}/hour_thread.png'
        import os
        os.makedirs(os.path.dirname(path), exist_ok=True)
        sheet(legs).save(path)
        out(path + '.mcmeta', {'palette': {'base_palette': 'trim_base'}})
    out(DATA + 'trim_pattern/hour_thread.json', {'asset_id': s + 'hour_thread', 'decal': False, 'description': {'translate': 'trim_pattern.somnium_insomnia_plane.hour_thread'}})
    out(DATA + 'recipe/hour_thread_armor_trim.json', {'type': 'minecraft:smithing_trim', 'addition': '#minecraft:trim_materials', 'base': '#minecraft:trimmable_armor', 'pattern': s + 'hour_thread', 'template': s + TEMPLATE})
    out(DATA + f'recipe/{TEMPLATE}.json', {'type': 'minecraft:crafting_shaped', 'key': {'#': 'minecraft:diamond', 'C': s + 'insomnia_stone', 'S': s + TEMPLATE}, 'pattern': ['#S#', '#C#', '###'], 'result': {'count': 2, 'id': s + TEMPLATE}})
    for name in (TEMPLATE, 'hour_thread_armor_trim'):
        out(DATA + f'advancement/recipes/{name}.json', {'parent': 'minecraft:recipes/root', 'criteria': {'has_item': {'conditions': {'items': [{'items': s + TEMPLATE}]}, 'trigger': 'minecraft:inventory_changed'},
            'has_the_recipe': {'conditions': {'recipes': s + name}, 'trigger': 'minecraft:recipe_unlocked'}}, 'requirements': [['has_the_recipe', 'has_item']], 'rewards': {'recipes': [s + name]}})
    # O ícone: uma placa escura com o fio enrolado e o olho.
    rows = ['..kkkkkkkkkkkk..', '.kddddddddddddk.', '.kdggddddddggdk.', '.kddgggddgggddk.', '.kddddggggddddk.', '.kdddkkkkkkdddk.', '.kddkwwbbwwkddk.', '.kddkwwbbwwkddk.', '.kdddkkkkkkdddk.', '.kddddggggddddk.', '.kddgggddgggddk.', '.kdggddddddggdk.', '.kddddddddddddk.', '..kddddddddddk..', '...kkkkkkkkkk...', '................']
    tones = {'k': (22, 16, 38), 'd': (58, 48, 86), 'g': (240, 184, 84), 'w': (246, 242, 234), 'b': (138, 90, 44)}
    image, rng = Image.new('RGBA', (16, 16)), random.Random(3)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.': image.putpixel((x, y), (*(min(255, v + rng.choice((-5, 0, 6))) for v in tones[c]), 255))
    image.save(ASSETS + f'textures/item/{TEMPLATE}.png')
    flat(TEMPLATE)


def head(path):
    data = json.load(open(path, encoding='utf8'))
    names = {'awakened_weaver_face': 0, 'awakened_weaver_gold': 0, 'weaver_head': 0, 'weaver_head_hollow': 0}
    textures = {k: s + 'block/' + next(n for n in sorted(names, key=len, reverse=True) if v.split('/')[-1].replace('.png', '') == n) for k, v in data['textures'].items() if k != 'particle'}
    display = json.load(open(ASSETS + 'models/block/weaver_head.json', encoding='utf8'))['display']
    clean = [{k: v for k, v in e.items() if k in ('from', 'to', 'rotation', 'faces')} for e in data['elements']]
    out(ASSETS + 'models/block/awakened_weaver_head.json', {'textures': {'particle': s + 'block/weaver_head', **textures}, 'elements': clean, 'display': display})
    out(ASSETS + 'items/awakened_weaver_head.json', {'model': {'type': 'minecraft:model', 'model': s + 'block/awakened_weaver_head'}})
    out(ASSETS + 'blockstates/awakened_weaver_head.json', {'variants': {f'facing={side}': turned('awakened_weaver_head', y) for side, y in TURNS}})


def statues():
    """Os chefes de pedra: a textura de cada um em cinza-lilás, e uma pose parada tirada da animação dele."""
    poses = {'bogeyman': ('bogeyman', 'trapped'), 'waker': ('waker', 'sleep'), 'sandman': ('sandman', 'rest'), 'watchmaker': ('blind_watchmaker', 'work')}
    animations = {'double': {'loop': True, 'animation_length': 1, 'bones': {}}}
    for name, (model, act) in poses.items():
        image, rng = Image.open(ASSETS + f'textures/entity/{model}.png').convert('RGBA'), random.Random(name)
        for x in range(image.width):
            for y in range(image.height):
                r, g, b, a = image.getpixel((x, y))
                if not a: continue
                light = 96 + (r * .3 + g * .59 + b * .11) * .36 + rng.choice((-4, 0, 0, 4))
                image.putpixel((x, y), (round(light), round(light * .955), round(light * 1.12), a))
        image.save(ASSETS + f'textures/entity/statue/{name}.png')
        moves = json.load(open(ASSETS + f'geckolib/animations/entity/{model}.animation.json', encoding='utf8'))['animations'][act]['bones']
        last = lambda keys: keys if 'vector' in keys else keys[max(keys, key=float)]
        animations[name] = {'loop': True, 'animation_length': 1, 'bones': {bone: {channel: {'0.0': {'vector': last(keys)['vector']}} for channel, keys in parts.items()} for bone, parts in moves.items()}}
    # O sono pesa: a cabeça de quem trabalhava cai, e o do armário baixa o capuz.
    animations['watchmaker']['bones']['head']['rotation'] = {'0.0': {'vector': [38, 6, -10]}}
    animations['watchmaker']['bones']['body']['rotation'] = {'0.0': {'vector': [20, 0, 0]}}
    sit = animations['bogeyman']['bones']  # sentado no chão, os braços largados
    sit['body'] = {'rotation': {'0.0': {'vector': [10, 0, 0]}}, 'position': {'0.0': {'vector': [0, -18, 0]}}}
    for side, way in (('right', 1), ('left', -1)):
        sit['leg_upper_' + side] = {'rotation': {'0.0': {'vector': [-88, 14 * way, 0]}}}
        sit['leg_lower_' + side] = {'rotation': {'0.0': {'vector': [16, 0, 0]}}}
        sit['arm_upper_' + side] = {'rotation': {'0.0': {'vector': [-26, 0, 22 * way]}}}
        sit['arm_lower_' + side] = {'rotation': {'0.0': {'vector': [-58, 0, 0]}}}
        sit['hand_' + side] = {'rotation': {'0.0': {'vector': [40, 0, 0]}}}
    animations['bogeyman']['bones']['hood']['rotation'] = {'0.0': {'vector': [34, 8, 10]}}
    with open(ASSETS + 'geckolib/animations/entity/sleeping_statue.animation.json', 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps({'format_version': '1.8.0', 'animations': animations}, separators=(',', ':')) + '\n')


def texts():
    edit('docs/ferramentas/diario_textos.json', lambda data: data.update(JOURNAL))
    for i, file in enumerate(('pt_br', 'en_us')): edit(ASSETS + f'lang/{file}.json', lambda data: data.update({key: value[i] for key, value in TEXTS.items()}))


if __name__ == '__main__':
    tables(); disc(); trim(); statues(); texts()
    if len(sys.argv) > 1: head(sys.argv[1])
