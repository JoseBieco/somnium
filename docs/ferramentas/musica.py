"""Faixa original do Disco "Insônia": caixinha de música em ré menor, com um relógio que atrasa.
Rodar da raiz do projeto: python docs/ferramentas/musica.py (precisa de numpy e ffmpeg)."""
import os
import subprocess
import tempfile
import wave

import numpy as np

RATE, SECONDS, BEAT = 44100, 90, 60 / 88
OUT = 'common/src/main/resources/assets/somnium/sounds/records/insomnia.ogg'
mix = np.zeros(RATE * SECONDS)
rng = np.random.default_rng(7)


def add(at, sound, gain):
    i = int(at * RATE)
    sound = sound[:max(0, len(mix) - i)]
    mix[i:i + len(sound)] += sound * gain


def freq(note): return 440 * 2 ** ((note - 69) / 12)


def bell(note, length=2.4):
    t = np.arange(int(length * RATE)) / RATE
    f = freq(note) * (1 + 0.0015 * np.sin(2 * np.pi * 0.7 * t))  # corda gasta
    phase = 2 * np.pi * np.cumsum(f) / RATE
    return sum(a * np.sin(phase * k) * np.exp(-t * d) for k, a, d in ((1, 1, 2.2), (2.76, .35, 5), (5.4, .15, 10))) * np.minimum(1, t * 400)


def pad(notes, length):
    t = np.arange(int(length * RATE)) / RATE
    env = np.sin(np.pi * np.minimum(1, t / length)) ** .7
    return env * sum(np.sin(2 * np.pi * freq(n) * d * t + p) for n in notes for d, p in ((1, 0), (1.004, 1), (.5, 2))) / len(notes)


def tick(low):
    t = np.arange(int(.05 * RATE)) / RATE
    return (rng.normal(size=len(t)) * .5 + np.sin(2 * np.pi * (700 if low else 1100) * t)) * np.exp(-t * 110)


# Compassos de três tempos: ré menor, si bemol, sol menor, lá maior.
CHORDS = [(50, 57, 62, 65), (46, 53, 62, 65), (43, 55, 58, 62), (45, 52, 61, 64)]
THEME = [[(0, 74), (1, 77), (2, 76)], [(0, 74), (2, 69)], [(0, 70), (1, 74), (2, 72), (2.5, 70)], [(0, 69), (1.5, 73)],
         [(0, 81), (1, 77), (2, 79)], [(0, 77), (2, 74)], [(0, 75), (1, 74), (2, 70)], [(0, 73), (1, 76), (2, 69)]]
bar, bars = 3 * BEAT, int(SECONDS / (3 * BEAT)) - 1
for b in range(bars):
    at, chord = b * bar, CHORDS[b % 4]
    fade = min(1, (bars - b) / 5)
    add(at, pad(chord[:3], bar * 1.3), .16 * fade * min(1, (b + 1) / 4))
    if b >= 2:
        for k, n in enumerate((chord[1], chord[2], chord[3])): add(at + k * BEAT, bell(n + 12, 1.6), .09 * fade)
    if b >= 4 and b % 16 < 13:
        # Na segunda metade, um eco uma quinta abaixo que chega atrasado.
        for beat, n in THEME[(b - 4) % 8]:
            add(at + beat * BEAT, bell(n), .24 * fade)
            if b > bars // 2: add(at + beat * BEAT + .31, bell(n - 7), .08 * fade)
    for k in range(3): add(at + k * BEAT + (.03 if b % 8 == 7 else 0) * k, tick(k % 2), .1 * fade)

echo = np.zeros_like(mix)
for delay, gain in ((.19, .3), (.37, .2), (.61, .13)): echo[int(delay * RATE):] += mix[:-int(delay * RATE)] * gain
mix = np.tanh((mix + echo) * 1.4)
mix *= .7 / np.abs(mix).max() * np.minimum(1, np.arange(len(mix))[::-1] / (RATE * 4))
os.makedirs(os.path.dirname(OUT), exist_ok=True)
with tempfile.TemporaryDirectory() as folder:
    path = os.path.join(folder, 'insonia.wav')
    with wave.open(path, 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes((mix * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', path, '-c:a', 'libvorbis', '-q:a', '4', '-map_metadata', '-1', OUT], check=True)
print(OUT, os.path.getsize(OUT) // 1024, 'KB, pico', round(float(np.abs(mix).max()), 2))
