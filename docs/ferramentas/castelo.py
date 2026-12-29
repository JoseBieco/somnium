"""O Pátio do João Pestana, 31 por 31. Por enquanto só ele, para a luta; o Castelo o abraça na Entrega 19.
Rodar da raiz do projeto: python docs/ferramentas/castelo.py"""
import math

from estruturas import Model

HALF, WALL, HIGH, FOUNTAIN = 15, 17, 5, 8  # as medidas de CourtLayout.java
C = WALL + 2  # o meio
FLOOR, TILE, SOLID, CUT, CARVED = 'mc:smooth_sandstone', 'mc:cut_sandstone', 'mc:sandstone', 'mc:cut_sandstone', 'mc:chiseled_sandstone'


def court():
    m = Model(2 * C + 1, 11, 2 * C + 1)
    for x in range(2 * C + 1):
        for z in range(2 * C + 1):
            dx, dz = x - C, z - C
            if max(abs(dx), abs(dz)) > WALL: continue
            far = math.hypot(dx, dz)
            # ondas de areia riscadas com o ancinho em volta da Ampulheta
            m.set(x, 0, z, SOLID if abs((far + math.sin(math.atan2(dz, dx) * 4) * .7) % 4 - 2) < .55 else FLOOR)
            for y in range(1, 11): m.set(x, y, z, 'air')
    for i in range(-WALL, WALL + 1):
        for x, z in ((i, -WALL + 1), (i, WALL - 1), (-WALL + 1, i), (WALL - 1, i)):
            if max(abs(x), abs(z)) != WALL - 1: continue
            gate = z == WALL - 1 and abs(x) <= 2
            for y in range(1, HIGH + 1):
                if not gate or y == HIGH: m.set(C + x, y, C + z, CUT if y in (1, HIGH) else SOLID)
            if i % 4 in (0, 1): m.set(C + x, HIGH + 1, C + z, CUT)
    # quatro torres de forminha nos cantos: afinam para cima e têm ameias
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in range(1, 10):
                r = 2.6 - (y - 1) * .12
                for dx in range(-2, 3):
                    for dz in range(-2, 3):
                        x, z = sx * WALL + dx, sz * WALL + dz
                        if math.hypot(dx, dz) > r or max(abs(x), abs(z)) < WALL - 1 or max(abs(x), abs(z)) > C or abs(x) <= HALF and abs(z) <= HALF: continue
                        if y < 9 or (dx + dz) % 2 == 0: m.set(C + x, y, C + z, CARVED if y == 5 else CUT if y >= 8 else SOLID)
    for x in (-3, 3):  # o portão
        for y in range(1, HIGH + 2): m.set(C + x, y, C + WALL - 1, CARVED if y in (3, HIGH + 1) else CUT)
        m.set(C + x, HIGH + 2, C + WALL - 1, 'mc:lantern')
    for sx in (-1, 1):
        for sz in (-1, 1):
            x, z = C + sx * FOUNTAIN, C + sz * FOUNTAIN
            m.fill(x - 1, 1, z - 1, x + 1, 1, z + 1, FLOOR)
            m.set(x, 2, z, 'sand_fountain[water=full]')
    m.set(C, 1, C, 'sand_hub[facing=south]', {'id': 'somnium:sand_hub'})
    m.save('sand_court')


if __name__ == '__main__': court()
