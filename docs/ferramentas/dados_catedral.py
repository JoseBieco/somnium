"""Dados da Catedral Parada: blocos, textos e o lugar dela no mundo.
Rodar da raiz do projeto: python docs/ferramentas/dados_catedral.py"""
import json
import math
import sys

from PIL import Image

from alvorada import ASSETS, add_tag, drop, item, model, out, shaped
from dados_castelo import entry, pool
from dados_despertador import edit
from dados_pestana import model as exported, texture
from texturas import pixels, save

DATA, TAGS = 'common/src/main/resources/data/somnium_insomnia_plane/', 'common/src/main/resources/data/minecraft/tags/block/'
TEXTS = {'block.somnium_insomnia_plane.suspended_dust': ('Poeira Suspensa', 'Suspended Dust'), 'block.somnium_insomnia_plane.still_glass_sun': ('Vitral Parado do Sol', 'Still Sun Glass'), 'block.somnium_insomnia_plane.still_glass_moon': ('Vitral Parado da Lua', 'Still Moon Glass'),
    'block.somnium_insomnia_plane.still_glass_eye': ('Vitral Parado do Olho', 'Still Eye Glass'), 'block.somnium_insomnia_plane.cathedral_tracery': ('Rendilhado da Catedral', 'Cathedral Tracery'), 'block.somnium_insomnia_plane.still_candle': ('Vela Parada', 'Still Candle'),
    'block.somnium_insomnia_plane.watch_drawer': ('Gaveta da Encomenda', "Commission Drawer"), 'block.somnium_insomnia_plane.still_prop': ('Instante Parado', 'Still Moment'),
    'block.somnium_insomnia_plane.watchmaker_loupes': ('Lupas do Relojoeiro', "Watchmaker's Loupes"), 'block.somnium_insomnia_plane.watchmaker_plush': ('Pelúcia do Relojoeiro', 'Watchmaker Plush'),
    'item.somnium_insomnia_plane.echo_watch': ('Relógio de Eco', 'Echo Watch'), 'item.somnium_insomnia_plane.echo_watch.desc.1': ('Grava os seus próximos 5 segundos', 'Records your next 5 seconds'), 'item.somnium_insomnia_plane.echo_watch.desc.2': ('Depois um Eco repete os seus golpes', 'Then an Echo repeats your blows'),
    'somnium_insomnia_plane.echo_watch.recording': ('Gravando os próximos 5 segundos', 'Recording the next 5 seconds'),
    'item.somnium_insomnia_plane.watchmaker_lens': ('Lente do Relojoeiro', "Watchmaker's Lens"), 'item.somnium_insomnia_plane.watchmaker_lens.desc.1': ('Na outra mão, mostra a vida e a armadura', 'In your off hand, shows health and armor'), 'item.somnium_insomnia_plane.watchmaker_lens.desc.2': ('de quem você olha, a até 24 blocos', 'of whoever you look at, up to 24 blocks away'),
    'somnium_insomnia_plane.watchmaker_lens.numbers': ('Vida %s/%s   Armadura %s', 'Health %s/%s   Armor %s'), 'somnium_insomnia_plane.watchmaker_lens.unsure': ('Vida ?   Armadura ?', 'Health ?   Armor ?'),
    'somnium_insomnia_plane.watchmaker.nothing': ('Não há nada seu aqui', 'Nothing here is yours'), 'somnium_insomnia_plane.watchmaker.reward': ('A gaveta da rosácea se abriu. A sua parte está lá.', 'The drawer by the rose window is open. Your share is inside.'),
    'filled_map.somnium_insomnia_plane.still_cathedral': ('Mapa da Catedral Parada', 'Still Cathedral Map'), 'subtitles.somnium_insomnia_plane.plush.watchmaker': ('Pelúcia pergunta as horas', 'Plush asks the time'),
    'advancements.somnium_insomnia_plane.end_of_shift.title': ('Fim do Expediente', 'End of Shift'), 'advancements.somnium_insomnia_plane.end_of_shift.description': ('Vença o Relojoeiro Cego e mande-o para casa', 'Defeat the Blind Watchmaker and send him home'),
    'advancements.somnium_insomnia_plane.deja_vu.title': ('Déjà Vu', 'Déjà Vu'), 'advancements.somnium_insomnia_plane.deja_vu.description': ('Deixe o seu Eco dar o golpe final num chefe', 'Let your Echo land the final blow on a boss'),
    'block.somnium_insomnia_plane.ticking_drawer': ('Gaveteiro que Tiquetaqueia', 'Ticking Drawers')}
JOURNAL = {
    'journal.somnium_insomnia_plane.blind_watchmaker.quote': ('"Esta página está na minha letra. Eu não a escrevi."', '"This page is in my handwriting. I did not write it."'),
    'journal.somnium_insomnia_plane.blind_watchmaker.rule': ('Só ouve: bata, agache e saia.', 'He only hears: hit, then sneak.'),
    'journal.somnium_insomnia_plane.blind_watchmaker.tip': ('Duas engrenagens travam a Volta.', 'Two gears jam the Turn.'),
    'journal.somnium_insomnia_plane.blind_watchmaker.letter': ('"A encomenda está pronta. Se perguntarem por mim, diga que fui dormir."', '"The order is ready. If anyone asks for me, say I went to sleep."')}
TURNS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))
IRON, WOOD, BRASS = [(58, 52, 78), (84, 76, 106), (112, 102, 134), (146, 136, 166)], [(52, 36, 40), (74, 52, 50), (98, 70, 60), (122, 90, 72)], [(120, 92, 52), (176, 140, 78), (222, 190, 118)]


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


def glass(sign):
    """O sinal da rosácea, em vidro que deixa ver o outro lado."""
    image = Image.open(ASSETS + f'textures/block/rose_glass_{sign}_lit.png').convert('RGBA').crop((0, 0, 16, 16))
    for x in range(16):
        for y in range(16):
            r, g, b, _ = image.getpixel((x, y))
            image.putpixel((x, y), (r, g, b, 235 if x in (0, 15) or y in (0, 15) or r + g + b < 260 else 150))
    image.save(ASSETS + f'textures/block/still_glass_{sign}.png')


def tracery():
    """Quatro lóbulos abertos numa moldura de pedra."""
    image = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            u, v = x - 7.5, y - 7.5
            lobe = min(math.hypot(u - a, v - b) for a, b in ((0, -3.6), (0, 3.6), (-3.6, 0), (3.6, 0)))
            corner = math.hypot(abs(u) - 5.6, abs(v) - 5.6)
            if lobe < 2.6 or corner < 1: continue
            tone = 3 if lobe < 3.4 and v > 0 or x == 0 or y == 0 else 0 if lobe < 3.4 or x == 15 or y == 15 else 1 + (x * 5 + y * 3) % 7 % 2
            image.putpixel((x, y), (*IRON[tone], 255))
    image.save(ASSETS + 'textures/block/cathedral_tracery.png')


def candle():
    image = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), (*((236, 224, 200) if x % 5 == 1 else (198, 182, 166) if x % 5 == 4 else (218, 204, 184)), 255) if y < 9 else (*((255, 250, 214) if x < 4 else (255, 206, 120) if x < 8 else (170, 206, 255) if x < 12 else (54, 44, 60)), 255))
    image.save(ASSETS + 'textures/block/still_candle.png')
    side = lambda uv: {d: {'uv': uv, 'texture': '#0'} for d in ('north', 'east', 'south', 'west')}
    part = lambda a, b, uv, cap, glow=0: {'from': a, 'to': b, 'faces': {**side(uv), 'up': {'uv': cap, 'texture': '#0'}, 'down': {'uv': cap, 'texture': '#0'}}, **({'light_emission': 15} if glow else {})}
    out(ASSETS + 'models/block/still_candle.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': {'0': 'somnium_insomnia_plane:block/still_candle', 'particle': 'somnium_insomnia_plane:block/still_candle'}, 'elements': [
        part([6, 0, 6], [10, 7, 10], [0, 0, 4, 7], [5, 0, 9, 4]), part([5.5, 0, 7], [6, 4, 9], [1, 0, 3, 4], [1, 0, 2, 1]), part([7.75, 7, 7.75], [8.25, 8, 8.25], [13, 10, 14, 11], [13, 10, 14, 11]),
        part([7, 8, 7], [9, 11, 9], [4, 10, 6, 13], [4, 10, 6, 12], 1), part([7.4, 11, 7.4], [8.6, 13, 8.6], [0, 10, 1, 12], [0, 10, 1, 11], 1)]})


NUMERALS = {'I': ('1', '1', '1'), 'V': ('101', '101', '010'), 'X': ('101', '010', '101')}


def drawers(opened):
    """Quatro gavetas, cada uma com a hora escrita; aberta, a de baixo é um vão."""
    image = Image.new('RGBA', (16, 16), (*WOOD[0], 255))
    for k, hour in enumerate(('V', 'I', 'X', 'I')):
        x0, y0 = 1 + k % 2 * 7, 1 + k // 2 * 7
        for x in range(7):
            for y in range(6):
                edge = x == 0 or y == 0
                image.putpixel((x0 + x, y0 + y), (*((26, 18, 24) if opened and k > 1 and y else WOOD[3] if edge else WOOD[1] if x == 6 or y == 5 else WOOD[2]), 255))
        if opened and k > 1: continue
        for y, row in enumerate(NUMERALS[hour]):
            for x, dot in enumerate(row):
                if dot == '1': image.putpixel((x0 + 2 + (len(row) == 1) + x, y0 + 1 + y), (240, 224, 188, 255))
        image.putpixel((x0 + 3, y0 + 5), (*BRASS[2], 255))
    return image


def cabinet():
    side = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16): side.putpixel((x, y), (*WOOD[0 if x in (0, 15) or y in (0, 15) else 1 + (x // 3 + y // 7 * 2) % 2], 255))
    side.save(ASSETS + 'textures/block/ticking_drawer_side.png')
    for state, name in ((False, 'ticking_drawer'), (True, 'ticking_drawer_open')):
        drawers(state).save(ASSETS + f'textures/block/{name}_front.png')
        model(name, 'orientable', front=name + '_front', side='ticking_drawer_side', top='ticking_drawer_side')
    turned = lambda name, y: {'model': 'somnium_insomnia_plane:block/' + name, **({'y': y} if y else {})}
    out(ASSETS + 'blockstates/ticking_drawer.json', {'variants': {f'facing={s},open={o}': turned('ticking_drawer' + ('_open' if o == 'true' else ''), y) for s, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)) for o in ('false', 'true')}})


def crafted():
    s, brass, stone = 'somnium_insomnia_plane:', 'somnium_insomnia_plane:brass_block', 'somnium_insomnia_plane:polished_insomnia_stone'
    for sign, dye in (('sun', 'yellow'), ('moon', 'light_blue'), ('eye', 'pink')):
        glass(sign); model('still_glass_' + sign, 'cube_all', all='still_glass_' + sign)
        shaped('still_glass_' + sign, 7, ['GDG', 'GBG', 'GGG'], brass, G='minecraft:glass', D=f'minecraft:{dye}_dye', B=brass)
    tracery(); model('cathedral_tracery', 'cube_all', all='cathedral_tracery'); candle(); cabinet()
    names = ('still_glass_sun', 'still_glass_moon', 'still_glass_eye', 'cathedral_tracery', 'still_candle', 'ticking_drawer')
    for name in names:
        item(name); drop(name)
        if name != 'ticking_drawer': out(ASSETS + f'blockstates/{name}.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/' + name}}})
    shaped('cathedral_tracery', 4, ['# #', ' B ', '# #'], stone, **{'#': stone, 'B': brass})
    shaped('still_candle', 1, ['T', 'C'], 'somnium_insomnia_plane:time_sand', T='somnium_insomnia_plane:time_sand', C='minecraft:candle')
    shaped('ticking_drawer', 1, ['PBP', 'PCP', 'PPP'], brass, P='#minecraft:planks', B=brass, C='minecraft:clock')
    add_tag('block/mineable/pickaxe', 'cathedral_tracery'); add_tag('block/mineable/axe', 'ticking_drawer')
    add_tag('block/blocks_motion_no_leaves', *names)


def turned(name, y): return {'model': 'somnium_insomnia_plane:block/' + name, **({'y': y} if y else {})}


def loot():
    s = 'somnium_insomnia_plane:'
    for name, chances in (('first', (1, 1, 1, 1)), ('again', (.25, .25, .1, .25))):
        out(DATA + f'loot_table/gameplay/blind_watchmaker_{name}.json', {'type': 'minecraft:empty', 'pools': [pool(entry(s + n), c) for n, c in zip(('echo_watch', 'watchmaker_lens', 'watchmaker_loupes', 'watchmaker_plush'), chances)]
            + [pool(entry(s + 'umbrite_ingot', 4, 8)), pool(entry(s + 'spectral_gear', 3, 5)), pool(entry(s + 'wakefulness_crystal', 1, 2)), pool(book('temporal_anchor', 2), .4)]})
    chest = lambda name, *pools: out(DATA + f'loot_table/chests/{name}.json', {'type': 'minecraft:chest', 'pools': list(pools), 'random_sequence': s + 'chests/' + name})
    chest('still_cathedral_common', pool(entry(s + 'spectral_gear', 1, 3)), pool(entry(s + 'still_candle', 2, 6)), pool(entry(s + 'umbrite_ingot', 1, 2), .6), pool(entry(s + 'suspended_dust', 2, 6)), pool(entry('minecraft:clock'), .4), pool(entry(s + 'time_sand', 4, 10)))
    chest('still_cathedral_rare', pool(entry(s + 'umbrite_ingot', 2, 5)), pool(entry(s + 'spectral_gear', 2, 4)), pool(entry(s + 'brass_block', 2, 4)), pool(entry(s + 'stellar_membrane', 1, 2), .5), pool(entry(s + 'wakefulness_crystal'), .4), pool(book('temporal_anchor', 1), .35))
    chest('still_cathedral_drawer', pool(entry(s + 'spectral_gear', 1, 2), .6), pool(entry('minecraft:clock'), .25), pool(entry(s + 'time_sand', 1, 4)))
    maze = json.load(open(DATA + 'loot_table/chests/lavender_maze.json', encoding='utf8'))
    guide = json.loads(json.dumps(next(p for p in maze['pools'] if p['entries'][0]['name'] == 'minecraft:filled_map')).replace('dawn_tower', 'still_cathedral').replace('on_dawn_maps', 'on_cathedral_maps'))
    def change(data): data['pools'] = [p for p in data['pools'] if p['entries'][0]['name'] != 'minecraft:filled_map'] + [guide]
    edit(DATA + 'loot_table/chests/watchmaker_workshop.json', change)
    out(DATA + 'tags/worldgen/structure/on_cathedral_maps.json', {'values': [s + 'still_cathedral']})
    def wind(data): data['values'] += [n for n in ('somnium_insomnia_plane:echo_watch',) if n not in data['values']]
    edit(DATA + 'tags/item/windable.json', wind)


def book(name, level): return {'type': 'minecraft:item', 'name': 'minecraft:book', 'modifier': [{'type': 'minecraft:set_enchantments', 'enchantments': {'somnium_insomnia_plane:' + name: level}}]}


def advancements():
    for name, icon, trigger, parent in (('end_of_shift', 'watchmaker_plush', 'watchmaker_defeated', 'root'), ('deja_vu', 'echo_watch', 'deja_vu', 'end_of_shift')):
        out(DATA + f'advancement/{name}.json', {'parent': 'somnium_insomnia_plane:' + parent, 'display': {'icon': {'id': 'somnium_insomnia_plane:' + icon}, 'title': {'translate': f'advancements.somnium_insomnia_plane.{name}.title'}, 'description': {'translate': f'advancements.somnium_insomnia_plane.{name}.description'}, 'frame': 'goal' if parent == 'root' else 'task'},
            'criteria': {'done': {'trigger': 'somnium_insomnia_plane:' + trigger}}, 'requirements': [['done']]})


def icons():
    pal = {'k': (52, 38, 34), 'b': (140, 106, 58), 'g': (196, 158, 92), 'y': (240, 214, 146), 'w': (232, 226, 214), 'v': (178, 150, 224), 'd': (94, 70, 132), 'c': (150, 214, 230), 'l': (214, 244, 248), 'r': (96, 62, 44), 'R': (134, 90, 62)}
    watch = ['......kkk.......', '.....kygk.......', '......kk........', '....kkkkkk......', '...kygggggk.....', '..kygwwwwgbk.vv.', '.kygwwkwwwgbk.v.', '.kgwwwkwwwwbkv..', '.kgwwwkkkwwbk.v.', '.kgwwwwwwwwbkvv.', '.kggwwwwwwgbk.d.', '..kggwwwwgbk.d..', '...kbggggbk.dd..', '....kkkkkk......', '................', '................']
    lens = ['................', '.....kkkkk......', '...kkyyyggkk....', '..kyycccccgbk...', '..kycllccccbk...', '.kycllccccccbk..', '.kyclccccccwbk..', '.kgcccccccwcbk..', '.kgccccccwccbk..', '..kgccccccccbk..', '..kggcccccgbkk..', '...kkbbbbbkkyk..', '.....kkkkk.kgbk.', '............krRk', '.............krk', '..............k.']
    for name, art in (('echo_watch', watch), ('watchmaker_lens', lens)):
        save(pixels(art, pal), 'item/' + name)
        out(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:item/' + name}})
        out(ASSETS + f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'somnium_insomnia_plane:item/' + name}})


def sounds():
    def change(data):
        data['block.plush.watchmaker'] = {'subtitle': 'subtitles.somnium_insomnia_plane.plush.watchmaker', 'sounds': ['somnium_insomnia_plane:block/plush/watchmaker']}
        data['music.still_cathedral'] = {'sounds': [{'name': 'somnium_insomnia_plane:music/still_cathedral', 'stream': True}]}
    edit(ASSETS + 'sounds.json', change)
    lines = open('docs/creditos-audio.md', encoding='utf8').read()
    if '`block/plush/watchmaker`' not in lines: lines = lines.replace('`block/plush/waker`', '`block/plush/watchmaker`, `block/plush/waker`', 1)
    if '`music/still_cathedral`' not in lines: lines = lines.replace('`music/waker`', '`music/still_cathedral`, `music/waker`', 1)
    open('docs/creditos-audio.md', 'w', encoding='utf8', newline='\n').write(lines)


def drawer():
    """A gaveta da encomenda: latão na frente, e aberta deixa sair luz."""
    for opened, name in ((False, 'watch_drawer'), (True, 'watch_drawer_open')):
        image = Image.new('RGBA', (16, 16))
        for x in range(16):
            for y in range(16):
                far = max(abs(x - 7.5), abs(y - 7.5) * 1.3)
                color = WOOD[0] if far > 7.4 or y in (0, 15) else BRASS[2 if x + y < 15 else 0] if far > 6.2 else (BRASS[2] if far > 4.8 else (255, 246, 206) if far < 3 else (255, 214, 128)) if opened else BRASS[1] if far < 1.6 else WOOD[2 if (x + y * 3) % 5 else 1]
                image.putpixel((x, y), (*color, 255))
        image.save(ASSETS + f'textures/block/{name}_front.png')
        model(name, 'orientable', front=name + '_front', side='ticking_drawer_side', top='ticking_drawer_side')
    out(ASSETS + 'blockstates/watch_drawer.json', {'variants': {f'facing={s},open={o}': turned('watch_drawer' + ('_open' if o == 'true' else ''), y) for s, y in TURNS for o in ('false', 'true')}})


def modelled(folder):
    for name in ('watchmaker_plush', 'watchmaker_loupes', 'still_pigeon'):
        texture(name)[1].save(ASSETS + f'textures/block/{name}.png')
        exported(folder, name, name)
    for name in ('watchmaker_plush', 'watchmaker_loupes'):
        out(ASSETS + f'blockstates/{name}.json', {'variants': {f'facing={s}': turned(name, y) for s, y in TURNS}})
        item(name); drop(name)
    path = ASSETS + 'models/block/watchmaker_loupes.json'  # na cabeça, a lente do meio fica nos olhos
    data = json.load(open(path, encoding='utf8'))
    data['display'] = {'head': {'translation': [0, 3, 0]}}
    with open(path, 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(data, separators=(',', ':')) + '\n')
    # o vapor parado: fios curvos sobre a xícara do Falso Despertar
    faces = {side: {'uv': [0, 0, 4, 8], 'texture': '#air'} for side in ('north', 'south', 'east', 'west', 'up', 'down')}
    cup = json.load(open(ASSETS + 'models/block/false_coffee.json', encoding='utf8'))
    out(ASSETS + 'models/block/still_steam.json', {**cup, 'elements': cup['elements'] + [{'from': a, 'to': b, 'faces': faces} for a, b in (([7, 5.5, 7], [8, 8, 8]), ([7.6, 8, 7.2], [8.6, 10.5, 8.2]), ([6.9, 10.5, 7.6], [7.9, 13, 8.6]), ([7.6, 13, 7.2], [8.4, 14.5, 8]), ([8.6, 5.5, 8.4], [9.4, 7.5, 9.2]), ([9, 7.5, 8.2], [9.8, 9.5, 9]))]})
    props = {'pigeon': 'still_pigeon', 'coffee': 'false_coffee', 'steam': 'still_steam'}
    out(ASSETS + 'blockstates/still_prop.json', {'variants': {f'facing={s},prop={p}': turned(m, y) for s, y in TURNS for p, m in props.items()}})
    add_tag('block/blocks_motion_no_leaves', 'watchmaker_plush', 'watchmaker_loupes', 'watch_drawer')
    for kind in ('wither_immune', 'dragon_immune'): add_tag('block/' + kind, 'watch_drawer')


def blocks():
    dust(); crafted(); drawer(); icons(); loot(); advancements(); sounds()
    edit('docs/ferramentas/diario_textos.json', lambda data: data.update({key: list(value) for key, value in JOURNAL.items()}))
    if len(sys.argv) > 1: modelled(sys.argv[1])
    name = 'suspended_dust'
    model(name, 'cube_all', all=name); item(name)
    out(ASSETS + f'blockstates/{name}.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/' + name}}})
    out(DATA + f'loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': 'somnium_insomnia_plane:' + name}], 'rolls': 1}], 'random_sequence': 'somnium_insomnia_plane:blocks/' + name})
    for tag in ('blocks_motion_no_leaves', 'mineable/shovel'):
        def change(data): data['values'] += [n for n in ('somnium_insomnia_plane:' + name,) if n not in data['values']]
        edit(TAGS + tag + '.json', change)
    out(DATA + f'recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': ['somnium_insomnia_plane:time_sand'] * 4 + ['somnium_insomnia_plane:slumber_feather'], 'result': {'id': 'somnium_insomnia_plane:' + name, 'count': 4}})
    with open(DATA + 'advancement/recipes/dream_journal.json', encoding='utf8') as f: out(DATA + f'advancement/recipes/{name}.json', json.loads(f.read().replace('dream_journal', name)))
    for i, file in enumerate(('pt_br', 'en_us')): edit(ASSETS + f'lang/{file}.json', lambda data: data.update({key: value[i] for key, value in {**TEXTS, **JOURNAL}.items()}))


def world():
    sets = DATA + 'worldgen/structure_set/'
    out(DATA + 'worldgen/structure/still_cathedral.json', {'type': 'somnium_insomnia_plane:still_cathedral', 'biomes': 'somnium_insomnia_plane:broken_clock_abyss', 'spawn_overrides': {'monster': {'bounding_box': 'piece', 'spawns': []}}, 'step': 'top_layer_modification'})
    placement = json.load(open(sets + 'sand_castle.json', encoding='utf8'))['placement']
    placement.update(min_radius=1100, salt=1864218, spacing=16, separation=10, avoid=placement['avoid'] + [{'other_set': 'somnium_insomnia_plane:sand_castle', 'chunk_count': 8}])
    out(sets + 'still_cathedral.json', {'placement': placement, 'structures': [{'structure': 'somnium_insomnia_plane:still_cathedral', 'weight': 1}]})
    for name in ('dream_medium', 'dream_small', 'nightmare_medium', 'nightmare_small'):
        def change(data):
            avoid = data['placement']['avoid']
            if not any(a['other_set'] == 'somnium_insomnia_plane:still_cathedral' for a in avoid): avoid.append({'other_set': 'somnium_insomnia_plane:still_cathedral', 'chunk_count': 6})
        edit(sets + name + '.json', change)


if __name__ == '__main__': blocks(); world()
