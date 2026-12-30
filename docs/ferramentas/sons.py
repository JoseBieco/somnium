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



@sound('entity/nightmare_weaver/ambient1', 'entity/nightmare_weaver/ambient2', 'entity/nightmare_weaver/ambient3')
def weaver_ambient(rng, i):
    """Um violoncelo que respira."""
    a, b, c = ((73, 110, 69), (87, 82, 123), (65, 98, 92))[i]
    length = 1.7
    out = silence(2.2)
    put(out, 0, swell(bowed(rng, [(0, a), (.5, b), (1, c)], length, 5, .03, 1800), .8), 1)
    put(out, 0, swell(bowed(rng, [(0, a * 2.12), (.5, b * 2.1), (1, c * 2.15)], length, 7, .03, 2600), 1.4), .35)
    for at in np.sort(rng.uniform(.2, 1.5, 5)): put(out, at, struck(rng.uniform(700, 1500), WOOD, .06, rng), .3)
    return room(out, 2.4, .4, 3000)


@sound('entity/nightmare_weaver/hurt1', 'entity/nightmare_weaver/hurt2', 'entity/nightmare_weaver/hurt3')
def weaver_hurt(rng, i):
    hz = (233, 262, 208)[i]
    out = silence(.8)
    put(out, 0, shaped(bowed(rng, [(0, hz), (.15, hz * 1.6), (1, hz * .7)], .5, 14, .06, 5000), .02, .9), 1)
    put(out, 0, shaped(bowed(rng, [(0, hz * 1.06), (.15, hz * 1.75), (1, hz * .72)], .5, 11, .06, 5000), .02, .9), .6)
    put(out, 0, struck(120, WOOD, .2, rng), .8)
    return room(out, 1.2, .25, 4200)


@sound('entity/nightmare_weaver/death')
def weaver_death(rng, i):
    """As cordas arrebentam uma a uma e o relógio cai."""
    out = silence(5)
    put(out, 0, shaped(bowed(rng, [(0, 330), (.1, 700), (.5, 262), (1, 41)], 3.6, 9, .06, 4500), .01, .7), 1)
    put(out, 0, shaped(bowed(rng, [(0, 349), (.1, 760), (.5, 247), (1, 39)], 3.6, 7, .07, 3500), .01, .7), .7)
    for k in range(8): put(out, .4 + .33 * k + rng.uniform(0, .1), struck(1400 * .84 ** k, ((1, 1, 9), (2.01, .6, 12), (3.03, .4, 16)), .5, rng), .5)
    put(out, 3.3, struck(freq(38), BELL, 1.6, soft=.004), 1.1)
    put(out, 3.3, struck(48, ((1, 1, 4), (1.6, .5, 8)), 1.2), 1.2)
    return room(out, 2.8, .35, 3200)


@sound('entity/nightmare_weaver/wake')
def weaver_wake(rng, i):
    """O casulo rasga e um acorde errado abre os olhos."""
    out = silence(4.4)
    for at in np.sort(rng.uniform(0, 1.1, 16)): put(out, at, crack(rng, rng.uniform(260, 700), .4), .25 + .3 * at)
    for k, hz in enumerate((55, 110, 116.5, 164.8, 233)):
        n = 3.4 - .12 * k
        wave = bowed(rng, [(0, hz * .8), (.3, hz), (1, hz * 1.02)], n, 5 + k, .015, 2600)
        put(out, .5 + .12 * k, wave * np.linspace(0, 1, len(wave)) ** 1.5 * np.minimum(1, np.linspace(1, 0, len(wave)) / .15), .8 / (1 + .3 * k))
    put(out, 1.1, struck(freq(38), BELL, 3, soft=.004), .8)
    return room(out, 2.8, .35, 3500)


@sound('entity/nightmare_weaver/vanish')
def weaver_vanish(rng, i):
    """Uma ilusão que se desfaz: vidro ao contrário."""
    out = silence(1.3)
    ghost = sum(struck(hz, METAL, .6, rng) for hz in (1180, 1560, 2090))[::-1]
    put(out, 0, fade(ghost, .05, .01), .8)
    put(out, .6, whoosh(rng, .5, 900, 5000, .3), .5)
    return room(out, 1.3, .35, 6000)


@sound('entity/nightmare_weaver/web')
def weaver_web(rng, i):
    """Fios que esticam no chão e travam."""
    out = silence(1.7)
    for k in range(5):
        hz = 180 * 1.22 ** k
        wave = osc(glide([(0, hz), (1, hz * 1.9)], .8), ((1, 1), (2, .6), (3, .4), (4, .2)))
        put(out, .07 * k, wave * np.linspace(.1, 1, len(wave)) ** 2 * (.6 + .4 * np.sign(np.sin(2 * np.pi * (24 + 5 * k) * times(.8)))), .3)
    for k in range(4): put(out, 1.0 + .03 * k, struck(390 * 1.31 ** k, ((1, 1, 14), (2, .6, 18), (3, .4, 24)), .4, rng), .8)
    return room(out, 1.0, .2, 4500)


@sound('entity/nightmare_weaver/clones')
def weaver_clones(rng, i):
    """Uma nota que se abre em três."""
    out = silence(2)
    for end, delay in ((1, 0), (1.335, .1), (.75, .2)):
        wave = bowed(rng, [(0, 392), (.3, 392), (1, 392 * end)], 1.4, 7, .02, 4500)
        put(out, delay, swell(wave, .7), .7)
    for k, n in enumerate((79, 84, 74)): put(out, .45 + .13 * k, struck(freq(n), METAL, .8, rng), .4)
    return room(out, 1.7, .4, 5000)


@sound('entity/nightmare_weaver/call')
def weaver_call(rng, i):
    """Trompa de osso: duas notas, a segunda mais alta."""
    out = silence(2.2)
    for at, hz, length in ((0, 116.5, .55), (.5, 174.6, 1.1)):
        t = times(length)
        horn = osc(np.full(len(t), hz) * (1 + .006 * np.sin(2 * np.pi * 5 * t)), tuple((k, 1 / k ** .8) for k in range(1, 14)))
        put(out, at, band(horn, 90, 2400) * np.minimum(1, t / .06) * np.minimum(1, (length - t) / .15), .8)
        put(out, at, band(rng.normal(size=len(t)), 600, 2500) * np.exp(-t * 8), .3)
    return room(out, 2.4, .4, 2600)


@sound('entity/nightmare_weaver/inversion')
def weaver_inversion(rng, i):
    """O chão perde o peso: um grave que desaba e um agudo que sobe."""
    out = silence(2)
    down, up = glide([(0, 190), (1, 34)], 1.3), glide([(0, 260), (1, 1900)], 1.3)
    ramp = np.linspace(0, 1, len(down))
    put(out, 0, osc(down, ((1, 1), (2, .5), (3, .25))) * np.minimum(1, (1 - ramp) / .1), 1.1)
    put(out, 0, osc(up, HOLLOW) * ramp ** 1.5 * np.minimum(1, (1 - ramp) / .04), .4)
    put(out, 1.3, struck(62, STONE, .5, rng), 1.3)
    put(out, 1.3, crack(rng, 240, 1), .5)
    return room(out, 1.5, .25, 4000)


@sound('entity/nightmare_weaver/pockets')
def weaver_pockets(rng, i):
    """O tempo engrossa: um relógio que vai parando dentro d'água."""
    out = silence(2.4)
    at = 0
    for k in range(9):
        clockwork(rng, at, out, .7 + .05 * k, .93 ** k)
        at += .06 * 1.3 ** k
    thick = osc(glide([(0, 220), (1, 65)], 1.8), ((1, 1), (1.5, .5), (2, .4)))
    out = band(out, 60, 2200)
    put(out, 0, swell(thick * (1 + .5 * np.sin(2 * np.pi * np.cumsum(glide([(0, 14), (1, 2.5)], 1.8)) / RATE)), .8), .5)
    return room(out, 1.9, .35, 2000)


@sound('entity/nightmare_weaver/spiral')
def weaver_spiral(rng, i):
    """Três subidas, cada uma mais alta: ele vai mergulhar três vezes."""
    out = silence(2)
    for k in range(3):
        base = 262 * 1.35 ** k
        wave = bowed(rng, [(0, base), (.2, base), (1, base * 1.9)], .42, 14, .03, 6000)
        put(out, .43 * k, wave * np.linspace(.3, 1, len(wave)) * np.minimum(1, np.linspace(1, 0, len(wave)) / .08), .6 + .2 * k)
        put(out, .43 * k, struck(freq(50 + 3 * k), BELL, .8), .5)
    return room(out, 1.4, .25, 5500)


@sound('entity/nightmare_weaver/tick')
def weaver_tick(rng, i):
    out = silence(.5)
    clockwork(rng, 0, out, 1, .6)
    put(out, 0, struck(82, WOOD, .3), .8)
    return room(out, .9, .25, 2600)


@sound('entity/nightmare_weaver/heartbeat')
def weaver_heartbeat(rng, i):
    out = silence(1.1)
    for at, gain, hz in ((0, 1, 58), (.26, .7, 50)):
        t = times(.35)
        put(out, at, np.sin(2 * np.pi * np.cumsum(hz * (1 + .8 * np.exp(-t * 40))) / RATE) * np.exp(-t * 11), gain)
        put(out, at, band(rng.normal(size=len(t)), 80, 380) * np.exp(-t * 30), .7 * gain)
    return room(out, 1.2, .3, 900)


@sound('entity/nightmare_weaver/hover')
def weaver_hover(rng, i):
    """Guarda aberta: a corda afrouxa, em vez de apertar."""
    out = silence(1.7)
    put(out, 0, shaped(bowed(rng, [(0, 330), (1, 123)], 1.1, 6, .04, 2200), .1, .8), .9)
    for k in range(6): put(out, .1 + .11 * k + .012 * k * k, struck(1050 * .88 ** k, WOOD, .1, rng), .5)
    return room(out, 1.5, .35, 3200)


def throat(rng, points, seconds, formants, rough=0.0, air=.2):
    """Garganta: zumbido que passa por ressonâncias. ``rough`` racha a voz; ``air`` é o sopro."""
    hz = glide(points, seconds)
    n = len(hz)
    hz = hz * (1 + .012 * np.sin(2 * np.pi * 5.3 * times(seconds)[:n] + rng.uniform(0, 6)))
    if rough: hz = hz * (1 + rough * band(rng.normal(size=n), 20, 90) / .06)
    source = osc(hz, SAW) + air * 3 * rng.normal(size=n)
    return sum(gain * band(source, f * .82, f * 1.2) for f, gain in formants)


def arc(n, attack=.08, power=1.0):
    """Envelope que abre rápido e fecha devagar."""
    t = np.linspace(0, 1, n)
    return np.minimum(1, t / attack) * (1 - t) ** power


def shaped(wave, attack=.08, power=1.0): return wave * arc(len(wave), attack, power)


def swell(wave, power=1.0): return wave * np.sin(np.pi * np.linspace(0, 1, len(wave))) ** power


def whoosh(rng, seconds, low, high, peak=.5):
    """Ar que passa: ruído cuja faixa sobe e desce."""
    out = np.zeros(int(seconds * RATE))
    t = np.linspace(0, 1, len(out))
    for k in range(5):
        f = low * (high / low) ** (k / 4)
        center = peak * k / 4
        out += band(rng.normal(size=len(out)), f * .7, f * 1.4) * np.exp(-((t - center - .1) / .22) ** 2)
    return fade(out, .02, .06)


# ---- Sonho: sinos, sopro e notas maiores.

@sound('entity/mist_ram/ambient1', 'entity/mist_ram/ambient2', 'entity/mist_ram/ambient3')
def ram_ambient(rng, i):
    """Balido abafado, como se viesse de dentro de uma nuvem."""
    hz, length = (196, 220, 175)[i], (.95, .75, 1.15)[i]
    voice = throat(rng, [(0, hz * .92), (.2, hz * 1.08), (1, hz * .88)], length, ((620, 1), (1150, .6), (2300, .15)), .004, .3)
    voice = voice * (1 - .45 * (.5 + .5 * np.sin(2 * np.pi * 8.5 * times(length)[:len(voice)])))
    out = silence(length + .3)
    put(out, 0, swell(voice, .7), 1)
    put(out, 0, swell(noise(rng, length, 300, 1400), 1.2), .1)
    return room(out, 1.6, .4, 2600)


@sound('entity/mist_ram/hurt1', 'entity/mist_ram/hurt2', 'entity/mist_ram/hurt3')
def ram_hurt(rng, i):
    hz = (262, 294, 247)[i]
    voice = throat(rng, [(0, hz), (.25, hz * 1.22), (1, hz * .85)], .42, ((700, 1), (1300, .6)), .005, .35)
    return room(shaped(voice, .06, .8), .9, .3, 2800)


@sound('entity/mist_ram/death')
def ram_death(rng, i):
    """O balido se desfaz em ar."""
    voice = throat(rng, [(0, 240), (.2, 262), (1, 120)], 1.3, ((620, 1), (1100, .5)), .004, .4)
    out = silence(2)
    put(out, 0, shaped(voice, .05, 1.3), 1)
    put(out, .4, swell(noise(rng, 1.4, 300, 1800)), .3)
    return room(out, 1.8, .45, 2400)


def hum(rng, notes, step, length=.5):
    """Allay de nuvem: canta de boca fechada, com um sininho em cada nota."""
    out = silence(step * len(notes) + length + .4)
    for k, n in enumerate(notes):
        t = times(length)
        tone = osc(freq(n) * (1 + .008 * np.sin(2 * np.pi * 6 * t)), ((1, 1), (2, .22), (3, .06))) + band(rng.normal(size=len(t)), freq(n) * .9, freq(n) * 2) * .25
        put(out, k * step, swell(tone, .6), .55)
        put(out, k * step, struck(freq(n + 12), BOX, .9), .3)
    return room(out, 1.5, .4, 6000)


@sound('entity/cloud_allay/ambient1', 'entity/cloud_allay/ambient2', 'entity/cloud_allay/ambient3')
def allay_ambient(rng, i): return hum(rng, ((86, 90, 93), (93, 90), (90, 88, 86, 81))[i], (.17, .22, .15)[i])


@sound('entity/cloud_allay/hurt1', 'entity/cloud_allay/hurt2', 'entity/cloud_allay/hurt3')
def allay_hurt(rng, i): return hum(rng, ((95, 91), (93, 88), (96, 92))[i], .07, .22)


@sound('entity/cloud_allay/death')
def allay_death(rng, i): return hum(rng, (93, 90, 86, 81, 74), .16, .4)


@sound('entity/patched_bear/hum1', 'entity/patched_bear/hum2', 'entity/patched_bear/hum3')
def bear_hum(rng, i): return hum(rng, ((74, 77, 81), (79, 77, 74), (74, 81, 79, 77))[i], (.2, .24, .18)[i])


@sound('entity/patched_bear/mend')
def bear_mend(rng, i): return hum(rng, (69, 74, 78, 81, 86), .13, .5)


@sound('entity/patched_bear/squeak1', 'entity/patched_bear/squeak2', 'entity/patched_bear/squeak3')
def bear_squeak(rng, i): return hum(rng, ((88, 93), (91, 86), (86, 90))[i], .06, .16)


@sound('entity/memory_firefly/ambient1', 'entity/memory_firefly/ambient2', 'entity/memory_firefly/ambient3')
def firefly_ambient(rng, i):
    """Um bando: vários pontinhos de vidro, quase ao mesmo tempo."""
    out = silence(1.5)
    notes = (98, 102, 105, 107, 110)
    for at in np.sort(rng.uniform(0, .75, 6 + i)): put(out, at, struck(freq(rng.choice(notes)), BOX, .5, soft=.004), rng.uniform(.3, 1))
    return room(out, 1.4, .5, 8000)


@sound('entity/updraft/start')
def updraft_start(rng, i):
    out = silence(1.8)
    put(out, 0, whoosh(rng, 1.4, 350, 3200, .7), 1)
    for k, n in enumerate((74, 78, 81, 86)): put(out, .08 + k * .1, struck(freq(n), BOX, .9), .12)
    return room(out, 1.3, .3, 6000)


# ---- Pesadelo: corda, madeira, pedra e relógio.

@sound('entity/abyssal_phantom/ambient1', 'entity/abyssal_phantom/ambient2', 'entity/abyssal_phantom/ambient3')
def abyssal_ambient(rng, i):
    """Chamado longo e grave, como baleia num poço."""
    a, b, c = ((165, 247, 131), (147, 131, 208), (196, 156, 110))[i]
    length = 1.5 + .2 * i
    out = silence(length + .4)
    put(out, 0, swell(throat(rng, [(0, a), (.45, b), (1, c)], length, ((480, 1), (950, .6), (2100, .25)), .003, .15), .8), 1)
    put(out, .05, swell(bowed(rng, [(0, a * 2), (.45, b * 2.02), (1, c * 2)], length, 5, .02, 2200), 1.5), .12)
    return room(out, 2.6, .5, 2600)


@sound('entity/abyssal_phantom/hurt1', 'entity/abyssal_phantom/hurt2', 'entity/abyssal_phantom/hurt3')
def abyssal_hurt(rng, i):
    hz = (392, 440, 349)[i]
    return room(shaped(throat(rng, [(0, hz), (.15, hz * 1.4), (1, hz * .6)], .45, ((900, 1), (1700, .8), (3100, .4)), .02, .3), .03, .9), 1.1, .28, 3800)


@sound('entity/abyssal_phantom/death')
def abyssal_death(rng, i):
    out = silence(2.2)
    put(out, 0, shaped(throat(rng, [(0, 420), (.12, 520), (1, 78)], 1.7, ((700, 1), (1300, .7), (2600, .3)), .015, .3), .03, .8), 1)
    put(out, .7, swell(noise(rng, 1.3, 1500, 6000)), .12)  # vira areia
    return room(out, 2.2, .4, 2800)


@sound('entity/abyssal_phantom/shoot1', 'entity/abyssal_phantom/shoot2')
def abyssal_shoot(rng, i):
    out = silence(.9)
    put(out, 0, shaped(noise(rng, .35, 1200, 7500), .02, 2.5), 1)
    put(out, 0, shaped(throat(rng, [(0, 210 + 30 * i), (1, 95)], .3, ((500, 1), (1200, .5)), .02, .4), .03, 1.2), 1)
    for at in rng.uniform(.04, .4, 14): put(out, at, noise(rng, .015, 3000, 9000) * np.exp(-times(.015) * 250), .4)
    return room(out, .8, .2, 5000)


@sound('entity/crawling_phantom/hurt1', 'entity/crawling_phantom/hurt2', 'entity/crawling_phantom/hurt3')
def crawler_hurt(rng, i):
    """Chiado seco de quem rasteja, com estalo de casca."""
    hz = (620, 700, 560)[i]
    out = silence(.5)
    put(out, 0, shaped(throat(rng, [(0, hz), (.2, hz * 1.3), (1, hz * .7)], .32, ((1500, 1), (2900, .8), (4300, .3)), .04, .5), .03, 1), 1)
    put(out, 0, struck(330 + 40 * i, WOOD, .15, rng), .6)
    return room(out, .7, .2, 4500)


@sound('entity/crawling_phantom/death')
def crawler_death(rng, i):
    out = silence(1.5)
    put(out, 0, shaped(throat(rng, [(0, 700), (.15, 820), (1, 180)], .9, ((1300, 1), (2500, .7)), .04, .5), .03, 1), 1)
    for k in range(9): put(out, .25 + .08 * k + rng.uniform(0, .03), struck(rng.uniform(220, 480), WOOD, .15, rng), .5 - .04 * k)
    return room(out, 1.2, .3, 3500)


@sound('entity/crawling_phantom/pounce1', 'entity/crawling_phantom/pounce2')
def crawler_pounce(rng, i):
    out = silence(.9)
    put(out, 0, struck(150, WOOD, .2, rng), .9)
    put(out, .02, whoosh(rng, .5, 500, 3500, .5), .8)
    put(out, .02, shaped(throat(rng, [(0, 380 + 50 * i), (1, 1000 + 80 * i)], .4, ((1400, 1), (2800, .8)), .03, .5), .2, .6), .8)
    return room(out, .8, .2, 5000)


@sound('entity/distorted_vex/ambient1', 'entity/distorted_vex/ambient2', 'entity/distorted_vex/ambient3')
def vex_ambient(rng, i):
    """Risada de corda: sobe aos pulos e desafina."""
    out = silence(1.2)
    base = (640, 720, 560)[i]
    for k in range(4 + i % 2):
        hz = base * (1.12 ** (k if i != 1 else -k)) * rng.uniform(.97, 1.03)
        put(out, k * .12, shaped(bowed(rng, [(0, hz), (.4, hz * 1.12), (1, hz * .9)], .13, 20, .03, 5000), .1, .7), .9 - .12 * k)
    return room(out, 1.0, .3, 4500)


@sound('entity/distorted_vex/hurt1', 'entity/distorted_vex/hurt2', 'entity/distorted_vex/hurt3')
def vex_hurt(rng, i):
    hz = (980, 1100, 880)[i]
    return room(shaped(bowed(rng, [(0, hz), (.15, hz * 1.5), (1, hz * .75)], .28, 25, .06, 7000), .03, 1), .7, .2, 5500)


@sound('entity/distorted_vex/death')
def vex_death(rng, i):
    out = silence(1.5)
    put(out, 0, shaped(bowed(rng, [(0, 1250), (.2, 1500), (1, 210)], .9, 22, .08, 6000), .02, .9), 1)
    for k in range(6): put(out, .5 + .07 * k, struck(1900 * .88 ** k, METAL, .4, rng), .16)
    return room(out, 1.3, .3, 4500)


def clockwork(rng, at, out, gain=1.0, low=1.0):
    """Um tique de relógio de parede: dois dentes e a caixa de madeira."""
    put(out, at, struck(900 * low, WOOD, .08, rng), .7 * gain)
    put(out, at + .012, struck(2100 * low, METAL, .05, rng), .25 * gain)
    put(out, at, struck(170 * low, WOOD, .2), .8 * gain)


@sound('entity/pendulum_specter/ambient1', 'entity/pendulum_specter/ambient2', 'entity/pendulum_specter/ambient3')
def specter_ambient(rng, i):
    """Tique, taque e um suspiro."""
    out = silence(1.9)
    clockwork(rng, 0, out)
    clockwork(rng, (.6, .45, .75)[i], out, .8, .8)
    a = (147, 165, 131)[i]
    put(out, .15, swell(throat(rng, [(0, a), (.5, a * 1.19), (1, a * .94)], 1.4, ((420, 1), (900, .5), (2500, .15)), .002, .6), 1.2), .5)
    return room(out, 2.0, .45, 2800)


@sound('entity/pendulum_specter/hurt1', 'entity/pendulum_specter/hurt2', 'entity/pendulum_specter/hurt3')
def specter_hurt(rng, i):
    out = silence(.7)
    put(out, 0, struck((440, 494, 392)[i], METAL, .5, rng), .7)
    put(out, 0, shaped(throat(rng, [(0, 330 + 30 * i), (.2, 415), (1, 220)], .4, ((600, 1), (1200, .6)), .006, .7), .04, .9), .9)
    return room(out, 1.0, .3, 3800)


@sound('entity/pendulum_specter/death')
def specter_death(rng, i):
    """A corda do relógio acaba: os tiques se espaçam e a mola solta."""
    out = silence(2.6)
    at = 0
    for k in range(7):
        clockwork(rng, at, out, 1 - .08 * k, .95 ** k)
        at += .07 * 1.35 ** k
    put(out, .1, shaped(throat(rng, [(0, 330), (1, 87)], 1.5, ((500, 1), (1000, .5)), .004, .7), .05, .8), .7)
    spring = times(.9)
    put(out, 1.35, np.sin(2 * np.pi * np.cumsum(260 + 180 * np.exp(-spring * 4) * np.sin(2 * np.pi * 22 * spring)) / RATE) * np.exp(-spring * 4.5), .5)
    return room(out, 1.8, .35, 3000)


@sound('entity/pendulum_specter/pulse')
def specter_pulse(rng, i):
    out = silence(2.4)
    put(out, 0, struck(freq(50), BELL, 2.2, soft=.004), 1)
    put(out, 0, struck(freq(51) * 1.01, BELL, 2.0, soft=.004), .45)
    put(out, 0, whoosh(rng, .9, 200, 1500, .6), .25)
    return room(out, 1.8, .3, 3000)


# ---- Criaturas da trégua: sono, madeira e relógio.

@sound('entity/sleepwalker/ambient1', 'entity/sleepwalker/ambient2', 'entity/sleepwalker/ambient3')
def sleepwalker_ambient(rng, i):
    """Ressona: o ar entra raspando e sai num murmúrio."""
    a = (110, 98, 123)[i]
    out = silence(2.6)
    put(out, 0, swell(noise(rng, 1.0, 250, 1100) * (.6 + .4 * np.sin(2 * np.pi * 24 * times(1.0))), 1.4), .8)
    put(out, 1.2, swell(throat(rng, [(0, a), (.3, a * 1.06), (1, a * .8)], 1.1, ((360, 1), (780, .4)), .003, .8), 1.2), .7)
    return room(out, 1.8, .4, 2200)


@sound('entity/sleepwalker/wake')
def sleepwalker_wake(rng, i):
    """Prende o fôlego e solta uma nota que sobe: o aviso de que ouviu."""
    out = silence(1.6)
    put(out, 0, swell(whoosh(rng, .5, 300, 3000, .7)), .7)
    put(out, .3, shaped(throat(rng, [(0, 196), (.35, 330), (1, 294)], .9, ((650, 1), (1250, .7), (2600, .2)), .006, .5), .08, .8), 1)
    put(out, .3, struck(freq(76), BOX, .9, soft=.003), .35)
    return room(out, 1.4, .35, 3600)


@sound('entity/sleepwalker/hurt1', 'entity/sleepwalker/hurt2', 'entity/sleepwalker/hurt3')
def sleepwalker_hurt(rng, i):
    hz = (208, 233, 185)[i]
    return room(shaped(throat(rng, [(0, hz), (.2, hz * 1.3), (1, hz * .8)], .42, ((620, 1), (1200, .6)), .006, .5), .05, .8), .9, .3, 3000)


@sound('entity/sleepwalker/death')
def sleepwalker_death(rng, i):
    """Um bocejo que não acaba, e uma nota de caixinha de música."""
    out = silence(2.6)
    put(out, 0, swell(throat(rng, [(0, 185), (.3, 247), (1, 82)], 1.8, ((560, 1), (1000, .5)), .003, .6), .8), 1)
    put(out, 1.3, struck(freq(69), BOX, 1.2, soft=.003), .35)
    return room(out, 2.0, .45, 2400)


@sound('entity/sleepwalker/truce')
def sleepwalker_truce(rng, i):
    """Um "hm" contente, de quem reconhece alguém no meio do sono."""
    out = silence(1.6)
    put(out, 0, swell(throat(rng, [(0, 147), (.4, 175), (1, 156)], .8, ((380, 1), (820, .4)), .003, .5), .9), .8)
    put(out, .25, struck(freq(81), BOX, .8, soft=.004), .25)
    return room(out, 1.3, .35, 2400)


@sound('entity/sleepless_ram/reveal')
def sleepless_ram_reveal(rng, i):
    """O balido começa igual ao dos outros e desce para algo que não é carneiro."""
    out = silence(1.9)
    put(out, 0, shaped(throat(rng, [(0, 196), (.2, 208), (.45, 120), (1, 62)], 1.2, ((620, 1), (1150, .7), (2500, .3)), .012, .9), .04, .9), 1)
    put(out, .3, swell(noise(rng, .9, 180, 900), .8), .4)
    return room(out, 1.3, .3, 3200)


@sound('entity/sleepless_ram/charge')
def sleepless_ram_charge(rng, i):
    """Cascos em disparada sobre um sopro."""
    out = silence(1.3)
    for k in range(6): put(out, .02 + k * .13, struck(82 + 9 * (k % 2), BOX, .16, rng), .9)
    put(out, 0, swell(whoosh(rng, 1.0, 200, 1800, .6)), .6)
    return room(out, .9, .25, 2600)


@sound('entity/sleepless_ram/hurt1', 'entity/sleepless_ram/hurt2', 'entity/sleepless_ram/hurt3')
def sleepless_ram_hurt(rng, i):
    hz = (156, 175, 139)[i]
    return room(shaped(throat(rng, [(0, hz), (.25, hz * 1.25), (1, hz * .7)], .45, ((600, 1), (1250, .7)), .012, .8), .05, .8), .9, .3, 2800)


@sound('entity/sleepless_ram/death')
def sleepless_ram_death(rng, i):
    """Enfim dorme: o ronco grave vira o balido manso do rebanho."""
    out = silence(2.4)
    put(out, 0, shaped(throat(rng, [(0, 110), (.3, 98), (1, 82)], .9, ((560, 1), (1000, .5)), .012, .8), .05, .9), 1)
    put(out, .8, swell(throat(rng, [(0, 180), (.2, 196), (1, 131)], 1.1, ((620, 1), (1150, .5)), .003, .4), .8), .6)
    return room(out, 1.9, .45, 2400)


@sound('entity/sleepless_ram/truce')
def sleepless_ram_truce(rng, i):
    """Um balido curto, de boca fechada."""
    out = silence(1.4)
    put(out, 0, swell(throat(rng, [(0, 165), (.4, 185), (1, 175)], .6, ((420, 1), (900, .4)), .003, .4), .9), .8)
    return room(out, 1.2, .35, 2200)


@sound('entity/bark_eye/open')
def bark_eye_open(rng, i):
    """A casca racha e algo molhado se abre atrás dela."""
    out = silence(1.5)
    put(out, 0, grind(rng, .45, 14, 40, 190), .7)
    put(out, .4, crack(rng, 240, .7), .8)
    put(out, .42, swell(whoosh(rng, .5, 250, 1400, .3)), .8)
    put(out, .5, swell(throat(rng, [(0, 98), (.4, 156), (1, 139)], .7, ((480, 1), (1500, .5)), .003, .5), .9), .4)
    return room(out, 1.2, .3, 3200)


@sound('entity/bark_eye/shoot')
def bark_eye_shoot(rng, i):
    """Uma gota que se solta: a nota sobe e estala."""
    t = times(.22)
    out = silence(.8)
    put(out, 0, np.sin(2 * np.pi * np.cumsum(260 + 700 * (t / .22) ** 2) / RATE) * np.exp(-t * 9), .9)
    put(out, .1, swell(whoosh(rng, .4, 500, 3200, .3)), .5)
    return room(out, 1.1, .35, 4000)


@sound('entity/bark_eye/hurt1', 'entity/bark_eye/hurt2', 'entity/bark_eye/hurt3')
def bark_eye_hurt(rng, i):
    hz = (311, 349, 277)[i]
    out = silence(.6)
    put(out, 0, struck(hz * .6, WOOD, .2, rng), .8)
    put(out, 0, shaped(throat(rng, [(0, hz), (.2, hz * 1.35), (1, hz * .8)], .35, ((700, 1), (1700, .6)), .008, .6), .05, .9), .8)
    return room(out, .9, .3, 3600)


@sound('entity/bark_eye/death')
def bark_eye_death(rng, i):
    """O lamento seca e o nó se solta da árvore."""
    out = silence(2.2)
    put(out, 0, swell(throat(rng, [(0, 294), (.3, 330), (1, 110)], 1.2, ((560, 1), (1400, .5)), .005, .6), .8), .9)
    put(out, .9, crack(rng, 200), 1)
    put(out, 1.2, crack(rng, 150, .6), .5)
    return room(out, 1.7, .4, 2800)


@sound('entity/bark_eye/truce')
def bark_eye_truce(rng, i):
    """A madeira range devagar, como uma pálpebra que pesa."""
    out = silence(1.5)
    put(out, 0, grind(rng, .7, 26, 12, 240), .5)
    put(out, .2, struck(freq(67), BOX, .9, soft=.006), .3)
    return room(out, 1.3, .4, 2200)


@sound('entity/cuckoo/ambient1', 'entity/cuckoo/ambient2')
def cuckoo_ambient(rng, i):
    """Tique-taque manco, de relógio com um dente a menos."""
    out = silence(2.2)
    for k, at in enumerate(((0, .5, 1.12, 1.5), (0, .42, .95, 1.6))[i]): clockwork(rng, at, out, .8, (1.25, 1)[k % 2])
    return room(out, 1.3, .3, 3000)


@sound('entity/cuckoo/warning')
def cuckoo_warning(rng, i):
    """A corda dispara: os tiques se juntam em um segundo e o mecanismo prende."""
    out, at, k = silence(1.3), 0, 0
    while at < .95:
        clockwork(rng, at, out, .6 + .5 * at, 1.2 + .5 * at)
        at += .17 - .12 * at
        k += 1
    put(out, .3, grind(rng, .6, 30, 90, 520), .35)
    return room(out, .8, .25, 4200)


@sound('entity/cuckoo/pop')
def cuckoo_pop(rng, i):
    """A porta bate, a mola solta e o "cu-co" sai desafinado."""
    out = silence(1.6)
    put(out, 0, struck(190, WOOD, .25, rng), 1)
    t = times(.5)
    put(out, 0, np.sin(2 * np.pi * np.cumsum(300 + 220 * np.exp(-t * 5) * np.sin(2 * np.pi * 26 * t)) / RATE) * np.exp(-t * 7), .4)
    put(out, .05, swell(throat(rng, [(0, 784), (1, 760)], .26, ((800, 1), (1600, .25)), .002, .3), .6), .9)
    put(out, .4, swell(throat(rng, [(0, 622), (.5, 600), (1, 560)], .42, ((640, 1), (1300, .25)), .002, .35), .6), .9)
    return room(out, 1.3, .3, 4200)


@sound('entity/cuckoo/hurt1', 'entity/cuckoo/hurt2', 'entity/cuckoo/hurt3')
def cuckoo_hurt(rng, i):
    out = silence(.6)
    put(out, 0, struck((260, 300, 225)[i], WOOD, .25, rng), 1)
    put(out, .02, struck((1240, 1390, 1110)[i], METAL, .3, rng), .35)
    return room(out, .8, .25, 3800)


@sound('entity/cuckoo/death')
def cuckoo_death(rng, i):
    """O último "cu-co" escorrega e as engrenagens caem no chão."""
    out = silence(2.4)
    put(out, 0, swell(throat(rng, [(0, 740), (1, 700)], .28, ((800, 1), (1600, .25)), .004, .4), .6), .8)
    put(out, .4, swell(throat(rng, [(0, 587), (1, 220)], .9, ((560, 1), (1100, .3)), .006, .5), .7), .8)
    for at in (.7, .84, 1.02, 1.1, 1.3): put(out, at, struck(rng.uniform(700, 2100), METAL, .3, rng), .4)
    put(out, .9, struck(120, WOOD, .4, rng), 1)
    return room(out, 1.5, .35, 3200)


@sound('entity/cuckoo/truce')
def cuckoo_truce(rng, i):
    """Duas notas de caixinha de música no intervalo do cuco."""
    out = silence(1.6)
    put(out, 0, struck(freq(79), BOX, 1.0, soft=.003), .7)
    put(out, .3, struck(freq(75), BOX, 1.1, soft=.003), .7)
    return room(out, 1.4, .35, 3200)


# ---- Itens e blocos

@sound('item/spectral_hand_bell/ring1', 'item/spectral_hand_bell/ring2')
def hand_bell(rng, i):
    out = silence(2.6)
    for k, at in enumerate((0, .16)): put(out, at, struck(freq(86) * (1 + .003 * i), BELL, 2.4), 1 - .45 * k)
    put(out, 0, struck(freq(98), METAL, .3, rng), .15)
    return room(out, 2.0, .3, 7000)


@sound('item/return_pendulum/mark')
def pendulum_mark(rng, i):
    out = silence(1.4)
    clockwork(rng, 0, out, .8, 1.2)
    clockwork(rng, .18, out, .8, 1.5)
    put(out, .2, struck(freq(81), BOX, 1.1), .6)
    put(out, .26, struck(freq(88), BOX, 1.1), .4)
    return room(out, 1.2, .3, 6000)


@sound('item/return_pendulum/rewind')
def pendulum_rewind(rng, i):
    """O tempo volta: notas de trás para a frente e tiques que aceleram."""
    out, chime = silence(2), silence(1.2)
    for k, n in enumerate((88, 86, 81, 78, 74)): put(chime, k * .11, struck(freq(n), BOX, .7), .6)
    put(out, 0, fade(chime[::-1], .1, .01), 1)
    at = 0
    for k in range(12):
        clockwork(rng, at, out, .3 + .03 * k, 1 + .05 * k)
        at += .2 * .84 ** k
    put(out, 1.2, struck(freq(74), BELL, .8), .6)
    return room(out, 1.4, .3, 6000)


@sound('item/dream_hourglass/use')
def hourglass_use(rng, i):
    """Vidro que gira, areia que corre e tudo fica grave."""
    out = silence(2.4)
    put(out, 0, struck(1320, METAL, .5, rng), .3)
    sand = noise(rng, 1.8, 3000, 9000) * (.6 + .4 * band(rng.normal(size=int(1.8 * RATE)), 10, 60) / .05)
    put(out, .08, swell(np.clip(sand, -4, 4), .6), .16)
    put(out, .1, swell(osc(glide([(0, 440), (1, 98)], 1.7), ((1, 1), (2, .4), (3, .15))), .7), .6)
    return room(out, 1.8, .35, 5000)


@sound('item/astral_clock/use')
def astral_clock_use(rng, i):
    """O céu dá corda: engrenagens correm e um sino abre o acorde."""
    out = silence(3.2)
    at = 0
    for k in range(14):
        clockwork(rng, at, out, .45, 1.1 + .02 * k)
        at += .1 * .93 ** k
    for k, n in enumerate((50, 62, 69, 74, 78)): put(out, .8 + .06 * k, struck(freq(n), BELL, 2.2, soft=.004), .7 - .08 * k)
    return room(out, 2.6, .4, 5500)


@sound('item/twilight_wings/launch')
def wings_launch(rng, i):
    out = silence(1.4)
    put(out, 0, shaped(noise(rng, .25, 120, 900), .1, 1.2), 1.1)
    put(out, .03, whoosh(rng, .9, 300, 4000, .5), 1)
    put(out, .06, swell(bowed(rng, [(0, 147), (1, 440)], .7, 6, .01, 2500)), .15)
    return room(out, 1.0, .25, 5000)


@sound('block/awakening_portal/ambient1', 'block/awakening_portal/ambient2', 'block/awakening_portal/ambient3')
def portal_ambient(rng, i):
    out = silence(3)
    for k, n in enumerate(((69, 74, 81), (66, 74, 78), (71, 76, 83))[i]): put(out, .22 * k, struck(freq(n), BOX, 2, soft=.02), .6)
    t = times(2.2)
    put(out, .2, swell(osc(np.full(len(t), freq((57, 54, 59)[i])) * (1 + .01 * np.sin(2 * np.pi * 1.7 * t)), HOLLOW), 1.2), .4)
    return room(out, 2.6, .55, 4500)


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


def drone(seconds, voices):
    """Notas que respiram, cada uma no seu passo. (Hz, volume, voltas, fase)"""
    n = int(seconds * RATE)
    out = sum(osc(np.full(n, round(hz * seconds) / seconds), HOLLOW, phase) * swing(seconds, cycles, .2, 1, phase) * gain for hz, gain, cycles, phase in voices)
    return out / np.std(out)


def lullaby(rng, seconds, notes, air):
    """Um acorde aberto que respira, nota por nota, quase sem ar em volta. Tudo da escala de ré, para não brigar com a música."""
    n, out = int(seconds * RATE), 0
    for k, note in enumerate(notes):
        for detune in (0, 1):  # o segundo som fica a poucas voltas do primeiro: um bate no outro devagar
            hz = (round(freq(note) * seconds) + detune * 3) / seconds
            breath = swing(seconds, 1 + (k * 2 + detune) % 3, 0, 1, rng.uniform(0, 6)) ** 1.5
            out = out + osc(np.full(n, hz), ((1, 1), (2, .12)), rng.uniform(0, 6)) * breath / (1 + k * .35)
    out = out / np.std(out)
    return out + air * loop_noise(rng, seconds, 150, 550, 2) * swing(seconds, 2, .1, 1, 1)


@sound('ambient/cloudgrove/loop', loop=True)
def grove_loop(rng, i, seconds=36):
    """Nuvem dormindo: vozes graves e mornas, com um brilho raro."""
    out = lullaby(rng, seconds, (50, 57, 62, 66, 69), .16)
    for at, note in ((5, 81), (6.1, 78), (19.5, 86), (28, 74), (29.2, 81)): put(out, at, struck(freq(note), BOX, 3, soft=.03), .28, circular=True)
    return room(out, 5, .55, 2600, circular=True)


@sound('ambient/spectral_lavender_fields/loop', loop=True)
def fields_loop(rng, i, seconds=36):
    """O mesmo sono, mais claro e aberto."""
    out = lullaby(rng, seconds, (55, 62, 66, 69, 74), .22)
    for at, note in ((3.5, 86), (14, 83), (15.3, 78), (25.5, 81), (26.4, 86), (27.3, 90)): put(out, at, struck(freq(note), BOX, 2.6, soft=.03), .24, circular=True)
    return room(out, 5, .55, 3200, circular=True)


@sound('ambient/broken_clock_abyss/loop', loop=True)
def abyss_loop(rng, i, seconds=24):
    """Um vão enorme, com relógios que não concordam."""
    out = drone(seconds, ((49, 1, 1, 0), (51.9, .8, 2, 2), (73.4, .6, 1, 4), (98, .3, 3, 1), (138.6, .18, 2, 3)))
    out += .7 * loop_noise(rng, seconds, 90, 450) * swing(seconds, 2, .2, 1, 1)
    far = silence(.6)
    clockwork(rng, 0, far)
    far = band(far, 120, 1500)
    for period, start, gain in ((24 / 17, .2, .5), (24 / 11, .9, .7)):
        for k in range(round(seconds / period)): put(out, start + k * period, far, gain * (.4 + .6 * np.sin(np.pi * k * period / seconds) ** 2), circular=True)
    for at in (6.5, 17.8): put(out, at, band(struck(92, METAL, 2.5, rng), 60, 1200), .8, circular=True)
    return room(out, 3, .45, 2000, circular=True)


@sound('ambient/cloudgrove/addition1', 'ambient/cloudgrove/addition2', 'ambient/cloudgrove/addition3')
def grove_addition(rng, i):
    """Três ou quatro notas de caixinha, como quem lembra um pedaço da canção."""
    out = silence(5)
    for k, n in enumerate(((78, 76, 74), (81, 78), (71, 74, 78, 76))[i]): put(out, .7 * k, struck(freq(n), BOX, 3, soft=.02), .5 - .07 * k)
    return room(out, 4.5, .7, 3500)


@sound('ambient/spectral_lavender_fields/addition1', 'ambient/spectral_lavender_fields/addition2', 'ambient/spectral_lavender_fields/addition3')
def fields_addition(rng, i):
    """Sinos de flor, muito longe."""
    out = silence(4.5)
    for k, n in enumerate(((81, 86), (86, 83, 78), (90, 86))[i]): put(out, .55 * k, struck(freq(n), BOX, 2.6, soft=.025), .4 - .06 * k)
    return room(out, 4.5, .7, 3800)


@sound('ambient/paralysis_forest/addition1', 'ambient/paralysis_forest/addition2', 'ambient/paralysis_forest/addition3')
def forest_addition(rng, i):
    """Alguém pisou num galho. Ou puxou o ar."""
    out = silence(3.2)
    if i == 0:
        for at in (0, .09, .8): put(out, at, struck(rng.uniform(240, 420), WOOD, .2, rng), .9)
    elif i == 1: put(out, 0, swell(throat(rng, [(0, 110), (1, 98)], 1.8, ((500, 1), (1100, .7), (2400, .3)), 0, 3), 1.3), 1)
    else: put(out, 0, swell(bowed(rng, [(0, 185), (.5, 262), (1, 175)], 1.8, 15, .05, 1600)), 1)
    return room(out, 2.8, .7, 2200)


@sound('ambient/broken_clock_abyss/addition1', 'ambient/broken_clock_abyss/addition2', 'ambient/broken_clock_abyss/addition3')
def abyss_addition(rng, i):
    out = silence(5)
    if i == 0: put(out, 0, struck(freq(38), BELL, 4, soft=.01), 1)
    elif i == 1:
        at = 0
        for k in range(10):
            clockwork(rng, at, out, .8, .8)
            at += .1 * 1.22 ** k
    else: put(out, 0, grind(rng, 2.2, 22, 6, 130), 1)
    return room(out, 3.5, .7, 1800)


# ---- Bicho-Papão: roupa, cabide e zíper. A voz é o pano que se rasga e o armário que geme.

def cloth(rng, seconds, low=500, high=5200, grain=26):
    """Pano grosso arrastado: chiado em dobras."""
    out, at = silence(seconds + .15), 0
    while at < seconds:
        size = rng.uniform(.04, .13)
        put(out, at, swell(noise(rng, size, low * rng.uniform(.8, 1.3), high), .7), np.sin(np.pi * at / seconds) ** .5 * rng.uniform(.4, 1))
        at += rng.exponential(1 / grain) + .004
    return out


def zipper(rng, seconds, start, end, down=False):
    """Dente por dente, cada vez mais rápido."""
    out, at = silence(seconds + .1), 0
    while at < seconds:
        x = at / seconds
        put(out, at, struck((2600 - 900 * x if down else 1500 + 1300 * x) * rng.uniform(.96, 1.04), METAL, .035, rng, .0004), .4 + .5 * x)
        at += 1 / (start * (end / start) ** x)
    return out


def hinge(rng, points, seconds):
    """Dobradiça: madeira presa que canta."""
    voice = bowed(rng, points, seconds, 17, .035, 3000)
    return swell(voice, .7) * .6 + swell(np.resize(grind(rng, seconds, 34, 70, 240), len(voice)), .6) * .5


@sound('entity/hideout/creak1', 'entity/hideout/creak2')
def hideout_creak(rng, i):
    return room(hinge(rng, [(0, 190 + 40 * i), (.4, 262 + 30 * i), (.7, 228), (1, 330 - 50 * i)], 1.1), 1.4, .35, 3000)


@sound('entity/hideout/hold1', 'entity/hideout/hold2')
def hideout_hold(rng, i):
    out = silence(.9)
    for at, hz in ((0, 180), (.16, 210), (.29, 165)): put(out, at, struck(hz + 20 * i, WOOD, .3, rng), .9)
    put(out, .05, hinge(rng, [(0, 160), (1, 210)], .6), .4)
    return room(out, .8, .25, 3000)


@sound('entity/hideout/shut')
def hideout_shut(rng, i):
    out = silence(1.3)
    put(out, 0, struck(82, WOOD, .5, rng), 1.2)
    put(out, .01, noise(rng, .12, 100, 1800) * np.exp(-times(.12) * 35), .8)
    for at, hz in ((.2, 620), (.27, 410)): put(out, at, struck(hz, METAL, .5, rng), .5)
    return room(out, 1.3, .3, 3200)


@sound('entity/hideout/open')
def hideout_open(rng, i):
    out = silence(1.1)
    put(out, 0, struck(520, METAL, .3, rng), .5)
    put(out, .08, hinge(rng, [(0, 230), (.5, 300), (1, 200)], .8), .9)
    return room(out, 1.2, .3, 3000)


@sound('entity/bogeyman/peek')
def bogeyman_peek(rng, i):
    """Dois botões que se acendem no escuro, um depois do outro."""
    out = silence(1.9)
    put(out, 0, hinge(rng, [(0, 170), (.6, 240), (1, 215)], .9), .5)
    for at, n in ((.55, 81), (.8, 75)):
        put(out, at, struck(1500, WOOD, .06, rng), .5)
        put(out, at, struck(freq(n), BOX, 1.4, soft=.004), .7)
    return room(out, 2, .4, 4200)


@sound('entity/bogeyman/step1', 'entity/bogeyman/step2', 'entity/bogeyman/step3')
def bogeyman_step(rng, i):
    out = silence(.55)
    put(out, 0, struck(66 + 7 * i, ((1, 1, 16), (1.7, .4, 26)), .3), .9)
    put(out, .02, cloth(rng, .28), .5)
    put(out, .1 + .03 * i, struck(1700 + 220 * i, METAL, .12, rng), .1)
    return out


@sound('entity/bogeyman/lunge')
def bogeyman_lunge(rng, i):
    """O aviso do bote: o zíper sobe um segundo e meio e para. O silêncio é a hora de sair."""
    out = silence(1.7)
    put(out, 0, zipper(rng, 1.25, 12, 75), .9)
    put(out, .1, swell(throat(rng, [(0, 62), (1, 98)], 1.2, ((280, 1), (700, .5), (1500, .2)), .8, .6), .8), .9)
    return room(out, 1, .2, 4500)


@sound('entity/bogeyman/leap')
def bogeyman_leap(rng, i):
    out = silence(1.2)
    put(out, 0, struck(58, WOOD, .5, rng), 1)
    put(out, 0, whoosh(rng, .7, 200, 2600, .35), 1)
    put(out, .03, cloth(rng, .6, 700, 7000, 60), .8)
    return room(out, .9, .2, 4000)


@sound('entity/bogeyman/sweep')
def bogeyman_sweep(rng, i):
    """O aviso da varrida: cabides que batem uns nos outros, puxados para trás."""
    out = silence(1.3)
    for k, at in enumerate(np.cumsum([0, .16, .14, .12, .1, .08, .07, .06])): put(out, at, struck(760 + 95 * k, METAL, .3, rng), .35 + .07 * k)
    put(out, .1, cloth(rng, .8, 300, 3000, 40), .5)
    return room(out, .9, .2, 5000)


@sound('entity/bogeyman/swipe')
def bogeyman_swipe(rng, i):
    out = silence(.8)
    put(out, 0, whoosh(rng, .45, 260, 4200, .4), 1.2)
    put(out, .04, cloth(rng, .4, 900, 8000, 70), .6)
    return out


@sound('entity/bogeyman/hands')
def bogeyman_hands(rng, i):
    """O aviso das mãos: unhas tamborilam no assoalho, debaixo da cama."""
    out, at = silence(1.9), 0
    for k in range(6):
        for f in range(6): put(out, at + f * .032, struck(300 + 46 * f + rng.uniform(-15, 15), WOOD, .12, rng), (.35 + .1 * k) * (1 - .06 * f))
        at += .29 * .9 ** k
    return room(out, 1.4, .4, 2600)


@sound('entity/bogeyman/breath')
def bogeyman_breath(rng, i):
    """O aviso do sopro: puxa o ar por muito tempo."""
    out = silence(1.7)
    air = whoosh(rng, 1.5, 300, 2400, .85)
    put(out, 0, air * np.linspace(.15, 1, len(air)), 1)
    put(out, .1, swell(throat(rng, [(0, 120), (1, 185)], 1.35, ((420, 1), (1300, .5)), .2, 1.6), .8), .4)
    return room(out, 1, .25, 3500)


@sound('entity/bogeyman/blow')
def bogeyman_blow(rng, i):
    out = silence(1.6)
    put(out, 0, whoosh(rng, 1.3, 180, 1900, .12), 1.2)
    put(out, 0, struck(70, ((1, 1, 9),), .5), .6)
    return room(out, 1.4, .3, 2600)


@sound('entity/bogeyman/hurt1', 'entity/bogeyman/hurt2', 'entity/bogeyman/hurt3')
def bogeyman_hurt(rng, i):
    """Costura que estoura."""
    out = silence(.7)
    for k in range(4 + i): put(out, .028 * k, noise(rng, .03, 1200, 8000) * np.exp(-times(.03) * 120), 1 - .1 * k)
    put(out, .02, throat(rng, [(0, 150 + 20 * i), (.3, 190), (1, 84)], .45, ((520, 1), (1100, .6), (2300, .3)), .9, .5) * np.exp(-times(.45) * 5), .9)
    return out


@sound('entity/bogeyman/trapped')
def bogeyman_trapped(rng, i):
    """Expulso do armário: desaba com os cabides todos."""
    out = silence(2.1)
    put(out, 0, struck(74, WOOD, .5, rng), 1)
    for at in np.sort(rng.exponential(.28, 12)): put(out, .05 + at, struck(rng.uniform(620, 1500), METAL, .3, rng), rng.uniform(.15, .45))
    put(out, .15, swell(throat(rng, [(0, 170), (.4, 130), (1, 70)], 1.2, ((480, 1), (950, .6)), .7, .7)), .8)
    return room(out, 1.2, .25, 3800)


@sound('entity/bogeyman/slip')
def bogeyman_slip(rng, i):
    out = silence(1)
    put(out, 0, cloth(rng, .7, 300, 4500, 80), 1)
    put(out, .1, zipper(rng, .4, 90, 30, True), .4)
    return room(out, 1, .35, 3000)


@sound('entity/bogeyman/death')
def bogeyman_death(rng, i):
    """O zíper desce até o fim, as roupas caem, e sobra uma nota de caixinha."""
    out = silence(4.6)
    put(out, 0, throat(rng, [(0, 160), (.3, 120), (1, 48)], 1.7, ((460, 1), (900, .6), (2000, .2)), .9, .9) * np.linspace(1, 0, int(1.7 * RATE)), .8)
    put(out, .4, zipper(rng, 1.3, 80, 14, True), .7)
    for k in range(5): put(out, 1.4 + .22 * k, cloth(rng, .4, 250, 3000, 40), .8 - .1 * k)
    put(out, 2.1, struck(880, METAL, .7, rng), .35)
    for at, n in ((2.75, 76), (3.2, 72), (3.75, 69)): put(out, at, struck(freq(n), BOX, 1.6, soft=.004), .45)
    return room(out, 2.2, .35, 3600)


@sound('entity/hideout/lid')
def hideout_lid(rng, i):
    """A tampa do baú que se escancara."""
    out = silence(1.2)
    put(out, 0, hinge(rng, [(0, 210), (.3, 340), (1, 420)], .35), .8)
    put(out, .3, struck(96, WOOD, .4, rng), 1.1)
    put(out, .34, struck(700, METAL, .3, rng), .35)
    return room(out, 1.1, .3, 3400)


@sound('entity/bogeyman/reach')
def bogeyman_reach(rng, i):
    """O braço sai de baixo da colcha."""
    out = silence(1.2)
    put(out, 0, cloth(rng, .8, 400, 5000, 70), 1)
    put(out, 0, whoosh(rng, .7, 160, 1500, .3), .9)
    for k in range(5): put(out, .15 + .11 * k, struck(240 + 25 * k, WOOD, .1, rng), .4)
    return room(out, 1, .25, 3200)


@sound('entity/bogeyman/grab_warn')
def bogeyman_grab_warn(rng, i):
    """O aviso do puxão: algo se arrasta por baixo do estrado."""
    out = silence(1.7)
    for k in range(4): put(out, .36 * k, cloth(rng, .34, 200, 1800 + 500 * k, 30), .5 + .15 * k)
    put(out, .1, hinge(rng, [(0, 95), (.5, 130), (1, 110)], 1.4), .6)
    return room(out, 1.2, .35, 2200)


@sound('entity/bogeyman/grab')
def bogeyman_grab(rng, i):
    out = silence(.8)
    put(out, 0, struck(120, WOOD, .2, rng), .9)
    for k in range(5): put(out, .015 * k, struck(900 + 160 * k, WOOD, .06, rng), .5)
    put(out, .03, cloth(rng, .4, 500, 4500, 60), .8)
    return out


@sound('entity/bogeyman/jingle')
def bogeyman_jingle(rng, i):
    """Uma nota da caixa-surpresa; o jogo muda a altura."""
    out = silence(1.1)
    put(out, 0, struck(freq(72), BOX, 1, soft=.002), 1)
    put(out, 0, struck(2100, METAL, .04, rng), .2)
    return room(out, .8, .2, 5000)


@sound('entity/bogeyman/jack')
def bogeyman_jack(rng, i):
    """A mola se solta."""
    out = silence(1.5)
    put(out, 0, struck(88, WOOD, .5, rng), 1)
    for k in range(9): put(out, .05 * k + .004 * k * k, struck(330 + 70 * (k % 2) + 24 * k, METAL, .16, rng), .6 * .86 ** k)
    put(out, .02, whoosh(rng, .8, 240, 3200, .3), .9)
    return room(out, 1, .25, 4200)


@sound('entity/bogeyman/hangers')
def bogeyman_hangers(rng, i):
    """O aviso dos cabides: três são arrancados das costelas."""
    out = silence(1.4)
    for k in range(3):
        put(out, .34 * k, struck(150 - 12 * k, WOOD, .12, rng), .8)
        put(out, .34 * k + .02, struck(980 + 170 * k, METAL, .4, rng), .55)
        put(out, .34 * k, cloth(rng, .18, 900, 6000, 90), .5)
    return room(out, .9, .2, 5000)


@sound('entity/bogeyman/throw', 'item/bogeyman_hanger/throw')
def hanger_throw(rng, i):
    out = silence(.9)
    for k in range(4): put(out, .13 * k, whoosh(rng, .2, 400, 3600 - 400 * k, .5), 1 - .18 * k)
    put(out, 0, struck(1150, METAL, .3, rng), .3)
    return out


@sound('item/bogeyman_hanger/hit')
def hanger_hit(rng, i):
    out = silence(.5)
    put(out, 0, struck(260, WOOD, .12, rng), .9)
    put(out, 0, struck(1300, METAL, .3, rng), .6)
    return out


@sound('item/bogeyman_hanger/catch')
def hanger_catch(rng, i):
    out = silence(.4)
    put(out, 0, struck(340, WOOD, .1, rng), .8)
    put(out, .02, struck(1750, METAL, .2, rng), .3)
    return out


@sound('entity/bogeyman/climb')
def bogeyman_climb(rng, i):
    """O aviso do teto: unhas sobem pelo papel de parede."""
    out, at = silence(1.6), 0
    for k in range(11):
        put(out, at, struck(420 + 60 * k + rng.uniform(-20, 20), WOOD, .08, rng), .9 - .06 * k)
        put(out, at, cloth(rng, .08, 1200, 7000, 90), .3)
        at += .1
    return room(out, 1.6, .4, 3000)


@sound('entity/bogeyman/ceiling')
def bogeyman_ceiling(rng, i):
    """Lá em cima: a viga range e ele respira."""
    out = silence(2)
    put(out, 0, hinge(rng, [(0, 120), (.5, 165), (1, 105)], 1.5), .7)
    put(out, .2, swell(throat(rng, [(0, 88), (1, 70)], 1.5, ((330, 1), (820, .5)), .6, .9), .6), .7)
    return room(out, 2, .5, 2200)


@sound('entity/bogeyman/fall')
def bogeyman_fall(rng, i):
    out = silence(1)
    air = whoosh(rng, .7, 200, 3000, .8)
    put(out, 0, air * np.linspace(.3, 1, len(air)), 1.2)
    put(out, 0, cloth(rng, .6, 500, 6000, 80), .7)
    return out


@sound('entity/bogeyman/seek')
def bogeyman_seek(rng, i):
    """As luzes piscam e cinco portas rangem ao mesmo tempo."""
    out = silence(2.2)
    for k in range(5): put(out, .12 * k, hinge(rng, [(0, 150 + 30 * k), (.6, 230 + 25 * k), (1, 190)], 1.2), .35)
    return room(out, 1.8, .45, 2600)


@sound('entity/bogeyman/giggle')
def bogeyman_giggle(rng, i):
    """Uma risada abafada, de dentro de cinco lugares."""
    out = silence(1.9)
    for k in range(5): put(out, .19 * k, swell(throat(rng, [(0, 230 - 14 * k), (1, 165 - 12 * k)], .15, ((560, 1), (1250, .6), (2300, .2)), .4, .6), .3), .9 - .1 * k)
    return room(out, 1.8, .5, 2400)


@sound('block/giant_lamp/chorus')
def lamp_chorus(rng, i):
    """Os seis acesos: um acorde que se abre."""
    out = silence(3)
    for k, n in enumerate((60, 64, 67, 72, 76, 79)): put(out, .09 * k, struck(freq(n), BOX, 2.4, soft=.012), .7)
    return room(out, 2.2, .35, 5200)


@sound('block/giant_lamp/light')
def lamp_light(rng, i):
    out = silence(.8)
    put(out, 0, struck(1250, METAL, .12, rng), .7)
    put(out, .05, struck(freq(74), BOX, .7, soft=.01), .6)
    return out


@sound('block/giant_lamp/snuff')
def lamp_snuff(rng, i):
    out = silence(.9)
    put(out, 0, noise(rng, .5, 400, 3600) * np.exp(-times(.5) * 9), .8)
    put(out, .02, struck(freq(57), BOX, .7, soft=.01), .5)
    return out


LULLABY = [[(0, 76, 2), (2, 72, 1)], [(0, 74, 1), (1, 72, 1), (2, 69, 1)], [(0, 71, 2), (2, 74, 1)], [(0, 69, 3)],
           [(0, 77, 2), (2, 76, 1)], [(0, 74, 1), (1, 71, 1), (2, 68, 1)], [(0, 72, 1), (1, 71, 1), (2, 68, 1)], [(0, 69, 3)]]


@sound('block/music_box/wind')
def music_box_wind(rng, i):
    """Três voltas na corda e a cantiga, que perde força e para uma nota antes do fim."""
    out, at = silence(9), 0
    for turn in range(3):
        for k in range(7): put(out, turn * .38 + k * .04, struck(1900 + 60 * k, METAL, .05, rng, .0005), .35)
    at, beat = 1.3, .3
    notes = [(bar * 3 + start, note) for bar, phrase in enumerate(LULLABY[:4]) for start, note, _ in phrase]
    for k, (start, note) in enumerate(notes[:-1]):
        put(out, at, struck(freq(note) * (1 - .004 * max(0, k - 5)), BOX, 1.8, soft=.002), .8)
        step = notes[k + 1][0] - start
        at += step * beat * (1 + .09 * max(0, k - 4) ** 1.4)
    return room(out[:int((at + 1.2) * RATE)], 1.8, .3, 5000)


# ---- Despertador: latão, corda e sinos. Quente, sem agudo que fira.

def brass(hz, seconds, soft=.004): return struck(hz, ((1, 1, 3.2), (2.01, .5, 4.5), (2.76, .3, 7), (4.07, .12, 11)), seconds, soft=soft)


def ratchet(rng, count, start, end, hz=1700):
    """Dentes da corda: cliques que mudam de passo."""
    out, at = silence(count * max(start, end) + .3), 0
    for k in range(count):
        put(out, at, struck(hz * rng.uniform(.96, 1.05), METAL, .05, rng, .0005), .45)
        put(out, at, struck(hz * .23, WOOD, .06, rng), .35)
        at += start + (end - start) * k / max(1, count - 1)
    return out


def spring(seconds, low, high, wobble=17):
    """Mola: um tom que balança e assenta."""
    t = times(seconds)
    hz = low + (high - low) * t / seconds + 60 * np.exp(-t * 3) * np.sin(2 * np.pi * wobble * t)
    return osc(hz, ((1, 1), (2, .4), (3, .2))) * np.exp(-t * 3.5) * np.minimum(1, t / .006)


@sound('entity/waker/snore1', 'entity/waker/snore2')
def waker_snore(rng, i):
    """Ronco de engrenagem: a corda puxa o ar em dentes e solta num sopro."""
    out = silence(2.6)
    put(out, 0, ratchet(rng, 13, .075, .06, 620 - 60 * i) * .8, .5)
    put(out, .1, shaped(noise(rng, 1, 120, 620), .5), .5)
    put(out, 1.25, shaped(noise(rng, 1.1, 300, 1500), .2), .3)
    put(out, 1.3, brass(freq(50 - 2 * i), 1, .15), .3)
    return room(out, 1.2, .2, 3500)


@sound('entity/waker/wake')
def waker_wake(rng, i):
    out = silence(3)
    put(out, 0, ratchet(rng, 16, .07, .022), .8)
    for k, n in enumerate((62, 69, 74, 78)): put(out, .75 + .11 * k, brass(freq(n), 1.8), .7)
    return room(out, 1.8, .3, 5000)


@sound('entity/waker/pulse1', 'entity/waker/pulse2')
def waker_pulse(rng, i):
    """O tique e o taque."""
    out = silence(.22)
    put(out, 0, struck((880, 660)[i], WOOD, .12, rng), .9)
    put(out, 0, struck((2300, 1800)[i], METAL, .04, rng, .0005), .3)
    return out


@sound('entity/waker/raise')
def waker_raise(rng, i): return ratchet(rng, 12, .085, .055, 1100)


@sound('entity/waker/hammer')
def waker_hammer(rng, i):
    out = silence(1.6)
    put(out, 0, struck(62, ((1, 1, 7), (1.6, .5, 11)), .8), 1)
    put(out, 0, noise(rng, .25, 150, 2400) * np.exp(-times(.25) * 18), .6)
    put(out, .01, brass(freq(45), 1.4), .5)
    return room(out, 1.1, .2, 3800)


@sound('entity/waker/coil')
def waker_coil(rng, i): return shaped(osc(glide(((0, 240), (1.1, 95)), 1.1), ((1, 1), (2, .5), (3, .25))) * (.6 + .4 * np.sin(2 * np.pi * 13 * times(1.1))), .4)


@sound('entity/waker/jump')
def waker_jump(rng, i):
    out = silence(1.1)
    put(out, 0, spring(1, 170, 420), 1)
    put(out, 0, shaped(noise(rng, .5, 300, 2200), .1), .3)
    return out


@sound('entity/waker/land')
def waker_land(rng, i):
    out = silence(1.5)
    put(out, 0, struck(54, ((1, 1, 6), (1.5, .5, 10)), .9), 1)
    put(out, .02, spring(.9, 130, 90, 11), .4)
    put(out, 0, noise(rng, .3, 120, 1800) * np.exp(-times(.3) * 14), .6)
    return room(out, 1, .2, 3200)


@sound('entity/waker/cuckoo')
def waker_cuckoo(rng, i):
    out = silence(1)
    put(out, 0, struck(500, WOOD, .15, rng), .7)
    for at, n in ((.06, 79), (.3, 75)):
        t = times(.3)
        put(out, at, (osc(np.full(len(t), freq(n)), ((1, 1), (2, .15), (3, .08))) + .15 * noise(rng, .3, freq(n), freq(n) * 2)) * arc(len(t), .15), .7)
    return room(out, .9, .2, 5000)


@sound('entity/waker/hands')
def waker_hands(rng, i):
    """Dois ponteiros se soltam do rosto e deitam no chão."""
    out = silence(1.9)
    put(out, 0, ratchet(rng, 8, .06, .08, 900), .5)
    put(out, .55, brass(freq(57), 1), .6)
    put(out, .8, brass(freq(50), 1), .8)
    put(out, .8, struck(120, WOOD, .3, rng), .6)
    return room(out, 1, .2, 4200)


@sound('entity/waker/gears')
def waker_gears(rng, i):
    out = silence(1.3)
    for k in range(3): put(out, .1 * k, struck(300 + 70 * k, METAL, .5, rng), .6)
    put(out, .1, ratchet(rng, 14, .05, .075, 1300), .5)
    return out


@sound('entity/waker/clank1', 'entity/waker/clank2')
def waker_clank(rng, i):
    out = silence(.6)
    put(out, 0, struck(420 - 60 * i, METAL, .5, rng), .9)
    put(out, 0, struck(150, WOOD, .15, rng), .5)
    return out


@sound('entity/waker/hour')
def waker_hour(rng, i): return room(brass(freq(74), 1.1), .9, .25, 5000)


@sound('entity/waker/strike')
def waker_strike(rng, i):
    out = silence(1.7)
    put(out, 0, brass(freq(50), 1.6), 1)
    put(out, 0, struck(70, ((1, 1, 9),), .5), .7)
    return room(out, 1.2, .25, 3800)


@sound('entity/waker/crank')
def waker_crank(rng, i): return ratchet(rng, 4, .05, .05, 1500)


@sound('entity/waker/yawn')
def waker_yawn(rng, i):
    """A corda acaba: um bocejo de latão, que desce e assenta."""
    n = 2.1
    out = silence(3)
    put(out, 0, throat(rng, ((0, 150), (.5, 215), (n, 88)), n, ((420, 1), (850, .5), (2300, .12)), .15, .3) * arc(int(n * RATE), .35)[:int(n * RATE)], .7)
    put(out, 1.5, ratchet(rng, 8, .08, .2, 700), .35)
    return room(out, 1.4, .25, 3600)


@sound('entity/waker/ring')
def waker_ring(rng, i):
    """Uma batida do martelo entre os dois sinos."""
    out = silence(.5)
    put(out, 0, brass(freq(76), .45, .001), .8)
    put(out, .05, brass(freq(79), .42, .001), .7)
    return out


@sound('entity/waker/alarm')
def waker_alarm(rng, i):
    """O Toque inteiro: os dois sinos disparados e o acorde que abre o olho."""
    out = silence(3.4)
    for k in range(22): put(out, k * .055, brass(freq((76, 79)[k % 2]), .6, .001), .5)
    for k, n in enumerate((50, 57, 62, 66, 69)): put(out, 1.2 + .03 * k, brass(freq(n), 2, .02), .6)
    return room(out, 2.2, .35, 4800)


@sound('entity/waker/mute')
def waker_mute(rng, i):
    """Um sino abafado com a mão."""
    out = silence(.6)
    put(out, 0, brass(freq(64), .5) * np.exp(-times(.5) * 9), 1)
    put(out, 0, struck(240, WOOD, .15, rng), .6)
    return out


@sound('entity/waker/stun')
def waker_stun(rng, i):
    out = silence(1.9)
    put(out, 0, spring(1.1, 330, 120, 9), .9)
    for k in range(5): put(out, .12 + .19 * k, struck(900 - 130 * k, METAL, .3, rng), .4)
    return room(out, 1, .2, 4500)


@sound('entity/waker/beat')
def waker_beat(rng, i):
    """O golpe no compasso: um sininho claro."""
    out = silence(1)
    put(out, 0, struck(freq(81), BOX, .8, soft=.001), .8)
    put(out, .03, struck(freq(88), BOX, .7, soft=.001), .5)
    return out


@sound('entity/waker/hurt1', 'entity/waker/hurt2', 'entity/waker/hurt3')
def waker_hurt(rng, i):
    out = silence(.5)
    put(out, 0, struck((260, 300, 230)[i], METAL, .4, rng), .8)
    put(out, 0, struck(180, WOOD, .12, rng), .5)
    return out


@sound('item/winding_key/use')
def winding_key_use(rng, i):
    out = silence(1.8)
    put(out, 0, ratchet(rng, 15, .05, .02, 2000), .7)
    put(out, .62, struck(freq(86), BOX, 1), .7)
    put(out, .7, struck(freq(90), BOX, 1), .5)
    return room(out, 1, .2, 5200)


@sound('block/alarm_clock/ring')
def alarm_clock_ring(rng, i):
    out = silence(2)
    for k in range(18): put(out, k * .06, struck(freq((88, 91)[k % 2]), BOX, .5, soft=.001), .5)
    return out


@sound('block/dawn_chest/open')
def dawn_chest_open(rng, i):
    out = silence(2)
    put(out, 0, struck(400, WOOD, .2, rng), .5)
    for k, n in enumerate((74, 78, 81, 86)): put(out, .1 + .08 * k, struck(freq(n), BOX, 1.5, soft=.002), .6)
    return room(out, 1.4, .3, 5200)


# ---- Coruja-Travesseiro: abafada, como quem pia com o rosto no travesseiro.

def hoot(rng, notes, soft=.3):
    """Cada nota desce um pouco no fim; quase sem harmônicos e com ar de pano."""
    out, at = silence(sum(d + g for _, d, g in notes) + .2), 0
    for note, length, gap in notes:
        t = times(length)
        hz = freq(note) * (1 + .03 * np.minimum(1, t / .05) - .05 * (t / length) ** 3)
        put(out, at, (osc(hz, ((1, 1), (2, .16), (3, .05))) + soft * noise(rng, length, freq(note) * .8, freq(note) * 2)) * arc(len(t), .18), .8)
        at += length + gap
    return out


@sound('entity/pillow_owl/ambient1', 'entity/pillow_owl/ambient2', 'entity/pillow_owl/ambient3')
def owl_ambient(rng, i): return room(hoot(rng, (((62, .28, .1), (59, .5, 0)), ((59, .22, .08), (62, .22, .08), (57, .55, 0)), ((60, .6, 0),))[i]), 1.1, .25, 3200)


@sound('entity/pillow_owl/snore1', 'entity/pillow_owl/snore2')
def owl_snore(rng, i):
    out = silence(2.2)
    put(out, 0, shaped(noise(rng, .9, 140, 700 - 90 * i), .6), .7)
    put(out, 1.05, hoot(rng, ((52 - i, .7, 0),), .6), .3)
    return out


@sound('entity/pillow_owl/warn')
def owl_warn(rng, i):
    """Três pios curtos que sobem: perigo por perto."""
    return room(hoot(rng, ((64, .13, .06), (67, .13, .06), (71, .3, 0)), .2), .9, .2, 4500)


@sound('entity/pillow_owl/flap1', 'entity/pillow_owl/flap2')
def owl_flap(rng, i): return cloth(rng, .32 + .05 * i, 260, 2600, 18)


@sound('entity/pillow_owl/hurt1', 'entity/pillow_owl/hurt2')
def owl_hurt(rng, i): return hoot(rng, ((70 - 3 * i, .1, .03), (65 - 3 * i, .2, 0)), .5)


@sound('entity/pillow_owl/death')
def owl_death(rng, i):
    out = silence(1.8)
    put(out, 0, hoot(rng, ((64, .2, .05), (59, .3, .05), (52, .6, 0)), .5), .9)
    put(out, .9, cloth(rng, .7, 200, 2000, 14), .5)
    return out


# ---- Pelúcias ao toque: um apito de borracha dentro do pano e um traço de quem é.

def squeeze(rng, high, low, length=.22):
    t = times(length)
    out = silence(length + .15)
    put(out, 0, osc(glide(((0, low), (length * .4, high), (length, low * 1.1)), length), ((1, 1), (2, .5), (3, .3))) * arc(len(t), .2), .5)
    put(out, 0, cloth(rng, length, 300, 2600, 20), .5)
    return out


def toy(rng, extra, at=.16, high=900, low=520):
    out = silence(at + len(extra) / RATE + .1)
    put(out, 0, squeeze(rng, high, low), .7)
    put(out, at, extra, .6)
    return out


@sound('block/plush/squeak')
def plush_squeak(rng, i): return squeeze(rng, 980, 560)


@sound('block/plush/bogeyman')
def plush_bogeyman(rng, i): return toy(rng, throat(rng, ((0, 130), (.3, 105), (.6, 82)), .6, ((380, 1), (760, .4)), .25, .3) * arc(int(.6 * RATE), .2)[:int(.6 * RATE)], high=560, low=330)


@sound('block/plush/waker')
def plush_waker(rng, i):
    out = silence(.9)
    for k in range(7): put(out, k * .06, struck(freq((88, 91)[k % 2]), BOX, .35, soft=.001), .5)
    return toy(rng, out)


@sound('block/plush/weaver')
def plush_weaver(rng, i):
    out = silence(1.1)
    for k, n in enumerate((69, 65, 62)): put(out, .1 * k, struck(freq(n), BOX, .8, soft=.002), .6)
    return toy(rng, out, high=700, low=400)


@sound('block/plush/ram')
def plush_ram(rng, i): return toy(rng, ram_ambient(rng, 0)[:int(1.1 * RATE)] * np.linspace(1, 0, int(1.1 * RATE))[:len(ram_ambient(rng, 0)[:int(1.1 * RATE)])])


@sound('block/plush/owl')
def plush_owl(rng, i): return toy(rng, hoot(rng, ((66, .16, .06), (62, .34, 0))))


@sound('block/plush/sentinel')
def plush_sentinel(rng, i): return toy(rng, crack(rng, 420, .3), high=420, low=300)


# ---- Falso Despertar: sons de casa, sem nada do Sonho à vista.

@sound('block/false_awakening/wake')
def false_wake(rng, i):
    """O fôlego de quem acorda de susto, e um tique."""
    out = silence(1.7)
    put(out, 0, shaped(noise(rng, .7, 500, 3200), .62, 14)[:int(.7 * RATE)], .8)
    put(out, .8, cloth(rng, .5, 200, 1800, 14), .5)
    put(out, 1.35, struck(1500, WOOD, .06, rng), .5)
    return out


@sound('block/false_awakening/fix')
def false_fix(rng, i):
    out = silence(1.6)
    put(out, 0, struck(300, WOOD, .12, rng), .6)
    for k, n in enumerate((67, 72, 76)): put(out, .07 + .09 * k, struck(freq(n), BOX, 1.1, soft=.003), .55)
    return room(out, .8, .15, 4200)


@sound('block/false_awakening/miss')
def false_miss(rng, i):
    """A lâmpada falha três vezes, com o zumbido junto."""
    out = silence(1.5)
    for at, long in ((0, .1), (.22, .07), (.5, .3)):
        n = times(long)
        put(out, at, np.sign(np.sin(2 * np.pi * 100 * n)) * np.exp(-n * 3), .28)
        put(out, at, noise(rng, .03, 1500, 6000), .5)
    put(out, .5, struck(freq(43), ((1, 1, 5), (2, .3, 7)), .9, soft=.01), .8)
    return band(out, 60, 5000)


@sound('block/false_awakening/open')
def false_open(rng, i):
    out = silence(1.7)
    put(out, 0, struck(620, METAL, .08, rng), .5)
    put(out, .1, band(bowed(rng, [(0, 190), (.5, 330), (1, 240)], 1.1, 17, .05, 1800), 160, 1800), .7)
    put(out, 1.2, struck(140, WOOD, .2, rng), .5)
    return room(out, .7, .15, 3800)


@sound('block/false_awakening/locked')
def false_locked(rng, i):
    out = silence(.6)
    for k, at in enumerate((0, .09, .2, .28)): put(out, at, struck((210, 260)[k % 2], WOOD, .1, rng), .8)
    put(out, .02, struck(900, METAL, .08, rng), .3)
    return out


@sound('block/false_awakening/tick1', 'block/false_awakening/tick2')
def false_tick(rng, i):
    out = silence(.2)
    put(out, 0, struck((1700, 1350)[i], WOOD, .05, rng), 1)
    return out


# ---- Passagem entre a Superfície e o Plano.

def drift(rng, path, seconds, chord):
    """Ar que passa e um acorde que escorrega junto: {path} em semitons, do começo ao fim."""
    out = silence(seconds)
    put(out, 0, swell(whoosh(rng, seconds, 160, 1500, .55), .7), .5)
    for k, note in enumerate(chord):
        hz = glide([(x, freq(note + step)) for x, step in path], seconds * .96)
        put(out, 0, swell(osc(hz, ((1, 1), (2, .28), (3, .08))), .8), .3 - .04 * k)
    return out


@sound('travel/fall')
def travel_fall(rng, i):
    """A coberta, um fôlego, e a queda: o acorde desce uma oitava e o relógio do quarto fica para trás."""
    out = silence(4)
    put(out, 0, cloth(rng, .8, 250, 2200, 18), .5)
    put(out, .35, shaped(noise(rng, .9, 300, 1600), .5, 2), .22)
    put(out, .9, drift(rng, ((0, 0), (.35, -2), (1, -12)), 3.1, (57, 64, 69, 73)), .9)
    for k in range(7): put(out, .2 + .45 * k, struck(1500 * .93 ** k, WOOD, .06, rng), .3 * .74 ** k)
    return room(out, 1.1, .35, 4200)


@sound('travel/rise')
def travel_rise(rng, i):
    """O contrário: o acorde sobe e o relógio vem chegando."""
    out = silence(4)
    put(out, 0, cloth(rng, .6, 250, 2200, 14), .35)
    put(out, .7, drift(rng, ((0, -12), (.6, -3), (1, 0)), 3.2, (60, 64, 67, 72)), .9)
    for k in range(7): put(out, .8 + .42 * k, struck(1000 * 1.07 ** k, WOOD, .06, rng), .05 * 1.35 ** k)
    return room(out, 1, .3, 5200)


@sound('travel/arrive')
def travel_arrive(rng, i):
    """Três sininhos e um fôlego: os olhos se abrem no Plano."""
    out = silence(3)
    put(out, 0, shaped(noise(rng, .8, 400, 2200), .5, 2), .18)
    for k, n in enumerate((69, 76, 81)): put(out, .1 + .16 * k, struck(freq(n), BOX, 1.8, soft=.006), .5 - .08 * k)
    return room(out, 2.2, .4, 5000)


# ---- João Pestana: areia, latão e uma voz de boca fechada que nunca grita.

def pour(rng, seconds, low=2200, high=8000):
    """Areia que escorre: um chiado feito de grãos."""
    out = noise(rng, seconds, low, high) * .5
    for at in rng.uniform(0, seconds * .95, int(seconds * 70)): put(out, at, noise(rng, .012, low, high) * np.exp(-times(.012) * 300), rng.uniform(.3, 1.4))
    return out[:int(seconds * RATE)]


def hum(notes, rng, low=0):
    """A voz dele: (nota, segundos), de boca fechada, escorregando de uma para a outra."""
    seconds = sum(n[1] for n in notes)
    points, at = [], 0
    for note, long in notes:
        points += [(at + long * .12, freq(note + low)), (at + long * .9, freq(note + low))]
        at += long
    hz = glide([(0, points[0][1])] + points + [(seconds, points[-1][1])], seconds)
    t = times(seconds)[:len(hz)]
    hz = hz[:len(t)] * (1 + .008 * np.sin(2 * np.pi * 4.8 * t))
    return band(osc(hz, ((1, 1), (2, .45), (3, .2), (4, .1), (5, .05))), 70, 900) + noise(rng, seconds, 300, 1400)[:len(t)] * .05


@sound('entity/sandman/snore1', 'entity/sandman/snore2')
def sandman_snore(rng, i):
    out = silence(3.2)
    t = times(1.3)
    put(out, 0, shaped(noise(rng, 1.3, 90, 700) * (.55 + .45 * np.sin(2 * np.pi * (21 - 2 * i) * t)), .5), .8)
    put(out, 1.6, swell(hum(((57 - i, .6), (50 - i, .7)), rng)), .35)
    put(out, 1.7, shaped(pour(rng, 1.2), .3), .12)
    return room(out, 1.2, .2, 3200)


@sound('entity/sandman/wake')
def sandman_wake(rng, i):
    """Um bocejo ao contrário: resmungo que sobe, e a areia cai do chapéu."""
    out = silence(3)
    put(out, 0, swell(hum(((45, .5), (52, .5), (57, .7)), rng)), .8)
    put(out, .5, shaped(pour(rng, 1.8), .15), .35)
    for k, n in enumerate((57, 64, 69)): put(out, 1.2 + .16 * k, struck(freq(n), BOX, 1.4, soft=.004), .4)
    return room(out, 1.6, .3, 4200)


@sound('entity/sandman/yawn')
def sandman_yawn(rng, i):
    out = silence(4)
    put(out, 0, swell(hum(((52, .5), (64, .8), (45, 1.5)), rng), .7), .9)
    put(out, .3, swell(noise(rng, 2, 300, 1800)), .2)
    put(out, 2.6, shaped(pour(rng, 1.2), .1), .3)
    return room(out, 1.8, .3, 3600)


@sound('entity/sandman/nap')
def sandman_nap(rng, i):
    """Quem cai é você: três sininhos que descem e um fôlego."""
    out = silence(2.6)
    for k, n in enumerate((81, 76, 69)): put(out, .2 * k, struck(freq(n), BOX, 1.5, soft=.006), .6)
    put(out, .4, swell(noise(rng, 1.6, 200, 1200)), .3)
    return room(out, 2, .4, 3600)


@sound('block/plush/sandman')
def plush_sandman(rng, i):
    out = silence(1.5)
    put(out, 0, swell(hum(((69, .2), (76, .3), (62, .7)), rng), .6), .7)
    put(out, .9, shaped(pour(rng, .5), .1), .3)
    return toy(rng, out, high=700, low=420)


@sound('block/plush/watchmaker')
def plush_watchmaker(rng, i):
    """Corda que gira, e a pergunta das horas em duas notas."""
    out = silence(1.6)
    for k in range(5): put(out, .06 * k, struck(900 + 60 * k, WOOD, .06, rng), .3)
    for k, note in enumerate((74, 81)): put(out, .42 + .34 * k, struck(freq(note), BOX, .9), .7)
    return toy(rng, out, high=700, low=420)


@sound('block/plush/double')
def plush_double(rng, i):
    """Duas notas, e as mesmas de trás para diante."""
    out = silence(1.6)
    for k, note in enumerate((79, 84, 84, 79)): put(out, .2 * k + (.12 if k > 1 else 0), struck(freq(note), BOX, .8), .7 if k < 2 else .45)
    return toy(rng, out, high=700, low=420)


@sound('item/pocket_mirror/use')
def pocket_mirror_use(rng, i):
    """A tampa se abre, um brilho ao contrário e o vidro que responde."""
    out = silence(1.8)
    put(out, 0, struck(1500, WOOD, .06, rng), .3)
    put(out, .05, backwards(struck(freq(88), GLASS, .5, rng)), .5)
    for k, note in enumerate((88, 83, 91)): put(out, .55 + .09 * k, struck(freq(note), GLASS, 1, rng), .55 - .1 * k)
    return room(out, 1.4, .3, 6000)


@sound('block/sand_pail/open')
def sand_pail_open(rng, i):
    """Plástico oco que tomba e a areia que escorre."""
    out = silence(2)
    for k, gain in ((0, 1), (.22, .5), (.36, .25)): put(out, k, struck(240, ((1, 1, 16), (2.3, .5, 22)), .3, rng), .7 * gain)
    put(out, .1, shaped(pour(rng, 1.4), .15), .5)
    for k, n in enumerate((76, 81, 84)): put(out, .5 + .1 * k, struck(freq(n), BOX, 1.1, soft=.002), .4)
    return room(out, 1.2, .25, 5200)


@sound('entity/sandman/scoop')
def sandman_scoop(rng, i): return shaped(pour(rng, .7, 1400, 6000), .4)


@sound('entity/sandman/throw')
def sandman_throw(rng, i):
    out = silence(1.2)
    put(out, 0, whoosh(rng, .4, 300, 2600, .35), .8)
    put(out, .1, shaped(pour(rng, .9), .06, 2), .8)
    return out


@sound('entity/sandman/draw')
def sandman_draw(rng, i):
    """O guarda-chuva fecha num estalo e recua."""
    out = silence(1)
    put(out, 0, shaped(noise(rng, .25, 200, 2600), .1), .6)
    put(out, .2, struck(740, METAL, .3, rng), .5)
    put(out, .3, whoosh(rng, .6, 700, 250, .6), .5)
    return out


@sound('entity/sandman/thrust')
def sandman_thrust(rng, i):
    out = silence(.9)
    put(out, 0, whoosh(rng, .28, 500, 3800, .3), 1)
    put(out, .06, struck(190, WOOD, .3, rng), .6)
    return out


@sound('entity/sandman/open')
def sandman_open(rng, i):
    """Fecha, espera e se abre de uma vez: o pano enche."""
    out = silence(1.7)
    put(out, 0, struck(620, METAL, .2, rng), .3)
    put(out, .75, shaped(noise(rng, .5, 90, 1500), .03, 3), 1)
    put(out, .75, struck(95, ((1, 1, 9), (1.7, .4, 14)), .5), .8)
    put(out, .8, ratchet(rng, 5, .03, .05, 1500), .3)
    return out


@sound('entity/sandman/spin1', 'entity/sandman/spin2')
def sandman_spin(rng, i): return whoosh(rng, .5, 260 + 60 * i, 900 + 120 * i, .5)


@sound('entity/sandman/block1', 'entity/sandman/block2')
def sandman_block(rng, i):
    """Golpe no pano esticado: não entra."""
    out = silence(.6)
    put(out, 0, struck(150 + 25 * i, ((1, 1, 14), (1.5, .6, 20), (2.3, .3, 26)), .4), 1)
    put(out, 0, struck(1300, METAL, .15, rng), .25)
    return out


@sound('entity/sandman/tear')
def sandman_tear(rng, i):
    out = silence(1.3)
    for k in range(26): put(out, .018 * k + rng.uniform(0, .008), noise(rng, .02, 700, 6000) * np.exp(-times(.02) * 160), .5 + .02 * k)
    put(out, .5, swell(hum(((62, .15), (55, .5)), rng)), .7)
    return room(out, .9, .15, 4000)


@sound('entity/sandman/pat')
def sandman_pat(rng, i):
    """Três tapinhas no balde de cabeça para baixo."""
    out = silence(1.5)
    for k in range(3): put(out, .3 * k, struck(170 + 15 * k, ((1, 1, 16), (2.1, .5, 22)), .3), .8); put(out, .3 * k, shaped(pour(rng, .2), .05), .3)
    return out


@sound('entity/sandman/sprout1', 'entity/sandman/sprout2')
def sandman_sprout(rng, i):
    out = silence(1)
    put(out, 0, shaped(noise(rng, .6, 60, 500), .05, 2), .9)
    put(out, 0, shaped(pour(rng, .8), .1), .6)
    put(out, .05, struck(82 - 8 * i, ((1, 1, 8), (1.5, .4, 12)), .5), .8)
    return out


@sound('entity/sandman/tide')
def sandman_tide(rng, i):
    """A duna se junta de longe: cresce até a hora de vir."""
    t = times(2.6)
    out = noise(rng, 2.6, 50, 420) * (t / 2.6) ** 1.6 + pour(rng, 2.6) * .35 * (t / 2.6) ** 2
    return room(fade(out, .1, .12), 1, .2, 3000)


@sound('entity/sandman/wave1', 'entity/sandman/wave2')
def sandman_wave(rng, i): return swell(noise(rng, 1.1, 60 + 15 * i, 700)) + swell(pour(rng, 1.1)) * .5


@sound('entity/sandman/stir')
def sandman_stir(rng, i): return shaped(pour(rng, 1.4, 900, 5000) * (.6 + .4 * np.sin(2 * np.pi * 2.5 * times(1.4))), .5)


@sound('entity/sandman/whirl')
def sandman_whirl(rng, i):
    t = times(3)
    out = pour(rng, 3, 500, 4500) * (.6 + .4 * np.sin(2 * np.pi * 1.8 * t)) + noise(rng, 3, 50, 260) * .9
    return fade(out * np.minimum(1, t / .2), .05, .6)


@sound('entity/sandman/count')
def sandman_count(rng, i):
    """Conta carneirinhos: cinco notas iguais, de boca fechada, e a última cai."""
    out = silence(1.9)
    for k, n in enumerate((57, 57, 57, 57, 52)): put(out, .26 * k, swell(hum(((n, .22),), rng)), .9)
    return room(out, 1, .2, 3400)


@sound('entity/sand_sheep/bleat1', 'entity/sand_sheep/bleat2')
def sheep_bleat(rng, i):
    """Balido de areia: tremido, com chiado de grãos no lugar da garganta."""
    out = silence(1.3)
    for k in range(2):
        t = times(.55)
        hz = np.full(len(t), freq(62 - 3 * i - 4 * k)) * (1 - .12 * t)
        put(out, .22 * k, shaped((band(osc(hz, SAW), 300, 2400) * .6 + pour(rng, .55) * .5) * (.6 + .4 * np.sin(2 * np.pi * 13 * t)), .12), .8 - .2 * k)
    return room(out, .8, .15, 3800)


CRADLE = ((69, .5), (72, .25), (71, .25), (69, .5), (64, .5))


@sound('entity/sandman/hum')
def sandman_hum(rng, i):
    """Senta, limpa a garganta e dá o tom."""
    out = silence(2)
    put(out, 0, shaped(noise(rng, .2, 120, 700), .2), .5)
    put(out, .5, swell(hum(((52, 1.2),), rng)), .8)
    return room(out, 1.4, .3, 3200)


@sound('entity/sandman/sing1', 'entity/sandman/sing2')
def sandman_sing(rng, i):
    line = CRADLE if i == 0 else tuple((n - 2, s) for n, s in CRADLE)
    out = silence(3.2)
    put(out, 0, hum(line, rng, -12), .9)
    at = 0
    for n, s in line: put(out, at, struck(freq(n + 12), BOX, 1.2, soft=.01), .22); at += s
    return room(fade(out, .06, .3), 1.8, .35, 3400)


@sound('entity/sandman/hush')
def sandman_hush(rng, i):
    """A cantiga engasga."""
    out = silence(1)
    put(out, 0, hum(((57, .12), (66, .1), (50, .4)), rng), .9)
    put(out, .1, struck(420, WOOD, .2, rng), .5)
    return out


@sound('entity/sandman/stun')
def sandman_stun(rng, i):
    out = silence(1.8)
    for k in range(6): put(out, .16 * k, struck(freq(76 + (k % 3) * 3), BOX, .5, soft=.003), .5 - .05 * k)
    put(out, .1, swell(hum(((55, .5), (48, .7)), rng)), .6)
    return room(out, 1, .2, 4000)


@sound('entity/sandman/shovel')
def sandman_shovel(rng, i):
    out = silence(2.1)
    for k in range(3): put(out, .62 * k, shaped(pour(rng, .5, 700, 5000), .15), .9); put(out, .62 * k, struck(480, METAL, .2, rng), .3)
    return out


@sound('entity/sandman/bury')
def sandman_bury(rng, i):
    out = silence(1.8)
    put(out, 0, shaped(noise(rng, 1.2, 45, 380), .04, 1.6), 1)
    put(out, 0, shaped(pour(rng, 1.5), .08), .6)
    return room(out, 1.1, .2, 2800)


@sound('entity/sandman/hurt1', 'entity/sandman/hurt2')
def sandman_hurt(rng, i):
    out = silence(.7)
    put(out, 0, swell(hum(((60 - 3 * i, .1), (53 - 3 * i, .3)), rng)), .9)
    put(out, 0, shaped(pour(rng, .4), .04, 2), .5)
    return out


@sound('block/sand_hub/turn')
def hub_turn(rng, i):
    """A Ampulheta vira no eixo, e a areia começa a correr."""
    out = silence(1.9)
    put(out, 0, ratchet(rng, 5, .05, .07, 1000), .5)
    put(out, .35, brass(freq(62), .9), .5)
    put(out, .4, shaped(pour(rng, 1.4), .1), .4)
    return room(out, 1, .2, 4200)


@sound('block/sand_fountain/wash')
def fountain_wash(rng, i):
    out = silence(1.3)
    for at in np.sort(rng.uniform(0, .8, 16)): put(out, at, shaped(osc(glide(((0, rng.uniform(500, 900)), (.09, rng.uniform(1200, 2200))), .09), ((1, 1),)), .1), rng.uniform(.3, .8))
    put(out, 0, shaped(noise(rng, .8, 500, 4000), .1), .5)
    return out


@sound('block/sand_fountain/dig1', 'block/sand_fountain/dig2')
def fountain_dig(rng, i): return shaped(pour(rng, .32, 700 + 200 * i, 5000), .15)


# ---- Relojoeiro Cego: oficina. Latão, corda e o silêncio entre dois tiques.

@sound('block/watch_hub/wind')
def watch_wind(rng, i): return room(ratchet(rng, 9, .09, .06, 1900), .5, .15, 5000)


@sound('entity/watchmaker/tinker1', 'entity/watchmaker/tinker2', 'entity/watchmaker/tinker3')
def watchmaker_tinker(rng, i):
    out = silence(.9)
    for k in range(3): put(out, .16 * k + rng.uniform(0, .03), struck((2300, 1900, 2600)[(k + i) % 3], METAL, .2, rng), .3 + .1 * k)
    return room(out, .6, .15, 6000)


@sound('entity/watchmaker/wake')
def watchmaker_wake(rng, i):
    """A bancada se ergue: madeira, ferramentas que caem e a lâmpada que range."""
    out = silence(2.4)
    put(out, 0, hinge(rng, [(0, 180), (1, 300)], .8), .6)
    for k in range(9): put(out, .3 + rng.uniform(0, .9), struck(rng.uniform(900, 2800), METAL, .4, rng), rng.uniform(.2, .5))
    put(out, 1.1, struck(72, ((1, 1, 7), (1.6, .5, 11)), .8), 1)
    return room(out, 1.4, .25, 4500)


@sound('entity/watchmaker/lens')
def watchmaker_lens(rng, i):
    out = silence(.6)
    put(out, 0, ratchet(rng, 5, .035, .05, 2400), .7)
    put(out, .22, struck(2900, METAL, .3, rng), .6)
    return out


@sound('entity/watchmaker/reach')
def watchmaker_reach(rng, i):
    """A corrente desce correndo."""
    out = silence(1.5)
    for k in range(22): put(out, .05 * k, struck(rng.uniform(700, 1100) * (1 + k * .02), METAL, .12, rng), .3 + .015 * k)
    put(out, 0, whoosh(rng, 1.2, 200, 900, .9), .5)
    return room(out, 1, .2, 5000)


@sound('entity/watchmaker/snap')
def watchmaker_snap(rng, i):
    out = silence(1)
    put(out, 0, struck(430, METAL, .7, rng), 1)
    put(out, 0, struck(88, ((1, 1, 9), (1.7, .5, 15)), .5), 1)
    put(out, .03, struck(1500, METAL, .4, rng), .5)
    return room(out, .8, .18, 5500)


@sound('entity/watchmaker/lift')
def watchmaker_lift(rng, i):
    out = silence(.9)
    put(out, 0, ratchet(rng, 6, .07, .04, 1200), .6)
    put(out, .1, whoosh(rng, .6, 180, 800, .8), .8)
    return out


@sound('entity/watchmaker/strike1', 'entity/watchmaker/strike2')
def watchmaker_strike(rng, i):
    out = silence(1.1)
    put(out, 0, struck(66 + 6 * i, ((1, 1, 9), (1.6, .5, 14)), .6), 1.2)
    put(out, 0, struck(820 + 90 * i, METAL, .7, rng), .7)
    return room(out, 1, .22, 5000)


@sound('entity/watchmaker/coil')
def watchmaker_coil(rng, i):
    """Dá corda numa mola que não queria mais."""
    out = silence(1.7)
    put(out, 0, ratchet(rng, 14, .12, .04, 1500), .7)
    put(out, .3, spring(1.1, 200, 620, 9), .5)
    return out


@sound('entity/watchmaker/boing1', 'entity/watchmaker/boing2')
def watchmaker_boing(rng, i): return spring(1.0, 320 + 60 * i, 130 + 20 * i, 17)


@sound('entity/watchmaker/crank')
def watchmaker_crank(rng, i):
    """A manivela e um peso enorme que desce."""
    out = silence(2.3)
    put(out, 0, ratchet(rng, 16, .13, .1, 700), .7)
    put(out, .2, grind(rng, 1.6, 10, 26, 130), .5)
    put(out, 1.9, struck(58, ((1, 1, 6), (1.6, .5, 10)), .4), 1)
    return room(out, 1.2, .25, 3500)


@sound('entity/watchmaker/swoosh1', 'entity/watchmaker/swoosh2')
def watchmaker_swoosh(rng, i): return whoosh(rng, 1.2, 70 + 15 * i, 520 + 60 * i, .5) + swell(noise(rng, 1.2, 40, 160)) * .6


@sound('entity/watchmaker/light')
def watchmaker_light(rng, i):
    """O vitral acende fatia por fatia."""
    out = silence(2.4)
    for k, note in enumerate((62, 65, 69, 74, 77, 81)): put(out, .11 * k, struck(freq(note + 12), BOX, 1.6), .5)
    put(out, 0, swell(noise(rng, 2, 3000, 9000)), .08)
    return room(out, 1.6, .3, 7000)


@sound('entity/watchmaker/shatter')
def watchmaker_shatter(rng, i):
    out = silence(1.9)
    put(out, 0, noise(rng, .12, 1500, 11000) * np.exp(-times(.12) * 30), .9)
    for k in range(34): put(out, rng.exponential(.22), struck(rng.uniform(2200, 6500), METAL, .3, rng), rng.uniform(.1, .4))
    return room(out[:int(1.9 * RATE)], 1.1, .2, 9000)


@sound('entity/watchmaker/tick')
def watchmaker_tick(rng, i): return room(brass(1450, .6, .002) + np.pad(struck(3100, METAL, .1, rng), (0, int(.6 * RATE)))[:int(.6 * RATE)], .9, .25, 6000)


@sound('entity/watchmaker/tock')
def watchmaker_tock(rng, i): return room(brass(980, .6, .002) + np.pad(struck(520, WOOD, .15, rng), (0, int(.6 * RATE)))[:int(.6 * RATE)], .9, .25, 5000)


@sound('entity/watchmaker/freeze')
def watchmaker_freeze(rng, i):
    """Tudo para: um golpe seco e um agudo que fica no ar."""
    out = silence(1.5)
    put(out, 0, struck(120, ((1, 1, 16), (2.2, .5, 22)), .3), 1.2)
    t = times(1.3)
    put(out, .02, (np.sin(2 * np.pi * 2093 * t) + .6 * np.sin(2 * np.pi * 2217 * t)) * np.exp(-t * 2.2) * np.minimum(1, t / .01), .35)
    return out


@sound('entity/watchmaker/drawer')
def watchmaker_drawer(rng, i):
    out = silence(1.4)
    put(out, 0, grind(rng, .5, 30, 50, 380), .5)
    put(out, .5, struck(240, WOOD, .3, rng), .9)
    for k in range(8): put(out, .55 + rng.uniform(0, .5), brass(rng.uniform(1200, 2600), .3), .25)
    return out


@sound('entity/watchmaker/kick1', 'entity/watchmaker/kick2')
def watchmaker_kick(rng, i): return brass(900 + 150 * i, .5, .002) + np.pad(struck(190, WOOD, .2, rng), (0, int(.5 * RATE)))[:int(.5 * RATE)]


@sound('entity/watchmaker/burst1', 'entity/watchmaker/burst2')
def watchmaker_burst(rng, i):
    out = silence(1.1)
    put(out, 0, struck(90 + 12 * i, ((1, 1, 10), (1.7, .5, 16)), .4), 1)
    put(out, 0, spring(.8, 700, 200, 21), .5)
    for k in range(7): put(out, .03 + rng.exponential(.12), struck(rng.uniform(1300, 3600), METAL, .3, rng), .3)
    return out[:int(1.1 * RATE)]


@sound('entity/watchmaker/rise')
def watchmaker_rise(rng, i):
    """Seis segundos de aviso: o mecanismo se apressa para trás, cada vez mais agudo."""
    out, at = silence(6.2), 0
    while at < 5.9:
        x = at / 5.9
        put(out, at, struck(700 * 2 ** (1.3 * x), METAL, .12, rng), .25 + .5 * x)
        put(out, at, struck(300 * 2 ** (1.3 * x), WOOD, .1, rng), .3)
        at += .24 * (1 - .75 * x)
    t = times(6)
    put(out, 0, osc(glide([(0, 70), (1, 220)], 6), ((1, 1), (2, .5), (3, .3))) * (t[:int(6 * RATE)] / 6) ** 2, .4)
    return room(out, 1, .2, 5000)


@sound('entity/watchmaker/turn')
def watchmaker_turn(rng, i):
    """O tempo volta: um sino tocado ao contrário."""
    bell = sum(brass(hz, 1.9) for hz in (294, 440, 587))[::-1]
    out = silence(3)
    put(out, 0, bell, .8)
    put(out, 0, whoosh(rng, 1.8, 200, 4500, .95), .6)
    put(out, 1.9, struck(52, ((1, 1, 5), (1.7, .5, 9)), .9), 1.2)
    return room(out, 1.4, .3, 6000)


@sound('entity/watchmaker/jam')
def watchmaker_jam(rng, i):
    """Dentes que mordem no lugar errado, e tudo cai."""
    out = silence(2)
    put(out, 0, grind(rng, .7, 60, 12, 260), .9)
    put(out, .7, struck(330, METAL, .8, rng), 1)
    put(out, .72, struck(70, ((1, 1, 7), (1.6, .5, 12)), .7), 1)
    put(out, .9, ratchet(rng, 8, .04, .13, 1300), .4)
    return room(out, 1, .2, 4500)


@sound('entity/watchmaker/stun')
def watchmaker_stun(rng, i):
    out = silence(1.6)
    put(out, 0, spring(1.3, 420, 160, 7), .6)
    for k in range(4): put(out, .28 * k, brass(1300 - 110 * k, .4), .35)
    return out


@sound('entity/watchmaker/hurt1', 'entity/watchmaker/hurt2')
def watchmaker_hurt(rng, i):
    out = silence(.6)
    put(out, 0, struck(210 + 30 * i, WOOD, .3, rng), 1)
    put(out, .01, struck(1100 + 260 * i, METAL, .35, rng), .4)
    return out


@sound('entity/watchmaker/ask')
def watchmaker_ask(rng, i):
    """Pergunta as horas: duas badaladas que sobem, e uma que fica sem resposta."""
    out = silence(3.6)
    for k, note in enumerate((62, 69, 73)): put(out, .7 * k, struck(freq(note), BOX, 2.4), .7)
    return room(out, 2, .35, 5000)


@sound('entity/master_gear/hit1', 'entity/master_gear/hit2')
def gear_hit(rng, i): return room(brass(620 + 90 * i, .7, .002), .6, .15, 6000)


@sound('entity/master_gear/break')
def gear_break(rng, i):
    out = silence(1.5)
    put(out, 0, struck(260, METAL, 1, rng), 1)
    put(out, 0, struck(80, ((1, 1, 8), (1.6, .5, 13)), .6), 1)
    for k in range(9): put(out, .05 + rng.exponential(.2), struck(rng.uniform(900, 2600), METAL, .3, rng), .35)
    return room(out[:int(1.5 * RATE)], .9, .2, 5500)


# ---- O Duplo: vidro. O que ele faz soa como o do jogador, ouvido do outro lado de uma vidraça.

GLASS = ((1, 1, 5), (2.76, .6, 8), (5.4, .4, 12), (8.93, .2, 18))


def shards(rng, seconds, count, low=2200, high=7000, spread=.18):
    """Vidro que se parte: um estalo e cacos que caem."""
    out = silence(seconds)
    put(out, 0, noise(rng, .1, 1800, 11000) * np.exp(-times(.1) * 40), .8)
    for _ in range(count): put(out, rng.exponential(spread), struck(rng.uniform(low, high), GLASS, .35, rng), rng.uniform(.1, .4))
    return out[:int(seconds * RATE)]


def rubbed(points, seconds, speed=6):
    """Dedo molhado na borda de um copo."""
    t = times(seconds)
    return osc(glide(points, seconds)[:len(t)], ((1, 1), (2, .12), (3, .05))) * (1 + .25 * np.sin(2 * np.pi * speed * t)) * np.minimum(1, t / .15) * np.minimum(1, (seconds - t) / .2)


def backwards(wave): return wave[::-1].copy()


@sound('block/mirror_hub/touch')
def mirror_touch(rng, i):
    out = silence(1.8)
    put(out, 0, struck(880, GLASS, 1.4, rng), .5)
    put(out, .35, rubbed([(0, 880), (1, 830)], 1.3), .4)
    return room(out, 1.4, .3, 6000)


@sound('entity/mirror_furniture/fall1', 'entity/mirror_furniture/fall2')
def furniture_fall(rng, i):
    out = silence(1.2)
    for at, gain in ((.1, .6), (.3, 1), (.42, .5)): put(out, at, struck(150 + 30 * i + rng.uniform(-15, 15), WOOD, .35, rng), gain)
    put(out, .3, struck(74, ((1, 1, 10), (1.6, .5, 15)), .4), 1)
    put(out, .32, shards(rng, .8, 8), .4)
    return room(out, .8, .18, 5000)


@sound('entity/mirror_furniture/crack')
def furniture_crack(rng, i):
    out = silence(1.6)
    for k in range(5): put(out, .05 * k + rng.uniform(0, .04), crack(rng, rng.uniform(260, 480)), .7)
    put(out, .2, whoosh(rng, 1.2, 500, 60, .3), .8)
    return room(out, 1.2, .25, 3500)


D = 'entity/the_double/'


@sound(D + 'wake')
def double_wake(rng, i):
    """O reflexo respira sozinho pela primeira vez."""
    out = silence(3)
    put(out, 0, rubbed([(0, 220), (.6, 233), (1, 311)], 2.4, 3), .5)
    put(out, .2, swell(noise(rng, 1.6, 400, 2200)), .35)
    put(out, 1.7, struck(65, ((1, 1, 5), (1.6, .5, 9)), .9), 1)
    put(out, 1.7, struck(622, GLASS, 1.2, rng), .5)
    return room(out, 1.8, .3, 5000)


@sound(D + 'furnish')
def double_furnish(rng, i):
    """Móveis arrastados onde não há nada."""
    out = silence(1.6)
    put(out, 0, grind(rng, .7, 26, 40, 210), .6)
    put(out, .5, grind(rng, .6, 30, 22, 160), .5)
    put(out, .9, backwards(struck(740, GLASS, .6, rng)), .35)
    return room(out, 1.2, .3, 3500)


@sound(D + 'stumble')
def double_stumble(rng, i):
    out = silence(1.2)
    put(out, 0, struck(110, WOOD, .3, rng), 1)
    put(out, .05, shards(rng, 1, 14), .8)
    put(out, .02, struck(932, GLASS, .9, rng), .5)
    return room(out, .9, .2, 7000)


@sound(D + 'hint')
def double_hint(rng, i):
    out = silence(1.6)
    for k, note in enumerate((76, 79, 83)): put(out, .16 * k, struck(freq(note + 12), GLASS, 1, rng), .5)
    return room(out, 1.4, .35, 8000)


@sound(D + 'break')
def double_break(rng, i):
    """A moldura inteira cede."""
    out = silence(2.8)
    put(out, 0, shards(rng, 2.6, 60, 1500, 7500, .35), 1)
    put(out, 0, struck(58, ((1, 1, 6), (1.6, .5, 10)), .8), 1.2)
    put(out, .02, struck(415, GLASS, 1.8, rng), .6)
    return room(out, 1.6, .25, 8000)


@sound(D + 'return')
def double_return(rng, i):
    """A Quebra ao contrário: os cacos voltam para o lugar."""
    out = silence(1.7)
    put(out, 0, backwards(shards(rng, 1.4, 34, 1500, 6500, .3)), .9)
    put(out, 1.35, struck(830, GLASS, .3, rng), .6)
    return room(out, 1, .2, 7000)


@sound(D + 'swap_warning')
def double_swap_warning(rng, i):
    """Dois tons que se aproximam, até quase virarem um."""
    out = silence(2.3)
    put(out, 0, rubbed([(0, 330), (1, 458)], 2.1, 5), .4)
    put(out, 0, rubbed([(0, 660), (1, 470)], 2.1, 7), .4)
    for k in range(4): put(out, .5 * k, struck(66, ((1, 1, 9), (1.6, .4, 14)), .4), .5 + .15 * k)
    return room(out, 1.2, .25, 5000)


@sound(D + 'swap')
def double_swap(rng, i):
    out = silence(1.6)
    put(out, 0, whoosh(rng, .6, 200, 2400, .5), 1)
    put(out, .3, struck(466, GLASS, 1.2, rng), .7)
    put(out, .3, struck(62, ((1, 1, 8), (1.6, .5, 12)), .5), 1)
    return room(out, 1.2, .25, 6000)


@sound(D + 'reach')
def double_reach(rng, i):
    """Vidro que se estica como pele."""
    out = silence(1.2)
    put(out, 0, rubbed([(0, 260), (1, 620)], 1, 11), .5)
    put(out, 0, swell(noise(rng, 1, 1500, 5000)), .25)
    return out


@sound(D + 'grab')
def double_grab(rng, i):
    out = silence(.8)
    put(out, 0, whoosh(rng, .25, 300, 2000, .4), .9)
    put(out, .06, struck(95, ((1, 1, 12), (1.7, .5, 17)), .4), 1.1)
    put(out, .07, struck(1240, GLASS, .5, rng), .5)
    return room(out, .7, .18, 6000)


@sound(D + 'crack')
def double_crack(rng, i):
    """A moldura racha devagar: o aviso dos Estilhaços."""
    out, at = silence(1.4), 0
    while at < 1.15:
        put(out, at, struck(rng.uniform(1600, 4200), GLASS, .12, rng), .3 + .5 * at)
        at += .16 * (1 - .7 * at / 1.15)
    return room(out, .7, .15, 8000)


@sound(D + 'shards')
def double_shards(rng, i):
    out = silence(1.2)
    put(out, 0, whoosh(rng, .5, 700, 5000, .3), 1)
    put(out, 0, shards(rng, 1.1, 18, 2600, 7500, .12), .7)
    return out


@sound(D + 'ready')
def double_ready(rng, i):
    """Uma lâmina que sai de uma bainha que não existe."""
    out = silence(1.1)
    put(out, 0, rubbed([(0, 1100), (1, 2300)], .8, 0), .3)
    put(out, 0, whoosh(rng, .7, 1200, 5200, .8), .7)
    put(out, .7, struck(1900, GLASS, .4, rng), .4)
    return out


@sound(D + 'charge')
def double_charge(rng, i): return whoosh(rng, .7, 160, 1900, .35) + np.pad(struck(82, ((1, 1, 11), (1.7, .5, 16)), .4), (0, int(.7 * RATE)))[:int(.7 * RATE)] * .8


@sound(D + 'guard')
def double_guard(rng, i):
    out = silence(1.2)
    for k in range(3): put(out, .1 * k, struck((622, 740, 932)[k], GLASS, .9, rng), .5)
    return room(out, .8, .2, 6000)


@sound(D + 'parry1', D + 'parry2')
def double_parry(rng, i):
    out = silence(1)
    put(out, 0, struck(1320 + 160 * i, GLASS, .9, rng), 1)
    put(out, 0, struck(2100 + 210 * i, METAL, .5, rng), .5)
    return room(out, .8, .2, 8000)


@sound(D + 'draw')
def double_draw(rng, i):
    out = silence(1.1)
    put(out, 0, grind(rng, .8, 18, 34, 420), .4)
    put(out, 0, rubbed([(0, 300), (1, 700)], 1, 0), .3)
    return out


@sound(D + 'shoot1', D + 'shoot2')
def double_shoot(rng, i):
    out = silence(.7)
    put(out, 0, struck(190 + 20 * i, ((1, 1, 14), (2.1, .5, 20)), .3), 1)
    put(out, 0, whoosh(rng, .5, 900, 4200, .2), .8)
    put(out, .02, struck(2600, GLASS, .3, rng), .3)
    return out


@sound(D + 'sink')
def double_sink(rng, i):
    """Alguém que afunda num espelho d'água."""
    out = silence(1.5)
    put(out, 0, whoosh(rng, 1.1, 1100, 90, .3), .9)
    put(out, 0, rubbed([(0, 420), (1, 92)], 1.2, 4), .5)
    return room(out, 1.1, .25, 2600)


@sound(D + 'emerge')
def double_emerge(rng, i):
    out = silence(1.1)
    put(out, 0, whoosh(rng, .35, 120, 2600, .7), 1)
    put(out, .12, struck(78, ((1, 1, 10), (1.6, .5, 15)), .5), 1.1)
    put(out, .13, shards(rng, .8, 9), .4)
    return room(out, .8, .18, 6000)


@sound(D + 'hurt1', D + 'hurt2')
def double_hurt(rng, i):
    out = silence(.7)
    put(out, 0, struck(520 + 80 * i, GLASS, .5, rng), .8)
    put(out, 0, struck(130 + 15 * i, WOOD, .25, rng), .8)
    put(out, .02, shards(rng, .5, 5), .4)
    return out


@sound(D + 'open')
def double_open(rng, i):
    """Ele abre os olhos. Uma respiração funda e um acorde que se resolve."""
    out = silence(4)
    put(out, 0, swell(noise(rng, 1.8, 300, 1800)), .4)
    for k, note in enumerate((52, 59, 64, 68, 71, 76)): put(out, .9 + .13 * k, struck(freq(note + 12), BOX, 2.6), .5)
    put(out, .9, rubbed([(0, 330), (1, 330)], 2.6, 3), .3)
    return room(out, 2, .35, 7000)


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
        # Só é estalo se o salto da emenda for maior que os saltos do próprio som.
        seam = float(np.abs(wave[0] - wave[-1]).max()) if looped else 0
        usual = np.quantile(np.abs(np.diff(wave, axis=0)), .999)
        effect = not quiet and not name.startswith('records/')
        wrong = peak > -3 or quiet and whole > -22 or effect and abs(strong - EFFECT) > 2.5 or seam > max(.01, usual)
        bad += wrong
        print(f"{'RUIM' if wrong else 'ok  '} {name:48} {len(wave) / RATE:6.2f}s  pico {peak:6.1f}  RMS {whole:6.1f}  trecho forte {strong:6.1f}" + (f'  emenda {seam:.4f}' if looped else ''))
    print(len(names), 'arquivos,', bad, 'fora do limite')
    return bad


if __name__ == '__main__':
    if '--medir' in sys.argv: sys.exit(1 if measure() else 0)
    wanted = [n for n in MADE if len(sys.argv) < 2 or any(a in n for a in sys.argv[1:])]
    with ThreadPoolExecutor(6) as pool: list(pool.map(make, wanted))
    print(len(wanted), 'sons')
