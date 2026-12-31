"""Músicas do mod. Rodar da raiz do projeto (precisa de numpy, scipy e ffmpeg):
python docs/ferramentas/musica.py          gera todas
python docs/ferramentas/musica.py dream    só uma"""
import sys

import numpy as np

from sintese import *
from sons import LULLABY, bowed, clockwork, whoosh

BEAT = 60 / 88
# O tema do disco e do Tecelão, em ré menor: (tempo, nota).
THEME = [[(0, 74), (1, 77), (2, 76)], [(0, 74), (2, 69)], [(0, 70), (1, 74), (2, 72), (2.5, 70)], [(0, 69), (1.5, 73)],
         [(0, 81), (1, 77), (2, 79)], [(0, 77), (2, 74)], [(0, 75), (1, 74), (2, 70)], [(0, 73), (1, 76), (2, 69)]]


class Mix:
    """Mesa estéreo: cada nota entra seca e manda uma parte para a sala."""

    def __init__(self, seconds, circular=False):
        self.circular = circular
        self.dry, self.sent = np.zeros((2, int(seconds * RATE))), np.zeros((2, int(seconds * RATE)))

    def add(self, at, sound, gain, pan=0.0, send=.4):
        for side, amount in enumerate((np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4))):
            put(self.dry[side], at, sound, gain * amount * (1 - send), self.circular)
            put(self.sent[side], at, sound, gain * amount * send, self.circular)

    def finish(self, seconds, dark):
        n = self.dry.shape[1]
        return np.stack([self.dry[s] + room(self.sent[s], seconds, 1, dark, seed=11 + s, circular=self.circular)[:n] for s in (0, 1)], axis=1)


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


FELT = ((1, 1, .9), (2, .3, 1.5), (3, .1, 2.4), (4, .04, 3.5))


def felt(note, seconds=5.0):
    """Piano abafado por feltro: ataque macio, poucos agudos, e o som morre devagar."""
    return struck(freq(note), FELT, seconds, soft=.018) * np.minimum(1, (seconds - times(seconds)) / .6)


def voices(notes, seconds, rng):
    """Coro ao longe, de boca fechada: entra e sai como respiração."""
    t, out = times(seconds), 0
    for n in notes:
        for detune in (-.0016, .0016):
            drift = 1 + detune + .0022 * np.sin(2 * np.pi * rng.uniform(3.6, 4.4) * t + rng.uniform(0, 6)) * np.minimum(1, t / 2)
            out = out + osc(freq(n) * drift, ((1, 1), (2, .22), (3, .06)), rng.uniform(0, 6))
    return out / len(notes) / 2 * np.sin(np.pi * np.linspace(0, 1, len(t))) ** 1.4


def dream():
    """Canção de ninar em ré maior: piano de feltro devagar, um coro distante e caixinha de música só como brilho."""
    rng, beat, bars = np.random.default_rng(33), 1.0, 44
    bar = 4 * beat
    mix = Mix(bars * bar + 7)
    D, Fs, G, A = (38, 57, 61, 64, 66), (42, 57, 61, 64, 69), (43, 59, 62, 66, 69), (45, 57, 62, 64, 69)
    Bm, Em = (47, 57, 62, 66, 69), (40, 55, 59, 62, 66)
    verse, bridge = [D, Fs, G, A, D, Fs, G, A], [Bm, Fs, Em, A, Bm, G, Em, A]
    song = [[(0, 78, 2), (2, 76, 1), (3, 74, 1)], [(0, 73, 3), (3, 69, 1)], [(0, 71, 2), (2, 74, 1), (3, 78, 1)], [(0, 76, 4)],
            [(0, 78, 2), (2, 81, 1), (3, 78, 1)], [(0, 76, 3), (3, 73, 1)], [(0, 74, 1.5), (1.5, 73, .5), (2, 71, 2)], [(0, 69, 2), (2, 71, 1), (3, 73, 1)]]
    middle = [[(0, 74, 3), (3, 78, 1)], [(0, 76, 2), (2, 73, 2)], [(0, 71, 2), (2, 79, 2)], [(0, 76, 4)],
              [(0, 81, 2), (2, 78, 2)], [(0, 79, 2), (2, 74, 2)], [(0, 76, 2), (2, 71, 2)], [(0, 73, 4)]]
    plan = [(4, [D, G, D, A], None), (8, verse, song), (8, verse, song), (8, bridge, middle), (4, [G, D, G, A], None), (8, verse, song), (4, [G, D, G, D], None)]
    b = 0
    for part, (length, chords, melody) in enumerate(plan):
        for k in range(length):
            at, chord = b * bar, chords[k]
            hush = min(1, (b + 1.5) / 3) * min(1, (bars - b + .5) / 4)
            mix.add(max(0, at - .8), voices(chord[1:], bar * 1.6, rng), (.2 if part in (2, 3, 4) else .13) * hush, -.3, .7)
            if part in (2, 3): mix.add(max(0, at - .8), voices([n + 12 for n in chord[3:]], bar * 1.6, rng), .07 * hush, .4, .75)
            if b == bars - 1:  # o último acorde se abre e fica
                for i, n in enumerate((38, 50, 57, 62, 66, 69, 76)): mix.add(at + i * .16, felt(n, 8), .3 * hush, -.4 + i * .13, .55)
                b += 1
                continue
            mix.add(at, felt(chord[0], 6), .34 * hush, 0, .35)
            # Sobe e desce uma vez por compasso, com a mão mais leve no alto.
            for i, n in enumerate((chord[1], chord[2], chord[3], chord[4], chord[3], chord[2], chord[1])):
                if part == 4 and i % 2: continue
                mix.add(at + (i + 1) * beat / 2 + abs(rng.normal(0, .014)), felt(n, 4), (.2, .19, .17, .16, .14, .13, .12)[i] * hush * rng.uniform(.88, 1.08), -.35 + i * .1, .5)
            for start, note, _ in melody[k] if melody else ():
                mix.add(at + start * beat + .02 + abs(rng.normal(0, .012)), felt(note - (12 if part == 5 and k < 4 else 0), 5.5), .42 * hush * rng.uniform(.92, 1.04), .15, .55)
            if part in (3, 5) and k % 2 == 1: mix.add(at + 2.5 * beat, band(box(chord[4] + 24, 3), None, 5000), .06 * hush, .6, .8)
            if part == 4: mix.add(at + beat, band(box((86, 90, 88, 93)[k], 3.5), None, 5000), .09 * hush, .4, .8)
            b += 1
    out = mix.finish(5.5, 3000)
    return master(np.stack([band(out[:, c], 35, 6500) for c in (0, 1)], axis=1))


def nightmare():
    """Graves longos, relógios que não concordam e o tema em cacos."""
    rng, length = np.random.default_rng(33), 150
    mix = Mix(length)
    # Um acorde a cada 10 segundos. As notas vizinhas batem entre si.
    chords = [(38, 45, 50, 53), (38, 46, 50, 51), (34, 41, 50, 53), (33, 45, 49, 52), (31, 43, 50, 58), (32, 44, 50, 53), (38, 45, 51, 53), (33, 40, 49, 58)]
    for k in range(15):
        chord, at = chords[k % 8], k * 10
        mix.add(at, pad(chord[1:], min(14, length - at), rng, 800), .34, -.3 if k % 2 else .3, .6)
        low = times(min(12, length - at))
        mix.add(at, osc(np.full(len(low), freq(chord[0])), ((1, 1), (2, .5), (3, .2))) * np.minimum(1, low / 2) * np.exp(-low * .22), .24, 0, .25)
        if k in (3, 6, 9, 11, 13):  # corda que escorrega entre dois lugares errados
            a = freq(chord[2] + 12)
            wave = band(bowed(rng, [(0, a), (.45, a * 1.06), (1, a * .89)], 6, 5, .012, 2200), 150, 2200)
            mix.add(at + 3, wave * np.sin(np.pi * np.linspace(0, 1, len(wave))) ** 1.5, .055, .6 * (-1) ** k, .7)
    at, slow = 8.0, 1.0
    while at < length - 14:  # o relógio principal perde o passo e para de vez em quando
        beat = silence(.4)
        clockwork(rng, 0, beat, 1, .7 if int(at) % 2 else .85)
        mix.add(at, beat, .1, .2, .5)
        slow = 1.0 if slow > 1.5 else slow * rng.uniform(1.0, 1.05)
        at += slow if rng.random() > .06 else 5.5
    for k in range(60):  # outro, bem longe
        beat = silence(.4)
        clockwork(rng, 0, beat, 1, 1.2)
        mix.add(20 + k * 1.83, band(beat, 200, 2500), .035, -.7, .85)
    for at, phrase, shift, pace in ((14, 0, 0, .9), (27, 1, 0, 1.1), (41, 4, -12, 1.0), (56, 2, 0, 1.2), (69, 6, 0, 1.0), (83, 0, -12, 1.4), (97, 4, 0, .95), (104, 5, 0, 1.1), (118, 7, 0, 1.3), (131, 0, 0, 1.7)):
        for start, note in THEME[phrase]:
            when = at + start * pace + rng.uniform(0, .12)
            mix.add(when, worn_bell(note + shift, 3), .2, -.2, .6)
            if at > 60: mix.add(when + .7, worn_bell(note + shift - 1, 2.4), .05, .6, .8)
    for at in (36, 78, 112, 140): mix.add(at, struck(freq(38), BELL, 5, soft=.01), .16, 0, .7)
    ends = np.minimum(1, np.arange(length * RATE) / (RATE * 3)) * np.minimum(1, np.arange(length * RATE)[::-1] / (RATE * 8))
    return master(mix.finish(4.5, 2600) * ends[:, None])


def boss():
    """A 132, em ré menor: cordas curtas, tambor, relógio e o tema por cima. Emenda no próprio começo."""
    rng, beat, bars = np.random.default_rng(5), 60 / 132, 64
    mix = Mix(bars * 4 * beat, circular=True)
    notes = {}

    def short(note):
        """Corda curta: arco que bate e sai."""
        if ('s', note) not in notes:
            t = times(.26)
            tone = osc(np.full(len(t), freq(note)), SAW) + osc(np.full(len(t), freq(note) * 1.006), SAW, 1)
            notes['s', note] = (band(tone, 90, 3400) + noise(rng, .26, 1500, 5000) * np.exp(-t * 60) * .5) * np.minimum(1, t / .006) * np.exp(-t * 11)
        return notes['s', note]

    def lead(note, beats):
        n = beats * beat
        hz = freq(note)
        wave = bowed(rng, [(0, hz * .97), (.06, hz), (1, hz)], n, 6, .006, 4200)
        t = times(n)[:len(wave)]
        return wave * np.minimum(1, t / .05) * np.minimum(1, (n - t) / .08)

    def drum(hz, decay): return struck(hz, ((1, 1, decay), (1.6, .5, decay * 1.6), (2.4, .25, decay * 2.4)), .6) + np.pad(noise(rng, .04, 200, 2500) * np.exp(-times(.04) * 90), (0, int(.6 * RATE) - int(.04 * RATE))) * .5

    big, small, wood = drum(55, 8), drum(98, 13), struck(520, WOOD, .15, rng)
    # Dois compassos por acorde: ré menor, si bemol, sol menor, lá; na volta, mi bemol no lugar de sol.
    chords = [(38, 62, 65, 69), (34, 58, 65, 70), (31, 58, 62, 67), (33, 57, 61, 64), (38, 62, 65, 69), (34, 58, 62, 65), (39, 58, 63, 67), (33, 57, 61, 64)]
    for bar in range(bars):
        at, (root, a, b, c) = bar * 4 * beat, chords[bar // 2 % 8]
        still = 32 <= bar < 40   # respiro: só o relógio, o grave e pedaços do tema
        full = 8 <= bar < 32 or bar >= 40
        high = 48 <= bar < 60
        pattern = (a, c, b, c, a + 12, c, b, c) if bar % 2 == 0 else (a, c, b, c, a + 12, b + 12, a + 12, c)
        if not still:
            for k, note in enumerate(pattern):
                accent = 1 if k % 4 == 0 else .72
                mix.add(at + k * beat / 2, short(note), .17 * accent, -.35, .25)
                if high: mix.add(at + (k + .5) * beat / 2, short(note + 12), .07, .5, .35)
            for k in (0, 1.5, 3) if bar % 4 != 3 else (0, 1.5, 2.5, 3, 3.5): mix.add(at + k * beat, short(root), .4, 0, .12)
        else:
            low = times(4 * beat)
            mix.add(at, osc(np.full(len(low), freq(root)), ((1, 1), (2, .5), (3, .2))) * np.exp(-low * .8) * np.minimum(1, low / .03), .3, 0, .3)
            mix.add(at, pad((a, b, c), 4 * beat * 1.3, rng, 1500), .22, .2, .6)
        if full:
            for k in (0, 2.5): mix.add(at + k * beat, big, .5, 0, .15)
            for k in (1, 3): mix.add(at + k * beat, small, .34, .1, .25)
            if bar % 8 == 7:
                for k in range(6): mix.add(at + (2.5 + k / 4) * beat, small, .2 + .05 * k, -.4 + .15 * k, .25)
        elif not still and bar >= 4:
            mix.add(at, big, .45, 0, .2)
        elif bar == 39 or still and bar % 4 == 0: mix.add(at, big, .5, 0, .4)
        for k in range(4):
            tock = silence(.3)
            clockwork(rng, 0, tock, 1, 1.0 if k % 2 else 1.25)
            mix.add(at + k * beat, tock, .16 if still else .09, .45, .3)
        if full and bar % 2: mix.add(at + 3.5 * beat, wood, .16, .5, .3)

        def sing(shift, gain, voice, pan):
            """O tema, que tem três tempos, cabe em dois compassos de quatro: cada tempo vale 8/3 arredondado."""
            if bar % 2: return
            steps = {0: 0, 1: 3, 1.5: 4, 2: 5, 2.5: 6.5}
            phrase = THEME[bar // 2 % 8]
            for k, (start, note) in enumerate(phrase):
                begin = steps[start]
                end = steps[phrase[k + 1][0]] if k + 1 < len(phrase) else 8
                mix.add(at + begin * beat, voice(note + shift, end - begin), gain, pan, .4)

        if 16 <= bar < 32: sing(0, .085, lead, .15)
        if 24 <= bar < 32: sing(-12, .07, lead, -.2)
        if still and bar >= 34: sing(12, .16, lambda note, beats: worn_bell(note, 2.4), 0)
        if 40 <= bar < 60:
            sing(0, .09, lead, .15)
            sing(12, .1, lambda note, beats: worn_bell(note, 1.6), .4)
        if 48 <= bar < 60: sing(-12, .08, lead, -.2)
    return master(mix.finish(1.7, 4500), -22.5)


def bogeyman():
    """A cantiga da caixa, em lá menor e a três tempos, tocada por quem está dentro do armário. Emenda no próprio começo."""
    rng, beat, bars = np.random.default_rng(13), 60 / 168, 80
    mix = Mix(bars * 3 * beat, circular=True)
    chords = [(33, 57, 60, 64), (29, 57, 60, 65), (28, 56, 59, 64), (33, 57, 60, 64), (26, 57, 62, 65), (28, 56, 59, 62), (28, 56, 59, 64), (33, 57, 60, 64)]

    def pluck(note, length=.3):
        t = times(length)
        tone = osc(np.full(len(t), freq(note)), SAW) + osc(np.full(len(t), freq(note) * 1.004), HOLLOW)
        return band(tone, 60, 2600) * np.minimum(1, t / .004) * np.exp(-t * 13)

    def low_string(note, beats):
        n, hz = beats * beat, freq(note)
        wave = bowed(rng, [(0, hz * .95), (.12, hz), (1, hz)], n, 5, .012, 1900)
        t = times(n)[:len(wave)]
        return wave * np.minimum(1, t / .07) * np.minimum(1, (n - t) / .1)

    toy = struck(150, ((1, 1, 15), (1.6, .5, 22), (2.3, .3, 30)), .35)
    big = struck(52, ((1, 1, 7), (1.6, .4, 12)), .7)
    hanger = struck(1150, METAL, .22, rng)
    clack = struck(640, WOOD, .12, rng)
    for bar in range(bars):
        at, (root, a, b, c), phrase = bar * 3 * beat, chords[bar % 8], LULLABY[bar % 8]
        still, full, last = 40 <= bar < 48, 8 <= bar < 40 or bar >= 48, bar >= 64
        if still:  # a corda acaba: a caixinha sozinha, arrastada, sobre a respiração dele
            for start, note, _ in phrase: mix.add(at + start * beat + .04 * (bar - 40), worn_bell(note * 1.0 - .06 * (bar - 40), 2.6), .3, .1, .65)
            if bar % 2 == 0: mix.add(at, pad((root + 12, a, b + (1 if bar == 46 else 0)), 7 * beat, rng, 900), .24, -.2, .6)
            if bar % 4 == 3:
                for f in range(6): mix.add(at + 1.4 * beat + f * .034, clack, .1 + .02 * f, -.6 + .2 * f, .5)
            continue
        mix.add(at, pluck(root, .5), .5, 0, .12)
        if full: mix.add(at, pluck(root + 12, .4), .24, .1, .15)
        for k in (1, 2):
            for i, note in enumerate((a, b, c)): mix.add(at + k * beat + i * .006, pluck(note), .12, -.4 + .15 * i, .25)
        if full:
            mix.add(at, big, .55, 0, .15)
            for k in (1, 2): mix.add(at + k * beat, toy, .26, .25, .25)
            if bar % 4 == 3:
                for k in range(4): mix.add(at + (2 + k / 4) * beat, toy, .14 + .05 * k, .25, .3)
            if bar % 2: mix.add(at + 2.5 * beat, hanger, .07, .55, .4)
        for start, note, length in phrase:
            if bar < 40: mix.add(at + start * beat, box(note + 12, 1.4), .2, .3, .4)
            if 16 <= bar < 40 or last: mix.add(at + start * beat, low_string(note - 24, length), .13, -.25, .3)
            if bar >= 48: mix.add(at + start * beat, worn_bell(note + 12, 1.3), .17, .3, .4)
            if last: mix.add(at + start * beat, low_string(note - 12, length), .07, .1, .35)
        if 24 <= bar < 40 or bar >= 56:  # colcheias inquietas
            for k in range(6): mix.add(at + k * beat / 2, pluck((a, c, b, c, a + 12, c)[k] + 12, .16), .06, .5, .35)
        if bar in (15, 39, 63): mix.add(at + beat, whoosh(rng, 2 * beat, 200, 2200, .9), .16, 0, .4)
    return master(mix.finish(1.8, 3800), -22.5)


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


def music_box(melody, chords, beat, bars, seed, sharp=0):
    """Só a caixinha: a melodia, um baixo e dois toques por compasso. Perde corda no fim. Mono, para tocar de um lugar."""
    rng, mix = np.random.default_rng(seed), np.zeros(int((bars * 3 * beat + 4) * RATE))
    for bar in range(bars):
        slow = max(0, bar - bars + 4) * .05
        at, chord = bar * 3 * beat + slow * max(0, bar - bars + 4), chords[bar % len(chords)]
        put(mix, at, worn_bell(chord[0] + 24, 2.2), .1)
        for k in (1, 2): put(mix, at + k * (beat + slow), worn_bell(chord[1 + k % 2] + 12, 1.4), .06)
        if bar >= 2:
            for start, note, *_ in melody[(bar - 2) % len(melody)]:
                put(mix, at + start * (beat + slow) + rng.uniform(0, .012), box(note + 12 + sharp, 2.4), .24)
                if bar % 16 >= 10: put(mix, at + start * (beat + slow) + .02, box(note + 24 + sharp, 1.2), .06)
        for k in range(6): put(mix, at + k * beat / 2, tick(rng, k % 2), .012)  # os dentes do cilindro
    mix = mix + .25 * room(mix, 1.2, 1, 4200, seed=seed)[:len(mix)]
    return mix * .6 / np.abs(mix).max() * np.minimum(1, np.arange(len(mix))[::-1] / (RATE * 2))


def manor():
    """O tema do Casarão: a cantiga do Quarto como era antes de alguém entrar no armário, em tom maior emprestado e sem pressa."""
    return music_box(LULLABY, [(33, 57, 60), (29, 57, 60), (24, 55, 60), (31, 55, 59), (26, 57, 62), (28, 56, 59), (28, 56, 64), (33, 57, 60)], 60 / 112, 34, 21)


def insomnia_box():
    """O disco "Insônia" em caixinha."""
    return music_box(THEME, [(38, 57, 62), (34, 53, 62), (31, 55, 58), (33, 52, 61)], BEAT, 34, 22)


# A manhã em ré maior, a quatro tempos: (tempo, nota, duração).
MORNING = [[(0, 74, 1), (1, 78, 1), (2, 81, 1.5), (3.5, 79, .5)], [(0, 78, 2), (2, 76, 1), (3, 74, 1)], [(0, 76, 1), (1, 79, 1), (2, 83, 1.5), (3.5, 81, .5)], [(0, 78, 3)],
           [(0, 81, 1), (1, 78, 1), (2, 86, 1.5), (3.5, 85, .5)], [(0, 83, 2), (2, 81, 1), (3, 79, 1)], [(0, 78, 1), (1, 76, .5), (1.5, 74, .5), (2, 73, 1), (3, 76, 1)], [(0, 74, 3)]]
DAYBREAK = [(38, 57, 62, 66), (43, 59, 62, 67), (45, 57, 61, 64), (38, 57, 62, 66), (35, 54, 59, 62), (43, 55, 59, 62), (45, 57, 61, 64), (38, 57, 62, 66)]


def waker():
    """O compasso da luta: um tique por segundo e um mecanismo que não atrasa. A segunda metade aperta. Emenda no próprio começo."""
    rng, beat, bars = np.random.default_rng(31), 60 / 120, 72
    mix = Mix(bars * 4 * beat, circular=True)
    tock, high, thump = struck(640, WOOD, .12, rng), struck(2100, METAL, .05, rng), struck(56, ((1, 1, 8), (1.6, .4, 13)), .6)

    def reed(note, beats):
        n = beats * beat
        t = times(n)
        return band(osc(np.full(len(t), freq(note)), HOLLOW), 60, 2400) * np.minimum(1, t / .02) * np.minimum(1, (n - t) / .06)

    def pluck(note, length=.3):
        t = times(length)
        return band(osc(np.full(len(t), freq(note)), SAW), 60, 2300) * np.minimum(1, t / .003) * np.exp(-t * 12)

    for bar in range(bars):
        at, (root, a, b, c), phrase = bar * 4 * beat, DAYBREAK[bar % 8], MORNING[bar % 8]
        quiet, hot = 32 <= bar < 40, bar >= 40
        for k in range(4): mix.add(at + k * beat, tock if k % 2 else high, .2 if k % 2 else .13, .3 if k % 2 else -.3, .2)
        if quiet:
            mix.add(at, pad((root + 12, a, b, c), 5 * beat, rng, 1000), .3, 0, .6)
            for start, note, _ in phrase: mix.add(at + start * beat, box(note, 2.2), .24, .1, .6)
            continue
        for k in (0, 1.5, 2, 3.5) if hot else (0, 2): mix.add(at + k * beat, pluck(root, .45), .42, 0, .12)
        mix.add(at, thump, .5, 0, .15); mix.add(at + 2 * beat, thump, .38, 0, .15)
        if bar >= 4:
            for k in range(8): mix.add(at + k * beat / 2, pluck((a, b, c, b)[k % 4] + (12 if hot else 0), .2), .1, -.45 + .12 * (k % 4), .25)
        if bar >= 8:
            for start, note, length in phrase:
                mix.add(at + start * beat, reed(note - 12, length), .11, .2, .35)
                if bar >= 16: mix.add(at + start * beat, box(note + 12, 1.2), .15, .35, .45)
                if bar >= 56: mix.add(at + start * beat, reed(note - 24, length), .1, -.25, .3)
        if bar % 8 == 7:
            for k in range(6): mix.add(at + (2.5 + k / 4) * beat, high, .08 + .02 * k, -.5 + .2 * k, .3)
    return master(mix.finish(1.6, 4200), -22.5)


def dawn_tower():
    """A Torre antes da luta: a mesma manhã, devagar, com relógios que dormem."""
    rng, beat, bars = np.random.default_rng(32), 60 / 66, 32
    length = bars * 4 * beat + 6
    mix = Mix(length)
    tock = struck(520, WOOD, .14, rng)
    for bar in range(bars):
        at, (root, a, b, c), phrase = bar * 4 * beat, DAYBREAK[bar % 8], MORNING[bar % 8]
        mix.add(at, pad((root + 12, a, b), 5.2 * beat, rng, 850), .3, -.15, .6)
        if bar % 2 == 0: mix.add(at, felt(root + 12), .2, -.1, .5)
        if bar >= 2 and bar % 16 < 14:
            for start, note, _ in phrase: mix.add(at + start * beat + rng.uniform(0, .02), felt(note - 12) if bar < 16 else box(note, 3), .24, .15, .55)
        if bar >= 16 and bar % 4 == 2: mix.add(at, breath(phrase[0][1], 3 * beat, rng), .07, .3, .6)
        if bar >= 4:
            for k in (0, 2): mix.add(at + k * beat, tock, .05, .5 if k else -.5, .5)
    return master(mix.finish(2.4, 3600), -24)


# A valsa do Pestana, em lá menor: (baixo, três vozes) por compasso e a melodia em (tempo, nota, duração).
DUNE = [(45, 60, 64, 69), (41, 60, 65, 69), (48, 60, 64, 67), (43, 59, 62, 67), (45, 60, 64, 69), (38, 57, 62, 65), (40, 56, 59, 64), (45, 57, 60, 64)]
CRADLE = [[(0, 76, 1.5), (1.5, 74, .5), (2, 72, 1)], [(0, 72, 1), (1, 77, 2)], [(0, 76, 2), (2, 79, 1)], [(0, 74, 3)], [(0, 76, 1), (1, 81, 1.5), (2.5, 79, .5)], [(0, 77, 2), (2, 74, 1)], [(0, 71, 1.5), (1.5, 72, .5), (2, 74, 1)], [(0, 69, 3)]]


def sandman():
    """Uma cantiga em três tempos que não deixa dormir: caixinha, pratos de areia e um baixo que caminha. Emenda no próprio começo."""
    rng, beat, bars = np.random.default_rng(41), 60 / 138, 72
    mix = Mix(bars * 3 * beat, circular=True)
    thump, rim = struck(58, ((1, 1, 8), (1.6, .4, 13)), .6), struck(420, WOOD, .12, rng)
    grain = [band(rng.normal(size=int(.12 * RATE)), 3500, 9000) * np.exp(-times(.12) * k) for k in (60, 34)]

    def pluck(note, length):
        t = times(length)
        return band(osc(np.full(len(t), freq(note)), SAW), 60, 1900) * np.minimum(1, t / .004) * np.exp(-t * 7)

    for bar in range(bars):
        at, (root, a, b, c), phrase = bar * 3 * beat, DUNE[bar % 8], CRADLE[bar % 8]
        quiet, hot = 32 <= bar < 40, bar >= 40
        for k in range(6): mix.add(at + k * beat / 2, grain[k % 2 == 0], .1 if k % 2 == 0 else .05, .4 if k % 2 else -.4, .2)
        if quiet:
            mix.add(at, pad((root + 12, a, b), 4 * beat, rng, 950), .32, 0, .6)
            for start, note, _ in phrase: mix.add(at + start * beat, box(note, 2), .26, .1, .6)
            continue
        mix.add(at, pluck(root, .6), .5, 0, .12); mix.add(at, thump, .5, 0, .15)
        for k in (1, 2):
            mix.add(at + k * beat, rim, .12, .25, .25)
            for note in (a, b, c): mix.add(at + k * beat, pluck(note, .25), .1, -.3, .3)
        if hot: mix.add(at + 1.5 * beat, thump, .28, 0, .15); mix.add(at + 2.5 * beat, pluck(root + 12, .3), .3, 0, .15)
        if bar >= 8:
            for start, note, length in phrase:
                mix.add(at + start * beat, box(note + 12 * (bar >= 56), 1.5), .24, .3, .45)
                if bar >= 16: mix.add(at + start * beat, breath(note - 12, max(.5, length * beat), rng), .1, -.2, .45)
        if bar >= 24 and bar % 2 == 0: mix.add(at, pad((a, b, c), 6 * beat, rng, 800), .12, 0, .5)
    return master(mix.finish(1.8, 4000), -22.5)


def sand_castle():
    """O Castelo antes da luta: a mesma cantiga, devagar, com o mar de nuvens indo e vindo."""
    rng, beat, bars = np.random.default_rng(43), 60 / 84, 40
    length = bars * 3 * beat + 6
    mix = Mix(length)
    for k in range(int(length / 7)):  # cada onda chega e se desfaz
        t = times(6)
        mix.add(k * 7 + rng.uniform(0, .8), band(rng.normal(size=len(t)), 300, 2400) * np.sin(np.pi * np.minimum(1, t / 6)) ** 2, .05, -.4 if k % 2 else .4, .5)
    for bar in range(bars):
        at, (root, a, b, c), phrase = bar * 3 * beat, DUNE[bar % 8], CRADLE[bar % 8]
        if bar % 2 == 0: mix.add(at, pad((root + 12, a, b), 7 * beat, rng, 800), .26, -.1, .6)
        mix.add(at, felt(root + 12), .16, -.2, .5)
        for k, note in ((1, b), (2, c)): mix.add(at + k * beat, felt(note), .08, .2, .5)
        if bar >= 4 and bar % 16 < 14:
            for start, note, _ in phrase: mix.add(at + start * beat + rng.uniform(0, .02), box(note, 3) if bar >= 20 else felt(note - 12), .22, .15, .6)
        if bar >= 20 and bar % 4 == 1: mix.add(at, breath(phrase[0][1] - 12, 3 * beat, rng), .07, .3, .6)
    return master(mix.finish(2.4, 3600), -24)


# Dó menor que nunca resolve: a hora que não passa. (baixo, três vozes)
LATE = [(36, 60, 63, 67), (36, 60, 63, 68), (41, 60, 65, 68), (43, 59, 62, 67), (39, 58, 63, 67), (44, 60, 63, 68), (38, 60, 65, 68), (43, 59, 65, 67)]
GRIEF = [[(0, 72, 1.5), (1.5, 75, .5), (2, 74, 1)], [(0, 72, 1), (1, 68, 2)], [(0, 77, 1.5), (1.5, 75, .5), (2, 72, 1)], [(0, 71, 3)],
         [(0, 79, 1.5), (1.5, 77, .5), (2, 75, 1)], [(0, 72, 1), (1, 75, 2)], [(0, 74, 1), (1, 77, 1), (2, 72, 1)], [(0, 71, 1.5), (1.5, 74, 1.5)]]


def watchmaker():
    """Uma valsa de oficina que tropeça: a cada oito compassos, o tique falha. Emenda no próprio começo."""
    rng, beat, bars = np.random.default_rng(41), 60 / 138, 88
    mix = Mix(bars * 3 * beat, circular=True)
    tick_high, tock, thump = struck(2300, METAL, .05, rng), struck(560, WOOD, .12, rng), struck(50, ((1, 1, 8), (1.6, .4, 13)), .6)

    def reed(note, beats):
        n = beats * beat
        t = times(n)
        return band(osc(np.full(len(t), freq(note)) * (1 + .005 * np.sin(2 * np.pi * 5 * t)), HOLLOW), 60, 2100) * np.minimum(1, t / .05) * np.minimum(1, (n - t) / .08)

    def pluck(note, length=.3):
        t = times(length)
        return band(osc(np.full(len(t), freq(note)), SAW), 60, 1900) * np.minimum(1, t / .003) * np.exp(-t * 11)

    for bar in range(bars):
        at, (root, a, b, c), phrase = bar * 3 * beat, LATE[bar % 8], GRIEF[bar % 8]
        quiet, hot, stumble = 40 <= bar < 48, bar >= 48, bar % 8 == 7
        for k in range(3):
            if not (stumble and k == 2): mix.add(at + k * beat, tock if k else tick_high, .17, -.3 + .3 * k, .2)
        if quiet:
            mix.add(at, pad((root + 12, a, b, c), 4 * beat, rng, 900), .3, 0, .6)
            for start, note, _ in phrase: mix.add(at + start * beat, box(note, 2.4), .24, .1, .6)
            continue
        mix.add(at, pluck(root, .5), .45, 0, .12); mix.add(at, thump, .5, 0, .15)
        for k in (1, 2):
            for note in (a, b, c): mix.add(at + k * beat, pluck(note, .22), .1, -.35 + .2 * k, .25)
        if hot:
            for k in range(6): mix.add(at + k * beat / 2, pluck((a, c, b)[k % 3] + 12, .16), .08, .5 - .15 * k, .3)
            mix.add(at + 1.5 * beat, thump, .3, 0, .15)
        if bar >= 8:
            for start, note, length in phrase:
                mix.add(at + start * beat, reed(note - 12, length), .13, .2, .4)
                if bar >= 24: mix.add(at + start * beat, box(note + 12, 1.4), .13, -.35, .5)
                if bar >= 64: mix.add(at + start * beat, reed(note, length), .07, -.2, .4)
    return master(mix.finish(1.9, 3800), -22.5)


def still_cathedral():
    """A Catedral não tem música: um relógio enorme que faz tique, começa o taque e para. E o ar parado."""
    rng, length = np.random.default_rng(47), 66
    mix = Mix(length)
    t = times(length)
    mix.add(0, band(rng.normal(size=len(t)), 90, 420) * (.6 + .4 * np.sin(2 * np.pi * t / 22) ** 2) * np.minimum(1, np.minimum(t, length - t) / 3), .05, 0, .5)
    clank = lambda hz, seconds: struck(hz, ((1, 1, 9), (2.3, .5, 14), (4.1, .2, 26)), seconds)
    for k in range(20):
        at = 1.5 + k * 3
        mix.add(at, clank(620, .7), .2, -.3, .7)
        if k % 4 == 3: continue  # às vezes nem começa
        half = clank(410, .7)[:int((.05 + .03 * (k % 3)) * RATE)]  # o taque é cortado no meio
        mix.add(at + 1.1, half * np.linspace(1, 0, len(half)), .17, .3, .45)
    for at, note in ((13, 48), (34, 51), (52, 47)): mix.add(at, pad((note, note + 7), 9, rng, 500), .1, 0, .7)
    return master(mix.finish(3, 3000), -27)


def the_double():
    """Um cânone de espelho em mi menor: à esquerda a frase, à direita a mesma frase de trás para diante, até as duas se encontrarem. Emenda no próprio começo."""
    rng, beat, bars = np.random.default_rng(53), 60 / 126, 72
    mix = Mix(bars * 4 * beat, circular=True)
    # Cada par de compassos: (tempo, nota, duração). Lida ao contrário, combina com ela mesma.
    lines = [[(0, 76, 1.5), (1.5, 79, .5), (2, 78, 1), (3, 76, 1), (4, 71, 2), (6, 74, 1), (7, 71, 1)],
             [(0, 72, 1.5), (1.5, 76, .5), (2, 74, 1), (3, 72, 1), (4, 69, 2), (6, 72, 1), (7, 69, 1)],
             [(0, 71, 1), (1, 74, 1), (2, 79, 1.5), (3.5, 78, .5), (4, 76, 1.5), (5.5, 74, .5), (6, 71, 2)],
             [(0, 71, 1), (1, 75, 1), (2, 78, 2), (4, 81, 1), (5, 78, 1), (6, 75, 2)]]
    chords = [(40, 55, 59, 64), (40, 55, 59, 64), (45, 57, 60, 64), (45, 57, 60, 64), (43, 55, 59, 62), (43, 55, 59, 62), (47, 54, 57, 63), (47, 54, 59, 63)]
    glass, kick, brush = ((1, 1, 3), (2.76, .4, 6), (5.4, .2, 10)), struck(48, ((1, 1, 8), (1.6, .4, 13)), .6), noise(rng, .07, 3000, 9000) * np.exp(-times(.07) * 60)

    def ring(note, length=1.6): return struck(freq(note), glass, length)

    def bowl(note, beats):
        n = beats * beat
        t = times(n)
        return band(osc(np.full(len(t), freq(note)) * (1 + .004 * np.sin(2 * np.pi * 5 * t)), ((1, 1), (2, .3), (3, .15))), 60, 2400) * np.minimum(1, t / .06) * np.minimum(1, (n - t) / .1)

    def pluck(note, length=.26):
        t = times(length)
        return band(osc(np.full(len(t), freq(note)), SAW), 60, 1500) * np.minimum(1, t / .003) * np.exp(-t * 13)

    for bar in range(bars):
        at, chord, quiet, full = bar * 4 * beat, chords[bar % 8], 32 <= bar < 40, bar >= 40
        if quiet or bar < 4: mix.add(at, pad(chord, 4.6 * beat, rng, 1000), .3, 0, .6)
        if not quiet:
            for k in range(8): mix.add(at + k * beat / 2, pluck(chord[(0, 2, 1, 3, 0, 3, 1, 2)[k]] + (0 if k % 4 else 0)), .15, (-.45, .45)[k % 2], .25)
            for k in (0, 2.5): mix.add(at + k * beat, kick, .5, 0, .12)
            if bar >= 8:
                for k in (1, 3): mix.add(at + k * beat, brush, .3, .15, .25)
        if full:
            mix.add(at, pluck(chord[0] - 12, .6), .4, 0, .1)
            for k in range(8): mix.add(at + (k + .5) * beat / 2, brush, .1, (-.5, .5)[k % 2], .2)
    for pair in range(bars // 2):
        at, line, bar = pair * 8 * beat, lines[pair % 4], pair * 2
        if bar >= 4 and not 32 <= bar < 36:
            for start, note, length in line: mix.add(at + start * beat, ring(note), .26, -.55, .45)
        if bar >= 16:
            for start, note, length in line: mix.add(at + (8 - start - length) * beat, ring(note - 12 if bar < 40 else note), .22, .55, .5)
        if bar >= 40:
            for start, note, length in line: mix.add(at + start * beat, bowl(note - 12, length), .13, -.2, .4)
        if bar >= 56:
            for start, note, length in line: mix.add(at + (8 - start - length) * beat, bowl(note, length), .09, .2, .45)
    return master(mix.finish(2, 4200), -22.5)


def mirror_house():
    """A Casa do Lago: a frase do Duplo, ainda calma. À esquerda uma caixinha a toca; à direita, um compasso depois, a água a devolve de trás para diante."""
    rng, beat, bars = np.random.default_rng(59), 60 / 66, 22
    mix = Mix((bars * 4 + 6) * beat)
    lines = [[(0, 76, 1.5), (1.5, 79, .5), (2, 78, 1), (3, 76, 1), (4, 71, 3)], [(0, 72, 1.5), (1.5, 76, .5), (2, 74, 1), (3, 72, 1), (4, 67, 3)], [(0, 71, 2), (2, 74, 1), (3, 79, 1), (4, 76, 3)], [(0, 74, 1.5), (1.5, 72, .5), (2, 71, 2), (4, 64, 4)]]
    chords = [(40, 55, 59), (43, 55, 62), (45, 57, 60), (48, 55, 64), (43, 55, 59), (45, 57, 64), (47, 54, 59), (40, 55, 64)]
    box, water = ((1, 1, 2.4), (3, .3, 5), (6.2, .1, 9)), ((1, 1, 1.6), (2, .15, 3), (2.76, .1, 5))
    for bar in range(bars): mix.add(bar * 4 * beat, pad(chords[bar % 8], 5 * beat, rng, 700), .3, 0, .7)
    for pair in range(1, bars // 2 - 1):
        at, line = pair * 8 * beat, lines[(pair - 1) % 4]
        for start, note, length in line:
            mix.add(at + start * beat + rng.uniform(0, .02), struck(freq(note), box, 2.6), .24, -.45, .5)
            mix.add(at + (8 - start - length) * beat + 4 * beat, struck(freq(note - 12), water, 3), .15, .5, .8)
    for bar in range(3, bars - 2, 2): mix.add((bar * 4 + 2.5) * beat, struck(freq(88 + (0, 3, -2)[bar % 3]), water, 2), .05, .2, .9)
    return master(mix.finish(3, 3600), -25)


def vigil(circular=True):
    """O Tecelão Desperto, a três tempos: o tema dele, e entre as voltas a frase de cada um dos que ele imita, no mesmo tom. No fim, todos juntos, e o menor vira maior."""
    rng, beat, bars = np.random.default_rng(61), 60 / 156, 96
    mix = Mix((bars * 3 + (0 if circular else 9)) * beat, circular=circular)
    chords = [(38, 62, 65, 69), (34, 58, 65, 70), (31, 58, 62, 67), (33, 57, 61, 64), (38, 62, 65, 69), (34, 58, 62, 65), (39, 58, 63, 67), (33, 57, 61, 64)]
    dawn = [(38, 62, 66, 69), (43, 59, 62, 67), (45, 57, 61, 64), (38, 62, 66, 69), (35, 59, 62, 66), (43, 59, 62, 67), (45, 57, 61, 64), (38, 62, 66, 69)]
    notes = {}

    def pluck(note, length=.3):
        if (note, length) not in notes:
            t = times(length)
            notes[note, length] = band(osc(np.full(len(t), freq(note)), SAW) + osc(np.full(len(t), freq(note) * 1.005), SAW, 1), 70, 3000) * np.minimum(1, t / .005) * np.exp(-t * 12)
        return notes[note, length]

    def string(note, beats):
        n, hz = beats * beat, freq(note)
        wave = bowed(rng, [(0, hz * .97), (.07, hz), (1, hz)], n, 6, .006, 3800)
        t = times(n)[:len(wave)]
        return wave * np.minimum(1, t / .05) * np.minimum(1, (n - t) / .08)

    def lines(phrases, shift=0): return [[(at, note + shift, (bar[k + 1][0] if k + 1 < len(bar) else 3) - at) for k, (at, note, *_) in enumerate(bar)] for bar in phrases]

    own = lines(THEME)
    # De quem é cada volta: a cantiga do armário, a manhã do Despertador, o berço da areia e o luto do Relojoeiro.
    borrowed = {16: (lines(LULLABY, 5), lambda n, b: worn_bell(n + 12, 1.4), .17), 32: (lines(MORNING, -12), lambda n, b: struck(freq(n + 12), METAL, 1.2, rng), .09),
                48: (lines(CRADLE, -7), lambda n, b: box(n + 12, 2), .2), 64: (lines(GRIEF, 2), lambda n, b: felt(n, 3), .24)}
    big, small, wood = struck(54, ((1, 1, 7), (1.6, .4, 12)), .7), struck(104, ((1, 1, 13), (1.6, .5, 20)), .4), struck(560, WOOD, .15, rng)
    for bar in range(bars):
        at, part, end = bar * 3 * beat, bar // 8 * 8, bar >= 88
        root, a, b, c = (dawn if end else chords)[bar % 8]
        guest = borrowed.get(bar // 16 * 16) if bar % 16 < 8 else None
        mix.add(at, pluck(root, .5), .5, 0, .12)
        mix.add(at, big, .5, 0, .15)
        for k in range(6): mix.add(at + k * beat / 2, pluck((a, c, b, c, a + 12, c)[k]), .13 if k % 2 == 0 else .09, -.35, .25)
        if bar >= 8 and not guest:
            for k in (1, 2): mix.add(at + k * beat, small, .3, .15, .25)
            if bar % 4 == 3:
                for k in range(4): mix.add(at + (2 + k / 4) * beat, small, .16 + .05 * k, -.3 + .2 * k, .25)
        for k in range(3): mix.add(at + k * beat, wood, .05 if guest else .09, .5, .3)
        if guest or end: mix.add(at, pad((a, b, c), 3.9 * beat, rng, 1500), .2, .2, .6)
        if guest:
            phrases, voice, gain = guest
            for start, note, length in phrases[bar % 8]: mix.add(at + start * beat, voice(note, length), gain, .3, .45)
        elif bar >= 8:
            lift = lambda n: n + (1 if end and n % 12 in (5, 10) else 0)
            for start, note, length in own[bar % 8]:
                mix.add(at + start * beat, string(lift(note), length), .1, .15, .4)
                if bar >= 40: mix.add(at + start * beat, string(lift(note) - 12, length), .08, -.2, .4)
                if bar >= 72: mix.add(at + start * beat, worn_bell(lift(note) + 12, 1.6), .12, .4, .45)
        if 80 <= bar < 88:  # todos de uma vez
            for phrases, voice, gain in borrowed.values():
                for start, note, length in phrases[bar % 8][:1]: mix.add(at + start * beat, voice(note, length), gain * .5, rng.uniform(-.6, .6), .5)
    if not circular: mix.add(bars * 3 * beat, felt(50, 5), .4, 0, .5); mix.add(bars * 3 * beat, felt(66, 5), .25, .1, .5)
    return master(mix.finish(1.8, 4200), -22.5)


def vigil_disc():
    """A mesma, num canto só: o disco toca de um lugar. Começa e acaba."""
    mix = vigil(circular=False).mean(axis=1)
    return mix * .66 / np.abs(mix).max()


TRACKS = {'vigil': ('music/awakened_weaver', vigil), 'vigil_disc': ('records/vigil', vigil_disc), 'mirror_house': ('music/mirror_house', mirror_house), 'the_double': ('music/the_double', the_double), 'still_cathedral': ('music/still_cathedral', still_cathedral), 'watchmaker': ('music/watchmaker', watchmaker), 'sand_castle': ('music/sand_castle', sand_castle), 'sandman': ('music/sandman', sandman), 'waker': ('music/waker', waker), 'dawn_tower': ('music/dawn_tower', dawn_tower), 'manor': ('records/manor', manor), 'insomnia_box': ('records/insomnia_box', insomnia_box), 'dream': ('music/dream', dream), 'nightmare': ('music/nightmare', nightmare), 'boss': ('music/boss', boss), 'bogeyman': ('music/bogeyman', bogeyman), 'insomnia': ('records/insomnia', insomnia)}

if __name__ == '__main__':
    for name in sys.argv[1:] or TRACKS:
        path, compose = TRACKS[name]
        write(SOUNDS + path + '.ogg', compose())
        print(path)
