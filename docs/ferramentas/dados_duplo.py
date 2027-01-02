"""Dados do Duplo: modelos do Blockbench, rachaduras, sons, textos e marcações.
Rodar da raiz do projeto: python docs/ferramentas/dados_duplo.py <pasta com as exportações>"""
import json
import os
import random
import re
import shutil
import sys

from PIL import Image

from alvorada import ASSETS, out
from blockbench import animations, glow
from dados_despertador import edit
from dados_pestana import MODELS, TEX, model, moves, texture

D = 'entity.the_double.'
# nome: (legenda em português, em inglês). Cada ataque se anuncia por escrito.
SOUNDS = {
    'block.mirror_hub.touch': ('Moldura é tocada', 'Frame is touched'), 'entity.mirror_furniture.fall': ('Móvel tomba', 'Furniture topples'), 'entity.mirror_furniture.crack': ('Piso cede', 'Floor gives way'),
    D + 'wake': ('Reflexo respira', 'Reflection breathes'), D + 'furnish': ('Móveis surgem do outro lado', 'Furniture appears on the other side'), D + 'stumble': ('O Duplo tropeça', 'The Double stumbles'),
    D + 'hint': ('Um móvel brilha', 'A piece of furniture glows'), D + 'break': ('Espelho quebra', 'Mirror breaks'), D + 'return': ('Espelho se refaz', 'Mirror mends itself'),
    D + 'swap_warning': ('Moldura zumbe: vocês vão trocar de lado', 'Frame hums: you are about to trade places'), D + 'swap': ('Vocês trocam de lado', 'You trade places'),
    D + 'reach': ('Mão sai do vidro: afaste-se da moldura', 'Hand comes out of the glass: step away from the frame'), D + 'grab': ('Mão se fecha', 'Hand closes'),
    D + 'crack': ('Vidro racha: fique entre as linhas', 'Glass cracks: stand between the lines'), D + 'shards': ('Estilhaços voam', 'Shards fly'),
    D + 'ready': ('O Duplo aponta a arma: saia da linha', 'The Double levels his weapon: leave the line'), D + 'charge': ('O Duplo investe', 'The Double charges'),
    D + 'guard': ('O Duplo levanta a guarda: ataque por trás', 'The Double raises his guard: strike from behind'), D + 'parry': ('Golpe é aparado', 'Blow is parried'),
    D + 'draw': ('O Duplo puxa a corda: ande de lado', 'The Double draws: walk sideways'), D + 'shoot': ('Flecha de vidro voa', 'Glass arrow flies'),
    D + 'sink': ('O Duplo afunda no piso: vire-se', 'The Double sinks into the floor: turn around'), D + 'emerge': ('O Duplo sai do piso', 'The Double rises from the floor'),
    D + 'hurt': ('O Duplo racha', 'The Double cracks'), D + 'open': ('O Duplo abre os olhos', 'The Double opens his eyes')}
TEXTS = {
    'entity.somnium_insomnia_plane.the_double': ('O Duplo', 'The Double'), 'entity.somnium_insomnia_plane.mirror_chair': ('Cadeira do Outro Lado', 'Chair on the Other Side'), 'entity.somnium_insomnia_plane.mirror_table': ('Mesa do Outro Lado', 'Table on the Other Side'),
    'entity.somnium_insomnia_plane.mirror_lamp': ('Abajur do Outro Lado', 'Lamp on the Other Side'), 'entity.somnium_insomnia_plane.mirror_hole': ('Buraco do Outro Lado', 'Hole on the Other Side'), 'entity.somnium_insomnia_plane.glass_shard': ('Estilhaço', 'Glass Shard'), 'entity.somnium_insomnia_plane.glass_hand': ('Mão do Espelho', 'Hand of the Mirror'),
    'block.somnium_insomnia_plane.mirror_hub': ('Fecho da Moldura', 'Crest of the Frame'), 'block.somnium_insomnia_plane.mirror_pane': ('Vidro Ausente', 'Absent Glass'),
    'somnium_insomnia_plane.double.sure': ('Seu reflexo demorou a tirar a mão. Tocar de novo?', 'Your reflection was slow to take its hand away. Touch it again?'),
    'somnium_insomnia_plane.double.explain': ('Ele repete os seus passos. Faça-o tropeçar no que só existe do lado dele', 'He repeats your steps. Make him trip on what exists only on his side'),
    'somnium_insomnia_plane.double.once': ('Ele tropeçou! Mais uma vez e o vidro quebra', 'He stumbled! Once more and the glass breaks'),
    'somnium_insomnia_plane.double.hint': ('Guie o reflexo até o móvel que brilha', 'Lead your reflection to the glowing furniture'),
    'somnium_insomnia_plane.double.lead': ('Agora é ele quem guia! Derrube um móvel com um golpe', 'Now he leads! Knock a piece of furniture down with a blow'),
    'somnium_insomnia_plane.double.resting': ('A moldura não reflete ninguém. Ainda não.', 'The frame reflects no one. Not yet.'), 'somnium_insomnia_plane.double.peaceful': ('Na dificuldade Pacífica, é só um reflexo', 'On Peaceful difficulty, it is only a reflection'),
    'somnium_insomnia_plane.double.defeated': ('Ele abriu os olhos. Eram os seus.', 'He opened his eyes. They were yours.')}


def sounds():
    folder = ASSETS + 'sounds/'
    def change(data):
        for name in SOUNDS:
            kind, last = os.path.split(name.replace('.', '/'))
            files = sorted(f[:-4] for f in os.listdir(folder + kind) if re.fullmatch(last + r'\d?\.ogg', f))
            assert files, name
            data[name] = {'subtitle': 'subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1], 'sounds': [f'somnium_insomnia_plane:{kind}/{f}' for f in files]}
        data['music.the_double'] = {'sounds': [{'name': 'somnium_insomnia_plane:music/the_double', 'stream': True}]}
    edit(ASSETS + 'sounds.json', change)
    lines = open('docs/creditos-audio.md', encoding='utf8').read()
    for kind in ('entity/the_double', 'entity/mirror_furniture', 'block/mirror_hub'):
        if f'**{kind}:**' not in lines: lines = lines.replace('**entity/waker:**', f'**{kind}:** ' + ', '.join(f'`{kind}/{f[:-4]}`' for f in sorted(os.listdir(folder + kind))) + '\n\n**entity/waker:**')
    if '`music/the_double`' not in lines: lines = lines.replace('`music/waker`', '`music/the_double`, `music/waker`', 1)
    open('docs/creditos-audio.md', 'w', encoding='utf8', newline='\n').write(lines)


def texts():
    for i, file in enumerate(('pt_br', 'en_us')):
        def change(data):
            for key, value in TEXTS.items(): data[key] = value[i]
            for name, value in SOUNDS.items(): data['subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1]] = value[i]
        edit(ASSETS + f'lang/{file}.json', change)


def entities(folder):
    for name, lit in (('mirror_chair', None), ('mirror_table', None), ('mirror_lamp', '_glow$'), ('mirror_hole', '_star$'), ('glass_shard', '_(glow|violet)$'), ('glass_hand', '_violet$')):
        shutil.copy(f'{folder}/{name}.geo.json', ASSETS + f'geckolib/models/entity/{name}.geo.json')
        project, image = texture(name)
        temp = f'{folder}/{name}.animation.json'
        json.dump(moves(project), open(temp, 'w'))
        with open(ASSETS + f'geckolib/animations/entity/{name}.animation.json', 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(animations(temp), separators=(',', ':')) + '\n')
        image.save(TEX + f'entity/{name}.png')
        if lit: glow(f'{MODELS}{name}.bbmodel', image, lit).save(TEX + f'entity/{name}_glowmask.png')


# As faces do modelo do jogador: (x, y, largura, altura) na textura.
FACES = {'face': (8, 8, 8, 8), 'nuca': (24, 8, 8, 8), 'lado da cabeça': (0, 8, 8, 8), 'peito': (20, 20, 8, 12), 'costas': (32, 20, 8, 12), 'braço': (44, 20, 3, 12), 'braço atrás': (51, 20, 3, 12), 'outro braço': (36, 52, 3, 12), 'perna': (4, 20, 4, 12), 'outra perna': (20, 52, 4, 12)}
# Quantas rachaduras cada face ganha em cada estágio.
GROWTH = {'face': (1, 1, 1), 'nuca': (0, 1, 1), 'lado da cabeça': (0, 1, 1), 'peito': (1, 1, 2), 'costas': (1, 1, 2), 'braço': (0, 1, 1), 'braço atrás': (0, 1, 0), 'outro braço': (1, 0, 1), 'perna': (0, 1, 1), 'outra perna': (0, 0, 1)}


def cracks():
    """Uma linha lilás que desce em zigue-zague. Os olhos ficam livres."""
    rng, image = random.Random(17), Image.new('RGBA', (64, 64))
    for stage in range(3):
        for face, (x0, y0, w, h) in FACES.items():
            for _ in range(GROWTH[face][stage]):
                x, y, way = rng.randrange(w), 0 if rng.random() < .6 else rng.randrange(h // 2), rng.choice((-1, 1))
                for step in range(rng.randrange(h, 2 * h)):
                    if not 0 <= y < h: break
                    if face != 'face' or not (y in (4, 5) and x in (1, 2, 5, 6)): image.putpixel((x0 + x, y0 + y), (214, 178, 255, 255) if step % 3 else (166, 108, 240, 255))
                    if rng.random() < .4: x += way
                    else: y += 1
                    if rng.random() < .2: way = -way
                    x = max(0, min(w - 1, x))
        image.save(TEX + f'entity/the_double_cracks_{stage + 1}.png')
    for x in (9, 10, 13, 14): image.putpixel((x, 12), (255, 250, 255, 255))
    for x in (10, 13): image.putpixel((x, 12), (206, 170, 255, 255))
    image.save(TEX + 'entity/the_double_cracks_4.png')


def blocks(folder):
    texture('mirror_hub')[1].save(TEX + 'block/mirror_hub.png')
    model(folder, 'mirror_hub', 'mirror_hub')
    out(ASSETS + 'blockstates/mirror_hub.json', {'variants': {f'facing={side}': {'model': 'somnium_insomnia_plane:block/mirror_hub', **({'y': y} if y else {})} for side, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    out(ASSETS + 'models/block/mirror_pane.json', {'textures': {'particle': 'somnium_insomnia_plane:block/mirror_hub'}, 'elements': []})
    out(ASSETS + 'blockstates/mirror_pane.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/mirror_pane'}}})


def tags():
    def add(path, *names):
        def change(data): data['values'] += [n for n in names if n not in data['values']]
        edit(path, change)
    for kind in ('dragon_immune', 'wither_immune', 'blocks_motion_no_leaves'): add(f'common/src/main/resources/data/minecraft/tags/block/{kind}.json', 'somnium_insomnia_plane:mirror_hub', 'somnium_insomnia_plane:mirror_pane')
    add('common/src/main/resources/data/c/tags/entity_type/bosses.json', 'somnium_insomnia_plane:the_double')
    for kind in ('no_flat_bonus', 'oneiric'): add(f'common/src/main/resources/data/somnium_insomnia_plane/tags/entity_type/{kind}.json', 'somnium_insomnia_plane:the_double')


if __name__ == '__main__': sounds(); texts(); entities(sys.argv[1]); cracks(); blocks(sys.argv[1]); tags()
