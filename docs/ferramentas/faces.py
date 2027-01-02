"""Procura faces que piscariam: paralelas, uma sobre a outra e a menos de MIN pixel. Olha o modelo parado e em cada animação.
Rodar da raiz do projeto: python docs/ferramentas/faces.py [criatura...]"""
import glob
import json
import os
import sys

import numpy as np
from PIL import Image

ASSETS = 'common/src/main/resources/assets/somnium_insomnia_plane/'
MIN = .05


def turn(rotation, pivot):
    x, y, z = np.radians([-rotation[0], rotation[1], -rotation[2]])  # o jogo espelha x
    rx = np.array([[1, 0, 0], [0, np.cos(x), -np.sin(x)], [0, np.sin(x), np.cos(x)]])
    ry = np.array([[np.cos(y), 0, np.sin(y)], [0, 1, 0], [-np.sin(y), 0, np.cos(y)]])
    rz = np.array([[np.cos(z), -np.sin(z), 0], [np.sin(z), np.cos(z), 0], [0, 0, 1]])
    m, p = np.eye(4), np.array(pivot, float)
    m[:3, :3] = rz @ ry @ rx
    m[:3, 3] = p - m[:3, :3] @ p
    return m


def sample(keys, t):
    times = sorted(keys, key=float)
    return [np.interp(t, [float(k) for k in times], [keys[k]['vector'][i] for k in times]) for i in range(3)]


def quads(geometry, image, pose):
    """[(cubo, face, canto, dois lados, pixels visíveis, para onde aponta: nada se a peça não tem espessura)]"""
    bones, world, out = {b['name']: b for b in geometry['bones']}, {}, []
    def matrix(name):
        if name in world: return world[name]
        bone, moves = bones[name], pose.get(name, {})
        rotation = np.add(bone.get('rotation', [0, 0, 0]), moves.get('rotation', [0, 0, 0]))
        m = turn(rotation, bone['pivot'])
        shift = np.eye(4); shift[:3, 3] = moves.get('position', [0, 0, 0])
        world[name] = (matrix(bone['parent']) if 'parent' in bone else np.eye(4)) @ shift @ m
        return world[name]
    for name, bone in bones.items():
        for index, cube in enumerate(bone.get('cubes', [])):
            m = matrix(name)
            if 'rotation' in cube: m = m @ turn(cube['rotation'], cube['pivot'])
            grow = cube.get('inflate', 0)
            low, high = np.array(cube['origin'], float) - grow, np.add(cube['origin'], cube['size']) + grow
            w, h, d = (int(s) for s in cube['size']); u, v = (0, 0) if isinstance(cube['uv'], dict) else cube['uv']
            # Eixo da face, textura (x, y, largura, altura) e para que lado do modelo correm u e v.
            faces = {'top': (1, 1, (u + d, v, w, d), (0, 1), (2, 1)), 'bottom': (1, 0, (u + d + w, v, w, d), (0, 1), (2, 1)), 'right': (0, 0, (u, v + d, d, h), (2, 1), (1, -1)),
                     'front': (2, 0, (u + d, v + d, w, h), (0, 1), (1, -1)), 'left': (0, 1, (u + d + w, v + d, d, h), (2, -1), (1, -1)), 'back': (2, 1, (u + 2 * d + w, v + d, w, h), (0, -1), (1, -1))}
            for face, (axis, side, (fx, fy, fw, fh), (au, su), (av, sv)) in faces.items():
                if isinstance(cube['uv'], dict):  # cada face com a sua textura
                    own = cube['uv'].get({'top': 'up', 'bottom': 'down', 'right': 'east', 'front': 'north', 'left': 'west', 'back': 'south'}[face])
                    if not own: continue
                    (x0, y0), (dx, dy) = own['uv'], own['uv_size']
                    fx, fy, fw, fh = (round(n) for n in (min(x0, x0 + dx), min(y0, y0 + dy), abs(dx), abs(dy)))
                if not fw or not fh: continue
                seen = np.array(image.crop((fx, fy, fx + fw, fy + fh)))[..., 3] > 0
                if not seen.any(): continue
                corner = np.where([axis == i for i in range(3)], high if side else low, low).astype(float)
                corner[au] = low[au] if su > 0 else high[au]; corner[av] = low[av] if sv > 0 else high[av]
                du, dv = np.zeros(3), np.zeros(3)
                du[au], dv[av] = su * (high - low)[au], sv * (high - low)[av]
                r = m[:3, :3]
                out.append(((name, index), face, r @ corner + m[:3, 3], r @ du, r @ dv, seen, None if min(cube['size']) == 0 else r[:, axis] * (1 if side else -1)))
    return out


def clashes(faces, least=.05):
    found = []
    normals = [np.cross(f[3], f[4]) for f in faces]
    normals = [n / np.linalg.norm(n) for n in normals]
    for i, a in enumerate(faces):
        fw, fh = a[5].shape[1], a[5].shape[0]
        for j in range(i + 1, len(faces)):
            b = faces[j]
            if a[0] == b[0] or abs(normals[i] @ normals[j]) < .9995: continue
            if a[6] is not None and b[6] is not None and a[6] @ b[6] < 0: continue  # encostadas, uma tapa a outra
            # Pontos da face a, um a cada quarto de pixel, vistos no sistema da face b.
            if abs(normals[j] @ (a[2] + a[3] / 2 + a[4] / 2 - b[2])) > MIN + .3: continue
            us, vs = np.meshgrid((np.arange(fw * 4) + .5) / fw / 4, (np.arange(fh * 4) + .5) / fh / 4)
            points = a[2] + us[..., None] * a[3] + vs[..., None] * a[4] - b[2]
            bu, bv = points @ b[3] / (b[3] @ b[3]), points @ b[4] / (b[4] @ b[4])
            inside = (np.abs(points @ normals[j]) < MIN) & (bu > 0) & (bu < 1) & (bv > 0) & (bv < 1)
            inside &= a[5][(vs * fh).astype(int), (us * fw).astype(int)]
            if not inside.any(): continue
            inside &= b[5][np.clip((bv * b[5].shape[0]).astype(int), 0, b[5].shape[0] - 1), np.clip((bu * b[5].shape[1]).astype(int), 0, b[5].shape[1] - 1)]
            area = inside.sum() / 16
            if area >= least: found.append((area, a[0], a[1], b[0], b[1]))
    return found


if __name__ == '__main__':
    total = 0
    for name in sys.argv[1:] or sorted(os.path.basename(p)[:-9] for p in glob.glob(ASSETS + 'geckolib/models/entity/*.geo.json')):
        geometry = json.load(open(f'{ASSETS}geckolib/models/entity/{name}.geo.json', encoding='utf8'))['minecraft:geometry'][0]
        image = Image.open(f'{ASSETS}textures/entity/{name}.png').convert('RGBA')
        moves = json.load(open(f'{ASSETS}geckolib/animations/entity/{name}.animation.json', encoding='utf8'))['animations']
        worst = {}
        for label, pose in [('parado', {})] + [(f'{a} {t:.2f}', {b: {c: sample(k, t) for c, k in channels.items() if c != 'scale'} for b, channels in body['bones'].items()})
                                               for a, body in moves.items() if a != 'death' for t in np.linspace(0, body['animation_length'], 5)[:4]]:
            for area, *pair in clashes(quads(geometry, image, pose)):
                key = tuple(map(str, pair))
                if area > worst.get(key, (0,))[0]: worst[key] = (area, label)
        total += len(worst)
        print(f'{name}: {len(worst)}')
        for key, (area, label) in sorted(worst.items(), key=lambda e: -e[1][0])[:14]: print(f'   {area:5.1f} px², {label}: ' + ' '.join(key))
    sys.exit(total > 0)
