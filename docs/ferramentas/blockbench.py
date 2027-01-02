"""Leva para o jogo o que o Blockbench exportou: <nome>.geo.json, <nome>.animation.json e <nome>.png de uma pasta.
As curvas viram pontos a cada décimo de segundo, que é o que faces.py lê, e as peças acesas viram a camada de brilho.
Rodar da raiz do projeto: python docs/ferramentas/blockbench.py <pasta> [nome...]"""
import json
import re
import shutil
import sys

from PIL import Image

ASSETS = 'common/src/main/resources/assets/somnium_insomnia_plane/'
STEP = .1
# nome: (peças sempre acesas, peças acesas só na textura <nome>_lit)
GLOW = {'patched_bear': (None, None), 'bogeyman': ('button_(big|small)$', 'button_(big|small)$|stitch_|_seam_'), 'giant_wardrobe': ('eye_glow', None), 'giant_bed_skirt': ('eye_glow', None), 'shadow_hand': ('^claw_', None), 'giant_toy_chest': ('eye_glow', None), 'grabbing_arm': ('^claw_', None)}


def curve(keys):
    points = sorted((float(t), k) for t, k in keys.items())
    at = lambda i, side: (k := points[max(0, min(len(points) - 1, i))][1]).get(side, k['post'])
    out = {}
    for i, (t, _) in enumerate(points):
        out[t] = at(i, 'post')
        if i + 1 == len(points): break
        end, n = points[i + 1][0], 1
        b, c = at(i, 'post'), at(i + 1, 'pre')
        a, d = at(i - 1, 'post') if i else b, at(i + 2, 'post')
        while t + n * STEP < end - .02:
            u = n * STEP / (end - t)
            out[round(t + n * STEP, 3)] = [round(.5 * (2 * q + (r - p) * u + (2 * p - 5 * q + 4 * r - s) * u * u + (3 * q - p - 3 * r + s) * u ** 3), 3) for p, q, r, s in zip(a, b, c, d)]
            n += 1
        if c != at(i + 1, 'post'): out[end - .001] = c
    return {f'{t:.3f}': {'vector': v} for t, v in out.items()}


def animations(source):
    out = {}
    for name, animation in json.load(open(source, encoding='utf8'))['animations'].items():
        loop = animation.get('loop', False)
        out[name] = {'loop': loop if loop is True else 'hold_on_last_frame', 'animation_length': animation['animation_length'],
                     'bones': {bone: {channel: curve(keys if isinstance(keys, dict) else {'0': {'post': keys}}) for channel, keys in moves.items()} for bone, moves in animation['bones'].items()}}
    return {'format_version': '1.8.0', 'animations': out}


def glow(bbmodel, texture, pattern):
    """O geo.json não guarda o nome das peças; o .bbmodel, sim."""
    wanted = [e for e in json.load(open(bbmodel, encoding='utf8'))['elements'] if re.search(pattern, e['name'])]
    mask = Image.new('RGBA', texture.size)
    for element in wanted:
        for face in element['faces'].values():
            x0, y0, x1, y1 = face['uv']
            box = tuple(round(v) for v in (min(x0, x1), min(y0, y1), max(x0, x1), max(y0, y1)))
            if box[0] < box[2] and box[1] < box[3]: mask.paste(texture.crop(box), box)
    return mask


def bring(folder, name):
    always, lit = GLOW[name]
    shutil.copy(f'{folder}/{name}.geo.json', f'{ASSETS}geckolib/models/entity/{name}.geo.json')
    with open(f'{ASSETS}geckolib/animations/entity/{name}.animation.json', 'w', encoding='utf8', newline='\n') as f:
        f.write(re.sub(r'\{\s*"vector": \[\s*([^\]]*?)\s*\]\s*\}', lambda m: '{"vector": [' + re.sub(r'\s+', ' ', m[1]) + ']}', json.dumps(animations(f'{folder}/{name}.animation.json'), indent=1)) + '\n')
    texture = Image.open(f'{folder}/{name}.png').convert('RGBA')
    texture.save(f'{ASSETS}textures/entity/{name}.png')
    if always: glow(f'docs/modelos/{name}.bbmodel', texture, always).save(f'{ASSETS}textures/entity/{name}_glowmask.png')
    if lit:
        texture.save(f'{ASSETS}textures/entity/{name}_lit.png')
        glow(f'docs/modelos/{name}.bbmodel', texture, lit).save(f'{ASSETS}textures/entity/{name}_lit_glowmask.png')


if __name__ == '__main__':
    for name in sys.argv[2:] or GLOW: bring(sys.argv[1], name)
