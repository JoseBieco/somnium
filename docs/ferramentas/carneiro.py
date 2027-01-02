"""Leva o Carneiro de Névoa ou a Coruja do Blockbench para o jogo: a geometria exportada, a textura e as animações do projeto.
Rodar da raiz do projeto: python docs/ferramentas/carneiro.py <pasta com nome.geo.json> [mist_ram ou pillow_owl]"""
import base64
import io
import json
import shutil
import sys

from PIL import Image

OUT = 'common/src/main/resources/assets/somnium_insomnia_plane/'
SIGN = {'rotation': (-1, -1, 1), 'position': (-1, 1, 1), 'scale': (1, 1, 1)}


def animations(project):
    out = {}
    for a in project['animations']:
        bones = {}
        for animator in a['animators'].values():
            for key in sorted(animator.get('keyframes', []), key=lambda k: k['time']):
                p = key['data_points'][0]
                value = [round(float(p[c]) * s, 4) + 0 for c, s in zip('xyz', SIGN[key['channel']])]
                bones.setdefault(animator['name'], {}).setdefault(key['channel'], {})[f"{key['time']:.3f}"] = {'vector': value}
        out[a['name']] = {'loop': a['loop'] == 'loop', 'animation_length': a['length'], 'bones': bones}
    return {'format_version': '1.8.0', 'animations': out}


NAME = sys.argv[2] if len(sys.argv) > 2 else 'mist_ram'
project = json.load(open(f'docs/modelos/{NAME}.bbmodel', encoding='utf8'))
new, path = animations(project), OUT + f'geckolib/animations/entity/{NAME}.animation.json'
if '--conferir' in sys.argv:  # o que já existia tem de sair igual
    old = json.load(open(path, encoding='utf8'))['animations']
    for name, a in old.items():
        for bone, channels in a['bones'].items():
            for channel, keys in channels.items():
                mine = new['animations'][name]['bones'][bone][channel]
                if any(abs(x - y) > 1e-3 for t in keys for x, y in zip(keys[t]['vector'], mine[f'{float(t):.3f}']['vector'])): print('diferente:', name, bone, channel)
    sys.exit()
with open(path, 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(new, separators=(',', ':')) + '\n')
shutil.copy(f'{sys.argv[1]}/{NAME}.geo.json', OUT + f'geckolib/models/entity/{NAME}.geo.json')
Image.open(io.BytesIO(base64.b64decode(project['textures'][0]['source'].split(',')[1]))).convert('RGBA').save(OUT + f'textures/entity/{NAME}.png')
