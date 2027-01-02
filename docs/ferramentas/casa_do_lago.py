"""A Casa do Lago, e dentro dela a Sala do Espelho. A casa está no fim deste arquivo.

A Sala do Espelho, onde se luta com O Duplo (27 por 29): uma sala de cabeça para baixo, igual dos dois lados da moldura.
x corre ao longo da moldura e z a partir dela, com a porta ao sul. As medidas são as de MirrorLayout.java.
Rodar da raiz do projeto: python docs/ferramentas/casa_do_lago.py"""
import math
import re

from estruturas import Model

HALF, DEPTH, CEILING = 12, 13, 7
PLANK, BEAM, PAPER, TRIM, FRAME = 'dusk_panel', 'paralysis_log[axis=z]', 'faded_wallpaper', 'polished_insomnia_stone', 'brass_trim'


def mirror_room():
    m = Model(2 * HALF + 3, CEILING + 2, 2 * DEPTH + 3)
    def put(x, y, z, block, nbt=None): m.set(x + HALF + 1, y, z + DEPTH + 1, block, nbt)
    def both(x, y, z, block): put(x, y, z, block); put(x, y, -z, block)
    for x in range(-HALF - 1, HALF + 2):
        for z in range(DEPTH + 2):
            wall = abs(x) == HALF + 1 or z == DEPTH + 1
            # O piso é o forro da casa: tábuas entre vigas. O teto é o piso, com o tapete.
            both(x, 0, z, TRIM if wall else BEAM if x % 6 == 0 else 'dream_planks')
            rug = abs(x) <= 7 and 3 <= z <= 10
            lamp = x in (-9, 0, 9) and z in (3, 10)
            both(x, CEILING, z, TRIM if wall else 'brass_lamp' if lamp else ('patchwork' if abs(x) == 7 or z in (3, 10) else 'dream_wool') if rug else PLANK)
            both(x, CEILING + 1, z, PLANK)
            for y in range(1, CEILING):
                if not wall: both(x, y, z, 'air'); continue
                window = 2 <= y <= 4 and (abs(x) == HALF + 1 and z in (4, 5, 9, 10) or z == DEPTH + 1 and abs(x) in (6, 7, 8))
                corner = abs(x) == HALF + 1 and z == DEPTH + 1
                both(x, y, z, 'paralysis_log[axis=y]' if corner else 'lit_window' if window else TRIM if y == 1 else PLANK if y >= 5 else PAPER)
    # os móveis da casa, presos ao teto
    for x in (-3, 3):
        for z in (6, 7): both(x, CEILING - 1, z, 'mc:dark_oak_slab[type=top,waterlogged=false]')
    for x, facing in ((-5, 'east'), (5, 'west')):
        both(x, CEILING - 1, 6, f'house_prop[facing={facing},half=top,prop=chair]')
        # de um dos lados da casa de baixo, alguém já comeu
        for z in (-6, 6): put(x - 2 if x > 0 else x + 2, CEILING - 2, z, f"house_prop[facing={facing},half=top,prop={'used_place' if x > 0 else 'set_place'}]")
    # estantes baixas nas paredes do lado e um banco comprido de cada lado da porta
    for x in (-HALF, HALF):
        for z in (6, 7, 8): both(x, CEILING - 1, z, 'mc:bookshelf'); both(x, CEILING - 2, z, 'mc:bookshelf')
    for x in (-5, -4, -3, 3, 4, 5):
        for z, facing in ((DEPTH, 'south'), (-DEPTH, 'north')): put(x, CEILING - 1, z, f'mc:dark_oak_stairs[facing={facing},half=top,shape=straight,waterlogged=false]')
    # sem isto os móveis do outro lado somem no escuro
    for x in (-9, -3, 3, 9):
        for z in (3, 8, 12): both(x, 4, z, 'mc:light[level=13,waterlogged=false]')
    # a moldura, de parede a parede
    for x in range(-HALF, HALF + 1):
        put(x, 0, 0, FRAME)
        for y in range(1, CEILING): put(x, y, 0, FRAME if abs(x) == HALF or y == CEILING - 1 else 'mirror_pane')
    put(0, 1, 0, 'mirror_hub[facing=south]', {'id': 'somnium_insomnia_plane:mirror_hub'})
    for x in (-1, 0, 1):
        for y in range(1, 5): put(x, y, DEPTH + 1, 'air'); put(x, y, -DEPTH - 1, 'striped_wallpaper' if x else PLANK)
    return m



# ---------------------------------------------------------------- a casa
# Medidas a partir do espelho do lago: y 0 é ele, positivo é a casa clara, negativo a escura. x e z a partir do meio da sala, com a porta ao sul.
# Tudo se põe uma vez, com a altura h: put() faz a de cima em h e a de baixo em -h, virada e com a outra paleta.
LAKE_Z, WATER, RIM = 3, 27, 29                      # o meio do lago, o raio da água e o da borda
DECK_X, DECK_BACK, DECK_FRONT = 17, -18, 24
GROUND, LOFT, COLLAR, TOP = 4, 11, 17, 30           # convés, forro (que embaixo é o piso da sala), forro do sótão e chaminé
VERANDA, SPINE = 20, (5, 17)                        # onde a varanda acaba, e a escada que atravessa tudo
PAIRS = {'wall': ('enamel_block', 'faded_wallpaper'), 'beam': ('stripped_dream_log', 'paralysis_log'), 'floor': ('pale_panel', 'dusk_panel'),
         'roof': ('dream_planks', 'paralysis_planks'), 'tile': ('dream_stairs', 'paralysis_stairs'), 'trim': ('dawn_bricks', 'polished_insomnia_stone'),
         'stone': ('dream_stone', 'insomnia_bricks'), 'fence': ('dream_fence', 'paralysis_fence'), 'table': ('mc:birch_slab', 'mc:dark_oak_slab')}
# A sala já existe na paleta de baixo; estes são os pares dela.
ROOM_UP = {'dusk_panel': 'pale_panel', 'paralysis_log': 'stripped_dream_log', 'faded_wallpaper': 'enamel_block', 'polished_insomnia_stone': 'dawn_bricks',
           'dream_planks': 'enamel_block', 'striped_wallpaper': 'dream_wool', 'mc:dark_oak_slab': 'mc:birch_slab', 'mc:dark_oak_stairs': 'mc:birch_stairs', 'mirror_pane': 'air', 'mirror_hub': 'brass_trim'}
SWAP = {'half=top': 'half=bottom', 'half=bottom': 'half=top', 'type=top': 'type=bottom', 'type=bottom': 'type=top'}


def flip(block): return re.sub('|'.join(SWAP), lambda m: SWAP[m.group()], block)


def lake_house():
    m = Model(2 * RIM + 1, 2 * TOP + 1, 2 * RIM + 1)
    def at(x, y, z, block, nbt=None): m.set(x + RIM, y + TOP, z - LAKE_Z + RIM, block, nbt)
    def put(x, h, z, kind):
        name, _, props = kind.partition('[')
        up, down = PAIRS.get(name, (name, name))
        props = '[' + props if props else ''
        at(x, h, z, up + props); at(x, -h, z, flip(down + props))
    def box(x0, x1, h0, h1, z0, z1, kind):
        for x in range(x0, x1 + 1):
            for h in range(h0, h1 + 1):
                for z in range(z0, z1 + 1): put(x, h, z, kind)
    def under_deck(x, z): return abs(x) < DECK_X and DECK_BACK < z < DECK_FRONT

    # o lago: água em cima, nada embaixo, e o espelho entre os dois. Só sob o convés ele deixa passar: fora dali embaixo é o vazio
    for x in range(-RIM, RIM + 1):
        for z in range(LAKE_Z - RIM, LAKE_Z + RIM + 1):
            r = math.hypot(x, z - LAKE_Z)
            if r > RIM + .3: continue
            if r > WATER:
                at(x, 0, z, 'dawn_bricks')
                for h in (1, 2): put(x, h, z, 'trim')
                continue
            at(x, 0, z, f'lake_mirror[solid={str(not under_deck(x, z)).lower()}]')
            for h in (1, 2): at(x, h, z, 'mc:water[level=0]')

    # estacas, convés e o gradil que não deixa ninguém sair pela beira, em cima ou embaixo
    for x in (-16, -8, 0, 8, 16):
        for z in (-17, -7, 3, 13, 23):
            at(x, 0, z, 'stripped_dream_log')
            for h in (1, 2, 3): put(x, h, z, 'beam')
    box(-DECK_X, DECK_X, GROUND, GROUND, DECK_BACK, DECK_FRONT, 'floor')
    for x in range(-DECK_X, DECK_X + 1):
        for z in range(DECK_BACK, DECK_FRONT + 1):
            if abs(x) != DECK_X and z not in (DECK_BACK, DECK_FRONT): continue
            put(x, 3, z, 'fence')
            if not (z == DECK_FRONT and abs(x) <= 1): put(x, 5, z, 'fence')
    for z in range(DECK_FRONT + 1, LAKE_Z + WATER + 1):
        for x in (-1, 0, 1): put(x, 4 if z < 28 else 3, z, 'floor')
    for x in (-2, 2):
        at(x, 0, 27, 'stripped_dream_log')
        for h in (1, 2, 3, 4): put(x, h, 27, 'beam')

    # o térreo: a Sala do Espelho, virada em cima
    room = mirror_room()
    for (x, y, z), block in room.blocks.items():
        if y > CEILING: continue
        x, z = x - HALF - 1, z - DEPTH - 1
        door = z == DEPTH + 1 and abs(x) <= 1 and 1 <= y < CEILING
        name, _, props = block.partition('[')
        up = 'air' if door else flip(ROOM_UP.get(name, name) + ('[' + props if props and name != 'mirror_hub' else ''))
        at(x, LOFT - y, z, up.replace('used_place', 'set_place'))
        at(x, y - LOFT, z, 'air' if door else block, room.nbt.get((x + HALF + 1, y, z + DEPTH + 1)))

    # a varanda, com o forro que embaixo é o chão diante da porta
    box(-HALF - 1, HALF + 1, LOFT, LOFT, DEPTH + 2, VERANDA, 'floor')
    for x in range(-HALF - 1, HALF + 2):
        for z in range(DEPTH + 2, VERANDA + 1):
            if abs(x) == HALF + 1 or z == VERANDA: put(x, LOFT - 1, z, 'fence')
    for x in (-13, -7, 7, 13): box(x, x, GROUND + 1, LOFT - 1, VERANDA, VERANDA, 'beam')
    for x in (-9, 0, 9): put(x, LOFT, 18, 'brass_lamp'); put(x, GROUND, 18, 'brass_lamp')

    # o telhado de duas águas, a trapeira de cada lado, as empenas e o forro do sótão
    def slope(x): return 26 - abs(x)
    def dormer(z): return 20 - abs(z)
    for x in range(-15, 16):
        for z in range(-15, VERANDA + 2):
            h = slope(x)
            if 9 <= abs(x) <= 14 and abs(z) <= 5 and dormer(z) > h:
                put(x, dormer(z), z, 'roof' if z == 0 else f"tile[facing={'south' if z < 0 else 'north'},half=bottom,shape=straight,waterlogged=false]")
                put(x, dormer(z) - 1, z, 'roof')
                if abs(x) == 13:
                    for y in range(12, dormer(z) - 1): put(x, y, z, 'lit_window' if abs(z) <= 1 and 14 <= y <= 16 else 'wall')
                continue
            put(x, h, z, 'roof' if x == 0 else f"tile[facing={'east' if x < 0 else 'west'},half=bottom,shape=straight,waterlogged=false]")
            put(x, h - 1, z, 'roof')
            if z in (-14, VERANDA):
                for y in range(12, h - 1): put(x, y, z, 'beam[axis=x]' if y == 12 else 'lit_window' if abs(x) in (1, 2) and 14 <= y <= 16 else 'wall')
    box(-8, 8, COLLAR, COLLAR, -13, VERANDA - 1, 'floor')
    for x in (-4, 4):
        for z in (-9, 0, 9): put(x, COLLAR, z, 'brass_lamp')
    box(4, 5, 20, TOP - 1, -8, -7, 'stone'); box(3, 6, TOP, TOP, -9, -6, 'trim')

    # o sótão: quarto, estudo e saleta, do norte ao sul. Tudo se repete embaixo, pendurado; menos quem dorme e a cadeira caída
    for z in (-3, 8):
        for x in range(-13, 14):
            h = 12
            while abs(x) > 1 and h < COLLAR and (x + RIM, h + TOP, z - LAKE_Z + RIM) not in m.blocks:
                put(x, h, z, 'beam' if abs(x) == 2 else 'wall'); h += 1
    def shelf(x, z, tall=2): box(x, x, 12, 11 + tall, z, z, 'mc:bookshelf')
    def prop(x, h, z, facing, name, below=None):
        at(x, h, z, f'house_prop[facing={facing},half=bottom,prop={name}]')
        at(x, -h, z, f'house_prop[facing={facing},half=top,prop={below or name}]')
    for x in (3, 4, 5): box(x, x, 13, 15, -14, -14, 'silver_frame')
    prop(-8, 12, -13, 'south', 'made_bed'); prop(-5, 12, -13, 'south', 'made_bed', 'slept_bed')
    shelf(-7, -13, 1); shelf(-6, -13, 1); shelf(-3, -13); prop(4, 12, -11, 'north', 'chair')
    for x in (-6, -5, -4, 4, 5, 6): shelf(x, -4)
    for x in (-6, 6):
        for z in (2, 3): put(x, 12, z, 'table[type=bottom,waterlogged=false]')
        inner, outer = ('west', 'east') if x < 0 else ('east', 'west')
        prop(x + (2 if x < 0 else -2), 12, 2, inner, 'chair'); prop(x - (2 if x < 0 else -2), 12, 3, outer, 'chair')
        prop(x, 13, 2, inner, 'set_place')
        for z in range(-1, 7): shelf(2 * x, z, 1)
        for z in (-2, 7): shelf(7 if x > 0 else -7, z)
    put(-6, 12, 13, 'table[type=bottom,waterlogged=false]'); prop(-6, 13, 13, 'west', 'set_place'); prop(-4, 12, 13, 'west', 'chair', 'fallen_chair')
    for x in (-3, 3): prop(x, 12, 17, 'south', 'chair')
    for x in (-10, 10):
        for z in range(10, 15): shelf(x, z)
    for x in (-2, 2): prop(x, 18, -9, 'north', 'chair')
    chest = lambda name: {'id': 'minecraft:chest', 'LootTable': 'somnium_insomnia_plane:chests/' + name}
    at(8, 12, -12, 'mc:chest[facing=south,type=single,waterlogged=false]', chest('mirror_house_common'))
    at(-8, -16, -12, 'mc:chest[facing=south,type=single,waterlogged=false]', chest('mirror_house_rare'))

    # vitórias-régias, longe do convés e do píer
    for i in range(46):
        angle, r = i * 2.4, 12 + (i * 7.3) % 14
        x, z = round(r * math.cos(angle)), LAKE_Z + round(r * math.sin(angle))
        if (abs(x) > DECK_X + 1 or z < DECK_BACK - 1 or z > DECK_FRONT + 1) and abs(x) > 2 and math.hypot(x, z - LAKE_Z) <= WATER - 1: at(x, 3, z, 'mc:lily_pad')

    # a escada, do sótão de cima ao de baixo, encostada numa estaca
    x, z = SPINE
    at(x, 0, z - 1, 'stripped_dream_log')
    for h in range(1, COLLAR): put(x, h, z - 1, 'beam')
    at(x, 0, z, 'mc:ladder[facing=south,waterlogged=false]')
    for h in range(1, COLLAR):
        at(x, h, z, f"mc:ladder[facing=south,waterlogged={'true' if h < 3 else 'false'}]")
        at(x, -h, z, 'mc:ladder[facing=south,waterlogged=false]')
    at(x, COLLAR, z, 'mc:ladder[facing=south,waterlogged=false]')  # só em cima há buraco: embaixo este forro é o piso
    put(x, COLLAR, z - 1, 'beam')
    return m


if __name__ == '__main__':
    mirror_room().save('mirror_room')
    lake_house().save('mirror_house')
