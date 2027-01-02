"""Dados do Relojoeiro Cego: modelos do Blockbench, sons, textos, vitral e marcações.
Rodar da raiz do projeto: python docs/ferramentas/dados_relojoeiro.py <pasta com as exportações>"""
import json
import os
import re
import shutil
import sys

from PIL import Image

from alvorada import ASSETS, out
from blockbench import animations, glow
from dados_despertador import edit
from dados_pestana import MODELS, TEX, model, moves, texture

W = 'entity.watchmaker.'
# nome: (legenda em português, em inglês). Cada ataque se anuncia por escrito.
SOUNDS = {
    'block.watch_hub.wind': ('Relógio recebe corda', 'Watch is wound'), 'entity.master_gear.hit': ('Engrenagem é golpeada', 'Gear is struck'), 'entity.master_gear.break': ('Engrenagem quebra', 'Gear breaks'),
    W + 'tinker': ('Relojoeiro conserta', 'Watchmaker tinkers'), W + 'wake': ('Relojoeiro se levanta', 'Watchmaker gets up'), W + 'lens': ('Lupa gira', 'Lens turns'),
    W + 'reach': ('Pinça desce onde ele ouviu alguém', 'Pincer lowers where he heard someone'), W + 'snap': ('Pinça se fecha', 'Pincer snaps shut'),
    W + 'lift': ('Martelo se ergue: não corra em linha reta', 'Hammer rises: do not run straight'), W + 'strike': ('Martelo bate', 'Hammer strikes'),
    W + 'coil': ('Molas são armadas: olhe o chão', 'Springs are set: watch the floor'), W + 'boing': ('Mola dispara', 'Spring goes off'),
    W + 'crank': ('Pêndulo desce: saia da linha', 'Pendulum lowers: leave the line'), W + 'swoosh': ('Pêndulo passa', 'Pendulum swings by'),
    W + 'light': ('Vitral se acende: vá para o sinal da lupa', 'Glass lights up: go to the sign in his lens'), W + 'shatter': ('Cacos caem', 'Shards fall'),
    W + 'tick': ('Tique', 'Tick'), W + 'tock': ('Taque: prepare-se para parar', 'Tock: get ready to stop'), W + 'freeze': ('Pare!', 'Stop!'),
    W + 'drawer': ('Gavetas se abrem: chute os relógios', 'Drawers open: kick the watches'), W + 'kick': ('Reloginho é chutado', 'Watch is kicked'), W + 'burst': ('Reloginho estoura', 'Watch bursts'),
    W + 'rise': ('Engrenagens giram ao contrário: quebre duas', 'Gears turn backwards: break two'), W + 'turn': ('O tempo volta', 'Time turns back'), W + 'jam': ('O mecanismo trava', 'The mechanism jams'),
    W + 'stun': ('Relojoeiro fica tonto', 'Watchmaker is dazed'), W + 'hurt': ('Relojoeiro range', 'Watchmaker creaks'), W + 'ask': ('Relojoeiro pergunta as horas', 'Watchmaker asks the time')}
TEXTS = {
    'entity.somnium_insomnia_plane.blind_watchmaker': ('O Relojoeiro Cego', 'The Blind Watchmaker'), 'entity.somnium_insomnia_plane.late_hour': ('Eco do Relojoeiro', 'Echo of the Watchmaker'), 'entity.somnium_insomnia_plane.master_gear': ('Engrenagem-mestra', 'Master Gear'),
    'entity.somnium_insomnia_plane.great_pendulum': ('Grande Pêndulo', 'Great Pendulum'), 'entity.somnium_insomnia_plane.floor_spring': ('Mola Armada', 'Set Spring'), 'entity.somnium_insomnia_plane.drawer_watch': ('Relógio de Gaveta', 'Drawer Watch'), 'entity.somnium_insomnia_plane.big_pincer': ('Pinça Gigante', 'Giant Pincer'),
    'block.somnium_insomnia_plane.watch_hub': ('Relógio de Bolso Parado', 'Stopped Pocket Watch'), 'block.somnium_insomnia_plane.rose_glass': ('Vitral da Rosácea', 'Rose Window Glass'),
    'somnium_insomnia_plane.watchmaker.sure': ('Ele ainda está consertando. Tem certeza?', 'He is still mending it. Are you sure?'),
    'somnium_insomnia_plane.watchmaker.turn': ('O tempo vai voltar! Quebre duas engrenagens', 'Time is about to turn back! Break two gears'),
    'somnium_insomnia_plane.watchmaker.jammed': ('Você travou o mecanismo!', 'You jammed the mechanism!'),
    'somnium_insomnia_plane.watchmaker.resting': ('A bancada está vazia. Ainda não.', 'The bench is empty. Not yet.'), 'somnium_insomnia_plane.watchmaker.peaceful': ('Na dificuldade Pacífica, ele não larga o conserto', 'On Peaceful difficulty, he does not leave his work'),
    'somnium_insomnia_plane.watchmaker.defeated': ('Ele perguntou as horas, e a lâmpada se acendeu.', 'He asked what time it was, and the lamp came on.'),
    'somnium_insomnia_plane.watchmaker.reward': ('A gaveta da rosácea se abriu. A sua parte está lá.', 'The drawer by the rose window is open. Your share is inside.')}
SIGNS = {'sun': ((240, 176, 58), ['.....#....#.....', '......#..#......', '................', '..#...####...#..', '...#.######.#...', '....########....', '....########....', '.##.########.##.', '....########....', '....########....', '...#.######.#...', '..#...####...#..', '................', '......#..#......', '.....#....#.....', '................']),
         'moon': ((96, 146, 232), ['................', '......####......', '....#####.......', '...#####........', '...####.........', '..#####.........', '..####..........', '..####..........', '..####..........', '..#####.........', '...####.........', '...#####....#...', '....##########..', '......######....', '................', '................']),
         'eye': ((214, 84, 116), ['................', '................', '................', '.....######.....', '...##......##...', '..#...####...#..', '.#...######...#.', '.#...##..##...#.', '.#...######...#.', '..#...####...#..', '...##......##...', '.....######.....', '...#...##...#...', '................', '................', '................'])}


def sounds():
    folder = ASSETS + 'sounds/'
    def change(data):
        for name in SOUNDS:
            kind, last = os.path.split(name.replace('.', '/'))
            files = sorted(f[:-4] for f in os.listdir(folder + kind) if re.fullmatch(last + r'\d?\.ogg', f))
            assert files, name
            data[name] = {'subtitle': 'subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1], 'sounds': [f'somnium_insomnia_plane:{kind}/{f}' for f in files]}
        data['music.watchmaker'] = {'sounds': [{'name': 'somnium_insomnia_plane:music/watchmaker', 'stream': True}]}
    edit(ASSETS + 'sounds.json', change)
    lines = open('docs/creditos-audio.md', encoding='utf8').read()
    for kind in ('entity/watchmaker', 'entity/master_gear', 'block/watch_hub'):
        if f'**{kind}:**' not in lines: lines = lines.replace('**entity/waker:**', f'**{kind}:** ' + ', '.join(f'`{kind}/{f[:-4]}`' for f in sorted(os.listdir(folder + kind))) + '\n\n**entity/waker:**')
    if '`music/watchmaker`' not in lines: lines = lines.replace('`music/waker`', '`music/watchmaker`, `music/waker`', 1)
    open('docs/creditos-audio.md', 'w', encoding='utf8', newline='\n').write(lines)


def texts():
    for i, file in enumerate(('pt_br', 'en_us')):
        def change(data):
            for key, value in TEXTS.items(): data[key] = value[i]
            for name, value in SOUNDS.items(): data['subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1]] = value[i]
        edit(ASSETS + f'lang/{file}.json', change)


def entities(folder):
    for name, lit in (('blind_watchmaker', '_g$'), ('master_gear', '_g$'), ('big_pincer', None), ('floor_spring', None), ('drawer_watch', None)):
        shutil.copy(f'{folder}/{name}.geo.json', ASSETS + f'geckolib/models/entity/{name}.geo.json')
        project, image = texture(name)
        temp = f'{folder}/{name}.animation.json'
        json.dump(moves(project), open(temp, 'w'))
        with open(ASSETS + f'geckolib/animations/entity/{name}.animation.json', 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(animations(temp), separators=(',', ':')) + '\n')
        image.save(TEX + f'entity/{name}.png')
        if lit: glow(f'{MODELS}{name}.bbmodel', image, lit).save(TEX + f'entity/{name}_glowmask.png')


def glass():
    """Um caixilho de chumbo e o sinal no meio. Apagado, a cor quase some, mas o desenho ainda se lê."""
    variants = {}
    for sign, (color, rows) in SIGNS.items():
        for lit in (False, True):
            image = Image.new('RGBA', (16, 16))
            for y, row in enumerate(rows):
                for x, dot in enumerate(row):
                    edge, grain = x in (0, 15) or y in (0, 15), (x * 5 + y * 11 + x * y) % 7 * 3 - 9
                    tone = (1.12 if lit else .5) * (1.35 if dot == '#' else .78)
                    shade = (46, 42, 56) if edge else tuple(min(255, max(0, round(c * tone + (60 if dot == '#' and lit else 0) + grain))) for c in color)
                    image.putpixel((x, y), (*shade, 255))
            name = f'rose_glass_{sign}' + ('_lit' if lit else '')
            image.save(TEX + f'block/{name}.png')
            out(ASSETS + f'models/block/{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'somnium_insomnia_plane:block/' + name}})
            variants[f'lit={str(lit).lower()},sign={sign}'] = {'model': 'somnium_insomnia_plane:block/' + name}
    out(ASSETS + 'blockstates/rose_glass.json', {'variants': variants})


def blocks(folder):
    texture('watch_hub')[1].save(TEX + 'block/watch_hub.png')
    model(folder, 'watch_hub', 'watch_hub')
    out(ASSETS + 'blockstates/watch_hub.json', {'variants': {f'facing={side}': {'model': 'somnium_insomnia_plane:block/watch_hub', **({'y': y} if y else {})} for side, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})


def tags():
    def add(path, *names):
        def change(data): data['values'] += [n for n in names if n not in data['values']]
        edit(path, change)
    for kind in ('dragon_immune', 'wither_immune', 'blocks_motion_no_leaves'): add(f'common/src/main/resources/data/minecraft/tags/block/{kind}.json', 'somnium_insomnia_plane:watch_hub', 'somnium_insomnia_plane:rose_glass')
    add(f'common/src/main/resources/data/c/tags/entity_type/bosses.json', 'somnium_insomnia_plane:blind_watchmaker')
    for kind in ('no_flat_bonus', 'oneiric'): add(f'common/src/main/resources/data/somnium_insomnia_plane/tags/entity_type/{kind}.json', 'somnium_insomnia_plane:blind_watchmaker')


if __name__ == '__main__': sounds(); texts(); entities(sys.argv[1]); glass(); blocks(sys.argv[1]); tags()
