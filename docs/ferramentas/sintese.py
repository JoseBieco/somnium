"""Peças de síntese usadas por sons.py e musica.py. Tudo é calculado aqui: nenhum som gravado entra no mod."""
import os
import subprocess

import numpy as np
from scipy.signal import butter, fftconvolve, sosfiltfilt

RATE = 44100
SOUNDS = 'common/src/main/resources/assets/somnium_insomnia_plane/sounds/'


def db(value): return 20 * np.log10(max(float(value), 1e-9))


def times(seconds): return np.arange(int(seconds * RATE)) / RATE


def freq(note): return 440 * 2 ** ((note - 69) / 12)


def silence(seconds): return np.zeros(int(seconds * RATE))


def put(track, at, sound, gain=1.0, circular=False):
    """Soma ``sound`` em ``at`` segundos. Num ciclo, o que passa do fim volta ao começo."""
    i = int(at * RATE)
    if circular:
        np.add.at(track, (np.arange(len(sound)) + i) % len(track), sound * gain)
    elif i < len(track):
        sound = sound[:len(track) - i]
        track[i:i + len(sound)] += sound * gain


def fade(sound, start=.004, end=.02):
    sound = sound.copy()
    a, b = int(start * RATE), int(end * RATE)
    if a: sound[:a] *= np.linspace(0, 1, a)
    if b: sound[-b:] *= np.linspace(1, 0, b)
    return sound


def band(sound, low, high, order=2):
    """Passa-faixa sem atraso. ``low`` ou ``high`` nulo vira passa-baixa ou passa-alta."""
    if low and high: sos = butter(order, [low, high], 'band', fs=RATE, output='sos')
    elif high: sos = butter(order, high, 'low', fs=RATE, output='sos')
    else: sos = butter(order, low, 'high', fs=RATE, output='sos')
    return sosfiltfilt(sos, sound)


def glide(points, seconds):
    """Frequência que passa por ``points`` [(instante de 0 a 1, Hz)], em escala musical."""
    x, y = zip(*points)
    t = np.linspace(0, 1, int(seconds * RATE))
    return np.exp(np.interp(t, x, np.log(y)))


def osc(hz, harmonics=((1, 1.0),), phase=0.0):
    """Soma de harmônicos sobre uma frequência que pode variar. Corta o que passaria de 16 kHz."""
    turn = 2 * np.pi * np.cumsum(hz) / RATE + phase
    top = float(np.max(hz))
    return sum(a * np.sin(turn * k) for k, a in harmonics if top * k < 16000)


SAW = tuple((k, 1 / k) for k in range(1, 24))
HOLLOW = tuple((k, 1 / k ** 1.5) for k in range(1, 12, 2))


def struck(hz, partials, seconds, rng=None, soft=.0015):
    """Corpo batido: cada parcial é (razão, volume, decaimento por segundo)."""
    t = times(seconds)
    out = sum(a * np.sin(2 * np.pi * hz * k * t + (rng.uniform(0, 6.28) if rng else 0)) * np.exp(-t * d) for k, a, d in partials if hz * k < 17000)
    return out * np.minimum(1, t / soft)


BELL = ((.5, .25, 1.2), (1, 1, 1.8), (1.19, .35, 2.6), (2, .5, 3), (2.74, .3, 4.5), (4.1, .16, 8), (5.4, .1, 12))
BOX = ((1, 1, 2.4), (2.01, .12, 4), (3.93, .2, 7), (6.6, .08, 14))
STONE = ((1, 1, 26), (1.47, .7, 34), (2.09, .6, 45), (2.93, .45, 60), (4.3, .3, 85), (6.1, .2, 110))
WOOD = ((1, 1, 18), (2.57, .5, 30), (4.95, .25, 50), (7.8, .1, 80))
METAL = ((1, 1, 5), (1.51, .6, 6), (2.32, .5, 8), (3.17, .4, 10), (4.62, .3, 13), (6.85, .2, 18))


def noise(rng, seconds, low, high): return band(rng.normal(size=int(seconds * RATE)), low, high)


def loop_noise(rng, seconds, low, high, tilt=1.0):
    """Ruído de faixa que emenda no próprio começo, porque nasce de um espectro."""
    n = int(seconds * RATE)
    f = np.fft.rfftfreq(n, 1 / RATE)
    shape = np.where(f > 0, 1 / np.maximum(f, 1) ** (tilt / 2), 0) / (1 + (low / np.maximum(f, 1)) ** 6) / (1 + (f / high) ** 6)
    out = np.fft.irfft(shape * np.exp(1j * rng.uniform(0, 2 * np.pi, len(f))), n)
    return out / np.std(out)


def swing(seconds, cycles, low, high, phase=0.0):
    """Vaivém com número inteiro de voltas, para os ciclos emendarem."""
    return low + (high - low) * (.5 + .5 * np.sin(2 * np.pi * cycles * np.arange(int(seconds * RATE)) / int(seconds * RATE) + phase))


def room(sound, seconds=1.6, mix=.3, dark=4500, seed=1, circular=False):
    """Sala: eco difuso que perde agudos."""
    rng = np.random.default_rng(seed)
    t = times(seconds)
    tail = band(rng.normal(size=len(t)), 160, dark) * np.exp(-t * 6.9 / seconds) * np.minimum(1, t / .012)
    tail /= np.sqrt(np.sum(tail ** 2))
    if circular:
        wet = np.fft.irfft(np.fft.rfft(sound) * np.fft.rfft(tail, len(sound)), len(sound))
        return sound * (1 - mix) + wet * mix
    wet = fftconvolve(sound, tail)
    out = wet * mix
    out[:len(sound)] += sound * (1 - mix)
    return out


def loudness(sound, window=.3):
    """RMS do trecho mais forte: a média do arquivo inteiro puniria sons com cauda."""
    mono = sound if sound.ndim == 1 else sound.mean(axis=1)
    n = min(len(mono), int(window * RATE))
    total = np.concatenate(([0], np.cumsum(mono ** 2)))
    return db(np.sqrt(np.max(total[n:] - total[:-n]) / n))


def level(sound, target, ceiling=-4.2, window=.3):
    """Leva ao volume ``target`` (dBFS) e amacia os picos que passariam do teto."""
    top = 10 ** (ceiling / 20)
    for _ in range(6):
        sound = sound * 10 ** ((target - loudness(sound, window)) / 20)
        peak = np.abs(sound).max()
        if peak <= top: break
        sound = np.tanh(sound / top * 1.1) * top / 1.1 if peak > top * 1.05 else sound * top / peak
    return sound * min(1, top / np.abs(sound).max())


def write(path, sound, quality=4):
    """OGG sem metadados. Uma coluna é mono; duas, estéreo."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    channels = 1 if sound.ndim == 1 else sound.shape[1]
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(RATE), '-ac', str(channels), '-i', '-', '-c:a', 'libvorbis', '-q:a', str(quality),
                    '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', path], input=sound.astype('<f4').tobytes(), check=True)


def read(path):
    channels = int(subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'stream=channels', '-of', 'csv=p=0', path], capture_output=True, text=True, check=True).stdout.strip().strip(','))
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    sound = np.frombuffer(raw, '<f4').astype(float)
    return sound if channels == 1 else sound.reshape(-1, channels)
