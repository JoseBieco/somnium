"""Dados do Despertador: sons, saque, mapa, efeito, imagens de tela e os blocos feitos no Blockbench.
Rodar da raiz do projeto: python docs/ferramentas/dados_despertador.py <pasta com as exportações>"""
import base64
import copy
import io
import json
import math
import os
import re
import sys

from PIL import Image

from alvorada import ASSETS, DATA, INK, METAL, drop, out
from texturas import new, pixels, rgba, save

TEX = ASSETS + 'textures/'


def edit(path, change):
    data = json.load(open(path, encoding='utf8'))
    change(data)
    out(path, data)


# nome: (legenda em português, em inglês)
SOUNDS = {
    'entity.waker.snore': ('Despertador ronca', 'Waker snores'), 'entity.waker.wake': ('Despertador acorda', 'Waker wakes up'), 'entity.waker.pulse': ('O compasso bate', 'The beat ticks'),
    'entity.waker.raise': ('Martelo sobe', 'Hammer rises'), 'entity.waker.hammer': ('Martelo bate no chão', 'Hammer hits the ground'), 'entity.waker.coil': ('Mola se encolhe', 'Spring coils'),
    'entity.waker.jump': ('Despertador salta', 'Waker leaps'), 'entity.waker.land': ('Despertador cai', 'Waker lands'), 'entity.waker.cuckoo': ('Cuco dispara', 'Cuckoo darts out'),
    'entity.waker.hands': ('Ponteiros descem ao chão', 'Clock hands drop to the floor'), 'entity.waker.gears': ('Engrenagens se soltam', 'Gears roll out'), 'entity.waker.clank': ('Engrenagem quica', 'Gear bounces'),
    'entity.waker.hour': ('Uma hora acende', 'An hour lights up'), 'entity.waker.strike': ('Uma hora bate', 'An hour strikes'), 'entity.waker.crank': ('Despertador se dá corda', 'Waker winds itself up'),
    'entity.waker.yawn': ('Despertador boceja', 'Waker yawns'), 'entity.waker.ring': ('Os sinos tocam: acerte os dois', 'The bells ring: hit both'), 'entity.waker.alarm': ('O Toque dispara', 'The alarm goes off'),
    'entity.waker.mute': ('Um sino se cala', 'A bell falls silent'), 'entity.waker.stun': ('Despertador fica tonto', 'Waker is dazed'), 'entity.waker.beat': ('Golpe no compasso', 'Hit on the beat'), 'entity.waker.hurt': ('Despertador se fere', 'Waker hurts'),
    'item.winding_key.use': ('Corda é dada', 'Key winds'), 'block.alarm_clock.ring': ('Despertador de Mesa toca', 'Alarm clock rings'), 'block.dawn_chest.open': ('Baú da Alvorada se abre', 'Dawn chest opens')}
TEXTS = {
    'block.somnium_insomnia_plane.dawn_bricks': ('Tijolos da Alvorada', 'Dawn Bricks'), 'block.somnium_insomnia_plane.dawn_brick_stairs': ('Escada de Tijolos da Alvorada', 'Dawn Brick Stairs'), 'block.somnium_insomnia_plane.dawn_brick_slab': ('Laje de Tijolos da Alvorada', 'Dawn Brick Slab'),
    'block.somnium_insomnia_plane.dawn_brick_wall': ('Muro de Tijolos da Alvorada', 'Dawn Brick Wall'), 'block.somnium_insomnia_plane.chiseled_dawn_bricks': ('Tijolos da Alvorada Talhados', 'Chiseled Dawn Bricks'), 'block.somnium_insomnia_plane.dawn_pillar': ('Pilar da Alvorada', 'Dawn Pillar'),
    'block.somnium_insomnia_plane.dawn_glass': ('Vidro da Alvorada', 'Dawn Glass'), 'block.somnium_insomnia_plane.enamel_block': ('Bloco de Esmalte', 'Enamel Block'), 'block.somnium_insomnia_plane.clock_face': ('Mostrador', 'Clock Face'),
    'block.somnium_insomnia_plane.brass_block': ('Bloco de Latão', 'Brass Block'), 'block.somnium_insomnia_plane.brass_grate': ('Grade de Latão', 'Brass Grate'), 'block.somnium_insomnia_plane.brass_trim': ('Moldura de Latão', 'Brass Trim'), 'block.somnium_insomnia_plane.brass_lamp': ('Luminária de Latão', 'Brass Lamp'),
    'block.somnium_insomnia_plane.alarm_clock': ('Despertador de Mesa', 'Alarm Clock'), 'block.somnium_insomnia_plane.alarm_clock.desc.1': ('Marca a hora da Superfície, mesmo no Plano', 'Tells Overworld time, even in the Plane'), 'block.somnium_insomnia_plane.alarm_clock.desc.2': ('Toca com redstone ou com um toque', 'Rings with redstone or a touch'),
    'block.somnium_insomnia_plane.waker_plush': ('Pelúcia do Despertador', 'Waker Plush'), 'block.somnium_insomnia_plane.dawn_chest': ('Baú da Alvorada', 'Dawn Chest'), 'entity.somnium_insomnia_plane.tower_gear': ('Engrenagem da Torre', 'Tower Gear'),
    'item.somnium_insomnia_plane.winding_key': ('Corda do Despertador', 'Winding Key'), 'item.somnium_insomnia_plane.winding_key.desc.1': ('Zera a recarga da Ampulheta, do Pêndulo,', 'Resets the cooldown of the Hourglass, Pendulum,'), 'item.somnium_insomnia_plane.winding_key.desc.2': ('do Sino de Mão, das Asas e do Relógio Astral', 'Hand Bell, Wings and Astral Clock'),
    'effect.somnium_insomnia_plane.waking': ('Despertando', 'Waking'), 'somnium_insomnia_plane.winding_key.nothing': ('Nada para dar corda', 'Nothing to wind'), 'somnium_insomnia_plane.waker.nothing': ('Não há nada seu aqui', 'Nothing here is yours'),
    'somnium_insomnia_plane.waker.reward': ('O baú do mirante se abriu. A sua parte está lá.', 'The chest on the lookout has opened. Your share is inside.')}


def sounds():
    folder = ASSETS + 'sounds/'
    def change(data):
        for name in SOUNDS:
            path = name.replace('.', '/')
            kind, last = os.path.split(path)
            files = sorted(f[:-4] for f in os.listdir(folder + kind) if re.fullmatch(last + r'\d?\.ogg', f))
            assert files, name
            data[name] = {'subtitle': 'subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1], 'sounds': [f'somnium_insomnia_plane:{kind}/{f}' for f in files]}
        for name in ('waker', 'dawn_tower'): data['music.' + name] = {'sounds': [{'name': 'somnium_insomnia_plane:music/' + name, 'stream': True}]}
    edit(ASSETS + 'sounds.json', change)


def texts():
    for i, file in enumerate(('pt_br', 'en_us')):
        def change(data):
            for key, value in TEXTS.items(): data[key] = value[i]
            for name, value in SOUNDS.items(): data['subtitles.somnium_insomnia_plane.' + name.split('.', 1)[1]] = value[i]
        edit(ASSETS + f'lang/{file}.json', change)


def loot():
    entry = lambda name, low=1, high=1: {'type': 'minecraft:item', 'name': name, **({'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]} if high > 1 else {})}
    pool = lambda item, chance=1.0: {**({'condition': {'type': 'minecraft:random_chance', 'chance': chance}} if chance < 1 else {}), 'rolls': 1, 'entries': [item]}
    book = {'type': 'minecraft:item', 'name': 'minecraft:book', 'modifier': [{'type': 'minecraft:set_enchantments', 'enchantments': {'somnium_insomnia_plane:cloud_step': 2}}]}
    for name, key, plush, clock in (('first', 1, 1, 1), ('again', .25, .25, .1)):
        out(DATA + f'somnium_insomnia_plane/loot_table/gameplay/waker_{name}.json', {'type': 'minecraft:empty', 'pools': [pool(entry('somnium_insomnia_plane:winding_key'), key), pool(entry('somnium_insomnia_plane:waker_plush'), plush), pool(entry('somnium_insomnia_plane:alarm_clock'), clock),
            pool(entry('somnium_insomnia_plane:lunarite_ingot', 4, 8)), pool(entry('somnium_insomnia_plane:spectral_gear', 1, 3)), pool(book, .4)]})
    chest = lambda name, *pools: out(DATA + f'somnium_insomnia_plane/loot_table/chests/{name}.json', {'type': 'minecraft:chest', 'pools': list(pools), 'random_sequence': 'somnium_insomnia_plane:chests/' + name})
    chest('dawn_tower_common', pool(entry('somnium_insomnia_plane:brass_block', 2, 5)), pool(entry('somnium_insomnia_plane:spectral_lavender', 2, 6)), pool(entry('minecraft:honey_bottle', 1, 2)), pool(entry('minecraft:bread', 2, 4)), pool(entry('minecraft:clock'), .5), pool(entry('somnium_insomnia_plane:lunarite_ingot', 1, 2), .6))
    chest('dawn_tower_rare', pool(entry('somnium_insomnia_plane:lunarite_ingot', 2, 5)), pool(entry('somnium_insomnia_plane:spectral_gear', 1, 2)), pool(entry('somnium_insomnia_plane:brass_lamp', 2, 4)), pool(entry('somnium_insomnia_plane:stellar_membrane', 1, 2), .5), pool({**book, 'modifier': [{'type': 'minecraft:set_enchantments', 'enchantments': {'somnium_insomnia_plane:cloud_step': 1}}]}, .35))
    locked = json.load(open(DATA + 'somnium_insomnia_plane/loot_table/chests/locked_room.json', encoding='utf8'))
    guide = json.loads(json.dumps(next(p for p in locked['pools'] if p['entries'][0]['name'] == 'minecraft:filled_map')).replace('wardrobe_manor', 'dawn_tower').replace('on_manor_maps', 'on_dawn_maps'))
    def change(data): data['pools'] = [p for p in data['pools'] if p['entries'][0]['name'] != 'minecraft:filled_map'] + [guide]
    edit(DATA + 'somnium_insomnia_plane/loot_table/chests/lavender_maze.json', change)
    out(DATA + 'somnium_insomnia_plane/tags/worldgen/structure/on_dawn_maps.json', {'values': ['somnium_insomnia_plane:dawn_tower']})
    out(DATA + 'somnium_insomnia_plane/tags/item/windable.json', {'values': ['somnium_insomnia_plane:' + n for n in ('dream_hourglass', 'return_pendulum', 'spectral_hand_bell', 'twilight_wings', 'astral_clock')]})


def blocks(folder):
    turns = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    turned = lambda model, y: {'model': 'somnium_insomnia_plane:block/' + model, **({'y': y} if y else {})}
    for name in ('alarm_clock', 'waker_plush', 'dawn_chest', 'dawn_chest_open'):
        model = json.load(open(f'{folder}/{name}.json', encoding='utf8'))
        project = json.load(open(f'docs/modelos/{name}.bbmodel', encoding='utf8'))
        Image.open(io.BytesIO(base64.b64decode(project['textures'][0]['source'].split(',')[1]))).convert('RGBA').save(TEX + f'block/{name}.png')
        key = next(k for k in model['textures'] if k != 'particle')
        text = json.dumps({'parent': 'minecraft:block/block', 'ambientocclusion': False, 'texture_size': model.get('texture_size', [16, 16]), 'textures': {key: 'somnium_insomnia_plane:block/' + name, 'particle': 'somnium_insomnia_plane:block/' + name}, 'elements': [{k: e[k] for k in ('from', 'to', 'rotation', 'faces') if k in e} for e in model['elements']]}, separators=(',', ':'))
        with open(ASSETS + f'models/block/{name}.json', 'w', encoding='utf8', newline='\n') as f: f.write(text + '\n')
    out(ASSETS + 'blockstates/waker_plush.json', {'variants': {f'facing={s}': turned('waker_plush', y) for s, y in turns.items()}})
    out(ASSETS + 'blockstates/alarm_clock.json', {'variants': {f'facing={s}': turned('alarm_clock', y) for s, y in turns.items()}})
    out(ASSETS + 'blockstates/dawn_chest.json', {'variants': {f'facing={s},open={o}': turned('dawn_chest' + ('_open' if o == 'true' else ''), y) for s, y in turns.items() for o in ('false', 'true')}})
    for name in ('alarm_clock', 'waker_plush'): out(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:block/' + name}}); drop(name)
    out(ASSETS + 'items/winding_key.json', {'model': {'type': 'minecraft:model', 'model': 'somnium_insomnia_plane:item/winding_key'}})
    out(ASSETS + 'models/item/winding_key.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'somnium_insomnia_plane:item/winding_key'}})


def key():
    return pixels(['..kkk...........', '.kylbk..........', 'kylkbbk.........', 'klk.kbk..kkk....', 'kbbkbbk.kylbk...', '.kbbbbkkylkbbk..', '..kkkbyblk.kbk..', '....kbbybbkbbk..', '...kylbrbbbbk...', '..kylkkbyykkk...', '..kbk..kbbyk....', '..kbbk..kbbyk...', '...kkk...kbbykk.', '..........kbbybk', '...........kbbbk', '............kkk.'],
        {'k': METAL[0], 'b': METAL[2], 'y': METAL[4], 'l': METAL[3], 'r': (206, 100, 124)})


def eye(step):
    """O olho da tela: fechado, uma fresta, meio aberto."""
    im = Image.new('RGBA', (32, 16))
    top = (0, 2.2, 4.6)[step]
    for x in range(32):
        curve = 1 - ((x - 15.5) / 14) ** 2
        if curve <= 0: continue
        up, down = 9 - top * curve, 9 + 2.6 * curve + top * .35 * curve
        for y in range(16):
            if up <= y <= down and step:
                d = math.hypot(x - 15.5, (y - 9) * 1.1)
                im.putpixel((x, y), rgba((255, 246, 224) if d > 4.3 else METAL[4] if d > 3 else METAL[2] if d > 1.6 else INK))
        for edge in (round(up), round(down)): 
            if 0 <= edge < 16: im.putpixel((x, edge), rgba(INK))
        if not step:
            for y in range(math.ceil(up), round(down)): im.putpixel((x, y), rgba((236, 186, 176)))
        if x % 5 == 3 and curve > .2: im.putpixel((x, min(15, round(down) + 1 if not step else max(0, round(up) - 1))), rgba(INK)); im.putpixel((x, min(15, round(down) + 2 if not step else max(0, round(up) - 2))), rgba(INK))
    return im


def screens():
    os.makedirs(TEX + 'gui', exist_ok=True)
    for i in range(3): eye(i).save(TEX + f'gui/waker_eye_{i}.png')
    glow = Image.new('RGBA', (256, 256))
    for y in range(256):
        for x in range(256):
            far = max(abs(x - 127.5) / 127.5, abs(y - 127.5) / 127.5) * .55 + math.hypot((x - 127.5) / 127.5, (y - 127.5) / 127.5) / math.sqrt(2) * .45
            a, t = max(0, (far - .52) / .4) ** 1.4, y / 255
            glow.putpixel((x, y), (round(255 - 20 * t), round(166 - 70 * t), round(48 + 60 * t), round(250 * min(1, a))))
    glow.save(TEX + 'gui/waker_dawn.png')
    icon = Image.new('RGBA', (18, 18)); small = eye(1).resize((18, 9), Image.NEAREST); icon.paste(small, (0, 4)); icon.save(TEX + 'mob_effect/waking.png')
    save(key(), 'item/winding_key')


def face():
    """A textura do chefe vem do projeto; a furiosa é ela com o esmalte corado e o olho em brasa."""
    project = json.load(open('docs/modelos/waker.bbmodel', encoding='utf8'))
    calm = Image.open(io.BytesIO(base64.b64decode(project['textures'][0]['source'].split(',')[1]))).convert('RGBA')
    calm.save(TEX + 'entity/waker.png')
    glow, furious = Image.open(TEX + 'entity/waker_glowmask.png').convert('RGBA'), calm.copy()
    ember = Image.new('RGBA', calm.size)
    for y in range(calm.height):
        for x in range(calm.width):
            r, g, b, a = calm.getpixel((x, y))
            if glow.getpixel((x, y))[3]: furious.putpixel((x, y), (min(255, r + 10), g * 45 // 100, b * 60 // 100, a)); ember.putpixel((x, y), (min(255, r + 10), g * 45 // 100, b * 60 // 100, 255))
            elif a and r > 200 and g > 190 and b > 165 and r - b < 60: furious.putpixel((x, y), (r, g * 84 // 100, b * 80 // 100, a))
    furious.save(TEX + 'entity/waker_furious.png'); ember.save(TEX + 'entity/waker_furious_glowmask.png')


if __name__ == '__main__':
    sounds(); texts(); loot(); blocks(sys.argv[1]); screens(); face()
