"""Gera os modelos .nbt das estruturas. Rodar da raiz do projeto: python docs/ferramentas/estruturas.py
O lado sul (z maior) é a porta. Posição não escrita fica como o terreno estava; use 'air' para abrir espaço."""
import gzip
import math
import os
import random
import struct

OUT = 'common/src/main/resources/data/somnium_insomnia_plane/structure/'
TEST = 'fabric/src/gametest/resources/data/somnium-test/structure/'
DATA_VERSION = 5141
SIDES = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}


class Byte(int): pass


class Doubles(list): pass


class Single(float): pass


def tag_id(v):
    if isinstance(v, (Byte, bool)): return 1
    if isinstance(v, int): return 3
    if isinstance(v, Single): return 5
    if isinstance(v, float): return 6
    if isinstance(v, str): return 8
    if isinstance(v, dict): return 10
    return 9


def text(s):
    b = s.encode('utf8'); return struct.pack('>H', len(b)) + b


def payload(v):
    k = tag_id(v)
    if k == 1: return struct.pack('>b', int(v))
    if k == 3: return struct.pack('>i', v)
    if k == 5: return struct.pack('>f', v)
    if k == 6: return struct.pack('>d', v)
    if k == 8: return text(v)
    if k == 9: return struct.pack('>bi', tag_id(v[0]) if v else 0, len(v)) + b''.join(map(payload, v))
    return b''.join(struct.pack('>b', tag_id(x)) + text(n) + payload(x) for n, x in v.items()) + b'\0'


def parse(block):
    """'dream_slab[type=top]' vira (id completo, propriedades). Sem prefixo é do mod; 'mc:' é do jogo."""
    name, _, props = block.partition('[')
    name = 'minecraft:air' if name == 'air' else 'minecraft:' + name[3:] if name.startswith('mc:') else 'somnium_insomnia_plane:' + name
    return name, dict(p.split('=') for p in props.rstrip(']').split(',') if p)


class Model:
    def __init__(self, w, h, d):
        self.size = (w, h, d); self.blocks = {}; self.nbt = {}; self.entities = []

    def set(self, x, y, z, block, nbt=None):
        assert all(0 <= p < s for p, s in zip((x, y, z), self.size)), (x, y, z, block)
        self.blocks[x, y, z] = block
        self.nbt.pop((x, y, z), None)
        if nbt: self.nbt[x, y, z] = nbt

    def get(self, x, y, z): return self.blocks.get((x, y, z))

    def fill(self, x0, y0, z0, x1, y1, z1, block):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): self.set(x, y, z, block(x, y, z) if callable(block) else block)

    def chest(self, x, y, z, loot, facing='south'):
        self.set(x, y, z, f'mc:chest[facing={facing}]', {'id': 'minecraft:chest', 'LootTable': 'somnium_insomnia_plane:chests/' + loot})

    def barrel(self, x, y, z, loot, facing='up'):
        self.set(x, y, z, f'mc:barrel[facing={facing}]', {'id': 'minecraft:barrel', 'LootTable': 'somnium_insomnia_plane:chests/' + loot})

    def entity(self, x, y, z, name, **nbt):
        """Em pé no centro do bloco. Sem a marca de persistente, o mob some a 128 blocos do jogador."""
        self.entities.append(((x + .5, float(y), z + .5), {'id': 'somnium_insomnia_plane:' + name, 'PersistenceRequired': Byte(1), **nbt}))

    def connect(self):
        """Liga cercas aos vizinhos: a estrutura é colocada sem recalcular formas."""
        for (x, y, z), block in list(self.blocks.items()):
            name, props = parse(block)
            if not name.endswith('_fence'): continue
            for side, (dx, _, dz) in SIDES.items():
                other = parse(self.get(x + dx, y, z + dz) or 'air')[0]
                props[side] = str(other.endswith(('_fence', '_planks', '_log', '_wood', '_bricks', '_stone', '_cloud', '_wool'))).lower()
            self.blocks[x, y, z] = 'mc:' + name[10:] if name.startswith('minecraft') else name[8:]
            self.blocks[x, y, z] += '[' + ','.join(f'{k}={v}' for k, v in props.items()) + ']'

    def save(self, name, out=OUT):
        self.connect()
        palette, blocks = {}, []
        for pos, block in sorted(self.blocks.items(), key=lambda b: (b[0][1], b[0][2], b[0][0])):
            entry = {'pos': list(pos), 'state': palette.setdefault(block, len(palette))}
            if pos in self.nbt: entry['nbt'] = self.nbt[pos]
            blocks.append(entry)
        states = []
        for block in palette:
            ident, props = parse(block)
            states.append({'id': ident, **({'properties': props} if props else {})})
        root = {'DataVersion': DATA_VERSION, 'size': list(self.size), 'palette': states, 'blocks': blocks,
                'entities': [{'pos': list(p), 'blockPos': [int(c // 1) for c in p], 'nbt': n} for p, n in self.entities]}
        path = out + name + '.nbt'
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f: f.write(gzip.compress(b'\x0a\0\0' + payload(root), mtime=0))


def marker():
    """Só para os testes: 9x9 com um baú e um mob em cada canto."""
    m = Model(9, 4, 9)
    m.fill(0, 0, 0, 8, 0, 8, 'dream_planks')
    m.fill(0, 1, 0, 8, 3, 8, 'air')
    for x in (0, 8):
        for z in (0, 8):
            m.chest(x, 1, z, 'allay_gazebo')
            m.entity(1 if x == 0 else 7, 1, z, 'mist_ram', NoAI=Byte(1))
    m.save('marker', TEST)


def disc(m, y, cx, cz, r, block, inner=0):
    """Anel cheio de raio r; com inner, só a borda."""
    for x in range(m.size[0]):
        for z in range(m.size[2]):
            d = ((x - cx) ** 2 + (z - cz) ** 2) ** .5
            if inner <= d <= r: m.set(x, y, z, block(x, y, z) if callable(block) else block)


def clear(m, y0=1):
    m.fill(0, y0, 0, m.size[0] - 1, m.size[1] - 1, m.size[2] - 1, 'air')


def gazebo():
    m = Model(9, 11, 9)
    clear(m)
    # Octógono: os cantos do piso são canteiros.
    disc(m, 0, 4, 4, 5.1, lambda x, y, z: 'dream_grass_block' if x in (0, 1, 7, 8) and z in (0, 1, 7, 8) else 'dream_planks' if (x + z) % 2 else 'stripped_dream_wood')
    for x, z in ((1, 1), (7, 1), (1, 7), (7, 7)): m.set(x, 1, z, 'spectral_lavender')
    for x, z in ((2, 0), (6, 0), (8, 2), (8, 6), (6, 8), (2, 8), (0, 6), (0, 2)):
        m.fill(x, 0, z, x, 5, z, 'dream_log')
    # Telhado em cúpula de lã, com beiral de tábua e fios de luz.
    disc(m, 5, 4, 4, 4.6, 'dream_planks')
    for x, z in ((2, 0), (6, 0), (8, 2), (8, 6), (6, 8), (2, 8), (0, 6), (0, 2)): m.set(x, 5, z, 'stripped_dream_wood')
    disc(m, 6, 4, 4, 4.3, 'dream_wool', 2.3)
    disc(m, 7, 4, 4, 3.2, 'dream_wool', 1.5)
    disc(m, 8, 4, 4, 2.3, 'dream_wool', 0)
    disc(m, 9, 4, 4, 1.1, 'dream_wool')
    m.set(4, 10, 4, 'dream_fence')
    for x, z in ((4, 0), (0, 4), (8, 4), (4, 8)): m.set(x, 4, z, 'light_strand')
    for x, z in ((3, 0), (5, 0), (3, 8), (5, 8), (0, 3), (0, 5), (8, 3), (8, 5)):
        m.set(x, 4, z, 'light_strand')
        m.set(x, 3, z, 'light_strand')
    for x, z in ((2, 2), (6, 2), (2, 6), (6, 6)): m.set(x, 4, z, 'mc:lantern[hanging=true]')
    m.set(4, 4, 4, 'mc:bell[attachment=ceiling,facing=north]')
    m.chest(4, 1, 1, 'allay_gazebo')
    m.set(3, 1, 1, 'dream_stairs[facing=west,half=bottom]')
    m.set(5, 1, 1, 'dream_stairs[facing=east,half=bottom]')
    m.entity(2, 2, 4, 'cloud_allay')
    m.entity(6, 2, 4, 'cloud_allay')
    m.save('gazebo')


def windmill():
    """Torre afunilada em volta de um tronco com escada. As pás ficam na frente, sobre a porta."""
    m = Model(13, 24, 13)
    clear(m)
    c = 6
    disc(m, 0, c, c, 5.6, 'dream_planks')
    disc(m, 0, c, c, 6.4, lambda x, y, z: 'dream_stone', 4.6)
    for y in range(1, 17):
        r = 4.5 if y < 8 else 3.6
        post = 'dream_stone' if y < 3 else 'dream_wool' if y % 8 else 'stripped_dream_wood'
        disc(m, y, c, c, r, post, r - 1)
        # Quatro cunhais de tronco seguram a silhueta.
        k = 3 if y < 8 else 2
        for x in (c - k, c + k):
            for z in (c - k, c + k): m.set(x, y, z, 'dream_log')
    disc(m, 8, c, c, 5.1, 'stripped_dream_wood', 3.6)
    disc(m, 8, c, c, 3.5, 'dream_planks')
    disc(m, 16, c, c, 5.6, 'dream_planks')
    disc(m, 17, c, c, 5.6, 'dream_fence', 4.7)
    # Sala do topo, aberta para a varanda.
    for y in range(17, 20): disc(m, y, c, c, 3.6, 'dream_wool', 2.6)
    for x in (c - 2, c + 2):
        for z in (c - 2, c + 2): m.fill(x, 17, z, x, 19, z, 'dream_log')
    for x, z in ((c - 3, c), (c + 3, c)): m.fill(x, 17, z, x, 18, z, 'air')
    disc(m, 20, c, c, 4.5, 'dream_planks')
    disc(m, 21, c, c, 3.4, 'dream_wool')
    disc(m, 22, c, c, 2.3, 'dream_wool')
    disc(m, 23, c, c, 1.1, 'dream_wool')
    for y in range(1, 20): m.set(c, y, c, 'dream_log')
    for y in range(1, 18): m.set(c, y, c + 1, 'mc:ladder[facing=south]')
    # Porta e janelas.
    m.fill(c, 1, c + 4, c, 2, c + 4, 'air')
    m.set(c, 3, c + 4, 'dream_log[axis=x]')
    for y in (5, 11, 13):
        w = 4 if y < 8 else 3
        for x, z in ((c - w, c), (c + w, c), (c, c - w)): m.set(x, y, z, 'dream_fence')
    # Eixo das pás.
    m.fill(c, 14, c + 3, c, 14, c + 5, 'stripped_dream_log[axis=z]')
    m.entity(c, 14, c + 6, 'windmill_sails')
    # Nuvens em volta, para descer aos saltos.
    for x, z, y in ((0, 0, 4), (10, 0, 7), (10, 10, 10), (0, 10, 13)):
        m.fill(x, y, z, x + 2, y, z + 2, 'dense_cloud')
    for x in (c - 2, c + 2):
        for y in (7, 15, 19): m.set(x, y, c, 'mc:lantern[hanging=true]')
    m.chest(c, 17, c - 2, 'hanging_windmill')
    return m


def observatory():
    """Metade sonho, metade pesadelo, com a cúpula rachada na divisa."""
    m = Model(17, 14, 17)
    clear(m)
    c, r = 8, 8.4
    r2 = random.Random(7)

    def floor(x, y, z):
        if x == c: return 'polished_insomnia_stone' if z % 2 else 'dream_stone'
        if x > c: return 'insomnia_stone' if r2.random() < .6 else 'insomnia_bricks'
        return 'dream_grass_block' if x in (3, 4, 5) and 3 < z < 13 else 'dream_planks'

    def wall(x, y, z):
        if x > c: return 'insomnia_stone' if r2.random() < .3 else 'insomnia_bricks'
        return 'stripped_dream_wood' if y in (1, 5) else 'dream_planks'

    disc(m, 0, c, c, r, floor)
    for y in range(1, 6): disc(m, y, c, c, r, wall, r - 1.1)
    for y in range(6, 14):
        # A cúpula: em cada altura, a borda do círculo daquela camada.
        ring = max(r * r - ((y - 5) * 1.02) ** 2, 0) ** .5
        inner = max(r * r - ((y - 4) * 1.02) ** 2, 0) ** .5
        disc(m, y, c, c, ring, lambda x, y, z: ('insomnia_bricks' if r2.random() < .8 else 'air') if x > c else 'dream_wool', max(inner - .6, 0) if y < 13 else 0)
    # A fenda, do chão da parede norte até o alto, e mais larga em cima.
    for y in range(6, 14):
        for z in range(17):
            for x in (c - 1, c, c + 1) if y > 7 else (c,): m.set(x, y, z, 'air')
    # Entrada.
    m.fill(c - 1, 1, 15, c + 1, 3, 16, 'air')
    m.set(c - 2, 1, 16, 'air'); m.set(c + 2, 1, 16, 'air')
    # Telescópio: engrenagens no pé, tubo subindo pela fenda.
    m.set(c, 1, c, 'polished_insomnia_stone')
    m.set(c, 2, c, 'stone_gear[axis=x]')
    m.set(c, 3, c, 'stone_gear[axis=x]')
    for x in (c - 1, c + 1): m.set(x, 3, c, 'stone_gear[axis=x]')
    for i, (y, z) in enumerate(((3, 10), (4, 9), (5, 8), (6, 7), (7, 6), (8, 5), (9, 4), (10, 3))):
        m.set(c, y, z, 'stripped_dream_log[axis=z]' if i < 6 else 'mc:amethyst_block')
        if i < 7: m.set(c, y + 1, z, 'stripped_dream_log[axis=z]')
    # Lado do sonho: canteiro de lavanda, estantes e o Apanhador ainda inteiro na parede.
    for x in (3, 4, 5):
        for z in range(4, 13):
            if (x + z) % 2 == 0: m.set(x, 1, z, 'spectral_lavender')
    for x, z in ((4, 2), (5, 2), (6, 2), (4, 14), (5, 14)):
        for y in (1, 2, 3): m.set(x, y, z, 'mc:bookshelf')
    # Lado do pesadelo: estantes partidas, ponteiros cravados e teias no Apanhador.
    for x, z, h in ((10, 2, 3), (11, 2, 2), (12, 3, 1), (11, 14, 2), (12, 13, 1)):
        for y in range(1, h + 1): m.set(x, y, z, 'mc:bookshelf')
    for x, z in ((11, 6), (13, 8), (12, 10), (10, 12)):
        m.set(x, 0, z, 'insomnia_stone'); m.set(x, 1, z, 'clock_hand')
    m.set(14, 1, 5, 'stone_gear[axis=z]'); m.set(14, 2, 5, 'stone_gear[axis=x]'); m.set(13, 1, 4, 'stone_gear[axis=y]')
    m.set(15, 3, 8, 'dream_catcher[facing=west]')
    for x, y, z in ((15, 4, 8), (15, 3, 7), (15, 2, 9), (14, 5, 9), (12, 4, 3), (13, 5, 12)): m.set(x, y, z, 'spectral_cobweb')
    for x, z in ((2, 6), (2, 10)): m.set(x, 5, z, 'mc:lantern[hanging=true]') if m.get(x, 6, z) not in (None, 'air') else None
    m.chest(c, 1, 3, 'forgotten_observatory')
    return m


NW, SE = (1, 1), (12, 12)


def grown(old, side, up):
    """O modelo antigo no meio de um maior: a casca nova entra em volta sem tocar no interior."""
    w, h, d = old.size
    m = Model(w + 2 * side, h + up, d + 2 * side)
    clear(m)
    for (x, y, z), block in old.blocks.items(): m.set(x + side, y, z + side, block, old.nbt.get((x, y, z)))
    m.entities = [((x + side, y, z + side), nbt) for (x, y, z), nbt in old.entities]
    return m


def around(n, r, c, turn=0):
    """Os n pontos de um círculo, com o lado para onde cada um olha."""
    for i in range(n):
        a = math.radians(turn + i * 360 / n)
        x, z = math.cos(a), math.sin(a)
        yield round(c + x * r), round(c + z * r), ('east' if x > 0 else 'west') if abs(x) >= abs(z) else ('south' if z > 0 else 'north')


OPPOSITE = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def windmill_restored():
    """O Moinho de sempre por dentro; por fora, base de pedra, cunhais, janelas, varanda apoiada e telhado com beiral."""
    m = grown(windmill(), 1, 4)
    c, rnd = 7, random.Random(3)
    disc(m, 0, c, c, 7.2, 'dream_stone', 5.6)
    # Embaixo a pedra sobe pela lã, cada vez mais rala.
    for y in range(1, 7):
        for x in range(15):
            for z in range(15):
                if m.get(x, y, z) == 'dream_wool' and rnd.random() < (7 - y) / 6: m.set(x, y, z, 'dream_stone')
    disc(m, 1, c, c, 5.6, 'dream_stone', 4.5)
    m.fill(c - 1, 1, c + 5, c + 1, 1, c + 6, 'air')
    # Oito cunhais saltados.
    for x, z, _ in around(8, 5.3, c, 22.5):
        for y in range(1, 8): m.set(x, y, z, 'dream_stone' if y < 3 else 'dream_log')
    for x, z, _ in around(8, 4.3, c, 22.5): m.fill(x, 9, z, x, 15, z, 'dream_log')
    # Cinta do meio e varanda, as duas sobre mãos-francesas.
    disc(m, 8, c, c, 6.1, 'stripped_dream_wood', 4.6)
    for r, y, n in ((5.4, 7, 16), (4.5, 15, 16), (5.4, 15, 12)):
        for x, z, side in around(n, r, c, 0 if n == 16 else 15):
            if m.get(x, y, z) == 'air': m.set(x, y, z, f'dream_stairs[facing={OPPOSITE[side]},half=top]')
    disc(m, 16, c, c, 6.3, 'dream_planks', 5.5)
    disc(m, 17, c, c, 6.3, 'dream_fence', 5.5)
    for x in range(15):
        for z in range(15):
            if 4.7 < math.hypot(x - c, z - c) <= 5.5 and m.get(x, 17, z) == 'dream_fence': m.set(x, 17, z, 'air')
    # Janelas acesas, duas alturas em três lados; a frente fica para as pás.
    for y0, w in ((4, 4), (11, 3)):
        for dx, dz in ((-w, 0), (w, 0), (0, -w)):
            x, z = c + dx, c + dz
            m.fill(x, y0, z, x, y0 + 1, z, 'lit_window')
            out = (x + (dx > 0) - (dx < 0), z + (dz > 0) - (dz < 0))
            side = 'east' if dx > 0 else 'west' if dx < 0 else 'north'
            m.set(out[0], y0 - 1, out[1], f'dream_stairs[facing={OPPOSITE[side]},half=top]')
            m.set(out[0], y0 + 2, out[1], f'dream_slab[type=bottom]')
    # Telhado: beiral largo, cone em faixas e cata-vento.
    disc(m, 20, c, c, 6.4, 'dream_planks', 3.7)
    disc(m, 21, c, c, 5.3, 'dream_wool')
    disc(m, 21, c, c, 6.4, 'dream_slab[type=bottom]', 5.3)
    for i, r in enumerate((4.6, 3.6, 2.6, 1.5)): disc(m, 22 + i, c, c, r, 'dream_planks' if i == 1 else 'dream_wool')
    m.set(c, 26, c, 'brass_block')
    m.set(c, 27, c, 'dream_fence')
    m.fill(c - 1, 27, c, c + 1, 27, c, 'brass_trim')
    # Alpendre: dois postes, telhadinho e lanternas. Baixo, para as pás passarem.
    m.fill(c - 2, 0, c + 5, c + 2, 0, c + 7, 'dream_stone')
    for x in (c - 2, c + 2):
        m.fill(x, 1, c + 6, x, 3, c + 6, 'dream_fence')
        m.set(x, 4, c + 6, 'stripped_dream_wood')
    m.fill(c - 2, 4, c + 5, c + 2, 4, c + 5, 'dream_planks')
    m.fill(c - 1, 4, c + 6, c + 1, 4, c + 6, 'dream_stairs[facing=north,half=bottom]')
    m.set(c - 1, 3, c + 6, 'mc:lantern[hanging=true]')
    return m


def observatory_restored():
    """O mesmo interior. A casca ganha pilares, janelas, beiral, costelas na cúpula e o telescópio saindo pela fenda."""
    m = grown(observatory(), 1, 4)
    c, r, rnd = 9, 8.4, random.Random(11)
    dream = lambda x: x <= c
    disc(m, 0, c, c, 9.4, lambda x, y, z: 'dream_stone' if dream(x) else 'polished_insomnia_stone', r)
    disc(m, 1, c, c, 9.2, lambda x, y, z: 'dream_stone' if dream(x) else 'polished_insomnia_stone', r)
    # A parede sai da pedra embaixo e chega à madeira ou ao tijolo em cima.
    for y in range(1, 6):
        for x in range(19):
            for z in range(19):
                if r - 1.1 <= math.hypot(x - c, z - c) <= r and m.get(x, y, z) != 'air' and rnd.random() < (4 - y) / 4:
                    m.set(x, y, z, 'dream_stone' if dream(x) else 'polished_insomnia_stone')
    # Doze pilares, e uma janela no meio de cada vão.
    for x, z, _ in around(12, 9.1, c, 15):
        for y in range(1, 6): m.set(x, y, z, 'dream_log' if dream(x) else 'insomnia_bricks' if y < 5 or rnd.random() < .6 else 'insomnia_brick_wall')
    for x, z, side in around(12, 8, c):
        if abs(x - c) < 3: continue
        m.fill(x, 2, z, x, 4, z, 'dawn_glass' if dream(x) else 'mc:purple_stained_glass')
        if dream(x): m.set(x, 3, z, 'lit_window')
    # Beiral de degraus invertidos e friso.
    disc(m, 6, c, c, 9.5, lambda x, y, z: 'dream_planks' if dream(x) else 'polished_insomnia_stone', r - .4)
    for x in range(19):
        for z in range(19):
            if r < math.hypot(x - c, z - c) <= 9.5 and m.get(x, 7, z) == 'air' and (dream(x) or rnd.random() < .7):
                m.set(x, 7, z, 'dream_slab[type=bottom]' if dream(x) else 'insomnia_brick_slab[type=bottom]')
    # Costelas: latão no Sonho, pedra polida no Pesadelo, com falhas.
    for y in range(7, 14):
        for x in range(19):
            for z in range(19):
                if m.get(x, y, z) not in ('dream_wool', 'insomnia_bricks'): continue
                a = math.degrees(math.atan2(z - c, x - c)) % 30
                if min(a, 30 - a) < (6 if y < 10 else 10): m.set(x, y, z, 'brass_trim' if dream(x) else 'polished_insomnia_stone')
    # O tubo segue a fenda para fora e termina numa lente acesa.
    for y, z in ((9, 5), (10, 4), (11, 3)): m.fill(c, y, z, c, y + 1, z, 'stripped_dream_log[axis=y]')
    for i, (y, z) in enumerate(((11, 4), (12, 3), (13, 2), (14, 1), (15, 0))):
        for x in (c - 1, c, c + 1):
            for up in (0, 1) if x != c else (-1, 0, 1, 2): m.set(x, y + up, z, 'brass_trim' if i in (0, 3) else 'stripped_dream_wood')
    # A lente olha para o alto e para fora.
    for x, y, z in ((c, 15, 0), (c, 16, 0), (c, 17, 0), (c - 1, 16, 0), (c + 1, 16, 0)): m.set(x, y, z, 'mc:pearlescent_froglight')
    # Porta: moldura de cada lado do seu sonho, verga, lanternas e três degraus de chegada.
    m.fill(c - 1, 1, 16, c + 1, 3, 18, 'air')
    m.fill(c - 2, 1, 18, c - 2, 3, 18, 'dream_log'); m.fill(c + 2, 1, 18, c + 2, 3, 18, 'insomnia_brick_wall')
    m.fill(c - 2, 4, 18, c, 4, 18, 'stripped_dream_wood'); m.fill(c + 1, 4, 18, c + 2, 4, 18, 'polished_insomnia_stone')
    m.fill(c - 2, 4, 17, c + 2, 4, 17, 'dream_planks')
    m.fill(c - 2, 0, 17, c, 0, 18, 'dream_stone'); m.fill(c + 1, 0, 17, c + 2, 0, 18, 'polished_insomnia_stone')
    m.set(c - 1, 3, 18, 'mc:lantern[hanging=true]'); m.set(c + 1, 3, 18, 'mc:soul_lantern[hanging=true]')
    return m


def crypt_face():
    """O Rosto que Dorme, em cima da escada da Cripta. Entra-se pela boca. O eixo passa entre x=15 e x=16.
    As medidas são de um rosto de 24 de altura; `k` o aumenta até passar das copas da Floresta."""
    k, w, h, d, mid, back = 1.35, 32, 36, 29, 15.5, 12
    m = Model(w, h, d)
    rnd = random.Random(9)
    half = ((0, 7.8), (4, 8.2), (9, 9.4), (14, 10), (18, 9.4), (21, 7.4), (23, 4.6), (24, 2.4))
    ramp = lambda y: next(a + (b - a) * (y - p) / (q - p) for (p, a), (q, b) in zip(half, half[1:]) if p <= y <= q)
    front, tall = {}, int(24 * k)
    solid = lambda x, y, z: m.get(x, y, z) not in (None, 'air')
    for py in range(tall):
        y = py / k
        wide = ramp(y)
        for px in range(w):
            a = abs(px - mid) / k
            if a > wide: continue
            curve = max(1 - (a / wide) ** 2, 0) ** .5
            f = 8.2 * (wide / 10) ** .5 * curve ** .8
            if 14 <= y < 16 and 1 < a < 8: f += 1.3                        # testa franzida
            if 10 <= y < 14 and 1.6 < a < 7.4: f -= 1.6 if y < 13 else 1     # órbita
            if 12 <= y < 13 and 2 < a < 7: f += 1                            # pálpebra caída
            if 7 <= y < 10 and 3 < a < 7: f += .6                            # maçã do rosto
            if a < 1 and 7 <= y <= 14: f += (15 - y) * .27                   # nariz
            if a < 2 and 7 <= y < 8.6: f += 1.4
            if 5.9 <= y < 7 and a < 4: f += 1.1                              # lábio de cima
            front[px, py] = z1 = min(round(back + f * k), d - 1)
            for z in range(max(round(back - 8 * k * curve ** .8), 0), z1 + 1):
                pale = (z - back) / 8 / k + rnd.random() * .4
                m.set(px, py, z, 'dream_stone' if pale > .7 else 'polished_insomnia_stone' if pale > .3 else 'insomnia_stone' if rnd.random() < .5 else 'insomnia_bricks')
    # Olhos quase fechados: uma linha de luz que desce no meio, com sombra embaixo.
    for x in range(w):
        a = abs(x - mid)
        if 3 <= a <= 10:
            low = 14 if 5 <= a <= 8 else 15
            for y in range(low, 16 if a < 9 else 15 + 1): m.set(x, y, front[x, y], 'mc:pearlescent_froglight')
            m.set(x, low - 1, front[x, low - 1], 'polished_insomnia_stone')
            m.set(x, 22, front[x, 22], 'polished_insomnia_stone')
    # A boca: seis de largura e seis de altura, cantos arredondados. No fundo, a escada.
    for x in range(12, 20):
        a = abs(x - mid)
        for y in range(7):
            if a < 2 or (a < 3 and y < 6):
                for z in range(back, d): m.set(x, y, z, 'air')
    for x in range(13, 19): m.set(x, 6 if abs(x - mid) < 2 else 5, front[x, 8] - 3, 'mc:smooth_quartz_slab[type=top]')
    for x in (13, 18): m.set(x, 0, back + 1, 'insomnia_brick_wall'); m.set(x, 1, back + 1, 'mc:soul_lantern[hanging=false]')
    # Rachadura da testa ao queixo, de um lado só.
    for x, y in ((20, 27), (20, 26), (20, 25), (21, 24), (21, 23), (22, 22), (23, 12), (23, 11), (24, 10), (24, 9), (23, 8), (23, 7)): m.set(x, y, front[x, y], 'insomnia_bricks')
    # Cabelo de casca: cobre o alto e desce pelos lados, com pontas soltas.
    for x in range(w):
        for z in range(d):
            top = max((y for y in range(tall) if solid(x, y, z)), default=-1)
            if top < 23 or z > back + (30 - top) * 1.2: continue
            m.set(x, top, z, 'paralysis_wood')
            up = rnd.randint(0, 3)
            for y in range(top + 1, min(top + 1 + up, h)): m.set(x, y, z, 'paralysis_wood' if y < top + up else 'paralysis_fence')
        for z in range(2, 17):
            for y in range(rnd.randint(1, 10), 25):
                if solid(x, y, z) and abs(x - mid) / k >= ramp(y / k) - .9: m.set(x, y, z, 'paralysis_wood')
    return m


def tower_floor(level, kind):
    """Um andar de 15×15×9. Piso em y 0, forro em y 8. Chega-se por um canto e sai-se pelo oposto; no 1º, pelo meio."""
    m = Model(15, 9, 15)
    r = random.Random(level * 10 + (kind == 'b'))
    m.fill(1, 1, 1, 13, 7, 13, 'air')
    # Piso e forro em lajes grandes: a pedra natural, que pesa nos pés, só em manchas.
    patch = {(x // 3, z // 3): r.random() < .22 for x in range(15) for z in range(15)}
    m.fill(0, 0, 0, 14, 0, 14, lambda x, y, z: 'insomnia_stone' if patch[x // 3, z // 3] else 'polished_insomnia_stone' if (x + z) % 4 == 0 else 'insomnia_bricks')
    m.fill(0, 8, 0, 14, 8, 14, 'insomnia_bricks')
    for y in range(1, 8):
        for i in range(15):
            for x, z in ((i, 0), (i, 14), (0, i), (14, i)):
                rib = i in (4, 10)
                m.set(x, y, z, 'polished_insomnia_stone' if rib or y in (1, 7) else 'insomnia_stone' if r.random() < .12 else 'insomnia_bricks')
    # Frestas de um bloco só: a luz entra, ninguém sai.
    for y in (3, 5):
        for i in (6, 8):
            for x, z in ((i, 0), (i, 14), (0, i), (14, i)): m.set(x, y, z, 'air')
    # Uma engrenagem no meio de cada parede, por fora da fresta.
    for x, z, axis in ((7, 0, 'z'), (7, 14, 'z'), (0, 7, 'x'), (14, 7, 'x')): m.set(x, 4, z, f'stone_gear[axis={axis}]')

    here = SE if level % 2 else NW
    there = NW if level % 2 else SE
    keep = set()
    if level == 1:
        # O poço chega pelo meio: a escada desce por um pilar.
        m.fill(6, 8, 6, 8, 8, 8, 'air')
        m.fill(6, 0, 6, 8, 0, 8, 'dense_cloud')
        for y in range(1, 9):
            m.set(7, y, 5, 'polished_insomnia_stone'); m.set(7, y, 6, 'mc:ladder[facing=south]')
        keep |= {(x, z) for x in range(5, 10) for z in range(4, 10)}
    else:
        x, z = here
        m.fill(x, 8, z, x + 1, 8, z + 1, 'air')
        m.fill(x, 0, z, x + 1, 0, z + 1, 'dense_cloud')
        for y in range(1, 9): m.set(*ladder(here, y))
        keep |= {(x + i, z + j) for i in range(-1, 3) for j in range(-1, 3)}
    if level < 5:
        x, z = there
        m.fill(x, 0, z, x + 1, 0, z + 1, 'air')
        m.set(*ladder(there, 0))
        keep |= {(x + i, z + j) for i in range(-1, 3) for j in range(-1, 3)}

    if level > 1:
        # Pêndulo parado no meio do balanço: a haste desce do forro e o peso fica fora do prumo.
        for y in range(5, 8): m.set(7, y, 7, 'mc:iron_chain[axis=y]')
        m.set(7, 8, 7, 'stone_gear[axis=y]')
        for x, y, z in ((7, 4, 7), (6, 4, 7), (8, 4, 7), (7, 4, 6), (7, 4, 8)): m.set(x, y, z, 'stone_gear[axis=y]')
        m.set(7, 3, 7, 'mc:amethyst_block')

    # Areia que cai para cima: só fica no lugar porque encosta no forro.
    spots = ((3, 7), (11, 7), (7, 2), (7, 12)) if kind == 'a' else ((3, 10), (11, 4), (4, 11), (10, 3))
    for i, (x, z) in enumerate(spots):
        if (x, z) in keep: continue
        low = 3 + (i + level) % 4
        for y in range(low, 8): m.set(x, y, z, 'time_sand')
    # Meia-parede e engrenagens caídas dão abrigo contra o pulso do Espectro.
    if kind == 'a':
        for x, z in ((4, 5), (4, 6), (10, 8), (10, 9)):
            if (x, z) not in keep: m.fill(x, 1, z, x, 2, z, 'insomnia_bricks')
        gears = ((5, 11), (9, 3))
    else:
        for x, z in ((5, 4), (6, 4), (8, 10), (9, 10)):
            if (x, z) not in keep: m.fill(x, 1, z, x, 2, z, 'insomnia_bricks')
        gears = ((11, 8), (3, 6))
    for i, (x, z) in enumerate(gears):
        if (x, z) not in keep:
            m.set(x, 1, z, f'stone_gear[axis={"xyz"[(i + level) % 3]}]')
            m.set(x, 0, z, 'insomnia_bricks')
    for x, z in ((9, 12), (2, 5)) if kind == 'a' else ((12, 6), (5, 2)):
        if (x, z) not in keep: m.set(x, 0, z, 'insomnia_stone'); m.set(x, 1, z, 'clock_hand')
    for x, z in ((13, 1), (1, 13)): m.set(x, 7, z, 'spectral_cobweb')

    # O baú fica num canto que não é escada.
    m.chest(12, 1, 2, 'inverted_tower_floor', 'west') if kind == 'a' else m.chest(2, 1, 12, 'inverted_tower_floor', 'east')
    if level == 5:
        # O último andar se alcança pelo sudeste; o prêmio fica do outro lado.
        m.set(2, 1, 2, 'polished_insomnia_stone')
        m.set(3, 1, 2, 'insomnia_brick_stairs[facing=west]'); m.set(2, 1, 3, 'insomnia_brick_stairs[facing=north]')
        m.chest(2, 2, 2, 'inverted_tower_final', 'south')
    if level > 1: m.entity(9, 1, 6, 'pendulum_specter')
    if level in (3, 5):
        for x, y, z in ((5, 5, 5), (9, 5, 9), (5, 6, 9))[:2 if kind == 'a' else 3]: m.entity(x, y, z, 'distorted_vex')
    outside(m).save(f'tower/floor_{level}_{kind}')


def ladder(corner, y):
    """Encostada na parede oeste ou leste do canto."""
    return (1, y, 2, 'mc:ladder[facing=east]') if corner == NW else (13, y, 12, 'mc:ladder[facing=west]')


def outside(m):
    """Um bloco de relevo em volta do andar: cornija invertida, nervuras e uma engrenagem saliente por parede."""
    big = Model(17, 9, 17)
    for (x, y, z), block in m.blocks.items(): big.set(x + 1, y, z + 1, block, m.nbt.get((x, y, z)))
    big.entities = [((x + 1, y, z + 1), nbt) for (x, y, z), nbt in m.entities]
    for i in range(1, 16):
        for x, z, inward, axis in ((i, 0, 'south', 'z'), (i, 16, 'north', 'z'), (0, i, 'east', 'x'), (16, i, 'west', 'x')):
            big.set(x, 0, z, f'insomnia_brick_stairs[facing={inward},half=top]')
            if i in (3, 13):
                for y in range(1, 9): big.set(x, y, z, 'polished_insomnia_stone' if y in (1, 8) else 'insomnia_bricks')
            for y in (3, 4, 5):
                if i == 8 or (y == 4 and i in (7, 9)): big.set(x, y, z, f'stone_gear[axis={axis}]')
    return big


def tower_tip():
    """A ponta, que aponta para o vazio."""
    m = Model(17, 3, 17)
    for y, r in ((2, 6), (1, 4), (0, 1)):
        m.fill(8 - r, y, 8 - r, 8 + r, y, 8 + r, lambda x, _, z: 'polished_insomnia_stone' if max(abs(x - 8), abs(z - 8)) == r else 'insomnia_bricks')
    m.set(8, 0, 8, 'stone_gear[axis=y]')
    m.save('tower/tip')


def forgotten_bed():
    """Uma cama de casal que alguém largou no meio do Bosque."""
    m = Model(5, 8, 5)
    clear(m)
    m.fill(0, 0, 0, 4, 0, 4, lambda x, y, z: 'dream_planks' if 0 < x < 4 and z < 3 else 'dream_grass_block')
    for x in (1, 2):
        m.set(x, 1, 1, 'mc:light_blue_bed[facing=north,part=head]')
        m.set(x, 1, 2, 'mc:light_blue_bed[facing=north,part=foot]')
        m.set(x, 1, 0, 'dream_planks')
    m.set(0, 1, 0, 'dream_fence'); m.set(3, 1, 0, 'dream_fence')
    # A coberta escorregou para o chão.
    for x, z, color in ((1, 3, 'light_blue'), (2, 3, 'light_blue'), (0, 2, 'light_blue'), (1, 4, 'white')): m.set(x, 1, z, f'mc:{color}_carpet')
    m.barrel(3, 1, 1, 'forgotten_bed')
    m.set(4, 1, 1, 'dream_fence'); m.set(4, 2, 1, 'dream_fence'); m.set(4, 3, 1, 'mc:lantern')
    m.set(4, 1, 3, 'spectral_lavender'); m.set(0, 1, 4, 'dream_tall_grass'); m.set(4, 1, 4, 'dream_tall_grass')
    m.save('forgotten_bed')


def empty_pen():
    """Um cercado de porteira aberta, com quatro carneiros. Um deles não pisca."""
    m = Model(9, 8, 9)
    clear(m)
    m.fill(0, 0, 0, 8, 0, 8, lambda x, y, z: 'dream_dirt' if (x * 7 + z * 5) % 11 < 3 and 0 < x < 8 and 0 < z < 8 else 'dream_grass_block')
    for i in range(9):
        for x, z in ((i, 0), (i, 8), (0, i), (8, i)): m.set(x, 1, z, 'dream_fence')
    for x, z in ((0, 0), (8, 0), (0, 8), (8, 8), (3, 8), (5, 8)):
        m.set(x, 1, z, 'dream_log'); m.set(x, 2, z, 'mc:lantern' if x in (3, 5) else 'dream_slab')
    m.set(4, 1, 8, 'dream_fence_gate[facing=south,open=true]')
    # Cocho, feno e um abrigo pequeno para o barril.
    m.set(6, 1, 1, 'mc:water_cauldron[level=3]'); m.set(7, 1, 1, 'mc:hay_block'); m.set(7, 1, 2, 'mc:hay_block'); m.set(7, 2, 1, 'mc:hay_block')
    m.barrel(1, 1, 1, 'empty_pen')
    for x, z in ((3, 1), (1, 3), (3, 3)): m.fill(x, 1, z, x, 2, z, 'dream_fence')
    m.fill(1, 1, 3, 1, 2, 3, 'dream_fence')
    m.fill(1, 3, 1, 3, 3, 3, 'dream_slab')
    for x, z in ((5, 3), (2, 6), (6, 6), (4, 5), (7, 4)): m.set(x, 1, z, 'dream_tall_grass')
    for x, z, name in ((5, 2, 'mist_ram'), (3, 5, 'mist_ram'), (6, 5, 'sleepless_ram'), (2, 6, 'mist_ram')): m.entity(x, 1, z, name)
    m.save('empty_pen')


def statue_circle(real):
    """Seis Sentinelas de rosto coberto em volta do baú. A de número `real` só espera."""
    m = Model(11, 8, 11)
    clear(m)
    c = 5
    disc(m, 0, c, c, 5.4, lambda x, y, z: 'polished_insomnia_stone' if 2.6 < math.hypot(x - c, z - c) < 3.4 else 'insomnia_stone' if (x * 3 + z * 5) % 7 == 0 else 'insomnia_bricks')
    m.chest(c, 1, c, 'statue_circle')
    m.set(c, 0, c, 'polished_insomnia_stone')
    for i in range(6):
        angle = math.pi / 3 * i
        dx, dz = 4 * math.cos(angle), 4 * math.sin(angle)
        m.set(round(c + dx), 0, round(c + dz), 'polished_insomnia_stone')
        yaw = math.degrees(math.atan2(dx, -dz))
        m.entity(c + dx, 1, c + dz, 'paralysis_sentinel', Guise='waiting' if i == real - 1 else 'statue', Rotation=[Single(yaw), Single(0)])
    for x, z in ((3, 3), (7, 7), (7, 3), (3, 7)):
        m.set(x, 0, z, 'insomnia_stone'); m.set(x, 1, z, 'pale_fingers')
    m.save(f'statue_circle_{real}')


def fallen_hand():
    """Um ponteiro do tamanho de uma árvore, cravado torto no Abismo."""
    m = Model(7, 17, 7)
    clear(m)
    disc(m, 0, 3, 3, 3.6, lambda x, y, z: 'insomnia_stone' if (x + z * 2) % 5 else 'insomnia_bricks')
    def at(y): return 1 + y * 4 / 15  # inclina para leste
    for y in range(0, 16):
        x = at(y)
        # A lâmina: fina na ponta cravada, larga no meio, fina de novo até o eixo.
        half = 0 if y < 2 or y > 10 else 1 if y < 4 or y > 8 else 2 if y != 6 else 3
        for z in range(3 - half, 4 + half):
            edge = abs(z - 3) == half
            m.set(int(x), y, z, 'polished_insomnia_stone' if edge and half else 'stone_gear[axis=y]')
            if not edge or not half: m.set(int(x) + 1, y, z, 'stone_gear[axis=y]')
    # O anel do eixo, na ponta de cima.
    for y, z in ((12, 2), (12, 4), (13, 1), (13, 5), (14, 1), (14, 5), (15, 2), (15, 4), (16, 3)): m.set(4, y, z, 'polished_insomnia_stone')
    for y in (13, 14):
        for x in (4, 5): m.set(x, y, 3, 'stone_gear[axis=x]')
        for z in (2, 4): m.set(4, y, z, 'air')
    m.set(4, 11, 3, 'polished_insomnia_stone')
    # O chão rachado em volta.
    for x, z, h in ((0, 2, 1), (0, 4, 2), (4, 1, 1), (3, 5, 1), (5, 3, 1)): m.fill(x, 1, z, x, h, z, 'insomnia_stone')
    m.set(6, 0, 1, 'insomnia_stone'); m.set(6, 1, 1, 'clock_hand')
    m.barrel(4, 1, 5, 'fallen_hand')
    m.set(5, 1, 5, 'stone_gear[axis=y]')
    m.save('fallen_hand')


def cloud_nursery():
    """Oito berços de nuvem em espiral, pendurados numa armação de troncos. O baú está no mais alto."""
    m = Model(15, 15, 15)
    clear(m)
    m.fill(0, 0, 0, 14, 0, 14, 'dream_grass_block')
    top = 12
    for x in (1, 13):
        for z in (1, 13): m.fill(x, 0, z, x, top, z, 'dream_log')
    for i in range(2, 13):
        for z in (1, 13): m.set(i, top, z, 'dream_log[axis=x]')
        for x in (1, 13): m.set(x, top, i, 'dream_log[axis=z]')
        m.set(7, top, i, 'stripped_dream_log[axis=z]')
    # Copas nos quatro cantos.
    for cx in (1, 13):
        for cz in (1, 13):
            for y, r in ((top + 1, 1.5), (top + 2, .8)):
                for x in range(15):
                    for z in range(15):
                        if math.hypot(x - cx, z - cz) <= r: m.set(x, y, z, 'dream_leaves[persistent=true]')
    cradles = ((2, 12), (2, 7), (2, 2), (7, 2), (12, 2), (12, 7), (12, 12), (7, 12))
    for i, (cx, cz) in enumerate(cradles):
        y = i + 1
        for x in range(cx - 1, cx + 2):
            for z in range(cz - 1, cz + 2):
                if m.get(x, y, z) == 'dream_log': continue
                m.set(x, y, z, 'dream_wool' if (x, z) == (cx, cz) else 'dense_cloud')
        # Os fios descem da armação até a beira de fora do berço.
        for x, z in ((cx - 1, cz - 1), (cx + 1, cz - 1), (cx - 1, cz + 1), (cx + 1, cz + 1)):
            if (m.get(x, top, z) or 'air') == 'air' or m.get(x, y, z) == 'dream_log': continue
            for h in range(y + 1, top): m.set(x, h, z, 'light_strand')
    # Um degrau de nuvem entre um berço e o seguinte.
    for i, ((ax, az), (bx, bz)) in enumerate(zip(cradles, cradles[1:])):
        for step in (2, 3): m.set(ax + (bx > ax) * step - (bx < ax) * step, i + 2, az + (bz > az) * step - (bz < az) * step, 'dense_cloud')
    m.chest(7, 9, 12, 'cloud_nursery', 'north')
    m.set(7, 0, 7, 'dream_planks'); m.set(7, 1, 7, 'stripped_dream_wood'); m.set(7, 2, 7, 'mc:bell[attachment=floor,facing=south]')
    for x, z in ((5, 5), (9, 9), (9, 5), (5, 9), (4, 11), (10, 3), (6, 8), (10, 7)): m.set(x, 1, z, 'spectral_lavender' if (x + z) % 4 else 'dream_tall_grass')
    for x, z in ((7, 4), (7, 10)): m.set(x, top - 1, z, 'mc:lantern[hanging=true]')
    for x, y, z in ((5, 4, 7), (9, 6, 7), (7, 7, 5)): m.entity(x, y, z, 'cloud_allay')
    m.save('cloud_nursery')


def locked_room():
    """O quarto de uma criança, no meio da floresta. Quem fez não deixou porta."""
    m = Model(13, 11, 13)
    clear(m)
    # Casca de tábua por fora, papel de parede por dentro.
    m.fill(1, 0, 1, 11, 6, 11, 'paralysis_planks')
    m.fill(2, 1, 2, 10, 5, 10, lambda x, y, z: 'mc:light_blue_wool' if (x + z) % 2 else 'dream_wool')
    m.fill(2, 1, 2, 10, 1, 10, 'stripped_dream_wood')
    m.fill(3, 1, 3, 9, 5, 9, 'air')
    m.fill(3, 0, 3, 9, 0, 9, lambda x, y, z: 'dream_planks')
    # Telhado de duas águas.
    for i, y in enumerate(range(7, 11)):
        for z in range(0, 13):
            for x, side in ((i + (i > 0) * 1, 'east'), (12 - i - (i > 0) * 1, 'west')):
                m.set(x, y, z, f'paralysis_stairs[facing={side},half=bottom]')
        m.fill(2 + i, y, 1, 10 - i, y, 1, 'paralysis_planks'); m.fill(2 + i, y, 11, 10 - i, y, 11, 'paralysis_planks')
    m.fill(5, 10, 0, 7, 10, 12, 'paralysis_slab[type=bottom]')
    # Cunhais de tronco: é neles que os Olhos se prendem.
    for x in (1, 11):
        for z in (1, 11): m.fill(x, 0, z, x, 6, z, 'paralysis_log')
    # A luz do quarto acesa, vista de fora.
    for x, z in ((6, 11), (6, 10), (1, 7), (2, 7)): m.fill(x, 2, z, x, 3, z, 'mc:glass')
    # O buraco do telhado, longe da cama.
    m.fill(8, 6, 8, 8, 10, 8, 'air')
    # Cama de gigante, com um vão embaixo.
    m.fill(3, 2, 3, 5, 2, 7, 'dream_planks'); m.fill(3, 3, 3, 5, 3, 7, 'mc:light_blue_wool'); m.fill(3, 3, 3, 5, 3, 4, 'mc:white_wool')
    m.fill(3, 4, 3, 5, 4, 3, 'dream_planks')
    for x, z in ((3, 3), (5, 3), (3, 7), (5, 7)): m.set(x, 1, z, 'stripped_dream_wood')
    # Brinquedos: blocos, uma torre caída e um trenzinho sem trilho.
    m.set(8, 1, 3, 'mc:bookshelf'); m.set(9, 1, 3, 'mc:bookshelf'); m.set(9, 2, 3, 'mc:bookshelf')
    for x, y, z, color in ((9, 1, 6, 'red'), (9, 1, 7, 'yellow'), (9, 2, 6, 'blue'), (8, 1, 7, 'lime')): m.set(x, y, z, f'mc:{color}_wool')
    m.set(6, 1, 9, 'mc:orange_carpet'); m.set(4, 1, 9, 'mc:note_block'); m.set(3, 1, 9, 'mc:jukebox')
    m.set(8, 2, 3, 'mc:lantern')
    m.set(6, 5, 6, 'mc:lantern[hanging=true]')
    m.fill(6, 1, 5, 7, 1, 7, 'mc:pink_carpet')
    m.chest(7, 1, 3, 'locked_room')
    m.entity(11, 2, 12, 'bark_eye'); m.entity(0, 2, 1, 'bark_eye')
    m.entity(4, 1, 5, 'crawling_phantom')
    m.save('locked_room')


def watchmaker_workshop():
    """A oficina de quem consertava o tempo. Três dos relógios ainda funcionam."""
    m = Model(17, 13, 17)
    clear(m)
    m.fill(1, 0, 1, 15, 0, 15, lambda x, y, z: 'polished_insomnia_stone' if x in (1, 15) or z in (1, 15) else 'paralysis_planks' if (x + z) % 5 else 'insomnia_bricks')
    for y in range(1, 7):
        for i in range(1, 16):
            for x, z in ((i, 1), (i, 15), (1, i), (15, i)):
                m.set(x, y, z, 'paralysis_log' if i in (1, 5, 11, 15) else 'insomnia_bricks' if y < 3 else 'paralysis_planks')
    m.fill(1, 7, 1, 15, 7, 15, 'insomnia_bricks')
    # Beiral e telhado baixo, com uma claraboia quebrada.
    for i in range(17):
        for x, z, inward in ((i, 0, 'south'), (i, 16, 'north'), (0, i, 'east'), (16, i, 'west')): m.set(x, 7, z, f'insomnia_brick_stairs[facing={inward},half=bottom]')
    m.fill(3, 8, 3, 13, 8, 13, 'insomnia_brick_slab[type=bottom]')
    m.fill(6, 7, 6, 10, 8, 10, 'air')
    for x in range(6, 11):
        for z in range(6, 11):
            if (x * 3 + z) % 4: m.set(x, 7, z, 'mc:glass')
    # Porta larga e, em cima dela, o mostrador parado que se vê de longe.
    m.fill(7, 1, 15, 9, 4, 15, 'air')
    for x in range(4, 13):
        for y in range(5, 13):
            d = math.hypot(x - 8, y - 8.5)
            if d <= 4.2 and y > 4: m.set(x, y, 15, 'polished_insomnia_stone' if d > 3.2 else 'dream_wool')
    for x, y in ((8, 8), (8, 9), (8, 10), (8, 11), (9, 8), (10, 8)): m.set(x, y, 15, 'stone_gear[axis=y]')
    m.set(8, 8, 16, 'stone_gear[axis=z]')
    # Relógios de parede: moldura de madeira e uma engrenagem no meio.
    for x, z, axis in ((3, 1, 'z'), (13, 1, 'z'), (1, 3, 'x'), (1, 13, 'x'), (15, 3, 'x'), (15, 13, 'x'), (1, 8, 'x'), (15, 8, 'x')):
        for d in (-1, 0, 1):
            for y in (3, 4, 5):
                px, pz = (x + d, z) if axis == 'z' else (x, z + d)
                m.set(px, y, pz, f'stone_gear[axis={axis}]' if d == 0 and y == 4 else 'stripped_dream_wood')
    # Bancadas junto às paredes.
    for z, block in ((4, 'mc:smithing_table'), (5, 'mc:crafting_table'), (6, 'paralysis_planks'), (11, 'paralysis_planks'), (12, 'mc:grindstone[face=floor,facing=east]')): m.set(2, 1, z, block)
    for z, block in ((4, 'mc:bookshelf'), (5, 'mc:bookshelf'), (6, 'mc:bookshelf'), (11, 'mc:bookshelf'), (12, 'mc:bookshelf')):
        m.set(14, 1, z, block)
        if z != 5: m.set(14, 2, z, block)
    m.set(2, 2, 6, 'mc:lantern'); m.set(2, 2, 11, 'stone_gear[axis=x]'); m.set(14, 2, 5, 'mc:lantern')
    for x, z in ((4, 2), (12, 2)): m.set(x, 1, z, 'mc:barrel[facing=up]'); m.set(x, 2, z, 'stone_gear[axis=y]')
    # Um pêndulo parado e engrenagens soltas no chão.
    m.set(8, 6, 11, 'mc:iron_chain[axis=y]'); m.set(8, 5, 11, 'stone_gear[axis=z]')
    for x, z, axis in ((5, 13, 'y'), (12, 13, 'x'), (5, 5, 'y')): m.set(x, 1, z, f'stone_gear[axis={axis}]')
    for x, z in ((5, 8), (11, 8)): m.set(x, 6, z, 'mc:lantern[hanging=true]')
    m.chest(8, 1, 2, 'watchmaker_workshop')
    for x, z in ((8, 5), (5, 9), (11, 9)): m.set(x, 0, z, 'polished_insomnia_stone'); m.entity(x, 1, z, 'cuckoo')
    m.save('watchmaker_workshop')



OPPOSITE = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}


BEAM = 'mc:stripped_pale_oak_log'


def manor_wing(room):
    """A ala alta do Casarão em volta do Quarto: embasamento, paredes de tábua, telhado torto, chaminé e varanda."""
    ox, oy, oz = 6, 4, 7
    w = Model(41, 46, 46); rng = random.Random(11)
    x0, x1, z0, z1, eave = ox - 1, ox + 29, oz - 1, oz + 29, oy + 16
    mid = (x0 + x1) // 2
    brick = lambda x, y, z: 'polished_insomnia_stone' if rng.random() < .22 else 'insomnia_bricks'
    tile = lambda: 'mc:cracked_deepslate_tiles' if rng.random() < .12 else 'mc:deepslate_tiles'
    for x in range(x0, x1 + 1):  # embasamento e paredes
        for z in range(z0, z1 + 1):
            if x not in (x0, x1) and z not in (z0, z1): continue
            a, corner = (x - x0) if z in (z0, z1) else (z - z0), x in (x0, x1) and z in (z0, z1)
            for y in range(0, eave):
                near = min(a, 30 - a)
                if y < 4: block = brick(x, y, z)
                elif near <= (1 if y % 4 < 2 else 0): block = 'polished_insomnia_stone' if y % 2 else 'insomnia_bricks'
                elif y in (4, 12, eave - 1): block = BEAM + '[axis=%s]' % ('x' if z in (z0, z1) else 'z')
                elif a in (3, 11, 19, 27): block = BEAM + '[axis=y]'
                else: block = 'paralysis_planks'
                w.set(x, y, z, block)
    for (x, y, z), block in room.blocks.items(): w.set(x + ox, y + oy, z + oz, block, room.nbt.get((x, y, z)))
    # Janelas: abertas na tábua, com moldura, peitoril e venezianas. Uma em cada três perdeu a sua.
    def window(place, face, axis, a, lit=False):
        """place(a, fora) devolve (x, z), com 0 na parede e 1 à frente dela."""
        for b in range(a, a + 3):
            for y in range(oy + 5, oy + 10):
                x, z = place(b, 0)
                if lit: w.set(x, y, z, 'lit_window')
                else: w.blocks.pop((x, y, z))
            x, z = place(b, 1)
            w.set(x, oy + 4, z, f'mc:deepslate_tile_stairs[facing={OPPOSITE[face]},half=top]'); w.set(x, oy + 10, z, 'mc:deepslate_tile_slab[type=bottom]')
        for b in (a - 1, a + 3):
            for y in range(oy + 5, oy + 10): x, z = place(b, 0); w.set(x, y, z, BEAM + '[axis=y]')
        shut = rng.random() < .3
        for b, closed in ((a - 1, False), (a + 3, False), (a, shut)):
            lost = rng.randrange(5) if rng.random() < .4 else 9
            for k in range(5):
                x, z = place(b, 1)
                if k != lost: w.set(x, oy + 5 + k, z, f'mc:warped_trapdoor[facing={face},half=bottom,open=true]')
    for a in (5, 21):
        window(lambda b, out: (b, z0 - out), 'north', 'x', ox + a)
        window(lambda b, out: (x0 - out, b), 'west', 'z', oz + a)
        window(lambda b, out: (x1 + out, b), 'east', 'z', oz + a)
    window(lambda b, out: (b, z1 + out), 'south', 'x', ox + 5, True)
    # Telhado: duas águas íngremes, com a barra mais aberta. A cumeeira serpenteia e afunda no meio.
    def height(x, z):
        ridge = mid + 1.6 * math.sin(z / 8) + 1
        far = abs(x - ridge); sag = 1.8 * math.sin(math.pi * (z - z0) / (z1 - z0))
        span = 17.5
        t = max(0, span - far)
        return eave - 1 + (t * .8 if t < 4 else 3.2 + (t - 4) * 1.32) - (sag * t / span)
    for z in range(z0 - 2, z1 + 3):
        for x in range(x0 - 2, x1 + 3):
            top = round(height(x, z)); low = min(top, *(round(height(min(max(x + dx, x0 - 2), x1 + 2), min(max(z + dz, z0 - 2), z1 + 2))) + 1 for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1))))
            for y in range(max(low, top - 3), top + 1):
                if (x, y, z) not in w.blocks: w.set(x, y, z, tile())
            if x0 <= x <= x1 and z in (z0, z1):  # empena
                for y in range(eave, max(low, top - 3)):
                    beam = y in (eave, eave + 7) or abs(x - mid) in (5, 10)
                    w.set(x, y, z, (BEAM + '[axis=%s]' % ('x' if y in (eave, eave + 7) else 'y')) if beam else 'paralysis_planks')
        ridge = max(range(x0, x1 + 1), key=lambda x: height(x, z))
        if (z - z0) % 4 == 0: w.set(ridge, round(height(ridge, z)) + 1, z, 'mc:deepslate_tile_wall')
    for z, out in ((z0, -1), (z1, 1)):  # óculo aceso em cada empena
        for dx in range(-3, 4):
            for dy in range(-3, 4):
                r = math.hypot(dx, dy)
                if r < 2.6: w.set(mid + dx, eave + 11 + dy, z, 'lit_window' if dx and dy else 'paralysis_log[axis=%s]' % ('y' if not dx else 'x'))
                elif r < 3.7: w.set(mid + dx, eave + 11 + dy, z, 'polished_insomnia_stone')
    for side in (-1, 1):  # águas-furtadas
        for zc in (oz + 7, oz + 21):
            face = x0 + 3 if side < 0 else x1 - 3
            for d in range(9):
                for dz in range(-3, 4):
                    x, crest = face - side * d, eave + 11 - abs(dz) - (abs(dz) == 3)
                    for y in range(eave + 1, crest + 1):
                        if y <= height(x, zc + dz): continue
                        if y >= crest - 1: w.set(x, y, zc + dz, tile())
                        elif abs(dz) == 2 or d == 0 and abs(dz) < 2: w.set(x, y, zc + dz, 'lit_window' if d == 0 and abs(dz) < 2 and eave + 4 <= y <= eave + 8 and dz else BEAM + '[axis=y]' if abs(dz) == 2 or not dz else 'paralysis_planks')
    for y in range(0, 45):  # chaminé que pende para fora
        lean = (y > 12) + (y > 24) + (y > 33) - (y > 39)
        cx, cz = x0 - 1 - lean + (y > 20) * 2, oz + 14
        r = 2 if y < 9 or y in (42, 43) else 1
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                spot = (cx + dx, y, cz + dz)
                if not 0 <= spot[0] < 41 or w.get(*spot) and spot[0] >= ox: continue
                if y == 44 and (dx, dz) != (0, 0): w.set(*spot, 'insomnia_brick_wall') if abs(dx) == abs(dz) else None
                elif y == 44: w.set(*spot, 'mc:campfire[lit=true,signal_fire=true]')
                else: w.set(*spot, brick(*spot))
    # Varanda da porta, com telheiro e escada.
    dx0, dx1, front = ox + 14 + 7, ox + 14 + 9, z1 + 1
    for x in range(dx0, dx1 + 1):
        for y in range(oy + 1, oy + 6): w.blocks.pop((x, y, z1), None)
        w.set(x, oy, z1, 'paralysis_planks'); w.set(x, oy + 6, z1, BEAM + '[axis=x]')
    for x in range(dx0 - 4, dx1 + 4):
        for z in range(front, front + 6):
            w.set(x, oy, z, 'paralysis_planks')
            rail = x in (dx0 - 4, dx1 + 3) or z == front + 5
            if rail and not (x == dx0 - 4 and front + 1 <= z <= front + 3): w.set(x, oy + 1, z, 'paralysis_fence')
            if x in (dx0 - 4, dx1 + 3) and z in (front, front + 5):
                for y in range(0, oy + 8):
                    if y != oy: w.set(x, y, z, BEAM + '[axis=y]')
    for x in range(dx0 - 5, dx1 + 5):
        for z in range(front, front + 7):
            k = (z - front) // 2
            w.set(x, oy + 10 - k, z, tile() if (z - front) % 2 == 0 else 'mc:deepslate_tile_slab[type=bottom]')
            if x in (dx0 - 4, dx1 + 3) and z < front + 6:
                for y in range(oy + 8, oy + 10 - k): w.set(x, y, z, 'paralysis_planks')
    for x in (dx0 - 1, dx1 + 1): w.set(x, oy + 7, front + 5 - 1, 'mc:soul_lantern[hanging=true]'); w.set(x, oy + 8, front + 4, 'paralysis_fence')
    for k in range(4):
        for z in range(front + 1, front + 4):
            x, y = dx0 - 5 - k, oy - k
            w.set(x, y, z, 'paralysis_stairs[facing=east]')
            for under in range(y): w.set(x, under, z, 'insomnia_bricks')
    # Raízes que sobem do chão e abraçam o embasamento.
    for _ in range(26):
        side, a, y = rng.randrange(4), rng.randrange(2, 29), 0
        out = {0: lambda a: (x0 + a, z0 - 1), 1: lambda a: (x0 - 1, z0 + a), 2: lambda a: (x1 + 1, z0 + a), 3: lambda a: (x0 + a, z1 + 1)}[side]
        for _ in range(rng.randrange(4, 12)):
            x, z = out(a)
            if w.get(x, y, z): break
            w.set(x, y, z, 'paralysis_wood')
            if rng.random() < .62: y += 1
            else: a = min(29, max(1, a + rng.choice((-1, 1))))
    return w


def bedroom():
    """Quarto Gigante, dentro da ala alta do Casarão. As posições repetem RoomLayout.java; aqui o meio do piso é (14, 0, 14), e no arquivo, (20, 4, 21)."""
    c, edge, top = 14, 28, 15
    m = Model(29, 16, 29)
    m.fill(0, 0, 0, edge, top, edge, lambda x, y, z: 'sealed_planks' if y in (0, top) else 'air')
    for x in range(edge + 1):
        for z in range(edge + 1):
            if x in (0, edge) or z in (0, edge):
                for y in range(1, top): m.set(x, y, z, 'sealed_planks' if y == 1 else 'sealed_striped_wallpaper' if y < 10 else 'sealed_faded_wallpaper')
    for a in (5, 6, 7, 21, 22, 23):  # janelas ao norte, leste e oeste
        for y in range(5, 10):
            m.set(a, y, 0, 'sealed_window'); m.set(0, y, a, 'sealed_window'); m.set(edge, y, a, 'sealed_window')
    m.fill(c + 7, 1, edge, c + 9, 5, edge, 'air')  # porta
    # Relevo: pilares, cornija sobre o papel listrado, peitoril e vigas. Nada disso passa de um bloco para dentro.
    for a in range(-13, 14):
        for x, z in ((a, -13), (a, 13), (-13, a), (13, a)):
            m.set(c + x, 10, c + z, 'sealed_planks')
            if abs(a) in (5, 11): m.fill(c + x, 1, c + z, c + x, top - 1, c + z, 'sealed_planks')
            if 6 <= abs(a) <= 10 and z != 13: m.set(c + x, 4, c + z, 'sealed_planks')
        for z in (-9, -3, 3, 9): m.set(c + a, top - 1, c + z, 'sealed_planks')
    m.fill(c - 5, 0, c + 1, c + 5, 0, c + 9, lambda x, y, z: 'sealed_striped_wallpaper' if x in (c - 5, c + 5) or z in (c + 1, c + 9) else 'sealed_patchwork')  # tapete
    for y, row in enumerate(('PPPPP', 'BBBBB', 'BB.LB', 'PPPPP', 'BBB.B', 'BBBBB', 'PPPPP'), 1):  # estante, a oeste do armário sul
        for x, mark in enumerate(row):
            if mark != '.': m.set(c - 10 + x, y, c + 13, {'P': 'sealed_planks', 'B': 'sealed_books', 'L': 'sealed_letter_block'}[mark])
    for x, y, z in ((11, 1, 11), (11, 2, 11), (11, 1, 10), (10, 1, 12), (-9, 1, 10)): m.set(c + x, y, c + z, 'sealed_letter_block')
    m.set(c - 11, 2, c - 9, 'giant_rocking_horse[facing=south]')  # um modelo só vai de 1 bloco abaixo a 2 acima do seu
    for x, y, z in ((-11, 1, -10), (-11, 1, -8), (-11, 1, -9)): m.set(c + x, y, c + z, 'mc:barrier')
    m.fill(c + 8, 1, c - 12, c + 12, 3, c - 10, 'mc:barrier')  # baú: o que se vê é de Hideout
    for x, z in ((13, 0), (0, 13), (-13, 0)):  # armários: moldura; as portas são de Hideout
        for across in range(-2, 3):
            for out in range(2):
                for y in range(1, 8):
                    dx, dz = (across, -out if z > 0 else out) if z else (-out if x > 0 else out, across)
                    m.set(c + x + dx, y, c + z + dz, 'sealed_planks' if abs(across) == 2 or y == 7 else 'air')
    m.fill(c - 3, 3, c - 11, c + 3, 3, c - 4, 'sealed_patchwork')  # cama, encostada na parede
    m.fill(c - 3, 1, c - 13, c + 3, 6, c - 12, 'sealed_planks')
    for x in (c - 3, c + 3):
        m.fill(x, 1, c - 4, x, 4, c - 4, 'sealed_planks')
        m.set(x, 7, c - 12, 'sealed_letter_block')
    for x in (c - 2, c - 1, c + 1, c + 2): m.set(x, 4, c - 11, 'sealed_pillow')
    for x in (-7, 7):
        for z in (-8, 0, 8):
            for part in range(3): m.set(c + x, 1 + part, c + z, f'giant_lamp[lit=true,part={part}]')
    m.set(c, 1, c + 7, 'music_box[facing=south]')
    return m


def giant_room(): manor_wing(bedroom()).save('giant_room')


if __name__ == '__main__':
    giant_room()
    forgotten_bed()
    empty_pen()
    for n in range(1, 7): statue_circle(n)
    fallen_hand()
    cloud_nursery()
    locked_room()
    watchmaker_workshop()
    for n in range(1, 6):
        for k in 'ab': tower_floor(n, k)
    tower_tip()
    gazebo()
    # Os antigos ficam: um lugar pela metade num mundo começado termina com a casca que tinha.
    windmill().save('windmill')
    observatory().save('observatory')
    windmill_restored().save('windmill_restored')
    observatory_restored().save('observatory_restored')
    crypt_face().save('crypt_face')
    marker()
