"""Sons do mod, sintetizados. Rodar da raiz do projeto (precisa de numpy, scipy e ffmpeg):
python docs/ferramentas/sons.py            gera todos
python docs/ferramentas/sons.py sentinel   só os que têm "sentinel" no nome
python docs/ferramentas/sons.py --medir    confere volume, pico e emendas"""
import os
import sys
from concurrent.futures import ThreadPoolExecutor

import numpy as np

from sintese import *

EFFECT, AMBIENT = -16, -25
MADE = {}


def sound(*names, loop=False):
    """Registra o gerador: recebe um sorteador próprio de cada arquivo e devolve a onda."""
    def add(make):
        for i, name in enumerate(names): MADE[name] = (make, i, loop)
        return make
    return add


def save(name, wave, loop=False):
    target = AMBIENT if name.startswith('ambient/') else EFFECT
    if loop: wave = wave * min(10 ** ((target - db(np.sqrt(np.mean(wave ** 2)))) / 20), 10 ** (-4 / 20) / np.abs(wave).max())
    else: wave = level(fade(wave), target)
    write(SOUNDS + name + '.ogg', wave)


def crack(rng, hz, weight=1.0):
    """Pedra que estala: um golpe seco e farelo."""
    out = silence(.5)
    put(out, 0, struck(hz, STONE, .3, rng), 1)
    put(out, 0, noise(rng, .05, 900, 7000) * np.exp(-times(.05) * 90), .5)
    put(out, 0, struck(hz * .31, ((1, 1, 14), (1.6, .4, 20)), .4), .9 * weight)
    for at in np.sort(rng.exponential(.07, 7)): put(out, .02 + at, struck(hz * rng.uniform(2, 5), STONE, .06, rng), rng.uniform(.05, .2))
    return out


def grind(rng, seconds, start, end, body):
    """Atrito que prende e solta: pulsos que mudam de ritmo dentro de um corpo que ressoa."""
    out, at = silence(seconds + .3), 0
    while at < seconds:
        x = at / seconds
        rate = start * (end / start) ** x
        put(out, at, struck(body * rng.uniform(.94, 1.06), STONE, .12, rng), np.sin(np.pi * x) ** .6 * rng.uniform(.5, 1))
        at += rng.uniform(.8, 1.25) / rate
    return out


# ---- Sentinela da Paralisia: estátua. Nada nela tem voz.

@sound('entity/paralysis_sentinel/ambient1', 'entity/paralysis_sentinel/ambient2', 'entity/paralysis_sentinel/ambient3')
def sentinel_ambient(rng, i):
    out = silence(2.2)
    put(out, 0, grind(rng, .9 + .2 * i, 16, 45 - 8 * i, 210 - 25 * i), .5)
    put(out, 1.0 + .2 * i, crack(rng, 260 - 30 * i), 1)
    if i != 1: put(out, 1.32 + .2 * i, crack(rng, 330, .4), .4)
    return room(out, 1.8, .35, 3000)


@sound('entity/paralysis_sentinel/hurt1', 'entity/paralysis_sentinel/hurt2', 'entity/paralysis_sentinel/hurt3')
def sentinel_hurt(rng, i):
    out = silence(.7)
    put(out, 0, crack(rng, 300 + 45 * i, 1.4), 1)
    put(out, .045, crack(rng, 420 - 30 * i, .3), .55)
    return room(out, .7, .18, 3500)


@sound('entity/paralysis_sentinel/death')
def sentinel_death(rng, i):
    out = silence(2.4)
    put(out, 0, crack(rng, 280, 1.5), 1)
    put(out, .1, grind(rng, .8, 40, 14, 190), .5)
    for k in range(26):
        x = k / 26
        put(out, .55 + 1.1 * x ** .8 + rng.uniform(0, .06), crack(rng, rng.uniform(150, 420) * (1 - .4 * x), 1 - x / 2), rng.uniform(.25, .7) * (1 - .6 * x))
    put(out, 1.0, struck(52, ((1, 1, 5), (1.7, .5, 9)), .9), 1.3)
    return room(out, 1.8, .28, 2800)


@sound('entity/paralysis_sentinel/step1', 'entity/paralysis_sentinel/step2')
def sentinel_step(rng, i):
    out = silence(.6)
    put(out, 0, struck(70 - 8 * i, ((1, 1, 16), (1.9, .5, 26)), .35), 1.4)
    put(out, 0, crack(rng, 190 + 20 * i, .8), .6)
    drag = noise(rng, .28, 500, 2600)
    put(out, .1, drag * np.sin(np.pi * np.linspace(0, 1, len(drag))) ** 2 * (.6 + .4 * np.sign(np.sin(np.linspace(0, 160, len(drag))))), .22)
    return room(out, .8, .2, 2600)


# ---- Tecelão: corda friccionada e metal. Cada aviso tem um desenho próprio.

def bowed(rng, points, seconds, shake=6, depth=.02, bright=4000):
    """Corda friccionada, com tremor que cresce e o chiado do arco."""
    hz = glide(points, seconds)
    t = np.linspace(0, 1, len(hz))
    hz = hz * (1 + depth * t * np.sin(2 * np.pi * shake * times(seconds)[:len(hz)]))
    tone = band(osc(hz, SAW) + .7 * osc(hz * 1.007, SAW, 1), 120, bright)
    return tone + band(rng.normal(size=len(hz)), 1200, 6000) * .12 * (1 + t)


@sound('entity/nightmare_weaver/dive')
def weaver_dive(rng, i):
    """Mira e grita: sobe sem parar e corta no alto."""
    length = 1.05
    t = np.linspace(0, 1, int(length * RATE))
    shape = np.minimum(1, t * 12) * (.35 + .65 * t ** 1.5) * np.minimum(1, (1 - t) / .03)
    out = silence(1.6)
    put(out, 0, bowed(rng, [(0, 280), (.35, 420), (1, 1320)], length, 11, .035, 6500) * shape, 1)
    put(out, 0, bowed(rng, [(0, 297), (.35, 470), (1, 1400)], length, 8, .03, 5000) * shape, .6)
    put(out, 0, bowed(rng, [(0, 70), (1, 140)], length, 5, .01, 900) * shape, .7)
    return room(out, 1.4, .25, 5000)


@sound('entity/nightmare_weaver/needles')
def weaver_needles(rng, i):
    """Junta agulhas: tinidos que se apressam e se fecham num só."""
    out = silence(1.7)
    count = 11
    for k in range(count):
        x = k / (count - 1)
        put(out, .95 * x ** .65, struck(1250 * 2 ** (x * 1.1) * rng.uniform(.98, 1.02), METAL, .5, rng), .3 + .5 * x)
    rise = noise(rng, 1.0, 3500, 9000) * np.linspace(0, 1, RATE) ** 3
    put(out, 0, rise, .35)
    put(out, .98, struck(2720, METAL, .6, rng) + struck(1815, METAL, .6, rng), .8)
    return room(out, 1.1, .22, 7000)


# ---- Ambiente

@sound('ambient/paralysis_forest/loop', loop=True)
def forest_loop(rng, i, seconds=24):
    n = int(seconds * RATE)
    whole = lambda hz: np.full(n, round(hz * seconds) / seconds)  # número inteiro de voltas
    out = np.zeros(n)
    # Duas notas a meio tom: batem devagar e nunca resolvem.
    for hz, gain, cycles, phase in ((73.4, 1, 1, 0), (77.8, .7, 2, 2), (110, .45, 1, 4), (146.8, .22, 3, 1), (155.6, .16, 2, 5)):
        out += osc(whole(hz), HOLLOW, phase) * swing(seconds, cycles, .3, 1, phase) * gain
    out /= np.std(out)
    wind = loop_noise(rng, seconds, 180, 700) * swing(seconds, 2, .15, 1, 1) + .35 * loop_noise(rng, seconds, 900, 2600) * swing(seconds, 3, 0, 1, 3)
    out += .75 * wind
    for at in (3.1, 9.7, 16.4, 21.2):  # troncos que rangem ao longe
        creak = silence(1.4)
        put(creak, 0, bowed(rng, [(0, rng.uniform(150, 220)), (.6, rng.uniform(230, 300)), (1, 170)], 1.0, 17, .05, 1300) * np.sin(np.pi * np.linspace(0, 1, RATE)) ** 2)
        put(out, at, band(creak, 150, 1300), .55, circular=True)
    return room(out, 2.5, .4, 2200, circular=True)


def make(name):
    function, i, loop = MADE[name]
    # O sorteio depende só do nome: gerar um arquivo não muda os outros.
    wave = function(np.random.default_rng(list(name.encode())), i)
    save(name, wave, loop)


def measure():
    bad = 0
    names = sorted(os.path.relpath(os.path.join(folder, f), SOUNDS).replace(os.sep, '/')[:-4] for folder, _, files in os.walk(SOUNDS) for f in files)
    with ThreadPoolExecutor() as pool: waves = list(pool.map(lambda n: read(SOUNDS + n + '.ogg'), names))
    for name, wave in zip(names, waves):
        looped, quiet = MADE.get(name, (0, 0, False))[2], name.startswith(('ambient/', 'music/'))
        peak, whole, strong = db(np.abs(wave).max()), db(np.sqrt(np.mean(wave ** 2))), loudness(wave)
        seam = float(np.abs(wave[0] - wave[-1]).max()) if looped else 0
        effect = not quiet and not name.startswith('records/')
        wrong = peak > -3 or quiet and whole > -22 or effect and abs(strong - EFFECT) > 2.5 or seam > .01
        bad += wrong
        print(f"{'RUIM' if wrong else 'ok  '} {name:48} {len(wave) / RATE:6.2f}s  pico {peak:6.1f}  RMS {whole:6.1f}  trecho forte {strong:6.1f}" + (f'  emenda {seam:.4f}' if looped else ''))
    print(len(names), 'arquivos,', bad, 'fora do limite')
    return bad


if __name__ == '__main__':
    if '--medir' in sys.argv: sys.exit(measure() > 0)
    wanted = [n for n in MADE if len(sys.argv) < 2 or any(a in n for a in sys.argv[1:])]
    with ThreadPoolExecutor(6) as pool: list(pool.map(make, wanted))
    print(len(wanted), 'sons')
