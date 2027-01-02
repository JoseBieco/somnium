"""Leva do Blockbench para o mod os modelos do Despertador. Uso: python docs/ferramentas/pecas_despertador.py <pasta com as exportações>"""
import json, shutil, sys
from pathlib import Path
from PIL import Image

OUT, IN = Path('common/src/main/resources/assets/somnium_insomnia_plane'), Path(sys.argv[1])
EYE, STEP = (255, 213, 107), .05


def bake(keys):
    """As curvas do Blockbench viram pontos em linha reta, como nos outros modelos do mod."""
    points = sorted((float(t), v['post'] if isinstance(v, dict) else v) for t, v in keys.items())
    if all(v == points[0][1] for _, v in points): return {'0.000': {'vector': points[0][1]}}
    done = {}
    for i in range(len(points) - 1):
        (t1, b), (t2, c) = points[i], points[i + 1]
        a, d = points[max(i - 1, 0)][1], points[min(i + 2, len(points) - 1)][1]
        n = max(1, round((t2 - t1) / STEP))
        for k in range(n + (i == len(points) - 2)):
            u = k / n
            done[f'{t1 + (t2 - t1) * u:.3f}'] = {'vector': [round(.5 * (2 * q + (r - p) * u + (2 * p - 5 * q + 4 * r - s) * u * u + (3 * q - p - 3 * r + s) * u ** 3), 3) for p, q, r, s in zip(a, b, c, d)]}
    return done

for name in ('waker', 'tower_pendulum', 'clock_hand', 'rolling_gear'):
    shutil.copy(IN / f'{name}.geo.json', OUT / 'geckolib/models/entity')
    if (IN / f'{name}.animation.json').exists():
        data = json.loads((IN / f'{name}.animation.json').read_text())
        for animation in data['animations'].values():
            for bone in animation['bones'].values():
                for channel, keys in bone.items(): bone[channel] = bake(keys if isinstance(keys, dict) and 'post' not in keys else {'0': keys})
        (OUT / f'geckolib/animations/entity/{name}.animation.json').write_text(json.dumps(data, separators=(',', ':')), newline='\n')
    image = Image.open(IN / f'{name}.png').convert('RGBA')
    image.save(OUT / f'textures/entity/{name}.png')
    if name != 'waker': continue
    glow = Image.new('RGBA', image.size)  # só o olho brilha
    for x in range(image.width):
        for y in range(image.height):
            r, g, b, a = image.getpixel((x, y))
            if a and r > 200 and abs(r / max(g, 1) - EYE[0] / EYE[1]) < .04 and b < g * .6: glow.putpixel((x, y), (r, g, b, 255))
    print('olho:', sum(glow.getchannel('A').histogram()[1:]), 'pixels')
    glow.save(OUT / 'textures/entity/waker_glowmask.png')
