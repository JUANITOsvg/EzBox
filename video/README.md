# Video de demostración

Fuentes del video demo de EzBox (9:35, 1920×1080, 30 fps). El video final está en
[`out/demo.mp4`](out/demo.mp4) y es el mismo que se entrega en [`entrega final/`](../entrega%20final/).

El video se arma con código usando [Remotion](https://www.remotion.dev/) (React + TypeScript). Las tomas de la app
se graban automáticamente en el emulador y en un teléfono con [Maestro](https://maestro.mobile.dev/), y las voces
de Maite, Tomás y Juan se mezclan con una música de fondo generada por un script.

## Contenido

| Ruta | Contenido |
|---|---|
| `src/` | Composición de Remotion: `Main.tsx` (video completo), `Root.tsx` (composiciones `Main` y `Karaoke`), `escenas/` (las 16 escenas), `comun/` (componentes compartidos) y `datos/` (guion, marcas de toques, ajustes de tiempo) |
| `flows/` | Flows de Maestro que manejan la app en cada escena grabada |
| `scripts/` | Scripts para grabar las tomas, generar el guion y mezclar voces y música |
| `public/` | Material que usa el video: tomas ya editadas (`capturas/`), diagramas y pantallas de Figma (`figuras/`) y fotos fijas (`fotos/`) |
| `material/` | Registros de las pruebas que se muestran en el video |
| `out/` | Video final, guion de las voces, subtítulos, storyboard y matriz de requisitos por escena |

## Escenas

| Bloque | Escenas | Voz |
|---|---|---|
| 1. Problema y propuesta | E01 Apertura · E02 Problema · E03 Usuario · E04 Propuesta · E05 Alcance | Maite |
| 2. Experiencia de uso | E06 Experiencia · E07 Login · E08 Egreso · E09 Errores · E10 Consultas · E11 Sin conexión | Tomás |
| 3. Solución técnica | E12 Conflicto · E13 Arquitectura · E14 Servidor · E15 Validación · E16 Cierre | Juan |

Qué requisito se demuestra en cada escena está en [`out/matriz_requisitos.md`](out/matriz_requisitos.md).

## Cómo se genera

### 1. Grabar las tomas de la app

Requiere el servidor de EzBox recién creado (`docker compose down -v && docker compose up` en `app/EzBox`, para que
la caja arranque con stock 10), Android SDK, Maestro y un teléfono conectado por USB.

```bash
scripts/emulador.sh                    # emulador con el QR de prueba como póster de la cámara virtual
node scripts/control.js                # servidor de control en 127.0.0.1:7777 (dejarlo corriendo)
python3 scripts/generar_flows.py       # genera flows/*.yaml
scripts/grabar_todo.sh ensayo          # prueba los flows sin grabar
scripts/grabar_todo.sh grabar          # graba las escenas en orden (el stock depende del orden)
python3 scripts/toques.py              # extrae de los logs de Maestro dónde cayó cada toque → src/datos/marcas.json
python3 scripts/barra.py               # color de la barra de estado cuadro por cuadro → src/datos/barra.json
```

Las tomas crudas quedan en `capturas-crudas/` (no se suben al repo) y las editadas en `public/capturas/`.
`scripts/demo-mode.sh` limpia la barra de estado y `scripts/hoja.sh` arma una hoja de contacto para revisar una toma.

### 2. Guion

```bash
python3 scripts/guion.py               # escribe out/guion_voces.md y out/guion_voces.srt
```

### 3. Voces y música

Las grabaciones van en `audios/` (`Parte Maite.mp4`, `Parte Tomas.mp3`, `Parte Juan.mp3`) y sus transcripciones
de [whisper.cpp](https://github.com/ggerganov/whisper.cpp) (`Maite.json`, `Tomas.json`, `Juan.json`) en una carpeta
aparte. Por su tamaño, no están en el repo.

```bash
python3 scripts/voces.py <carpeta con los JSON de whisper>
```

`voces.py` limpia cada voz, la alinea con el guion y acorta los silencios largos. Después escribe en
`src/datos/ajustes.json` cuánto acelerar o frenar cada escena para que lo que se ve coincida con lo que se dice,
genera la música con `scripts/musica.py` y deja la mezcla en `out/mezcla.wav`, junto con `out/tiempos.json` y
`out/guion_voces.srt`. Usa numpy y el ffmpeg que trae Remotion para Linux x64.

### 4. Renderizar

```bash
npm i --loglevel=error
npm run dev                            # vista previa en Remotion Studio
npx remotion render Main out/video.mp4 # renderiza el video sin audio
```

El video renderizado se une con `out/mezcla.wav` para obtener `out/demo.mp4`.

`node scripts/stills.mjs <carpeta> Main:<segundo>` exporta fotogramas sueltos para revisar el resultado.
