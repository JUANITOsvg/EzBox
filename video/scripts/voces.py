"""Pone las voces grabadas sobre el video y las mezcla con la música. El video sigue a la voz, no al revés.

1. Limpia cada grabación: pasa altos, reducción de ruido espectral, presencia y compresión suave, -16 LUFS.
2. Alinea la transcripción de whisper.cpp (una palabra por segmento) con el guion (src/datos/guion.json) para
   saber en qué segundo de la grabación arranca cada frase.
3. La voz se usa entera, tal como se grabó (también lo dicho fuera del guion). Lo único que se edita son los
   silencios demasiado largos, que se acortan cortando en el medio del silencio. Cada escena es un tramo
   continuo de la grabación y nunca se repite audio.
4. Cada escena se acelera o se frena (mapa de tiempo en src/datos/ajustes.json, que aplica Main.tsx) para que
   lo que aparece en pantalla caiga cuando se lo nombra.
5. Genera la música a la duración final, la baja mientras alguien habla y escribe out/mezcla.wav,
   out/tiempos.json y out/guion_voces.srt con los tiempos reales.

Uso: python3 scripts/voces.py <carpeta con Maite.json, Tomas.json, Juan.json de whisper>
"""
import difflib, json, os, re, subprocess, sys, unicodedata, wave
import numpy as np

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FF = f'{RAIZ}/node_modules/@remotion/compositor-linux-x64-gnu/ffmpeg'
SR = 48000
FPS = 30
TRANS = sys.argv[1]
GRAB = {'Maite': 'Parte Maite.mp4', 'Tomás': 'Parte Tomas.mp3', 'Juan': 'Parte Juan.mp3'}
WHISPER = {'Maite': 'Maite', 'Tomás': 'Tomas', 'Juan': 'Juan'}
VOZ_LUFS = -16.0     # voces: nivel estándar de video
MUSICA_LUFS = -30.0  # música en los silencios: 14 dB debajo de la voz
DUCK_DB = -9.0       # y 9 dB más abajo mientras alguien habla
PAUSA_MAX = 2.5      # silencio más largo dentro de una escena (los de más se acortan a esto)
ANTES, DESPUES = 1.2, 1.5    # respiro de cada escena antes de la primera palabra y después de la última
VEL_MAX, VEL_MIN = 2.5, 0.4  # cuánto se puede acelerar o frenar la imagen para seguir a la voz
MINIMO_TOTAL = 575.0         # el video tiene que durar más de 9:30

G = json.load(open(f'{RAIZ}/src/datos/guion.json'))
ESC = []  # (id del guion, id de Main, segundos) en orden
for linea in open(f'{RAIZ}/src/escenas/index.ts'):
    m = re.search(r"id: '(E\d+)-[^']+', segundos: (\d+)", linea)
    if m:
        ESC.append((m.group(1), re.search(r"id: '([^']+)'", linea).group(1), int(m.group(2))))


# ---------- audio ----------
def leer(path):
    tmp = f'{TRANS}/_tmp.wav'
    subprocess.run([FF, '-hide_banner', '-loglevel', 'error', '-y', '-i', path, '-ac', '1', '-ar', str(SR), '-c:a', 'pcm_s16le', tmp], check=True)
    w = wave.open(tmp)
    x = np.frombuffer(w.readframes(w.getnframes()), '<i2').astype(np.float32) / 32768
    w.close()
    return x


def leer_estereo(path):
    w = wave.open(path)
    x = np.frombuffer(w.readframes(w.getnframes()), '<i2').astype(np.float32).reshape(-1, w.getnchannels()) / 32768
    sr = w.getframerate()
    w.close()
    if sr != SR:
        t = np.arange(int(len(x) * SR / sr)) * sr / SR
        x = np.stack([np.interp(t, np.arange(len(x)), x[:, c]) for c in range(x.shape[1])], 1).astype(np.float32)
    return x


def escribir(path, x):
    x = x.reshape(len(x), -1)
    w = wave.open(path, 'wb')
    w.setnchannels(x.shape[1]); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())
    w.close()


def lufs(x):
    """Sonoridad aproximada (bloques de 400 ms con compuertas absoluta y relativa)."""
    if x.ndim == 2:
        x = x.mean(1)
    b = int(0.4 * SR)
    e = np.array([np.mean(x[i:i + b] ** 2) for i in range(0, len(x) - b, b // 4)]) + 1e-12
    e = e[-0.691 + 10 * np.log10(e) > -70]
    rel = -0.691 + 10 * np.log10(e.mean()) - 10
    e = e[(-0.691 + 10 * np.log10(e)) > rel]
    return -0.691 + 10 * np.log10(e.mean())


def ecualizar(x, puntos):
    """EQ de fase cero sobre todo el archivo: puntos (Hz, dB) interpolados en escala logarítmica."""
    X = np.fft.rfft(x)
    f = np.maximum(np.fft.rfftfreq(len(x), 1 / SR), 1)
    hz, db = zip(*puntos)
    X *= 10 ** (np.interp(np.log10(f), np.log10(hz), db) / 20)
    return np.fft.irfft(X, len(x)).astype(np.float32)


def reducir_ruido(x):
    """Reducción de ruido espectral: estima el ruido de fondo en los cuadros más silenciosos y lo resta con una
    ganancia suavizada en tiempo y frecuencia (sin el 'gorgoteo' de la resta cruda), con piso de -24 dB."""
    n, h = 1024, 256
    w = np.sqrt(np.hanning(n + 1)[:n]).astype(np.float32)
    pad = np.concatenate([np.zeros(n, np.float32), x, np.zeros(n, np.float32)])
    S = np.fft.rfft(np.lib.stride_tricks.sliding_window_view(pad, n)[::h] * w, axis=1).astype(np.complex64)
    P = np.abs(S) ** 2
    energia = P.sum(1)
    ruido = P[energia <= np.percentile(energia, 12)].mean(0) + 1e-12
    g = np.sqrt(np.clip(1 - 2.2 * ruido / (P + 1e-12), 0, 1)).astype(np.float32)
    k = np.ones(5, np.float32) / 5
    g = np.apply_along_axis(lambda r: np.convolve(r, k, 'same'), 1, g)  # suaviza entre bandas vecinas
    for i in range(1, len(g)):                                       # abre rápido, cierra despacio
        g[i] = np.maximum(g[i], g[i - 1] * 0.55)
    S *= np.maximum(g, 10 ** (-24 / 20))
    cuadros = np.fft.irfft(S, n, axis=1).astype(np.float32) * w
    y = np.zeros(h * (len(cuadros) - 1) + n, np.float32)
    norma = np.zeros_like(y)
    for i, c in enumerate(cuadros):
        y[i * h:i * h + n] += c
        norma[i * h:i * h + n] += w * w
    return (y / np.maximum(norma, 1e-6))[n:n + len(x)]


def comprimir(x, umbral_db=-26, ratio=2.5):
    """Compresor suave por envolvente (5 ms de ataque, ~120 ms de relajación)."""
    h = SR // 200
    r = np.sqrt(np.array([np.mean(x[i:i + h] ** 2) for i in range(0, len(x), h)]) + 1e-12)
    red = np.minimum(0, (umbral_db - 20 * np.log10(r)) * (1 - 1 / ratio))
    g, nivel = np.zeros_like(red), 0.0
    for i, v in enumerate(red):
        nivel = v if v < nivel else nivel + (v - nivel) * 0.04
        g[i] = nivel
    return x * (10 ** (np.interp(np.arange(len(x)) / h, np.arange(len(g)), g) / 20)).astype(np.float32)


def limpiar(x):
    x = ecualizar(x, [(20, -40), (60, -18), (90, 0), (250, -1.5), (3500, 2), (6000, 3), (10000, 1.5), (16000, -3), (24000, -12)])
    x = reducir_ruido(x)
    x = comprimir(x)
    return x * 10 ** ((VOZ_LUFS - lufs(x)) / 20)


def niveles(x):
    h = SR // 100
    return 20 * np.log10(np.sqrt(np.array([np.mean(x[i:i + h] ** 2) for i in range(0, len(x), h)]) + 1e-12))


def umbral(nv):
    """Nivel que separa voz de fondo: 15 dB sobre el piso, y no menos de 13 dB debajo de la voz normal
    (así un ruido de fondo sostenido, como el de una habitación con gente, no cuenta como voz)."""
    return max(np.percentile(nv, 10) + 15, np.percentile(nv, 75) - 13)


def expansor(x):
    """Entre palabras baja el fondo 12 dB: abre 30 ms antes de la voz y cierra en 150 ms, sin cortes bruscos."""
    nv = niveles(x)
    act = nv > umbral(nv) - 3
    act = np.convolve(act, np.ones(4), 'full')[3:3 + len(act)] > 0  # se adelanta 30 ms
    g, nivel, abajo = np.ones(len(act)), 1.0, 10 ** (-12 / 20)
    for i, a in enumerate(act):
        nivel = 1.0 if a else max(abajo, nivel - (1 - abajo) / 15)
        g[i] = nivel
    return x * np.interp(np.arange(len(x)) / SR * 100, np.arange(len(g)) + 0.5, g).astype(np.float32)


def islas(x):
    """Tramos con voz (segundos), separados por silencios de más de 0,15 s."""
    nv = niveles(x)
    act = nv > umbral(nv)
    tramos, i = [], 0
    while i < len(act):
        if act[i]:
            j = i
            while j < len(act) and act[j]:
                j += 1
            tramos.append([i / 100, j / 100])
            i = j
        else:
            i += 1
    unidos = []
    for a, b in tramos:
        if unidos and a - unidos[-1][1] < 0.15:
            unidos[-1][1] = b
        else:
            unidos.append([a, b])
    # un tramo que nunca llega al nivel de la voz es ruido de fondo (alguien hablando lejos, un golpe)
    voz = np.percentile(nv, 75)
    return [[a, b] for a, b in unidos if nv[int(a * 100):int(b * 100) + 1].max() > voz - 7]


# ---------- alineación con el guion ----------
def norm(w):
    w = unicodedata.normalize('NFD', w.lower())
    w = ''.join(c for c in w if unicodedata.category(c) != 'Mn')
    return re.sub(r'[^a-z0-9]', '', w)


def frases_grabadas(quien):
    seg = json.load(open(f'{TRANS}/{WHISPER[quien]}.json'))['transcription']
    rec = [{'n': norm(s['text']), 'a': s['offsets']['from'] / 1000, 'b': s['offsets']['to'] / 1000} for s in seg if norm(s['text'])]
    for r in rec:  # whisper estira hacia atrás la primera palabra después de un silencio
        if r['b'] - r['a'] > 0.8:
            r['a'] = r['b'] - 0.5
    frases = [f for f in G if f['quien'] == quien]
    guion = [(fi, p) for fi, f in enumerate(frases) for p in f['palabras'] if norm(p['w'])]
    sm = difflib.SequenceMatcher(None, [norm(p['w']) for _, p in guion], [r['n'] for r in rec], autojunk=False)
    mapa = {}
    for a, b, k in sm.get_matching_blocks():
        for j in range(k):
            mapa[a + j] = b + j
    out = []
    for fi, f in enumerate(frases):
        idx = [i for i, (x_, _) in enumerate(guion) if x_ == fi]
        m = [(guion[i][1], rec[mapa[i]]) for i in idx if i in mapa]
        if not m:  # frase del guion que no se dijo: solo queda fuera de los subtítulos
            print(f'  {quien} no dijo: «{" ".join(p["w"] for p in f["palabras"])}»')
            continue
        p0, r0 = m[0]
        ini = r0['a'] if p0 is f['palabras'][0] else r0['a'] - (p0['a'] - f['a']) * 1.1
        out.append({**f, 'ra': ini, 'fin': m[-1][1]['b'], 'cubiertas': len(m)})
    return out


def ajustar_inicio(t, tramos):
    """Lleva un arranque estimado al comienzo real de la voz: el tramo que lo contiene o el siguiente."""
    for a, b in tramos:
        if a - 0.25 <= t < b:
            return a if t - a < 0.6 else t
        if a > t:
            return a
    return t


# ---------- 1 y 2. voces limpias y frases ----------
voces, frases, tramos = {}, {}, {}
for quien, arch in GRAB.items():
    cache = f'{TRANS}/_limpia_{WHISPER[quien]}.wav'
    if os.path.exists(cache) and os.path.getmtime(cache) > os.path.getmtime(__file__):
        x = leer(cache)
    else:
        x = limpiar(leer(f'{RAIZ}/audios/{arch}'))
        escribir(cache, x)
    tramos[quien] = islas(x)
    voces[quien] = expansor(x)
    fs = frases_grabadas(quien)
    for f in fs:
        f['ra'] = ajustar_inicio(f['ra'], tramos[quien])
    frases[quien] = fs
    cob = sum(f['cubiertas'] for f in fs) / sum(len(f['palabras']) for f in G if f['quien'] == quien)
    print(f'{quien}: {len(x) / SR:.1f} s, {cob:.0%} del guion reconocido, {len(tramos[quien])} tramos con voz')

# ---------- 3. cada escena: un tramo continuo de su grabación, cortado en silencios ----------
# El límite entre dos escenas cae en el silencio más largo entre la última palabra de una y la primera de la
# otra. Todo lo que se dijo entre esos límites se usa; nada se comparte entre escenas.
piezas = {}  # escena -> tramos con voz [(desde, hasta)] de la grabación, en orden
limites = {}  # escena -> (desde, hasta) de la grabación que le corresponde
for quien in GRAB:
    fs, tr = frases[quien], tramos[quien]
    escenas = []
    for f in fs:
        if not escenas or escenas[-1][0] != f['escena']:
            escenas.append((f['escena'], []))
        escenas[-1][1].append(f)
    cortes = [0.0]
    for (e1, f1), (e2, f2) in zip(escenas, escenas[1:]):
        desde, hasta = f1[-1]['fin'] - 0.3, f2[0]['ra'] + 0.05
        huecos = [(b2[0] - b1[1], (b1[1] + b2[0]) / 2) for b1, b2 in zip(tr, tr[1:]) if b1[1] >= desde and b2[0] <= hasta]
        cortes.append(max(huecos)[1] if huecos else f2[0]['ra'] - 0.05)
    cortes.append(len(voces[quien]) / SR)
    for (eid, fs_e), a, b in zip(escenas, cortes, cortes[1:]):
        ts = [[max(x0, a), min(x1, b)] for x0, x1 in tr if x1 > a and x0 < b]
        # solo se descartan chasquidos aislados (menos de 0,1 s, a más de 1 s de cualquier voz)
        limpio = []
        for i, t in enumerate(ts):
            antes = t[0] - ts[i - 1][1] if i else 99
            despues = ts[i + 1][0] - t[1] if i + 1 < len(ts) else 99
            if t[1] - t[0] < 0.1 and min(antes, despues) > 1.0:
                continue
            limpio.append(t)
        piezas[eid] = limpio
        limites[eid] = (a, b)


# ---------- 4. voz de cada escena y mapa de tiempo de la imagen ----------
def armar(eid, k):
    """Pega los tramos de la escena. Los silencios de más de PAUSA_MAX se acortan a PAUSA_MAX; las pausas
    entre frases (de 0,35 s o más) se alargan en proporción k, sin pasar de PAUSA_MAX. Cada corte cae en el
    medio del silencio, así nunca se corta ni se repite voz."""
    ts = piezas[eid]
    recortes = []
    for i, (a, b) in enumerate(ts):
        if i == 0:
            recortes.append([max(limites[eid][0], a - 0.12), b, 0.0])
            continue
        hueco = a - ts[i - 1][1]
        nuevo = min(hueco, PAUSA_MAX) if hueco < 0.35 else min(max(hueco, min(hueco * (1 + k), PAUSA_MAX)), PAUSA_MAX)
        if hueco <= PAUSA_MAX and nuevo - hueco < 0.02:
            recortes[-1][1] = b  # pausa que queda igual: sin cortar
            continue
        medio = min(hueco, nuevo) / 2
        recortes[-1][1] = ts[i - 1][1] + medio
        en = recortes[-1][2] + recortes[-1][1] - recortes[-1][0] + (nuevo - 2 * medio)
        recortes.append([a - medio, b, en])
    recortes[-1][1] = min(limites[eid][1], recortes[-1][1] + 0.25)
    largo = recortes[-1][2] + recortes[-1][1] - recortes[-1][0]
    return recortes, largo


def a_voz(recortes, tg):
    """Segundo de la voz armada que corresponde al segundo tg de la grabación."""
    for i, (a, b, en) in enumerate(recortes):
        if tg < b:
            return en + max(0.0, tg - a)
        if i + 1 < len(recortes) and tg < recortes[i + 1][0]:
            return en + b - a  # dentro del silencio que se acortó
    return recortes[-1][2] + recortes[-1][1] - recortes[-1][0]


def planear(k, transicion, avisar=False):
    plan = []
    for eid, mid, dur in ESC:
        quien = next(q for q in frases if any(f['escena'] == eid for f in frases[q]))
        fs = [f for f in frases[quien] if f['escena'] == eid]
        recortes, largo = armar(eid, k)
        antes = ANTES + transicion / 2
        # puntos (segundo del video nuevo, segundo de la escena original): cada frase arrastra a la imagen
        pts = [(0.0, 0.0)]
        for f in fs:
            v = antes + a_voz(recortes, f['ra']) - 0.12
            orig = f['a'] - f['inicioEscena']
            if orig <= pts[-1][1] + 0.3 or v <= pts[-1][0] + 0.3:
                continue
            vel = (orig - pts[-1][1]) / (v - pts[-1][0])
            if VEL_MIN <= vel <= VEL_MAX:
                pts.append((v, orig))
            elif avisar and os.environ.get('DEPURAR'):
                print(f"   {eid} salteo {' '.join(p['w'] for p in f['palabras'])[:30]!r} voz {v:.1f} imagen {orig:.1f} vel {vel:.2f}")
        total = antes + largo + DESPUES + transicion / 2
        # lo que la escena muestra después de la última frase corre a la velocidad que haga falta (hasta x4)
        total = max(total, pts[-1][0] + (dur - pts[-1][1]) / 4.0)
        plan.append([eid, mid, dur, quien, fs, recortes, pts, total, antes])
    return plan, sum(p[7] for p in plan)


# El video tiene que durar más de 9:30. Lo que falte sale primero de las transiciones entre escenas (hasta
# 1,3 s más cada una) y después de alargar parejo las pausas entre frases (sin pasar de PAUSA_MAX).
plan, suma = planear(0.0, 0.0, True)
print(f'duración natural {suma:.1f} s')
transicion = min(1.3, max(0.0, (MINIMO_TOTAL - suma) / len(ESC)))
plan, suma = planear(0.0, transicion)
k = 0.0
if suma < MINIMO_TOTAL:
    lo, hi = 0.0, 6.0
    for _ in range(30):
        k = (lo + hi) / 2
        if planear(k, transicion)[1] < MINIMO_TOTAL:
            lo = k
        else:
            hi = k
    k = hi
    plan, suma = planear(k, transicion, True)
print(f'transiciones +{transicion:.2f} s, pausas entre frases x{1 + k:.2f}: {suma:.1f} s')

ajustes, bloques, inicio = {}, [], 0.0
for p in plan:
    eid, mid, dur, quien, fs, recortes, pts, total, antes = p
    total = round(total * FPS) / FPS
    p[7] = total
    puntos = pts + [(total, float(dur))]
    ajustes[mid] = {'segundos': total, 'puntos': [[round(a, 3), round(b, 3)] for a, b in puntos]}
    for a, b, en in recortes:
        bloques.append({'escena': eid, 'quien': quien, 'ra': a, 'rb': b, 'en': inicio + antes + en})
    for f in fs:
        f['video'] = inicio + antes + a_voz(recortes, f['ra'])
        f['video_fin'] = inicio + antes + a_voz(recortes, f['fin'] + 0.15)
    vels = [(b2 - b1) / (a2 - a1) for (a1, b1), (a2, b2) in zip(puntos, puntos[1:])]
    print(f'{mid:18s} {int(inicio // 60)}:{inicio % 60:05.2f}  {dur:3d} s -> {total:6.2f} s  imagen x{min(vels):.2f}–x{max(vels):.2f}  {len(pts) - 1}/{len(fs)} frases sincronizadas')
    inicio += total
TOTAL = inicio

# ---------- 5. mezcla ----------
voz = np.zeros(int(TOTAL * SR) + SR, np.float32)
usado = {q: [] for q in GRAB}
for b in bloques:
    for a2, b2 in usado[b['quien']]:
        assert b['rb'] <= a2 + 1e-6 or b['ra'] >= b2 - 1e-6, f"audio repetido en {b['escena']}"
    usado[b['quien']].append((b['ra'], b['rb']))
    x = voces[b['quien']][int(round(max(0, b['ra']) * SR)):int(round(b['rb'] * SR))].copy()
    r = min(int(0.03 * SR), len(x) // 2)
    x[:r] *= np.linspace(0, 1, r)
    x[len(x) - r:] *= np.linspace(1, 0, r)
    i = int(round(b['en'] * SR))
    voz[i:i + len(x)] += x
voz = voz[:int(TOTAL * SR)]

mus_path = f'{TRANS}/_musica.wav'
subprocess.run([sys.executable, f'{RAIZ}/scripts/musica.py', f'{TOTAL:.3f}', mus_path], check=True, stdout=subprocess.DEVNULL)
mus = leer_estereo(mus_path)[:len(voz)]
mus = np.pad(mus, ((0, len(voz) - len(mus)), (0, 0)))
mus *= 10 ** ((MUSICA_LUFS - lufs(mus)) / 20)
# la música baja mientras hay voz: en 80 ms, y vuelve en 700 ms después de 0,5 s de silencio
act = niveles(voz) > -45
g = np.ones(len(act))
nivel, quieto, abajo = 1.0, 99, 10 ** (DUCK_DB / 20)
for i, a in enumerate(act):
    quieto = 0 if a else quieto + 1
    meta = abajo if quieto < 50 else 1.0
    nivel = max(meta, nivel - (1 - abajo) / 8) if meta < nivel else min(meta, nivel + (1 - abajo) / 70)
    g[i] = nivel
gan = np.interp(np.arange(len(voz)) / SR * 100, np.arange(len(g)), g).astype(np.float32)
mezcla = mus * gan[:, None] + voz[:, None]
pico = np.abs(mezcla).max()
if pico > 0.97:
    mezcla *= 0.97 / pico
escribir(f'{RAIZ}/out/mezcla.wav', mezcla)

# ---------- 6. mapa de tiempo, tiempos y subtítulos ----------
json.dump(ajustes, open(f'{RAIZ}/src/datos/ajustes.json', 'w'), indent=1)


def tc(s):
    h, r = divmod(s, 3600); m, r = divmod(r, 60)
    return f'{int(h):02d}:{int(m):02d}:{int(r):02d},{int(round((r % 1) * 1000)):03d}'


srt, tiempos, inicio = [], {'total': round(TOTAL, 3), 'escenas': []}, 0.0
for eid, mid, dur, quien, fs, recortes, pts, total, antes in plan:
    tiempos['escenas'].append({'id': mid, 'inicio': round(inicio, 3), 'segundos': total, 'original': dur,
                               'voz': [round(fs[0]['video'], 2), round(fs[-1]['video_fin'], 2)], 'puntos': ajustes[mid]['puntos']})
    inicio += total
todas = sorted((f for q in frases for f in frases[q]), key=lambda f: f['video'])
for n, (f, sig) in enumerate(zip(todas, todas[1:] + [None]), 1):
    fin = min(f['video_fin'], sig['video'] - 0.05) if sig else f['video_fin']
    srt += [str(n), f'{tc(f["video"])} --> {tc(max(fin, f["video"] + 0.8))}', f'{f["quien"].upper()}: ' + ' '.join(p['w'] for p in f['palabras']), '']
open(f'{RAIZ}/out/guion_voces.srt', 'w').write('\n'.join(srt))
json.dump(tiempos, open(f'{RAIZ}/out/tiempos.json', 'w'), indent=1)
print(f'total {int(TOTAL // 60)}:{TOTAL % 60:05.2f} · voz {lufs(voz):.1f} LUFS · música sola {lufs(mus):.1f} LUFS')
