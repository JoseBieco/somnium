"""Dados do João Pestana: modelos do Blockbench, sons, textos e ícones.
Rodar da raiz do projeto: python docs/ferramentas/dados_pestana.py <pasta com as exportações>"""
import base64
import io
import json
import os
import re
import shutil
import sys

from PIL import Image

from alvorada import ASSETS, DATA, out
from blockbench import animations, glow
from dados_despertador import edit
from texturas import pixels

TEX, MODELS = ASSETS + 'textures/', 'docs/modelos/'
# nome: (legenda em português, em inglês). Cada ataque se anuncia por escrito.
SOUNDS = {
    'entity.sandman.snore': ('João Pestana ronca', 'Sandman snores'), 'entity.sandman.wake': ('João Pestana acorda', 'Sandman wakes up'), 'entity.sandman.yawn': ('João Pestana boceja', 'Sandman yawns'),
    'entity.sandman.nap': ('Alguém cochila', 'Someone dozes off'), 'entity.sandman.scoop': ('Mão enche de areia: vire o rosto', 'A hand fills with sand: look away'), 'entity.sandman.throw': ('Areia voa', 'Sand flies'),
    'entity.sandman.draw': ('Guarda-chuva se fecha: saia da linha', 'Umbrella folds: leave the line'), 'entity.sandman.thrust': ('Guarda-chuva estoca', 'Umbrella thrusts'),
    'entity.sandman.open': ('Guarda-chuva se abre: vá para as costas dele', 'Umbrella opens: get behind him'), 'entity.sandman.spin': ('Guarda-chuva gira', 'Umbrella spins'), 'entity.sandman.block': ('Guarda-chuva apara', 'Umbrella blocks'),
    'entity.sandman.tear': ('Guarda-chuva rasga', 'Umbrella tears'), 'entity.sandman.pat': ('Balde de areia é batido: ande', 'A sand bucket is patted: keep moving'), 'entity.sandman.sprout': ('Torre de areia brota', 'Sand tower sprouts'),
    'entity.sandman.tide': ('Maré de areia se junta: suba', 'Sand tide gathers: climb'), 'entity.sandman.wave': ('Maré de areia passa', 'Sand tide rolls'), 'entity.sandman.stir': ('Areia começa a girar: afaste-se', 'Sand starts to turn: get away'),
    'entity.sandman.whirl': ('Redemoinho puxa', 'Whirlpool pulls'), 'entity.sandman.count': ('Carneirinhos são contados', 'Sheep are counted'), 'entity.sand_sheep.bleat': ('Carneiro de areia bale', 'Sand sheep bleats'),
    'entity.sandman.hum': ('João Pestana dá o tom: faça barulho', 'Sandman hums: make some noise'), 'entity.sandman.sing': ('João Pestana canta', 'Sandman sings'), 'entity.sandman.hush': ('A cantiga engasga', 'The lullaby breaks off'),
    'entity.sandman.stun': ('João Pestana fica tonto', 'Sandman is dazed'), 'entity.sandman.shovel': ('João Pestana cava', 'Sandman digs'), 'entity.sandman.bury': ('As fontes são soterradas', 'The fountains are buried'), 'entity.sandman.hurt': ('João Pestana resmunga', 'Sandman grumbles'),
    'block.sand_hub.turn': ('Ampulheta vira', 'Hourglass turns'), 'block.sand_fountain.wash': ('Rosto é lavado', 'Face is washed'), 'block.sand_fountain.dig': ('Fonte é desenterrada', 'Fountain is dug out')}
TEXTS = {
    'entity.somnium_insomnia_plane.sandman': ('João Pestana', 'The Sandman'), 'entity.somnium_insomnia_plane.sand_sheep': ('Carneiro de Areia', 'Sand Sheep'), 'entity.somnium_insomnia_plane.sand_wave': ('Maré de Areia', 'Sand Tide'), 'entity.somnium_insomnia_plane.whirlpool': ('Redemoinho', 'Whirlpool'),
    'block.somnium_insomnia_plane.sand_hub': ('Ampulheta do Pátio', 'Courtyard Hourglass'), 'block.somnium_insomnia_plane.sand_fountain': ('Bacia da Fonte', 'Fountain Basin'), 'block.somnium_insomnia_plane.sand_spire': ('Torre de Areia', 'Sand Spire'),
    'effect.somnium_insomnia_plane.nap': ('Cochilo', 'Nap'), 'effect.somnium_insomnia_plane.clear_eyes': ('Olhos Limpos', 'Clear Eyes'),
    'somnium_insomnia_plane.sandman.sure': ('Ele dorme. Você também devia.', 'He is asleep. You should be too.'), 'somnium_insomnia_plane.sandman.nap': ('Seus olhos se fecharam. Um amigo pode acordar você com um toque', 'Your eyes fell shut. A friend can wake you with a touch'),
    'somnium_insomnia_plane.sandman.resting': ('Ele dorme de verdade agora. Ainda não.', 'He is truly asleep now. Not yet.'), 'somnium_insomnia_plane.sandman.noise': ('Ele vai cantar: faça barulho!', 'He is about to sing: make some noise!'), 'somnium_insomnia_plane.sandman.buried': ('As fontes foram soterradas! Segure o uso nelas para cavar', 'The fountains are buried! Hold use on them to dig'),
    'somnium_insomnia_plane.sandman.defeated': ('O último grão caiu. Ele voltou a dormir.', 'The last grain has fallen. He went back to sleep.'),
    'somnium_insomnia_plane.sandman.reward': ('O baldinho ainda está vazio: os prêmios chegam com o castelo.', 'The little bucket is still empty: the prizes come with the castle.'),
    'somnium_insomnia_plane.sandman.peaceful': ('Na dificuldade Pacífica, ele não acorda', 'On Peaceful difficulty, he does not wake up'),
    'somnium_insomnia_plane.sand_fountain.dry': ('A fonte secou. Espere encher de novo', 'The fountain ran dry. Wait for it to refill')}


def sounds():
    folder = ASSETS + 'sounds/'
    def change(data):
        for name in SOUNDS:
            kind, last = os.path.split(name.replace('.', '/'))
            files = sorted(f[:-4] for f in os.listdir(folder + kind) if re.fullmatch(last + r'\d?\.ogg', f))
            assert files, name
            data[name] = {'subtitle': 'subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1], 'sounds': [f'somnium_insomnia_plane:{kind}/{f}' for f in files]}
        data['music.sandman'] = {'sounds': [{'name': 'somnium_insomnia_plane:music/sandman', 'stream': True}]}
    edit(ASSETS + 'sounds.json', change)
    lines = open('docs/creditos-audio.md', encoding='utf8').read()
    for kind in ('entity/sandman', 'entity/sand_sheep', 'block/sand_hub', 'block/sand_fountain'):
        if f'**{kind}:**' not in lines: lines = lines.replace('**entity/waker:**', f'**{kind}:** ' + ', '.join(f'`{kind}/{f[:-4]}`' for f in sorted(os.listdir(folder + kind))) + '\n\n**entity/waker:**')
    if '`music/sandman`' not in lines: lines = lines.replace('`music/waker`', '`music/sandman`, `music/waker`', 1)
    open('docs/creditos-audio.md', 'w', encoding='utf8', newline='\n').write(lines)


def texts():
    for i, file in enumerate(('pt_br', 'en_us')):
        def change(data):
            for key, value in TEXTS.items():
                data[key] = value[i]
            for name, value in SOUNDS.items(): data['subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1]] = value[i]
        edit(ASSETS + f'lang/{file}.json', change)


def texture(name):
    project = json.load(open(f'{MODELS}{name}.bbmodel', encoding='utf8'))
    return project, Image.open(io.BytesIO(base64.b64decode(project['textures'][0]['source'].split(',')[1]))).convert('RGBA')


def moves(project):
    """As animações como o Blockbench as exportaria: no arquivo, o giro em x e em y e a posição em x trocam de sinal."""
    names, found = {}, {}
    def walk(nodes):
        for node in nodes:
            if isinstance(node, dict): names[node['uuid']] = node.get('name') or next(g['name'] for g in project['groups'] if g['uuid'] == node['uuid']); walk(node['children'])
    walk(project['outliner'])
    for animation in project['animations']:
        bones = {}
        for uuid, animator in animation['animators'].items():
            for key in animator.get('keyframes', []):
                point = key['data_points'][0]
                x, y, z = (float(point[a] or 0) for a in 'xyz')
                if key['channel'] == 'rotation': x, y = -x, -y
                if key['channel'] == 'position': x = -x
                bones.setdefault(names[uuid], {}).setdefault(key['channel'], {})[str(key['time'])] = {'post': [x + 0, y + 0, z + 0]}
        found[animation['name']] = {'loop': animation['loop'] == 'loop', 'animation_length': animation['length'], 'bones': bones}
    return {'animations': found}


def entities(folder):
    for name, lit in (('sandman', '_g$'), ('sand_sheep', None), ('whirlpool', None), ('sand_wave', None)):
        shutil.copy(f'{folder}/{name}.geo.json', ASSETS + f'geckolib/models/entity/{name}.geo.json')
        project, image = texture(name)
        temp = f'{folder}/{name}.animation.json'
        json.dump(moves(project), open(temp, 'w'))
        with open(ASSETS + f'geckolib/animations/entity/{name}.animation.json', 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(animations(temp), separators=(',', ':')) + '\n')
        image.save(TEX + f'entity/{name}.png')
        if lit: glow(f'{MODELS}{name}.bbmodel', image, lit).save(TEX + f'entity/{name}_glowmask.png')


def model(folder, name, target, keep=lambda part: True):
    data = json.load(open(f'{folder}/{name}.json', encoding='utf8'))
    names = [e['name'] for e in texture(name)[0]['elements']]
    assert len(names) == len(data['elements']), name
    parts = [{k: v for k, v in e.items() if k in ('from', 'to', 'rotation', 'faces')} for part, e in zip(names, data['elements']) if keep(part)]
    key = next(k for k in data['textures'] if k != 'particle')
    text = json.dumps({'parent': 'minecraft:block/block', 'ambientocclusion': False, 'texture_size': data.get('texture_size', [16, 16]), 'textures': {key: 'somnium_insomnia_plane:block/' + name, 'particle': 'somnium_insomnia_plane:block/' + name}, 'elements': parts}, separators=(',', ':'))
    with open(ASSETS + f'models/block/{target}.json', 'w', encoding='utf8', newline='\n') as f: f.write(text + '\n')


def blocks(folder):
    for name in ('sand_hub', 'sand_fountain'): texture(name)[1].save(TEX + f'block/{name}.png')
    model(folder, 'sand_hub', 'sand_hub')
    for state, part in (('full', 'water_w'), ('dry', 'dry_d'), ('buried', 'mound_g')):
        model(folder, 'sand_fountain', 'sand_fountain_' + state, lambda name: name == part or name not in ('water_w', 'dry_d', 'mound_g'))
    out(ASSETS + 'blockstates/sand_hub.json', {'variants': {f'facing={side}': {'model': 'somnium_insomnia_plane:block/sand_hub', **({'y': y} if y else {})} for side, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    out(ASSETS + 'blockstates/sand_fountain.json', {'variants': {f'water={state}': {'model': 'somnium_insomnia_plane:block/sand_fountain_' + state} for state in ('full', 'dry', 'buried')}})
    # a torre: areia socada, com a borda de um balde em cima e embaixo
    spire = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            tone = 226 + (x * 7 + y * 13 + x * y * 3) % 5 * 5 - 10 - (22 if y in (3, 12) else 0) + (10 if y in (2, 11) else 0) - (8 if x % 4 == 3 and 3 < y < 12 else 0)
            spire.putpixel((x, y), (tone, tone * 90 // 100, tone * 73 // 100, 255))
    spire.save(TEX + 'block/sand_spire.png')
    out(ASSETS + 'models/block/sand_spire.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'somnium_insomnia_plane:block/sand_spire'}})
    out(ASSETS + 'blockstates/sand_spire.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/sand_spire'}}})


def icons():
    eye = pixels(['................', '................', '..w.............', '.www....w.......', '..w.....w.......', '....kkkkkkkk....', '..kkwwbbbbwwkk..', '.kwwwbbllbbwwwk.', '.kwwwblkklbwwwk.', '.kwwwbbkkbbwwwk.', '..kkwwbbbbwwkk..', '....kkkkkkkk....', '..........d.....', '...d.....ddd....', '..ddd.....d.....', '...d............'],
                 {'k': (50, 44, 66), 'w': (246, 246, 255), 'b': (84, 172, 214), 'l': (190, 236, 248), 'd': (112, 200, 232)})
    icon = Image.new('RGBA', (18, 18)); icon.paste(eye, (1, 1)); icon.save(TEX + 'mob_effect/clear_eyes.png')
    icon = Image.new('RGBA', (18, 18)); icon.paste(eye.convert('L').convert('RGBA'), (1, 1), eye); icon.save(TEX + 'mob_effect/nap.png')


if __name__ == '__main__': sounds(); texts(); entities(sys.argv[1]); blocks(sys.argv[1]); icons()
