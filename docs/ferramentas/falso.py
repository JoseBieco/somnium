"""Gera a Clareira falsa: texturas, modelos, estados, textos e os dois modelos .nbt. Rodar da raiz do projeto: python docs/ferramentas/falso.py
Nos .nbt, x e z contam do arco, com o sul do lado de quem chega, e y do gramado. Os objetos, as portas e a tampa da escada quem põe é o FalseHeartBlockEntity."""
import base64
import io
import json
import math
import os
import random

from PIL import Image, ImageOps

from estruturas import Byte, Model

ASSETS = 'common/src/main/resources/assets/somnium_insomnia_plane/'
TEX, MODELS, STATES = ASSETS + 'textures/block/', ASSETS + 'models/block/', ASSETS + 'blockstates/'
TURN = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
FLOOR, STEP = -14, 10  # os mesmos do FalseHeartBlockEntity


def dump(path, data):
    with open(path, 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(data, ensure_ascii=False, indent=2) + '\n')


# ---------- texturas ----------
def animated(name, frames, time):
    w, h = frames[0].size
    out = Image.new('RGBA', (w, h * len(frames)))
    for i, frame in enumerate(frames): out.paste(frame, (0, i * h))
    out.save(TEX + name + '.png')
    dump(TEX + name + '.png.mcmeta', {'animation': {'frametime': time}})


def arch():
    """As runas em espelho, e o redemoinho em espelho e de trás para a frente."""
    for i in range(4):
        for kind in ('awakening_frame', 'awakening_rune'): ImageOps.mirror(Image.open(TEX + f'{kind}_{i}.png')).save(TEX + f'false_{kind}_{i}.png')
        with open(MODELS + f'awakening_frame_{i}.json', encoding='utf8') as f: model = json.load(f)
        model['textures'].update(side=f'somnium_insomnia_plane:block/false_awakening_frame_{i}', rune=f'somnium_insomnia_plane:block/false_awakening_rune_{i}')
        dump(MODELS + f'false_awakening_frame_{i}.json', model)
    film = Image.open(TEX + 'awakening_portal.png').convert('RGBA')
    w = film.width
    frames = [ImageOps.mirror(film.crop((0, y, w, y + w))) for y in range(0, film.height, w)][::-1]
    out = Image.new('RGBA', film.size)
    for i, frame in enumerate(frames): out.paste(frame, (0, i * w))
    out.save(TEX + 'false_awakening_portal.png')
    with open(TEX + 'awakening_portal.png.mcmeta', encoding='utf8') as f: dump(TEX + 'false_awakening_portal.png.mcmeta', json.load(f))
    with open(MODELS + 'awakening_portal.json', encoding='utf8') as f: model = json.load(f)
    model['textures'] = {k: 'somnium_insomnia_plane:block/false_awakening_portal' for k in model['textures']}
    dump(MODELS + 'false_awakening_portal.json', model)
    dump(STATES + 'false_awakening_frame.json', {'variants': {'': [{'model': f'somnium_insomnia_plane:block/false_awakening_frame_{i}'} for i in range(4)]}})
    for name in ('awakening_portal', 'false_awakening_portal'): dump(STATES + name + '.json', {'variants': {'axis=x': {'model': 'somnium_insomnia_plane:block/' + name}, 'axis=z': {'model': 'somnium_insomnia_plane:block/' + name, 'y': 90}}})


GOLD, GOLD_D, WHITE, INK = (222, 178, 66, 255), (168, 122, 40, 255), (240, 236, 224, 255), (52, 44, 48, 255)


def clock():
    """O ponteiro fino dá a volta em 12 passos; no errado, os mesmos passos ao contrário."""
    frames = []
    for step in range(12):
        im = Image.new('RGBA', (16, 16)); px = im.load()
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if d < 6.6: px[x, y] = WHITE
                if 5.3 < d < 6.6: px[x, y] = GOLD if x + y < 15 else GOLD_D
        for x, y in ((7, 3), (8, 3), (7, 12), (8, 12), (3, 7), (3, 8), (12, 7), (12, 8)): px[x, y] = (150, 140, 134, 255)
        for x, y in ((7, 7), (7, 6), (7, 5), (8, 8), (9, 8)): px[x, y] = INK
        a = step * math.pi / 6
        for r in (1.6, 2.6, 3.6, 4.4): px[round(7.5 + r * math.sin(a)), round(7.5 - r * math.cos(a))] = (196, 52, 44, 255)
        frames.append(im)
    animated('false_clock', frames, 10)
    animated('false_clock_wrong', frames[::-1], 4)


def portrait():
    """Olhos baixos, de quem posa. No errado, arregalados e virados para um dos lados."""
    def face(look):
        im = Image.new('RGBA', (16, 16), (84, 58, 38, 255)); px = im.load(); r = random.Random(4)
        for x in range(2, 14):
            for y in range(1, 15):
                k = r.randrange(-6, 7); px[x, y] = (92 + k, 116 + k, 98 + k, 255)
        for x in range(1, 15): px[x, 0] = (112, 80, 52, 255)
        for x in range(3, 13):
            for y in range(12, 15): px[x, y] = (62, 78, 140, 255) if y > 12 or 4 <= x <= 11 else px[x, y]
        for x in range(4, 12):
            for y in range(3, 12): px[x, y] = (206, 160, 128, 255) if y > 4 else (70, 48, 36, 255)
        for y in (5, 6): px[4, y] = px[11, y] = (70, 48, 36, 255)
        for x in range(6, 10): px[x, 10] = (152, 96, 80, 255)
        for x in (7, 8): px[x, 8] = (184, 138, 108, 255)
        for left in (5, 9):
            if look is None: px[left, 7] = px[left + 1, 7] = (112, 78, 62, 255)
            else:
                for x in (left, left + 1):
                    for y in (6, 7): px[x, y] = (250, 250, 246, 255)
                if look == 1: px[left, 7] = px[left + 1, 7] = (30, 24, 30, 255)
                else: px[left + (look == 2), 7] = px[left + (look == 2), 6] = (30, 24, 30, 255)
        return im
    face(None).save(TEX + 'false_portrait.png')
    for i in range(3): face(i).save(TEX + f'false_portrait_wrong_{i}.png')


def shadow():
    im = Image.new('RGBA', (16, 32)); px = im.load(); r = random.Random(9)
    def part(x0, y0, x1, y1):
        for x in range(x0, x1):
            for y in range(y0, y1): k = r.randrange(0, 7); px[x, y] = (30 + k, 24 + k, 34 + k, 255)
    part(5, 3, 11, 9); part(4, 9, 12, 20); part(2, 9, 4, 20); part(12, 9, 14, 20); part(4, 20, 7, 32); part(9, 20, 12, 32); part(7, 20, 9, 22)
    im.crop((0, 16, 16, 32)).save(TEX + 'false_shadow_0.png'); im.crop((0, 0, 16, 16)).save(TEX + 'false_shadow_1.png')


HOURS = (((140, 196, 250), (190, 224, 252), (112, 168, 78), (255, 240, 150)), ((226, 150, 96), (250, 206, 140), (104, 112, 62), (255, 214, 120)), ((22, 26, 58), (40, 48, 92), (28, 44, 44), (232, 236, 246)))


def window():
    """Uma paisagem de 32 pontos em quatro blocos. No errado, a metade da direita chove."""
    for hour, (sky, low, hill, sun) in enumerate(HOURS):
        def scene(rain):
            im = Image.new('RGBA', (32, 32)); px = im.load(); r = random.Random(7)
            wet = [(r.randrange(17, 30), r.randrange(28)) for _ in range(22)]
            for x in range(32):
                for y in range(32):
                    t = y / 31; c = tuple(round(a + (b - a) * t) for a, b in zip(sky, low))
                    if y > 22 + 2.4 * math.sin(x / 5): c = hill if (x * 7 + y * 3) % 5 else tuple(v - 10 for v in hill)
                    if 5 <= x <= 9 and 5 <= y <= 9: c = sun
                    if hour == 2 and (x * 13 + y * 29) % 97 == 0 and y < 20: c = (220, 224, 240)
                    if rain is not None and x > 15: g = round(sum(c) / 3 * .45 + 30); c = (g - 6, g, g + 14)
                    px[x, y] = (*c, 255)
            if rain is not None:
                for x, y in wet:
                    for k in range(3): px[x, 2 + (y + k + rain * 7) % 28] = (178, 200, 226, 255)
            frame, dark = (236, 232, 222, 255), (196, 190, 178, 255)
            for i in range(32):
                for k in (0, 1, 15, 16, 30, 31):
                    px[k, i] = frame if k in (0, 15, 30) else dark; px[i, k] = frame if k in (0, 15, 30) else dark
            return im
        right, wrong = scene(None), [scene(f) for f in range(4)]
        for part in range(4):
            box = (part % 2 * 16, part // 2 * 16, part % 2 * 16 + 16, part // 2 * 16 + 16)
            right.crop(box).save(TEX + f'false_window_{hour}_{part}.png')
            if part % 2: animated(f'false_window_{hour}_{part}_wrong', [f.crop(box) for f in wrong], 3)


def flame_cup():
    frames = []
    for f in range(4):
        im = Image.new('RGBA', (16, 16)); px = im.load(); sway = (0, 1, 0, -1)[f]
        for y, x0, x1 in ((15, 7, 9), (14, 6, 10), (13, 6, 10), (12, 6, 10), (11, 7, 9), (10, 7, 9)):
            for x in range(x0, x1): px[x + (sway if y < 13 else 0), y] = (255, 236, 150, 255) if 7 <= x <= 8 and y > 11 else (255, 172, 56, 255)
        frames.append(im)
    animated('false_flame', frames, 4)
    steam, drops = [], []
    for f in range(8):
        a, b = Image.new('RGBA', (16, 16)), Image.new('RGBA', (16, 16)); p, q = a.load(), b.load()
        for y in range(16):
            if (y + f * 2) % 16 < 9: p[7 + round(1.3 * math.sin((y + f * 2) / 2.4)), y] = (236, 238, 246, 255)
        for x, y0 in ((6, 3), (9, 9), (7, 14)):
            for k in range(3): q[x, (y0 + k - f * 2) % 16] = (92, 54, 34, 255); q[x + 1, (y0 + k - f * 2) % 16] = (120, 74, 48, 255)
        steam.append(a); drops.append(b)
    animated('false_steam', steam, 3); animated('false_drops', drops, 2)


# ---------- modelos ----------
def box(a, b, tex, faces='north south east west up down', **extra): return {'from': a, 'to': b, 'faces': {f: {'texture': tex} for f in faces.split()}, **extra}


def model(name, textures, elements): dump(MODELS + name + '.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': {k: v if ':' in v else 'somnium_insomnia_plane:block/' + v for k, v in textures.items()}, 'elements': elements})


def brought(source, name=None, **drawn):
    """Um modelo feito no Blockbench. A folha dele vira textura; o que se mexe (@face, @fire...) mora em arquivo próprio."""
    with open(f'docs/modelos/{source}.bbmodel', encoding='utf8') as f: project = json.load(f)
    sheets = project['textures']
    Image.open(io.BytesIO(base64.b64decode(sheets[0]['source'].split(',')[1]))).convert('RGBA').save(TEX + source + '_body.png')
    elements = []
    for e in project['elements']:
        faces = {}
        for side, face in e['faces'].items():
            if face['texture'] is None: continue
            sheet = sheets[face['texture']]['name']
            faces[side] = {'uv': face['uv'] if sheet[0] == '@' else [v / 4 for v in face['uv']], 'texture': '#' + (sheet[1:] if sheet[0] == '@' else 'body')}
        turn = (e.get('rotation') or [0, 0, 0])[1]
        elements.append({'from': e['from'], 'to': e['to'], **({'rotation': {'origin': e['origin'], 'axis': 'y', 'angle': turn}} if turn else {}), **({'shade': False} if not e.get('shade', True) else {}), **({'light_emission': e['light_emission']} if e.get('light_emission') else {}), 'faces': faces})
    model(name or source, {'particle': source + '_body', 'body': source + '_body', **drawn}, elements)


def variants(name, pick):
    """pick(errado, fase, parte) diz o modelo; só entra no arquivo o que muda o desenho."""
    out = {}
    for side, turn in TURN.items():
        for wrong in (False, True):
            for phase in range(4):
                for part in range(4): out[f'facing={side},part={part},phase={phase},wrong={str(wrong).lower()}'] = {'model': pick(wrong, phase, part), **({'y': turn} if turn else {})}
    dump(STATES + name + '.json', {'variants': out})


def models():
    for wrong in ('', '_wrong'):
        brought('false_clock', 'false_clock' + wrong, face='false_clock' + wrong)
        brought('false_plant' + wrong)
        brought('false_candle' + wrong, fire='false_flame')
        brought('false_coffee' + wrong, air='false_drops' if wrong else 'false_steam')
    for name in ('false_portrait', *(f'false_portrait_wrong_{i}' for i in range(3))): brought('false_portrait', name, face=name)
    for name in ('clock', 'plant', 'candle', 'coffee'): variants('false_' + name, lambda w, f, p, name=name: f'somnium_insomnia_plane:block/false_{name}' + '_wrong' * w)
    variants('false_portrait', lambda w, f, p: f'somnium_insomnia_plane:block/false_portrait_wrong_{min(f, 2)}' if w else 'somnium_insomnia_plane:block/false_portrait')
    dump(MODELS + 'false_nothing.json', {'textures': {'particle': 'minecraft:block/oak_planks'}})
    for i in range(2): model(f'false_shadow_{i}', {'particle': f'false_shadow_{i}', 'all': f'false_shadow_{i}'}, [{'from': [0, 0, 15.9], 'to': [16, 16, 15.9], 'shade': False, 'faces': {'north': {'uv': [0, 0, 16, 16], 'texture': '#all'}}}])
    variants('false_shadow', lambda w, f, p: f'somnium_insomnia_plane:block/false_shadow_{p % 2}' if w else 'somnium_insomnia_plane:block/false_nothing')
    for hour in range(3):
        for part in range(4):
            for tail in ('', '_wrong') if part % 2 else ('',): brought(f'false_window_frame_{part}', f'false_window_{hour}_{part}{tail}', view=f'false_window_{hour}_{part}{tail}')
    variants('false_window', lambda w, f, p: f'somnium_insomnia_plane:block/false_window_{min(f, 2)}_{p}' + ('_wrong' if w and p % 2 else ''))
    variants('false_plush', lambda w, f, p: 'somnium_insomnia_plane:block/mist_ram_plush')
    # A cama é a do jogo; o que respira é um volume por cima da coberta.
    for part in range(2):
        for phase in range(4): brought(f'false_bulge_{part}_{phase}')
    parts = []
    for side, turn in TURN.items():
        for part, half in enumerate(('foot', 'head')):
            y = {'y': turn} if turn else {}
            parts.append({'when': {'facing': side, 'part': str(part)}, 'apply': {'model': f'minecraft:block/red_bed_{half}', **y}})
            for phase in range(4): parts.append({'when': {'facing': side, 'part': str(part), 'wrong': 'true', 'phase': str(phase)}, 'apply': {'model': f'somnium_insomnia_plane:block/false_bulge_{part}_{phase}', **y}})
    dump(STATES + 'false_bed.json', {'multipart': parts})
    with open(STATES + 'dream_door.json', encoding='utf8') as f: dump(STATES + 'false_door.json', json.loads(f.read().replace('somnium_insomnia_plane:block/dream_door', 'minecraft:block/oak_door')))
    dump(STATES + 'false_heart.json', {'variants': {'': {'model': 'somnium_insomnia_plane:block/dream_stone'}}})


# ---------- textos ----------
WORDS = {
    'block.somnium_insomnia_plane.false_awakening_frame': ('Arco do Despertar', 'Awakening Arch'),
    'block.somnium_insomnia_plane.false_awakening_portal': ('Portal do Despertar', 'Awakening Portal'),
    'block.somnium_insomnia_plane.false_heart': ('Pedra do Sonho', 'Dream Stone'),
    'block.somnium_insomnia_plane.false_door': ('Porta de Carvalho', 'Oak Door'),
    'block.somnium_insomnia_plane.false_clock': ('Relógio', 'Clock'),
    'block.somnium_insomnia_plane.false_portrait': ('Retrato', 'Portrait'),
    'block.somnium_insomnia_plane.false_shadow': ('Sombra', 'Shadow'),
    'block.somnium_insomnia_plane.false_plant': ('Vaso de Flor', 'Flower Pot'),
    'block.somnium_insomnia_plane.false_window': ('Janela', 'Window'),
    'block.somnium_insomnia_plane.false_candle': ('Vela', 'Candle'),
    'block.somnium_insomnia_plane.false_plush': ('Pelúcia', 'Plush'),
    'block.somnium_insomnia_plane.false_coffee': ('Café', 'Coffee'),
    'block.somnium_insomnia_plane.false_bed': ('Cama', 'Bed'),
    'effect.somnium_insomnia_plane.hush': ('Silêncio', 'Hush'),
    'block.somnium_insomnia_plane.false_chest': ('Baú da Alvorada', 'Dawn Chest'),
    'somnium_insomnia_plane.false_awakening.empty': ('Não há mais nada aqui para você.', 'There is nothing more here for you.'),
    'subtitles.somnium_insomnia_plane.false_awakening.wake': ('Alguém acorda', 'Someone wakes'),
    'subtitles.somnium_insomnia_plane.false_awakening.fix': ('Algo volta ao lugar', 'Something falls into place'),
    'subtitles.somnium_insomnia_plane.false_awakening.miss': ('Luzes piscam', 'Lights flicker'),
    'subtitles.somnium_insomnia_plane.false_awakening.open': ('Porta range', 'Door creaks'),
    'subtitles.somnium_insomnia_plane.false_awakening.locked': ('Porta trancada', 'Door rattles'),
    'subtitles.somnium_insomnia_plane.false_awakening.tick': ('Relógio anda', 'Clock ticks'),
    'somnium_insomnia_plane.false_awakening.locked': ('A porta não abre. Alguma coisa neste quarto está errada.', 'The door will not open. Something in this room is wrong.'),
    'somnium_insomnia_plane.false_awakening.lie_down': ('Deitar de novo? Toque outra vez.', 'Lie back down? Touch again.'),
}


def words():
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = ASSETS + f'lang/{lang}.json'
        with open(path, encoding='utf8') as f: data = json.load(f)
        data.update({k: v[i] for k, v in WORDS.items()})
        dump(path, data)


def sounds():
    path = ASSETS + 'sounds.json'
    with open(path, encoding='utf8') as f: data = json.load(f)
    for name in ('wake', 'fix', 'miss', 'open', 'locked', 'tick'):
        files = ['tick1', 'tick2'] if name == 'tick' else [name]
        data['block.false_awakening.' + name] = {'subtitle': 'subtitles.somnium_insomnia_plane.false_awakening.' + name, 'sounds': ['somnium_insomnia_plane:block/false_awakening/' + n for n in files]}
    dump(path, data)


def prize():
    def pool(name, *modifier, **more): return {**more, 'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': name, 'modifier': list(modifier)}]}
    span = lambda a, b: {'type': 'minecraft:uniform', 'min': a, 'max': b}
    dump('common/src/main/resources/data/somnium_insomnia_plane/loot_table/gameplay/false_clearing.json', {'type': 'minecraft:empty', 'pools': [
        pool('somnium_insomnia_plane:wakefulness_crystal', {'type': 'minecraft:set_count', 'count': span(2, 4)}),
        pool('minecraft:book', {'type': 'minecraft:set_enchantments', 'enchantments': {'somnium_insomnia_plane:awakening': span(2, 3)}}, condition={'type': 'minecraft:random_chance', 'chance': 0.5}),
        pool('somnium_insomnia_plane:loose_page', {'type': 'minecraft:set_components', 'components': {'somnium_insomnia_plane:loose_page': 9}})], 'random_sequence': 'somnium_insomnia_plane:gameplay/false_clearing'})
    with open(STATES + 'dawn_chest.json', encoding='utf8') as f: dump(STATES + 'false_chest.json', json.load(f))


# ---------- estruturas ----------
class Place(Model):
    def __init__(self, half_x, y0, y1, half_z):
        super().__init__(half_x * 2 + 1, y1 - y0 + 1, half_z * 2 + 1)
        self.origin = (half_x, -y0, half_z)

    def put(self, x, y, z, block, nbt=None): self.set(x + self.origin[0], y + self.origin[1], z + self.origin[2], block, nbt)

    def box(self, x0, y0, z0, x1, y1, z1, block):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): self.put(x, y, z, block(x, y, z) if callable(block) else block)


def tree():
    """Uma só, posta quatro vezes: na Clareira verdadeira não há duas iguais."""
    logs, leaves = set(), {}
    last = (0, 1, 0)
    for up in range(11):
        t = up / 10; at = (round(2.2 * math.sin(1.5 * math.pi * t)) if up > 1 else 0, up + 1, round(.9 * math.sin(math.tau * t)) if up > 1 else 0)
        n = max(abs(a - b) for a, b in zip(at, last)) or 1
        for i in range(n + 1): logs.add(tuple(round(a + (b - a) * i / n) for a, b in zip(last, at)))
        last = at
    def puff(cx, cy, cz, r, h):
        for x in range(-5, 6):
            for y in range(-1, 5):
                for z in range(-5, 6):
                    if (x * x + z * z) / (r * r) + (y * y) / (h * h) <= 1: leaves[cx + x, cy + y, cz + z] = 1
    x, y, z = last
    puff(x, y, z, 4.3, 2)
    for a, r in ((.4, 2.2), (2.5, 2.6), (4.6, 3)): puff(x + round(2.2 * math.cos(a)), y + 1, z + round(2.2 * math.sin(a)), r, r * .8)
    for i in range(1, 4): logs.add((-i, 7 + i // 2, -1))
    puff(-3, 8, -1, 2.6, 1.5)
    strands = [(x + 3, y - 2, z), (x - 1, y - 2, z + 3), (x + 1, y - 2, z - 3), (-4, 6, -1), (-3, 6, 1)]
    return logs, set(leaves) - logs, strands


def lawn():
    m = Place(24, -1, 20, 24)
    m.put(0, -1, 0, 'false_heart[facing=south]')
    m.put(0, 0, 0, 'dream_grass_block')
    for x in range(-2, 3):
        for y in range(1, 5): m.put(x, y, 0, 'false_awakening_frame' if abs(x) == 2 or y == 4 else 'false_awakening_portal')
    logs, leaves, strands = tree()
    for cx in (-14, 14):
        for cz in (-14, 14):
            for x, y, z in leaves: m.put(cx + x, y, cz + z, 'dream_leaves[distance=1,persistent=true,waterlogged=false]')
            for x, y, z in logs: m.put(cx + x, y, cz + z, 'dream_log[axis=y]')
            for x, y, z in strands:
                if m.get(cx + x + 24, y + 2, cz + z + 24) and not m.get(cx + x + 24, y + 1, cz + z + 24): m.put(cx + x, y, cz + z, 'light_strand')
    m.entities.append(((24 + 7.5, 2.0, 24 + 4.5), {'id': 'somnium_insomnia_plane:mist_ram', 'PersistenceRequired': Byte(1), 'NoAI': Byte(1), 'Silent': Byte(1), 'Rotation': [__import__('estruturas').Single(140.0), __import__('estruturas').Single(0.0)]}))
    m.save('false_clearing/lawn')


def rooms():
    m = Place(9, FLOOR - 1, -1, 21)
    m.box(-6, FLOOR - 1, -21, 6, FLOOR + 6, 16, 'dream_stone')
    planks, cobble, log = 'mc:oak_planks', 'mc:cobblestone', 'mc:oak_log[axis=y]'
    for room in range(3):
        cz = STEP - STEP * room
        def put(x, y, z, block, nbt=None): m.put(x, FLOOR + y, cz + z, block, nbt)
        for x in range(-5, 6):
            for z in range(-5, 6):
                edge, corner = abs(x) == 5 or abs(z) == 5, abs(x) == 5 and abs(z) == 5
                for y in range(6): put(x, y, z, planks if y in (0, 5) else log if corner else cobble if edge and y == 1 else planks if edge else 'air')
        put(0, 5, 0, 'mc:redstone_lamp[lit=true]')
        for x in range(-1, 2):
            for z in range(-1, 2): put(x, 1, z, 'mc:white_carpet' if x == z == 0 else 'mc:red_carpet')
        for z in (-4, -3): put(-4, 1, z, 'mc:spruce_slab[type=top,waterlogged=false]')
        put(4, 1, 1, 'mc:bookshelf')
        put(-4, 1, 2, 'mc:crafting_table')
        put(-4, 1, 3, 'mc:furnace[facing=east,lit=false]', {'id': 'minecraft:furnace'})
        put(-4, 1, 4, 'mc:chest[facing=east,type=single,waterlogged=false]', {'id': 'minecraft:chest'})
        for side in (-5, 5):
            for y in (1, 2): put(0, y, side, 'air')
    # O corredor: aqui o sonho para de fingir.
    brick = 'insomnia_bricks'
    m.box(-5, FLOOR, -21, 5, FLOOR + 5, -16, brick)
    m.box(-4, FLOOR + 1, -19, 4, FLOOR + 4, -16, 'air')
    for x in range(-2, 3):
        for y in range(1, 5): m.put(x, FLOOR + y, -20, 'awakening_frame' if abs(x) == 2 or y == 4 else 'awakening_portal')
    m.put(4, FLOOR + 1, -18, 'false_chest[facing=west,open=false]')
    m.box(-8, FLOOR, -18, -5, FLOOR, -17, brick)
    m.box(-8, FLOOR + 1, -18, -5, FLOOR + 3, -17, 'air')
    for k in range(1, 14):
        for x in (-8, -7):
            m.put(x, FLOOR + k, -18 + k, 'insomnia_brick_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]')
            for y in range(1, 4):
                if FLOOR + k + y < 0: m.put(x, FLOOR + k + y, -18 + k, 'air')
    m.save('false_clearing/rooms')


if __name__ == '__main__':
    arch(); clock(); portrait(); shadow(); window(); flame_cup(); models(); words(); sounds(); prize(); lawn(); rooms()
