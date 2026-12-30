"""A Sala do Espelho, onde se luta com O Duplo (27 por 29): uma sala de cabeça para baixo, igual dos dois lados da moldura.
x corre ao longo da moldura e z a partir dela, com a porta ao sul. As medidas são as de MirrorLayout.java.
Rodar da raiz do projeto: python docs/ferramentas/casa_do_lago.py"""
from estruturas import Model

HALF, DEPTH, CEILING = 12, 13, 7
PLANK, BEAM, PAPER, TRIM, FRAME = 'paralysis_planks', 'paralysis_log[axis=z]', 'faded_wallpaper', 'polished_insomnia_stone', 'brass_trim'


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
    for x, facing in ((-5, 'west'), (5, 'east')): both(x, CEILING - 1, 6, f'mc:dark_oak_stairs[facing={facing},half=top,shape=straight,waterlogged=false]')
    # sem isto os móveis do outro lado somem no escuro
    for x in (-9, -3, 3, 9):
        for z in (3, 8, 12): both(x, 4, z, 'mc:light[level=13,waterlogged=false]')
    # a moldura, de parede a parede
    for x in range(-HALF, HALF + 1):
        put(x, 0, 0, FRAME)
        for y in range(1, CEILING): put(x, y, 0, FRAME if abs(x) == HALF or y == CEILING - 1 else 'mirror_pane')
    put(0, 1, 0, 'mirror_hub[facing=south]', {'id': 'somnium:mirror_hub'})
    for x in (-1, 0, 1):
        for y in range(1, 5): put(x, y, DEPTH + 1, 'air'); put(x, y, -DEPTH - 1, 'striped_wallpaper' if x else PLANK)
    return m


if __name__ == '__main__': mirror_room().save('mirror_room')
