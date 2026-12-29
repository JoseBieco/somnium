"""A Rosácea Caída (27 por 27), onde se luta com o Relojoeiro Cego. A Catedral da Hora Parada entra aqui na próxima entrega.
x e z contam do relógio de bolso; a chegada fica ao sul.
Rodar da raiz do projeto: python docs/ferramentas/catedral.py"""
import math

from estruturas import Model

HALF, RIM, APEX = 13, 15, 27  # HALF é a medida de RoseLayout.java
C = RIM
SIGNS = ('sun', 'moon', 'eye')
STONE, CUT, CARVED = 'mc:deepslate_bricks', 'mc:polished_deepslate', 'mc:chiseled_deepslate'


def sign(x, z): return SIGNS[math.floor(math.degrees(math.atan2(z, x)) / 30) % 3]


def rose():
    m = Model(2 * RIM + 1, APEX + 3, 2 * RIM + 1)
    def put(x, y, z, block, nbt=None): m.set(x + C, y, z + C, block, nbt)
    for x in range(-RIM, RIM + 1):
        for z in range(-RIM, RIM + 1):
            edge = max(abs(x), abs(z))
            put(x, 0, z, f'rose_glass[lit=false,sign={sign(x, z)}]' if edge <= HALF else STONE)
            for y in range(1, 11): put(x, y, z, 'air')
            if edge == HALF + 1 and not (z > 0 and abs(x) <= 2):
                # a mureta do caixilho, quebrada em alguns pontos; nunca tão baixa que o empurrão jogue alguém fora
                broken = (x * 7 + z * 13) % 11 == 0
                for y in range(1, 3 if broken else 4): put(x, y, z, CARVED if y == 2 and (x + z) % 6 == 0 else CUT if y in (1, 3) else STONE)
    # quatro pilares nos cantos e duas ogivas cruzadas, de onde pende o pêndulo
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in range(1, 11):
                for dx, dz in ((0, 0), (1, 0), (0, 1), (1, 1)): put(sx * (HALF + 1 + dx), y, sz * (HALF + 1 + dz), CARVED if y in (4, 10) else STONE)
            last = 10
            for far in range(HALF, -1, -1):
                y = round(10 + (APEX - 10) * math.sqrt(1 - (far / (HALF + 1)) ** 2))
                for step in range(min(last, y), y + 1):
                    if (sx, sz) == (1, 1) and 4 <= far <= 6: continue  # um pedaço que a explosão levou
                    put(sx * far, step, sz * far, CUT if step == y else STONE)
                    if far: put(sx * far - sx, step, sz * far, CUT)
                last = y
    put(0, APEX + 1, 0, CARVED)
    for y in range(APEX - 3, APEX): put(0, y, 0, 'mc:iron_chain[axis=y,waterlogged=false]')
    for x in (-3, 3):
        for y in range(1, 5): put(x, y, HALF + 1, CARVED if y == 4 else CUT)
        put(x, 5, HALF + 1, 'mc:soul_lantern')
    put(0, 1, 0, 'watch_hub[facing=south]', {'id': 'somnium:watch_hub'})
    return m


if __name__ == '__main__': rose().save('fallen_rose')
