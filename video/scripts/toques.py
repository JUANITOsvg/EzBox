"""Extrae de los logs de Maestro el punto exacto de cada toque y lo alinea con las marcas de la toma.

Para cada marca, el log registra la hora en que se pidió (Run ${http.get(.../marca...)}) y, después, la
hora y las coordenadas del toque real ("Tapping at (x, y)"). El segundo del toque en la toma es
marca.s + (hora del toque − hora de la marca). Las coordenadas se guardan normalizadas (0–1).

Uso: python3 scripts/toques.py   (lee ~/.maestro/tests y escribe src/datos/marcas.json)
"""
import json, re, glob, os, urllib.parse
from datetime import datetime

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TAM = {'emulator-5554': (1080, 2400), 'ZY22KSCPZF': (1080, 2388)}

def hora(linea):
    return datetime.strptime(linea[:12], '%H:%M:%S.%f')

def escena_de(log):
    m = re.search(r"rec/start\?serial=([^&]+)&name=(escena_\w+)", log)
    return (m.group(2), m.group(1)) if m else (None, None)

salida = {}
for d in sorted(glob.glob(os.path.expanduser('~/.maestro/tests/*/maestro.log'))):
    log = open(d, encoding='utf8', errors='replace').read()
    nombre, serial = escena_de(log)
    if not nombre or not os.path.exists(f'{RAIZ}/capturas-crudas/{nombre}.marcas.json'):
        continue
    eventos, actual = [], None
    for linea in log.splitlines():
        if 'lambda$0: Run' in linea and '/rec/start' in linea:
            eventos, actual = [], None  # las marcas anteriores a la grabación no se guardan
            continue
        m = re.search(r"lambda\$0: Run \$\{http\.get\('http://127\.0\.0\.1:7777/marca\?serial=[^&]+&label=([^']+)'", linea)
        if m:
            actual = {'label': urllib.parse.unquote(m.group(1)), 't': hora(linea), 'tap': None}
            eventos.append(actual)
            continue
        m = re.search(r'Tapping at \((\d+), (\d+)\)|Tapping on point \((\d+), (\d+)\)|tap on point \((\d+), (\d+)\)', linea)
        if m and actual and actual['tap'] is None:
            x, y = [int(v) for v in m.groups() if v is not None][:2]
            actual['tap'] = (hora(linea), x, y)
    marcas = json.load(open(f'{RAIZ}/capturas-crudas/{nombre}.marcas.json'))
    serial = marcas['serial']
    w, h = TAM[serial]
    lista = []
    for i, mk in enumerate(marcas['marcas']):
        ev = eventos[i] if i < len(eventos) else None
        assert ev is None or ev['label'] == mk['label'], (nombre, ev and ev['label'], mk['label'])
        item = {'s': mk['s'], 'label': mk['label']}
        if ev and ev['tap']:
            item['toque'] = {'s': round(mk['s'] + (ev['tap'][0] - ev['t']).total_seconds(), 2),
                             'x': round(ev['tap'][1] / w, 4), 'y': round(ev['tap'][2] / h, 4)}
        lista.append(item)
    salida[nombre] = {'dispositivo': 'emulador' if serial.startswith('emulator') else 'telefono',
                      'duracion': marcas['duracion'], 'marcas': lista}

os.makedirs(f'{RAIZ}/src/datos', exist_ok=True)
json.dump(salida, open(f'{RAIZ}/src/datos/marcas.json', 'w'), ensure_ascii=False, indent=1)
for k, v in sorted(salida.items()):
    print(k, ' | '.join(f"{m['s']}{'*' if 'toque' in m else ''} {m['label'][:22]}" for m in v['marcas']))
