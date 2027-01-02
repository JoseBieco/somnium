"""Gera os três modelos do Casarão dos Armários. Rodar da raiz do projeto: python docs/ferramentas/casarao.py
Planta de 48x48, com a porta ao sul. A ala do Quarto Gigante entra pronta, por cima, deslocada de DX e DZ.
Alturas a partir da base: térreo 0, 1º andar FIRST, galeria UP, piso do Quarto UP + 4."""
import math
import random

from estruturas import BEAM, Byte, Model, OPPOSITE, bedroom, manor_wing

DX, DZ, FIRST, UP = 4, 1, 7, 14
X0, X1, Z0, Z1 = 9, 39, 7, 37  # paredes de fora, no prumo das da ala
WALL_X, WALL_Z = 19, 15  # paredes de dentro: a oeste do hall e ao norte dele
TOWER, TOWER_R, TOWER_TOP = (42, 36), 4, 34
OAK = 'mc:stripped_dark_oak_log'  # por dentro: a viga clara de fora pesaria demais
SHAFT = (8, 22)  # por dentro da chaminé
POSTS = (3, 11, 19, 27)
PLANKS, BRICK, STONE, TILES = 'paralysis_planks', 'insomnia_bricks', 'polished_insomnia_stone', 'mc:deepslate_tiles'


def reach(x, z): return math.hypot(x - TOWER[0], z - TOWER[1])


def timber(a, y, along):
    """O bloco da parede de tábua e viga em {@code a} blocos da quina. y é a altura no andar."""
    if min(a, 30 - a) == 0: return STONE if y % 2 else BRICK
    if y == 0: return BEAM + f'[axis={along}]'
    return BEAM + '[axis=y]' if a in POSTS else PLANKS


def free(m, x, y, z, block):
    """Só onde a casa ainda não chegou."""
    if m.get(x, y, z) is None: m.set(x, y, z, block)


SPIRAL = [(-2, -1), (-2, -2), (-1, -2), (0, -2), (1, -2), (2, -2), (2, -1), (2, 0), (2, 1), (2, 2), (1, 2), (0, 2), (-1, 2), (-2, 2), (-2, 1), (-2, 0)]
WAY = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}


def spiral(m, base):
    """A escada da torre dá uma volta e pouco em torno de um miolo, até a sala do alto."""
    cx, cz = TOWER
    for x in range(-1, 2):
        for z in range(-1, 2):
            for y in range(max(0, base), min(22, base + m.size[1])): m.set(cx + x, y - base, cz + z, PLANKS if y == 21 else BEAM + '[axis=y]' if x and z else 'faded_wallpaper')
    for i in range(1, 22):
        (x, z), (x1, z1) = SPIRAL[i % 16], SPIRAL[(i + 1) % 16]
        for y, block in ((i, f'paralysis_stairs[facing={WAY[x1 - x, z1 - z]}]'), (i - 1, PLANKS)):
            if base <= y < base + m.size[1] and (y > 0): m.set(cx + x, y - base, cz + z, block)


def tower(m, base):
    """O trecho da torre que cai neste modelo. base é a altura dele na casa."""
    cx, cz = TOWER
    for x in range(cx - 6, min(48, cx + 7)):
        for z in range(cz - 6, cz + 7):
            d = reach(x, z)
            for y in range(max(0, base), min(TOWER_TOP + 14, base + m.size[1])):
                here = m.get(x, y - base, z)
                if here and 'sealed' in here: continue
                if y < TOWER_TOP:
                    if d > TOWER_R + .4: continue
                    band, floor = y % FIRST == 0 and y <= 21, y in (0, 21)
                    if d > TOWER_R - .7:
                        lit = (x == cx or z == cz) and y % FIRST in (3, 4) or y in range(25, 30) and (x == cx or z == cz)
                        m.set(x, y - base, z, 'lit_window' if lit else BRICK if y < 3 else BEAM + '[axis=y]' if band or abs(abs(x - cx) - abs(z - cz)) < 1 else PLANKS)
                    elif x == X1 and FIRST <= y < UP and here: continue
                    elif y == 21 and (x - cx, z - cz) in SPIRAL[1:6]: m.set(x, y - base, z, 'air')  # por onde se chega de cabeça livre
                    elif max(abs(x - cx), abs(z - cz)) == 3 and 0 < y < 21 and x > X1: m.set(x, y - base, z, 'air' if y % FIRST in (3, 4) and (x == cx or z == cz) else 'faded_wallpaper')
                    else: m.set(x, y - base, z, PLANKS if floor else 'air')
                elif d < (TOWER_R + 1.6) * (1 - (y - TOWER_TOP) / 14): m.set(x, y - base, z, TILES)
    spiral(m, base)
    if base:  # a sala do alto: alguém ficava aqui vigiando a trilha
        m.set(cx - 1, 22 - base, cz + 2, 'paralysis_stairs[facing=north]'); m.set(cx + 1, 22 - base, cz + 2, 'bedside_table[facing=north,open=false]'); m.set(cx + 1, 23 - base, cz + 2, 'mc:candle[candles=2,lit=true]')
        m.set(cx + 3, 22 - base, cz + 1, 'letter_block')


def window(m, place, face, a, y):
    """Vão de 3x4 com peitoril e verga. place(a, fora) devolve (x, z)."""
    for b in range(a, a + 3):
        x, z = place(b, 0)
        for k in range(4): m.set(x, y + k, z, 'lit_window')
        x, z = place(b, 1)
        opposite = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}[face]
        m.set(x, y - 1, z, f'mc:deepslate_tile_stairs[facing={opposite},half=top]'); m.set(x, y + 4, z, 'mc:deepslate_tile_slab[type=bottom]')
    for i, b in enumerate((a - 1, a + 3)):  # venezianas; uma em cada quatro perdeu uma tábua
        for k in range(4):
            if (a * 7 + y * 3 + i * 5) % 4 or k != a % 4: free(m, place(b, 1)[0], y + k, place(b, 1)[1], f'mc:warped_trapdoor[facing={face},half=bottom,open=true]')


def lower():
    m = Model(48, UP, 48)
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            edge = x in (X0, X1) or z in (Z0, Z1)
            for y in range(UP):
                a, along = (x - X0, 'x') if z in (Z0, Z1) else (z - Z0, 'z')
                inner = x == WALL_X and z > WALL_Z or z == WALL_Z
                inside = WALL_X < x < X1 and WALL_Z < z < Z1
                mezzanine = inside and z <= WALL_Z + 5 and (x <= 24 or x >= 34)
                if edge: block = (BRICK if y < 3 else timber(a, y % FIRST, along))
                elif y == 0: block = PLANKS
                elif inner: block = PLANKS if y % FIRST else OAK + f"[axis={'x' if z == WALL_Z else 'z'}]"
                elif y == FIRST and (not inside or mezzanine): block = PLANKS
                else: block = 'air'
                m.set(x, y, z, block)
    west, east = (lambda b, out: (X0 - out, b)), (lambda b, out: (X1 + out, b))
    north, south = (lambda b, out: (b, Z0 - out)), (lambda b, out: (b, Z1 + out))
    for y in (2, FIRST + 2):
        for a in (15, 23, 31): window(m, north, 'north', a, y)
        for a in (10, 18, 26): window(m, east, 'east', a, y)
        window(m, west, 'west', 10, y)
    window(m, west, 'west', 28, FIRST + 2)
    window(m, south, 'south', 23, 2); window(m, south, 'south', 13, 2)
    # Vãos: porta da frente, galeria, jantar, biblioteca, corredor.
    m.fill(30, 1, Z1, 32, 4, Z1, 'air'); m.fill(12, FIRST + 1, Z1, 14, FIRST + 4, Z1, 'air')
    m.fill(WALL_X, 1, 28, WALL_X, 4, 30, 'air'); m.fill(22, 1, WALL_Z, 24, 4, WALL_Z, 'air')
    for x in (21, 35): m.fill(x, FIRST + 1, WALL_Z, x + 2, FIRST + 4, WALL_Z, 'air')
    m.fill(12, FIRST + 1, WALL_Z, 16, FIRST + 5, WALL_Z, 'air')
    # Escada do hall: um lance até o patamar, e dois que se afastam.
    m.fill(27, 1, 16, 31, 4, 21, PLANKS)
    for k in range(3):
        m.fill(28, 1, 24 - k, 30, k + 1, 24 - k, PLANKS); m.fill(28, k + 1, 24 - k, 30, k + 1, 24 - k, 'paralysis_stairs[facing=north]')
    for k in range(2):
        for x, face in ((26 - k, 'west'), (32 + k, 'east')):
            m.fill(x, 1, 17, x, 4 + k, 19, PLANKS); m.fill(x, 5 + k, 17, x, 5 + k, 19, f'paralysis_stairs[facing={face}]')
    for x in (*range(20, 25), *range(34, 39)): m.set(x, FIRST + 1, 20, 'paralysis_fence')
    for x in (24, 34):
        for z in (16,): m.set(x, FIRST + 1, z, 'paralysis_fence')
    # Chaminé, da lareira do jantar até a ala. Na do corredor há uma escada.
    m.fill(6, 0, 20, 8, UP - 1, 24, BRICK)
    m.fill(8, 1, 21, X0, 2, 23, 'air'); m.fill(X0, FIRST + 1, 21, X0, FIRST + 2, 23, 'air')
    for y in range(FIRST + 1, UP): m.set(SHAFT[0], y, SHAFT[1], 'mc:ladder[facing=east]')
    # Cozinha, encostada no jantar.
    for x in range(1, X0):
        for z in range(25, 37):
            for y in range(7):
                edge = x == 1 or z in (25, 36)
                m.set(x, y, z, BRICK if edge and y < 3 else PLANKS if edge or y == 0 else 'air')
            top = 7 + min(z - 24, 37 - z)
            for y in range(7, top + 1): m.set(x, y, z, TILES if y > top - 2 else PLANKS if x == 1 else 'air')
    m.fill(X0, 1, 30, X0, 3, 31, 'air'); m.fill(1, 2, 30, 1, 4, 31, 'lit_window')
    # Galeria: plataforma na porta do corredor e o começo da subida.
    m.fill(10, FIRST, 38, 15, FIRST, 42, PLANKS)
    for x, z in ((10, 42), (15, 42), (10, 38)): m.fill(x, 0, z, x, FIRST - 1, z, BEAM + '[axis=y]')
    for x in range(10, 16): m.set(x, FIRST + 1, 42, 'paralysis_fence')
    for z in range(38, 42): m.set(10, FIRST + 1, z, 'paralysis_fence')
    for x in range(16, 22): climb(m, x, x - 8)
    # Os postes da varanda descem até o chão e fazem o alpendre.
    for x in (27, 36):
        for z in (38, 43): m.fill(x, 0, z, x, UP - 1, z, BEAM + '[axis=y]')
    m.fill(27, 0, 38, 36, 0, 43, 'insomnia_bricks')
    m.fill(26, FIRST, 38, 37, FIRST, 44, 'mc:deepslate_tile_slab[type=bottom]')
    tower(m, 0)
    m.fill(X1 - 1, 1, 34, X1, 4, 35, 'air')
    facade(m, (north, south, west, east))
    lining(m)
    hall(m); dining(m); kitchen(m); library(m); corridor(m)
    return m


def facade(m, sides):
    """Embasamento gasto, tábuas remendadas, pilares por fora e uma cinta entre os andares."""
    rng = random.Random(17)
    for (x, y, z), block in list(m.blocks.items()):
        if not (x in (X0, X1) and Z0 <= z <= Z1 or z in (Z0, Z1) and X0 <= x <= X1): continue
        roll = rng.random()
        if block == BRICK: m.set(x, y, z, 'mc:cracked_deepslate_tiles' if roll < .3 - .08 * y else STONE if roll > .85 else BRICK)
        elif block == PLANKS and roll < (.2 if y < 5 else .05): m.set(x, y, z, 'mc:warped_planks' if roll < .06 else 'mc:dark_oak_planks')
    north, south, west, east = sides
    for place, face, posts in ((north, 'north', (12, 20, 28, 36)), (south, 'south', (20, 28, 36)), (west, 'west', (15,)), (east, 'east', (15, 23, 31))):
        opposite = OPPOSITE[face]
        for a in posts:
            x, z = place(a, 1)
            for y in range(UP): free(m, x, y, z, STONE if y < 3 else BEAM + '[axis=y]')
        for a in range(Z0 if face in ('west', 'east') else X0, (Z1 if face in ('west', 'east') else X1) + 1):
            x, z = place(a, 1); free(m, x, FIRST, z, f'mc:deepslate_tile_stairs[facing={opposite},half=top]'); free(m, x, 0, z, STONE)
    for x in range(30, 33): m.set(x, 5, Z1, 'lit_window')
    m.set(31, 6, 41, 'mc:lantern[hanging=true]')
    for x in (28, 35): m.set(x, 1, 39, 'mc:potted_dead_bush')
    for x, z in ((29, 42), (34, 42)): m.set(x, 1, z, 'mc:candle[candles=3,lit=true]')


def paper(rng, y, kinds):
    """Rodapé de tábua, papel de parede, e mais rasgo perto do chão."""
    if y % FIRST == 1: return PLANKS
    if y % FIRST == 6: return 'polished_insomnia_stone' if y < FIRST else OAK + '[axis=x]'
    return rng.choice(kinds) if rng.random() > (.28 if y % FIRST == 2 else .08) else 'torn_wallpaper'


def lining(m):
    """Uma casca por dentro das paredes de fora, com a janela funda, e papel nas paredes de dentro."""
    rng = random.Random(23)
    kinds = lambda x, y, z: ('striped_wallpaper',) if y < FIRST and x < WALL_X or x > WALL_X and z > WALL_Z else ('faded_wallpaper', 'faded_wallpaper', 'striped_wallpaper')
    for x in range(X0 + 1, X1):
        for z in range(Z0 + 1, Z1):
            wall = [(x + dx, z + dz) for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1)) if x + dx in (X0, X1) or z + dz in (Z0, Z1)]
            for y in range(1, UP):
                here = m.get(x, y, z)
                if wall:
                    if here == 'air' and not (x > 37 and z > 32) and all(m.get(a, y, b) not in ('air', 'lit_window') for a, b in wall): m.set(x, y, z, paper(rng, y, kinds(x, y, z)))
                elif (x == WALL_X and z > WALL_Z or z == WALL_Z) and here == PLANKS and y != FIRST: m.set(x, y, z, OAK + '[axis=y]' if (x + z) % 6 == 0 else paper(rng, y, kinds(x, y, z)))


def rug(m, x0, y, z0, x1, z1):
    """Retalhos no lugar do piso, com o canto comido."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x, z) != (x1, z1): m.set(x, y, z, 'patchwork')


def wardrobe(m, x, y, z, facing, **data):
    nbt = {'id': 'somnium_insomnia_plane:furniture', **data}
    m.set(x, y, z, f'wardrobe[facing={facing},half=lower,open=0]', nbt); m.set(x, y + 1, z, f'wardrobe[facing={facing},half=upper,open=0]')


def lamp(m, x, y, z):
    for k in range(3): m.set(x, y + k, z, f'giant_lamp[part={k},lit=false,golden=false]')


def beams(m, y, along, x0, x1, z0, z1, at):
    for k in at:
        for x, z in ([(a, k) for a in range(x0, x1 + 1)] if along == 'x' else [(k, b) for b in range(z0, z1 + 1)]):
            if m.get(x, y, z) == 'air': m.set(x, y, z, OAK + f'[axis={along}]')


def hall(m):
    """Foco: o lustre caído. Quem morava aqui está nos quadros, sem rosto."""
    for x in range(WALL_X + 1, X1):
        for z in range(WALL_Z + 1, Z1):
            if m.get(x, 0, z) == PLANKS: m.set(x, 0, z, 'checkered_tiles')
    rug(m, 28, 0, 25, 30, 34)
    beams(m, UP - 1, 'x', WALL_X + 1, X1 - 1, 0, 0, (22, 27, 32))
    cx, cz = 24, 28
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            r = abs(dx) + abs(dz)
            if r <= 3: m.set(cx + dx, 0, cz + dz, 'mc:cracked_deepslate_tiles')
            if r == 2 and dx * dz == 0: m.set(cx + dx, 1, cz + dz, 'mc:candle[candles=3,lit=%s]' % str(dx < 0 or dz > 0).lower())
            elif r == 1 or r == 0: m.set(cx + dx, 1, cz + dz, OAK + f"[axis={'x' if dx else 'z' if dz else 'y'}]")
    m.fill(cx, 2, cz, cx, 3, cz, 'mc:iron_chain[axis=y]'); m.fill(cx, 11, 27, cx, 12, 27, 'mc:iron_chain[axis=y]')
    for x, z in ((cx + 2, cz + 2), (cx - 1, cz - 3)): m.set(x, 1, z, 'spectral_cobweb')
    for i, x in enumerate((27, 28, 30, 31)): m.set(x, 6 + (i in (1, 2)), WALL_Z + 1, f'picture_frame[facing=south,image={(0, 1, 5, 2)[i]}]')
    m.set(29, 7, WALL_Z + 1, 'picture_frame[facing=south,image=4]')
    for z, y, i in ((19, 3, 3), (22, 3, 0), (25, 4, 1), (33, 3, 5)): m.set(WALL_X + 1, y, z, f'picture_frame[facing=east,image={i}]')
    for z, y, i in ((22, 3, 2), (24, 4, 1), (30, 3, 4), (24, 10, 0)): m.set(X1 - 2, y, z, f'picture_frame[facing=west,image={i}]')
    # Entrada: um guarda-roupa para os casacos, banco e a correspondência que ninguém abriu.
    wardrobe(m, 26, 1, 35, 'north'); m.set(27, 1, 35, 'bedside_table[facing=north,open=true]'); m.set(27, 2, 35, 'mc:candle[candles=1,lit=true]')
    for x in (22, 23): m.set(x, 1, 35, 'paralysis_stairs[facing=south]')
    m.set(36, 1, 28, 'paralysis_stairs[facing=west]'); m.set(36, 1, 27, 'bedside_table[facing=west,open=false]'); m.set(36, 2, 27, 'mc:potted_dead_bush')
    for x in (24, 34): m.set(x, FIRST + 2, 20, 'mc:candle[candles=3,lit=true]')
    for x in (27, 31): m.set(x, 5, 21, 'paralysis_fence'); m.set(x, 6, 21, 'mc:lantern[hanging=false]')
    m.entity(23, 1, 20, 'patched_bear')
    m.set(21, 1, 17, 'letter_block'); m.set(22, 1, 17, 'letter_block'); m.set(21, 2, 17, 'letter_block'); m.set(37, 1, 17, 'mc:decorated_pot')
    m.set(36, 1, 18, 'spectral_cobweb')


def dining(m):
    """Foco: a mesa de seis lugares, posta, com as cadeiras viradas para a parede."""
    beams(m, 6, 'x', X0 + 2, WALL_X - 1, 0, 0, (18, 24, 30))
    rug(m, 12, 0, 20, 16, 32)
    for x in range(13, 16):
        for z in range(22, 31): m.set(x, 1, z, 'paralysis_slab[type=top]')
    for x in (13, 15):
        for z in (22, 30): m.set(x, 1, z, 'paralysis_fence')
    for z in range(22, 31): m.set(14, 2, z, 'mc:white_carpet')
    m.set(14, 2, 26, 'mc:cake[bites=2]')
    for z in (23, 29): m.set(14, 2, z, 'mc:candle[candles=4,lit=true]')
    for z in (23, 26, 29): m.set(12, 1, z, 'paralysis_stairs[facing=east]'); m.set(16, 1, z, 'paralysis_stairs[facing=west]'); m.set(13, 2, z, 'mc:flower_pot'); m.set(15, 2, z, 'mc:flower_pot')
    for x in (12, 15): m.set(x, 1, 16, 'bedside_table[facing=south,open=false]')
    m.set(13, 1, 16, 'mc:barrel[facing=south]'); m.set(14, 1, 16, 'mc:barrel[facing=south]'); m.set(13, 2, 16, 'mc:decorated_pot'); m.set(15, 2, 16, 'mc:candle[candles=2,lit=true]')
    for x, i in ((12, 0), (14, 5), (16, 1)): m.set(x, 4, 16, f'picture_frame[facing=south,image={i}]')
    m.set(8, 1, 22, 'mc:campfire[lit=false,signal_fire=false]')
    for z in range(20, 25): m.set(X0 + 2, 3, z, 'mc:deepslate_tile_slab[type=top]')
    m.set(X0 + 2, 4, 20, 'mc:candle[candles=1,lit=true]'); m.set(X0 + 2, 4, 24, 'mc:decorated_pot')
    m.chest(17, 1, 35, 'manor_common', 'north'); m.set(16, 1, 35, 'mc:barrel[facing=up]'); m.set(18, 5, 35, 'spectral_cobweb')


def kitchen(m):
    """Foco: o fogão. Alguém pequeno comia sozinho no canto."""
    for x in range(2, X0):
        for z in range(26, 36): m.set(x, 0, z, 'porcelain_tiles')
    for x in range(2, X0):
        for y in (2, 3): m.set(x, y, 25, 'porcelain_tiles')
    for x, block in ((2, 'mc:barrel[facing=south]'), (3, STONE), (4, 'mc:smoker[facing=south,lit=false]'), (5, 'mc:furnace[facing=south,lit=false]'), (6, STONE), (7, 'mc:water_cauldron[level=2]'), (8, 'mc:barrel[facing=south]')): m.set(x, 1, 26, block)
    m.set(3, 2, 26, 'mc:flower_pot'); m.set(6, 2, 26, 'mc:candle[candles=2,lit=true]'); m.fill(2, 4, 26, 8, 4, 26, 'paralysis_slab[type=bottom]')
    for x in (2, 5, 7): m.set(x, 5, 26, 'mc:decorated_pot' if x != 5 else 'mc:potted_dead_bush')
    m.set(3, 1, 34, 'paralysis_fence'); m.set(3, 2, 34, 'mc:white_carpet'); m.set(4, 1, 34, 'paralysis_stairs[facing=east]')
    m.set(2, 1, 35, 'spectral_cobweb'); m.set(8, 1, 35, 'mc:barrel[facing=up]'); m.set(8, 2, 35, 'mc:barrel[facing=north]'); m.set(7, 1, 35, 'mc:composter')
    beams(m, 6, 'x', 2, 8, 0, 0, (28, 33)); m.set(5, 5, 33, 'mc:lantern[hanging=true]')


def library(m):
    """Foco: a poltrona sob a luz, com a caixinha de música ao lado."""
    rng = random.Random(29)
    beams(m, 6, 'z', 0, 0, 8, 14, (14, 20, 26, 32))
    for x in range(X0 + 1, X1):
        for z, skip in ((8, (15, 16, 17, 23, 24, 25, 31, 32, 33)), (14, (*range(10, 13), *range(21, 26)))):
            if x in skip: continue
            for y in range(1, 6): m.set(x, y, z, OAK + '[axis=y]' if x % 7 == 0 else 'mc:chiseled_bookshelf[facing=%s,slot_0_occupied=true,slot_1_occupied=false,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=false,slot_5_occupied=true]' % ('south' if z == 8 else 'north') if rng.random() < .22 else 'mc:bookshelf')
    for y in range(1, 6): m.set(19, y, 9, 'mc:ladder[facing=south]')  # a escada que corria no trilho
    for x in range(10, 15): m.set(x, 5, 9, 'mc:iron_chain[axis=x]')
    rug(m, 28, 0, 10, 33, 12)
    m.set(30, 1, 11, 'paralysis_stairs[facing=east]'); m.set(30, 1, 10, 'patchwork'); m.set(30, 1, 12, 'patchwork'); m.set(31, 1, 11, 'patchwork'); m.set(31, 2, 11, 'patchwork')
    m.set(30, 1, 13, 'bedside_table[facing=north,open=false]'); m.set(30, 2, 13, 'small_music_box[facing=west]'); m.set(32, 5, 11, 'mc:lantern[hanging=true]')
    m.chest(36, 1, 11, 'manor_library', 'west'); m.set(12, 1, 11, 'mc:lectern[facing=east,has_book=false,powered=false]'); m.set(12, 1, 13, 'mc:candle[candles=3,lit=true]')
    for x, z in ((18, 12), (27, 9), (35, 13)): m.set(x, 1, z, 'mc:bookshelf')  # pilhas no chão
    m.set(18, 2, 12, 'mc:candle[candles=1,lit=true]'); m.set(37, 5, 9, 'spectral_cobweb'); m.set(11, 5, 13, 'spectral_cobweb')


def corridor(m):
    """Doze armários que se abrem no escuro, e abajures apagados que qualquer um pode acender. É a regra da luta, sem o chefe."""
    y = FIRST + 1
    for x in range(11, 38): m.set(x, y, 11, 'mc:red_carpet')  # passadeira solta: retalho no piso apareceria no teto de baixo
    for z in range(12, 36): m.set(14, y, z, 'mc:red_carpet')
    beams(m, UP - 1, 'z', 0, 0, 8, 14, (18, 26, 34)); beams(m, UP - 1, 'x', X0 + 1, WALL_X - 1, 0, 0, (20, 24, 30))
    niches = [(x, 9, 'south') for x in (12, 20, 28, 36)] + [(x, 14, 'north') for x in (27, 32)] + [(11, z, 'east') for z in (18, 26, 32)] + [(18, z, 'west') for z in (18, 26, 32)]
    for i, (x, z, facing) in enumerate(niches):
        across = (1, 0) if facing in ('north', 'south') else (0, 1); back = {'north': (0, 1), 'south': (0, -1), 'east': (-1, 0), 'west': (1, 0)}[facing]
        for side in (-1, 1):
            px, pz = x + side * across[0], z + side * across[1]
            m.fill(px, y, pz, px, y + 2, pz, OAK + '[axis=y]'); m.set(px, y + 3, pz, 'letter_block' if (i + side) % 5 == 0 else 'patchwork')
        m.set(x, y + 2, z, f'paralysis_stairs[facing={OPPOSITE[facing]},half=top]'); m.set(x, y + 3, z, 'patchwork')
        data = {'restless': Byte(1), 'guest': Byte(i in (2, 7))}
        if i in (1, 4, 6, 9): data['LootTable'] = 'somnium_insomnia_plane:chests/manor_wardrobe'
        wardrobe(m, x, y, z, facing, **data)
    for x, z in ((16, 9), (24, 9), (32, 9), (11, 29), (18, 22)): lamp(m, x, y, z)
    for x, z in ((38 - 1, 13), (10, 14)): m.set(x, y, z, 'spectral_cobweb')
    m.set(17, y + 2, 35, 'picture_frame[facing=north,image=4]'); m.set(18, y + 2, 29, 'picture_frame[facing=west,image=2]')
    m.entity(14, y, 33, 'crawling_phantom')


def climb(m, x, y):
    """Um degrau da galeria, com a viga embaixo e o corrimão."""
    m.fill(x, y, 39, x, y, 41, 'paralysis_stairs[facing=east]')
    if y > 0: m.fill(x, y - 1, 39, x, y - 1, 41, PLANKS)
    if y + 1 < m.size[1]: m.set(x, y + 1, 42, 'paralysis_fence')
    m.set(x, y, 42, PLANKS)


def upper():
    wing = manor_wing(bedroom()); m = Model(48, 46, 48)
    for (x, y, z), block in wing.blocks.items():
        x, z = x + DX, z + DZ
        wall = (x in (X0, X1) and Z0 <= z <= Z1) or (z in (Z0, Z1) and X0 <= x <= X1)
        if block == 'paralysis_wood' or z > 38 and x < 27 and y < 4 and block == BRICK: continue  # raízes e o aterro da escada: aqui não há chão
        if wall and y < 4 and block in (BRICK, STONE):
            a, along = (x - X0, 'x') if z in (Z0, Z1) else (z - Z0, 'z')
            block = timber(a, y, along)
        m.set(x, y, z, block, wing.nbt.get((x - DX, y, z - DZ)))
    m.fill(X0 + 1, 0, Z0 + 1, X1 - 1, 0, Z1 - 1, PLANKS)  # forro do 1º andar
    climb(m, 22, 0)
    for k, x in enumerate((23, 24, 25, 26)): m.set(x, k + 1, 42, PLANKS); m.fill(x, k, 39, x, k, 41, PLANKS); m.set(x, k + 2, 42, 'paralysis_fence')
    x, z = SHAFT
    for y in range(21): m.set(x, y, z, 'mc:ladder[facing=east]')
    m.set(x, 21, z, 'air'); m.fill(x + 1, 20, z, x + 3, 21, z, 'air')
    tower(m, UP)
    attic(m)
    return m


def attic(m):
    """Foco: a cama pequena sob o óculo. Os brinquedos foram guardados com cuidado, menos o que está de pé no meio."""
    y = 20
    def put(x, dy, z, block):
        if m.get(x, y + dy, z) in (None, 'air'): m.set(x, y + dy, z, block)
    for x in range(14, 34):
        for z in range(9, 35):
            if m.get(x, y - 1, z) == PLANKS and (x * 7 + z * 11) % 13 == 0: m.set(x, y - 1, z, 'mc:dark_oak_planks')
    for x in range(21, 28):
        for z in range(26, 32):
            if (x, z) != (27, 31): m.set(x, y - 1, z, 'patchwork')
    put(23, 0, 32, 'mc:gray_bed[facing=south,part=head]'); put(23, 0, 31, 'mc:gray_bed[facing=south,part=foot]'); put(24, 0, 32, 'bedside_table[facing=north,open=false]'); put(24, 1, 32, 'mc:candle[candles=2,lit=true]')
    for x, dy, z in ((17, 0, 12), (18, 0, 12), (17, 1, 12), (18, 0, 13), (30, 0, 27), (24, 0, 21), (24, 1, 21), (24, 2, 21)): put(x, dy, z, 'letter_block')
    for x, dy, z in ((29, 0, 11), (30, 0, 11), (30, 0, 12), (29, 1, 11), (31, 0, 11), (16, 0, 25), (17, 0, 25)): put(x, dy, z, 'patchwork')
    wardrobe(m, 24, y, 10, 'south'); m.chest(26, y, 10, 'manor_attic'); put(22, 0, 10, 'mc:barrel[facing=up]'); put(21, 0, 10, 'mc:barrel[facing=south]'); put(22, 1, 10, 'mc:candle[candles=3,lit=true]')
    for x, z in ((15, 18), (32, 30), (28, 10), (20, 31)): put(x, 0, z, 'spectral_cobweb')
    for x in (X0, X1):  # a mureta sob a água do telhado
        for z in range(Z0, Z1 + 1):
            for k in range(20, 27):
                if m.get(x, k, z) is not None: break
                m.set(x, k, z, PLANKS)
    for z in (15, 23, 29):  # pontaletes e linhas do telhado
        for x in (19, 29): m.fill(x, y, z, x, y + 5, z, OAK + '[axis=y]')
        for x in range(14, 35):
            if m.get(x, y + 6, z) in (None, 'air'): m.set(x, y + 6, z, OAK + '[axis=x]')
    rng = random.Random(41); pile = ('mc:barrel[facing=up]', 'patchwork', 'letter_block', 'mc:bookshelf', 'mc:decorated_pot', 'patchwork', 'mc:barrel[facing=east]', 'mc:white_wool')
    for z in range(9, 35):  # o que se encosta e se esquece
        for x in (12, 13, 14, 33, 34, 35):
            if rng.random() < .42 and not 21 <= z <= 24: put(x, 0, z, rng.choice(pile)); rng.random() < .3 and put(x, 1, z, rng.choice(pile[1:3]))
    for x, z in ((21, 17), (22, 17), (21, 18), (22, 18)): put(x, 0, z, 'paralysis_fence'); put(x, 1, z, 'mc:white_carpet')  # mesa coberta com lençol
    for i, x in enumerate(range(24, 30)): put(x, 0, 16, 'letter_block' if i % 2 else 'mc:cut_copper_slab[type=bottom]')  # trenzinho
    m.set(24, y + 5, 23, 'mc:lantern[hanging=true]')
    put(32, 0, 20, 'small_music_box[facing=west]')


def garden():
    m = Model(48, 10, 20); rng = random.Random(5)
    for z in range(20):
        middle = 31 + round(1.6 * math.sin(z / 4))
        for x in range(middle - 1, middle + 2): m.set(x, 0, z, STONE if rng.random() < .7 else BRICK)
    for x, z, h in ((25, 5, 4), (37, 8, 5), (24, 13, 3), (38, 15, 4), (17, 9, 5)):  # topiarias
        m.fill(x, 1, z, x, h, z, BEAM + '[axis=y]')
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                for y in range(2, h + 2):
                    if abs(dx) + abs(dz) + (y == h + 1) < 2: m.set(x + dx, y, z + dz, 'dream_leaves[persistent=true]')
    for x in (7, 13): m.fill(x, 1, 8, x, 5, 8, BEAM + '[axis=y]')  # balanço
    m.fill(7, 6, 8, 13, 6, 8, BEAM + '[axis=x]')
    for x in (9, 11): m.fill(x, 3, 8, x, 5, 8, 'mc:iron_chain[axis=y]')
    m.fill(9, 2, 8, 11, 2, 8, 'paralysis_slab[type=top]')
    for x, z in ((20, 3), (43, 6), (42, 14)): m.set(x, 0, z, 'letter_block')
    m.entity(22, 1, 10, 'paralysis_sentinel', Guise='waiting')
    for x in (*range(4, 28), *range(35, 45)):  # cerca da frente, com falhas
        if rng.random() < .85: m.set(x, 1, 18, 'paralysis_fence')
    for z, x, block in ((3, 28, 'pale_fingers'), (6, 34, 'pale_fingers'), (11, 28, 'pale_fingers'), (13, 34, 'pale_fingers'), (4, 40, 'mc:dead_bush'), (11, 15, 'mc:dead_bush')): m.set(x, 1, z, block)
    for x, z in ((27, 4), (35, 4), (27, 12), (35, 12)): m.fill(x, 1, z, x, 2, z, 'paralysis_fence'); m.set(x, 3, z, 'mc:lantern[hanging=false]')
    m.set(41, 1, 16, 'mc:barrel[facing=up]'); m.set(18, 1, 4, 'letter_block')
    for x in (28, 34):
        m.fill(x, 1, 18, x, 4, 18, BEAM + '[axis=y]')
    m.fill(28, 5, 18, 34, 5, 18, BEAM + '[axis=x]')
    return m


if __name__ == '__main__':
    lower().save('manor/lower'); upper().save('manor/upper'); garden().save('manor/garden')
