"""Gera os três modelos do Casarão dos Armários. Rodar da raiz do projeto: python docs/ferramentas/casarao.py
Planta de 48x48, com a porta ao sul. A ala do Quarto Gigante entra pronta, por cima, deslocada de DX e DZ.
Alturas a partir da base: térreo 0, 1º andar FIRST, galeria UP, piso do Quarto UP + 4."""
import math
import random

from estruturas import BEAM, Model, bedroom, manor_wing

DX, DZ, FIRST, UP = 4, 1, 7, 14
X0, X1, Z0, Z1 = 9, 39, 7, 37  # paredes de fora, no prumo das da ala
WALL_X, WALL_Z = 19, 15  # paredes de dentro: a oeste do hall e ao norte dele
TOWER, TOWER_R, TOWER_TOP = (42, 36), 4, 34
SHAFT = (8, 22)  # por dentro da chaminé
POSTS = (3, 11, 19, 27)
PLANKS, BRICK, STONE, TILES = 'paralysis_planks', 'insomnia_bricks', 'polished_insomnia_stone', 'mc:deepslate_tiles'


def reach(x, z): return math.hypot(x - TOWER[0], z - TOWER[1])


def timber(a, y, along):
    """O bloco da parede de tábua e viga em {@code a} blocos da quina. y é a altura no andar."""
    if min(a, 30 - a) == 0: return STONE if y % 2 else BRICK
    if y == 0: return BEAM + f'[axis={along}]'
    return BEAM + '[axis=y]' if a in POSTS else PLANKS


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
                    floor = y % FIRST == 0 and y <= 21
                    if d > TOWER_R - .7:
                        lit = (x == cx or z == cz) and y % FIRST in (3, 4) or y in range(25, 30) and (x == cx or z == cz)
                        m.set(x, y - base, z, 'lit_window' if lit else BRICK if y < 3 else BEAM + '[axis=y]' if floor or abs(abs(x - cx) - abs(z - cz)) < 1 else PLANKS)
                    elif x == X1 and FIRST <= y < UP and here: continue
                    else: m.set(x, y - base, z, PLANKS if floor else 'air')
                    if (x, z) == (cx + 3, cz) and 0 < y <= 22: m.set(x, y - base, z, 'mc:ladder[facing=west]')
                elif d < (TOWER_R + 1.6) * (1 - (y - TOWER_TOP) / 14): m.set(x, y - base, z, TILES)


def window(m, place, face, a, y):
    """Vão de 3x4 com peitoril e verga. place(a, fora) devolve (x, z)."""
    for b in range(a, a + 3):
        x, z = place(b, 0)
        for k in range(4): m.set(x, y + k, z, 'lit_window')
        x, z = place(b, 1)
        opposite = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}[face]
        m.set(x, y - 1, z, f'mc:deepslate_tile_stairs[facing={opposite},half=top]'); m.set(x, y + 4, z, 'mc:deepslate_tile_slab[type=bottom]')


def lower():
    m = Model(48, UP, 48)
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            edge = x in (X0, X1) or z in (Z0, Z1)
            for y in range(UP):
                a, along = (x - X0, 'x') if z in (Z0, Z1) else (z - Z0, 'z')
                inner = x == WALL_X and z > WALL_Z or z == WALL_Z
                hall = WALL_X < x < X1 and WALL_Z < z < Z1
                mezzanine = hall and z <= WALL_Z + 5 and (x <= 24 or x >= 34)
                if edge: block = (BRICK if y < 3 else timber(a, y % FIRST, along))
                elif y == 0: block = PLANKS
                elif inner: block = PLANKS if y % FIRST else BEAM + f"[axis={'x' if z == WALL_Z else 'z'}]"
                elif y == FIRST and (not hall or mezzanine): block = PLANKS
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
    # Cômodos, por enquanto só em volume.
    for x in (11, 19, 27, 35): m.fill(x, FIRST + 1, 8, x + 2, FIRST + 5, 9, 'mc:warped_planks')
    for x in (26, 31): m.fill(x, FIRST + 1, 13, x + 2, FIRST + 5, 14, 'mc:warped_planks')
    for z in (17, 25, 31):
        for x in (10, 17): m.fill(x, FIRST + 1, z, x + 1, FIRST + 5, z + 2, 'mc:warped_planks')
    m.fill(13, 1, 20, 15, 1, 33, PLANKS)  # mesa
    for x in range(10, 39):
        if x not in (15, 16, 17, 23, 24, 25, 31, 32, 33): m.fill(x, 1, 8, x, 5, 8, 'mc:bookshelf')
    m.fill(26, 1, 14, 38, 5, 14, 'mc:bookshelf')
    m.fill(2, 1, 26, 8, 1, 27, STONE)  # fogão e bancada
    tower(m, 0)
    m.fill(X1 - 1, 1, 34, X1, 4, 35, 'air')
    return m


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
    return m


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
    for x in (28, 34):
        m.fill(x, 1, 18, x, 4, 18, BEAM + '[axis=y]')
    m.fill(28, 5, 18, 34, 5, 18, BEAM + '[axis=x]')
    return m


if __name__ == '__main__':
    lower().save('manor/lower'); upper().save('manor/upper'); garden().save('manor/garden')
