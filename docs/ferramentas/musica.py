"""Músicas do mod. Rodar da raiz do projeto (precisa de numpy, scipy e ffmpeg):
python docs/ferramentas/musica.py          gera todas
python docs/ferramentas/musica.py dream    só uma"""
import sys

import numpy as np

from sintese import *

BEAT = 60 / 88


class Mix:
    """Mesa estéreo: cada nota entra seca e manda uma parte para a sala."""

    def __init__(self, seconds): self.dry, self.sent = np.zeros((2, int(seconds * RATE))), np.zeros((2, int(seconds * RATE)))

    def add(self, at, sound, gain, pan=0.0, send=.4):
        for side, amount in enumerate((np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4))):
            put(self.dry[side], at, sound, gain * amount * (1 - send))
            put(self.sent[side], at, sound, gain * amount * send)

    def finish(self, seconds, dark, circular=False):
        n = self.dry.shape[1]
        return np.stack([self.dry[s] + room(self.sent[s], seconds, 1, dark, seed=11 + s, circular=circular)[:n] for s in (0, 1)], axis=1)


def master(mix, target=-23, ceiling=-4):
    """Volume pela média do arquivo, com os picos amaciados."""
    top = 10 ** (ceiling / 20)
    mix = mix * 10 ** ((target - db(np.sqrt(np.mean(mix ** 2)))) / 20)
    over = np.abs(mix) > top * .7
    mix[over] = np.sign(mix[over]) * top * (.7 + .3 * np.tanh((np.abs(mix[over]) / top - .7) / .3))
    return mix


def pad(notes, seconds, rng, bright=1100):
    """Cordas distantes: vozes levemente desafinadas que respiram."""
    t = times(seconds)
    out = sum(osc(np.full(len(t), freq(n) * d), ((1, 1), (2, .35), (3, .2), (4, .08)), rng.uniform(0, 6)) for n in notes for d in (.9975, 1, 1.0028))
    return band(out, 60, bright) / len(notes) * np.sin(np.pi * np.linspace(0, 1, len(t))) ** .8


def breath(note, seconds, rng):
    """Sopro: quase só ar no ataque, com a nota surgindo depois."""
    t = times(seconds)
    hz = freq(note) * (1 + .004 * np.minimum(1, t / 1.2) * np.sin(2 * np.pi * 4.6 * t))
    shape = np.minimum(1, t / .22) * np.minimum(1, (seconds - t) / .5)
    air = band(rng.normal(size=len(t)), freq(note) * .9, freq(note) * 2.2) * (.25 + .5 * np.exp(-t * 7))
    return (osc(hz, ((1, 1), (2, .16), (3, .07))) + air) * shape


def box(note, seconds=3.0): return struck(freq(note), BOX, seconds)


def dream():
    """O tema do disco em ré maior, lento: caixinha de música, sopro e muito espaço."""
    rng, beat = np.random.default_rng(21), 60 / 63
    bar, bars = 3 * beat, 52
    mix = Mix(bars * bar + 5)
    chords = [(50, 57, 61, 66), (54, 57, 62, 69), (43, 55, 62, 66), (45, 57, 62, 64), (47, 54, 62, 69), (42, 57, 61, 66), (43, 59, 62, 69), (45, 57, 61, 64)]
    away = [(40, 55, 62, 66), (43, 55, 62, 71), (47, 54, 62, 66), (45, 57, 64, 69), (40, 55, 59, 66), (45, 57, 62, 64)]
    theme = [[(0, 74, 1), (1, 78, 1), (2, 76, 1)], [(0, 74, 2), (2, 69, 1)], [(0, 71, 1), (1, 74, 1), (2, 73, .5), (2.5, 71, .5)], [(0, 69, 1.5), (1.5, 73, 1.5)],
             [(0, 81, 1), (1, 78, 1), (2, 79, 1)], [(0, 78, 2), (2, 73, 1)], [(0, 76, 1), (1, 74, 1), (2, 71, 1)], [(0, 73, 1), (1, 76, 1), (2, 69, 1)]]
    counter = [(66, 3), (69, 3), (71, 3), (69, 3), (74, 3), (73, 3), (71, 3), (69, 3)]
    for b in range(bars):
        at = b * bar
        chord = away[b - 28] if 28 <= b < 34 else chords[(b - 34 if b >= 34 else b - 4) % 8]
        if b == bars - 1: chord = chords[0]
        hush = min(1, (b + 1) / 3) * min(1, (bars - b) / 5)
        mix.add(max(0, at - .5), pad(chord[1:], bar * 1.55, rng), .22 * hush, -.35, .55)
        mix.add(max(0, at - .3), pad([n + 12 for n in chord[2:]], bar * 1.5, rng, 1800), .09 * hush, .4, .6)
        low = times(bar * 1.2)
        mix.add(at, osc(np.full(len(low), freq(chord[0])), ((1, 1), (2, .3))) * np.minimum(1, low / .3) * np.exp(-low * .7), .14 * hush, 0, .15)

        def sing(line, gain, shift=0, voice=box, pan=-.1):
            for start, note, length in line:
                late = rng.normal(0, .012)
                mix.add(at + start * beat + max(0, late), voice(note + shift), gain * hush * rng.uniform(.85, 1.05), pan, .5)

        if 4 <= b < 12 or 20 <= b < 28: sing(theme[(b - 4) % 8], .5)
        if 12 <= b < 28:
            note, length = counter[(b - 4) % 8]
            mix.add(at, breath(note, length * beat * 1.05, rng), .4 if b < 20 else .26, .3, .5)
        if 12 <= b < 20 or 34 <= b < 42:  # arpejo que sobe e volta
            for k, n in enumerate((chord[1], chord[2], chord[3], chord[1] + 12, chord[3], chord[2])): mix.add(at + k * beat / 2 + abs(rng.normal(0, .01)), box(n + 12, 1.8), .28 * hush, -.5 + k * .2, .55)
        if 28 <= b < 34 and b % 2 == 0: sing([(.5, (86, 83, 81)[(b - 28) // 2], 2)], .3, pan=.5)
        if 34 <= b < 42: sing(theme[(b - 34) % 8], .5, -12, pan=.1)
        if 42 <= b < 50: sing(theme[(b - 42) % 8][:1 if b >= 46 else 2], .42)
        if b == bars - 1: sing([(0, 74, 3), (.35, 78, 3), (.7, 81, 3), (1.1, 86, 3)], .3)
    air = noise(rng, bars * bar + 5, 500, 2500)
    mix.add(0, air * swing(bars * bar + 5, 9, .1, 1), .012, 0, .5)
    return master(mix.finish(3.4, 5200)) * np.minimum(1, np.arange(mix.dry.shape[1])[::-1] / (RATE * 4))[:, None]


def worn_bell(note, length=2.4):
    t = np.arange(int(length * RATE)) / RATE
    f = freq(note) * (1 + 0.0015 * np.sin(2 * np.pi * 0.7 * t))  # corda gasta
    phase = 2 * np.pi * np.cumsum(f) / RATE
    return sum(a * np.sin(phase * k) * np.exp(-t * d) for k, a, d in ((1, 1, 2.2), (2.76, .35, 5), (5.4, .15, 10))) * np.minimum(1, t * 400)


def disc_pad(notes, length):
    t = np.arange(int(length * RATE)) / RATE
    env = np.sin(np.pi * np.minimum(1, t / length)) ** .7
    return env * sum(np.sin(2 * np.pi * freq(n) * d * t + p) for n in notes for d, p in ((1, 0), (1.004, 1), (.5, 2))) / len(notes)


def tick(rng, low):
    t = np.arange(int(.05 * RATE)) / RATE
    return (rng.normal(size=len(t)) * .5 + np.sin(2 * np.pi * (700 if low else 1100) * t)) * np.exp(-t * 110)


def insomnia():
    """Disco "Insônia": caixinha de música em ré menor, com um relógio que atrasa."""
    mix, rng = np.zeros(RATE * 90), np.random.default_rng(7)

    def add(at, sound, gain): put(mix, at, sound, gain)

    # Compassos de três tempos: ré menor, si bemol, sol menor, lá maior.
    CHORDS = [(50, 57, 62, 65), (46, 53, 62, 65), (43, 55, 58, 62), (45, 52, 61, 64)]
    THEME = [[(0, 74), (1, 77), (2, 76)], [(0, 74), (2, 69)], [(0, 70), (1, 74), (2, 72), (2.5, 70)], [(0, 69), (1.5, 73)],
             [(0, 81), (1, 77), (2, 79)], [(0, 77), (2, 74)], [(0, 75), (1, 74), (2, 70)], [(0, 73), (1, 76), (2, 69)]]
    bar, bars = 3 * BEAT, int(90 / (3 * BEAT)) - 1
    for b in range(bars):
        at, chord = b * bar, CHORDS[b % 4]
        fade = min(1, (bars - b) / 5)
        add(at, disc_pad(chord[:3], bar * 1.3), .16 * fade * min(1, (b + 1) / 4))
        if b >= 2:
            for k, n in enumerate((chord[1], chord[2], chord[3])): add(at + k * BEAT, worn_bell(n + 12, 1.6), .09 * fade)
        if b >= 4 and b % 16 < 13:
            # Na segunda metade, um eco uma quinta abaixo que chega atrasado.
            for beat, n in THEME[(b - 4) % 8]:
                add(at + beat * BEAT, worn_bell(n), .24 * fade)
                if b > bars // 2: add(at + beat * BEAT + .31, worn_bell(n - 7), .08 * fade)
        for k in range(3): add(at + k * BEAT + (.03 if b % 8 == 7 else 0) * k, tick(rng, k % 2), .1 * fade)

    echo = np.zeros_like(mix)
    for delay, gain in ((.19, .3), (.37, .2), (.61, .13)): echo[int(delay * RATE):] += mix[:-int(delay * RATE)] * gain
    mix = np.tanh((mix + echo) * 1.4)
    mix *= .66 / np.abs(mix).max() * np.minimum(1, np.arange(len(mix))[::-1] / (RATE * 4))
    return mix


TRACKS = {'dream': ('music/dream', dream), 'insomnia': ('records/insomnia', insomnia)}

if __name__ == '__main__':
    for name in sys.argv[1:] or TRACKS:
        path, compose = TRACKS[name]
        write(SOUNDS + path + '.ogg', compose())
        print(path)
