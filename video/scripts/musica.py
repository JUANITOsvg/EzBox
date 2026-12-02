"""Música de fondo original para el video (sin licencias de terceros): síntesis aditiva con numpy.

Tranquila y "de depósito tecnológico": colchón suave, arpegio tipo piano eléctrico, bajo grave y un clic
muy bajo que marca el pulso como un escáner. 72 BPM, progresión Dmaj9 · Bm9 · Gmaj7 · A6sus.
Uso: python3 scripts/musica.py <segundos> <salida.wav>
La mezcla con las voces (y la atenuación cuando alguien habla) la hace scripts/voces.py.
"""
import sys, wave
import numpy as np

SR = 44100
BPM = 72
PULSO = 60 / BPM
COMPAS = 4 * PULSO
dur = float(sys.argv[1])
salida = sys.argv[2]
rng = np.random.default_rng(7)
n = int((dur + 4) * SR)
L = np.zeros(n, np.float32)
R = np.zeros(n, np.float32)

def hz(m):
    return 440 * 2 ** ((m - 69) / 12)

def sumar(sig, t0, pan=0.0):
    i = int(t0 * SR)
    if i >= n:
        return
    sig = sig[: n - i]
    L[i:i + len(sig)] += sig * np.sqrt(0.5 * (1 - pan))
    R[i:i + len(sig)] += sig * np.sqrt(0.5 * (1 + pan))

def envolvente(largo, ataque, caida):
    t = np.arange(int(largo * SR)) / SR
    e = np.minimum(1, t / ataque) * np.minimum(1, (largo - t) / caida)
    return np.clip(e, 0, 1)

def colchon(notas, largo):
    """Pad: senos levemente desafinados con trémolo lento, ataque y caída largos."""
    t = np.arange(int(largo * SR)) / SR
    s = np.zeros_like(t)
    for m in notas:
        for d, a in ((-0.12, 1.0), (0.12, 1.0), (12, 0.18)):
            f = hz(m + (d if abs(d) < 1 else d))
            s += a * np.sin(2 * np.pi * f * t + rng.uniform(0, 6.28))
    s *= 1 + 0.08 * np.sin(2 * np.pi * 0.2 * t)
    return (s * envolvente(largo, 1.6, 1.8) / (len(notas) * 2.2)).astype(np.float32)

def piano(m, largo=1.6):
    """Piano eléctrico: fundamental y armónicos que decaen rápido."""
    t = np.arange(int(largo * SR)) / SR
    f = hz(m)
    s = (np.sin(2 * np.pi * f * t) * np.exp(-t * 2.2)
         + 0.35 * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 4.5)
         + 0.12 * np.sin(2 * np.pi * 3.01 * f * t) * np.exp(-t * 7))
    s *= np.minimum(1, t / 0.004)
    return s.astype(np.float32)

def bajo(m, largo):
    t = np.arange(int(largo * SR)) / SR
    s = np.sin(2 * np.pi * hz(m) * t) + 0.2 * np.sin(2 * np.pi * 2 * hz(m) * t)
    return (s * envolvente(largo, 0.05, 0.6)).astype(np.float32)

def clic():
    t = np.arange(int(0.03 * SR)) / SR
    ruido = rng.standard_normal(len(t))
    ruido = np.diff(ruido, prepend=0)  # ruido agudo
    return (ruido * np.exp(-t * 180)).astype(np.float32)

# (bajo, notas del colchón, arpegio)
ACORDES = [
    (38, [50, 54, 57, 61, 64], [62, 66, 69, 73, 76, 73, 69, 66]),  # Dmaj9
    (35, [50, 54, 57, 61], [59, 62, 66, 69, 73, 69, 66, 62]),      # Bm9
    (31, [50, 54, 55, 59], [59, 62, 66, 67, 71, 67, 66, 62]),      # Gmaj7
    (33, [50, 52, 54, 57], [57, 62, 64, 66, 69, 66, 64, 62]),      # A6sus
]

t, k = 0.0, 0
while t < dur + 2:
    b, pad, arp = ACORDES[k % 4]
    sumar(colchon(pad, COMPAS + 1.8) * 0.5, t)
    sumar(bajo(b, COMPAS * 0.95) * 0.22, t)
    # el arpegio suena desde el primer compás; cada cuatro frases baja a la mitad, para no cansar
    suave = 0.5 if (k // 4) % 4 == 3 else 1.0
    if True:
        for i, m in enumerate(arp):
            vel = 0.13 * suave * (1 if i % 2 == 0 else 0.75) * rng.uniform(0.85, 1.0)
            sumar(piano(m) * vel, t + i * PULSO / 2 + rng.uniform(0, 0.012), pan=0.35 * np.sin(i * 0.9))
    if k >= 1:
        for i in range(4):
            sumar(clic() * (0.05 if i % 2 else 0.035), t + i * PULSO + PULSO / 2, pan=0.4)
    t += COMPAS
    k += 1

# eco simple (dos reflexiones) para dar aire, entrada y salida suaves
for d, g in ((0.33, 0.25), (0.71, 0.14)):
    s = int(d * SR)
    L[s:] += R[:-s] * g
    R[s:] += L[:-s] * g
m = int(dur * SR)
L, R = L[:m], R[:m]
fade = np.ones(m, np.float32)
fade[: SR // 2] = np.linspace(0, 1, SR // 2)
fade[-4 * SR:] = np.linspace(1, 0, 4 * SR)
L *= fade
R *= fade
pico = max(np.abs(L).max(), np.abs(R).max())
est = (np.stack([L, R], 1) / pico * 0.8 * 32767).astype('<i2')
w = wave.open(salida, 'wb')
w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
w.writeframes(est.tobytes())
w.close()
print(salida, f'{dur:.1f} s')
