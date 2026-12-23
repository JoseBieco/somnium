"""Gera os modelos .nbt das estruturas. Rodar da raiz do projeto: python docs/ferramentas/estruturas.py
O lado sul (z maior) é a porta. Posição não escrita fica como o terreno estava; use 'air' para abrir espaço."""
import gzip
import os
import random
import struct

OUT = 'common/src/main/resources/data/somnium/structure/'
TEST = 'fabric/src/gametest/resources/data/somnium-test/structure/'
DATA_VERSION = 5141
SIDES = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}


class Byte(int): pass


class Doubles(list): pass


def tag_id(v):
    if isinstance(v, (Byte, bool)): return 1
    if isinstance(v, int): return 3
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
    if k == 6: return struct.pack('>d', v)
    if k == 8: return text(v)
    if k == 9: return struct.pack('>bi', tag_id(v[0]) if v else 0, len(v)) + b''.join(map(payload, v))
    return b''.join(struct.pack('>b', tag_id(x)) + text(n) + payload(x) for n, x in v.items()) + b'\0'


def parse(block):
    """'dream_slab[type=top]' vira (id completo, propriedades). Sem prefixo é do mod; 'mc:' é do jogo."""
    name, _, props = block.partition('[')
    name = 'minecraft:air' if name == 'air' else 'minecraft:' + name[3:] if name.startswith('mc:') else 'somnium:' + name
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
        self.set(x, y, z, f'mc:chest[facing={facing}]', {'id': 'minecraft:chest', 'LootTable': 'somnium:chests/' + loot})

    def entity(self, x, y, z, name, **nbt):
        """Em pé no centro do bloco. Sem a marca de persistente, o mob some a 128 blocos do jogador."""
        self.entities.append(((x + .5, float(y), z + .5), {'id': 'somnium:' + name, 'PersistenceRequired': Byte(1), **nbt}))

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
    m.save('windmill')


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
    m.save('observatory')


NW, SE = (1, 1), (12, 12)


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


if __name__ == '__main__':
    for n in range(1, 6):
        for k in 'ab': tower_floor(n, k)
    tower_tip()
    gazebo()
    windmill()
    observatory()
    marker()
