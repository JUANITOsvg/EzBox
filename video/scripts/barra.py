"""Color de fondo de la barra de estado, cuadro por cuadro, en las tomas del emulador.

En el video la barra de estado se redibuja (hora, red o modo avión, batería) sobre el fondo real de cada cuadro:
el modo demo de Android muestra Wi-Fi aunque el dispositivo esté en modo avión, y el emulador agrega el ícono de
transmisión. Muestra en x=200, y=42 (emulador) o y=30 (teléfono) sobre 720 de ancho.
Uso: python3 scripts/barra.py   (escribe src/datos/barra.json)
"""
import json, os, subprocess, tempfile, glob
from PIL import Image
RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
salida = {}
for n in ['01', '02', '03', '04', '05', '06', '07a', '07b', '07c', '07d']:
    # el ffmpeg de Remotion no trae el formato rawvideo: se extrae un píxel por cuadro como PNG
    with tempfile.TemporaryDirectory() as tmp:
        subprocess.run(['npx', 'remotion', 'ffmpeg', '-v', 'error', '-i', f'public/capturas/escena_{n}.mp4',
                        '-vf', 'crop=4:4:200:%d' % (30 if n in ('07a', '07c') else 42), f'{tmp}/%05d.png'], cwd=RAIZ, check=True)
        salida[f'escena_{n}'] = ['#%02x%02x%02x' % Image.open(f).convert('RGB').getpixel((0, 0))
                                 for f in sorted(glob.glob(f'{tmp}/*.png'))]
    print(n, len(salida[f'escena_{n}']), sorted(set(salida[f'escena_{n}']))[:6])
json.dump(salida, open(f'{RAIZ}/src/datos/barra.json', 'w'))
