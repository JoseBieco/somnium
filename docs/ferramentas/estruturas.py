"""Gera os modelos .nbt das estruturas. Rodar da raiz do projeto: python docs/ferramentas/estruturas.py
O lado sul (z maior) é a porta. Posição não escrita fica como o terreno estava; use 'air' para abrir espaço."""
import gzip
import os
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


if __name__ == '__main__':
    marker()
