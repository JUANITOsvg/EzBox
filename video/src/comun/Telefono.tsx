import {Video} from '@remotion/media';
import {BatteryFull, Plane, Wifi} from 'lucide-react';
import React from 'react';
import {AbsoluteFill, Img, interpolate, Sequence, staticFile, useCurrentFrame, useVideoConfig} from 'remotion';
import barra from '../datos/barra.json';
import marcas from '../datos/marcas.json';
import {C, SANS} from '../tema';
import {suave} from './anim';

// Datos de cada toma real (capturas-crudas → public/capturas, 720 px de ancho, 30 fps).
type Toma = {hora: string; sinRed: [number, number][]; alto: number};
export const TOMAS: Record<string, Toma> = {
  escena_01: {hora: '8:41', sinRed: [[0, 23.3]], alto: 1600},
  escena_02: {hora: '8:42', sinRed: [], alto: 1600},
  escena_03: {hora: '8:43', sinRed: [], alto: 1600},
  escena_04: {hora: '8:45', sinRed: [], alto: 1600},
  escena_05: {hora: '8:46', sinRed: [], alto: 1600},
  escena_06: {hora: '8:47', sinRed: [[2.4, 999]], alto: 1600},
  escena_07a: {hora: '8:49', sinRed: [[0, 999]], alto: 1592},
  escena_07b: {hora: '8:50', sinRed: [[0, 2.1]], alto: 1600},
  escena_07c: {hora: '8:50', sinRed: [[0, 2.8]], alto: 1592},
  escena_07d: {hora: '8:51', sinRed: [], alto: 1600},
};

export type Segmento =
  | {clip: string; desde: number; hasta: number; vel?: number}
  | {clip: string; foto: string; t: number; dur: number};

export type Zoom = {en: number; dur: number; escala: number; x: number; y: number};

const esFoto = (s: Segmento): s is Extract<Segmento, {foto: string}> => 'foto' in s;
const largo = (s: Segmento) => (esFoto(s) ? s.dur : (s.hasta - s.desde) / (s.vel ?? 1));

/** Duración total en segundos de una lista de segmentos. */
export const duracion = (segs: Segmento[]) => segs.reduce((a, s) => a + largo(s), 0);

/** Segundo de la escena en que se ve el segundo `s` de la toma `clip` (null si quedó cortado). */
export const aEscena = (segs: Segmento[], clip: string, s: number, inicio = 0): number | null => {
  let off = inicio;
  for (const seg of segs) {
    if (!esFoto(seg) && seg.clip === clip && s >= seg.desde && s <= seg.hasta) return off + (s - seg.desde) / (seg.vel ?? 1);
    off += largo(seg);
  }
  return null;
};

const FUNDIDO = 4; // cuadros de fundido entre cortes

const luminancia = (hex: string) => {
  const n = parseInt(hex.slice(1), 16);
  return (0.299 * (n >> 16) + 0.587 * ((n >> 8) & 255) + 0.114 * (n & 255)) / 255;
};

const Toque: React.FC<{x: number; y: number; ancho: number}> = ({x, y, ancho}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = interpolate(f, [0, 0.55 * fps], [0, 1], {extrapolateRight: 'clamp', easing: suave});
  const r = ancho * 0.075;
  return (
    <div
      style={{
        position: 'absolute',
        left: x * ancho - r,
        top: y * (ancho * 1600) / 720 - r,
        width: r * 2,
        height: r * 2,
        borderRadius: '50%',
        background: 'rgba(255,255,255,0.35)',
        border: `${ancho * 0.008}px solid ${C.lineaEscaner}`,
        boxShadow: '0 0 0 2px rgba(0,0,0,0.25)',
        scale: String(0.4 + p * 0.8),
        opacity: interpolate(f, [0, 3, 0.35 * fps, 0.6 * fps], [0, 1, 0.9, 0], {extrapolateRight: 'clamp'}),
      }}
    />
  );
};

/** Barra de estado redibujada sobre el color real del fondo en cada cuadro. */
const BarraEstado: React.FC<{clip: string; t: number; ancho: number}> = ({clip, t, ancho}) => {
  const toma = TOMAS[clip];
  const colores = (barra as Record<string, string[]>)[clip];
  const fondo = colores[Math.max(0, Math.min(colores.length - 1, Math.floor(t * 30)))];
  const tinta = luminancia(fondo) > 0.5 ? C.texto : C.blanco;
  const k = ancho / 720;
  const avion = toma.sinRed.some(([a, b]) => t >= a && t < b);
  const icono = {size: 30 * k, color: tinta, strokeWidth: 2.4};
  return (
    <div style={{position: 'absolute', left: 0, top: 0, width: ancho, height: 86 * k, background: fondo}}>
      <div style={{position: 'absolute', left: 52 * k, top: 22 * k, fontFamily: SANS, fontWeight: 500, fontSize: 28 * k, color: tinta}}>{toma.hora}</div>
      <div style={{position: 'absolute', left: 360 * k - 21 * k, top: 22 * k, width: 42 * k, height: 42 * k, borderRadius: '50%', background: '#000'}} />
      <div style={{position: 'absolute', right: 44 * k, top: 24 * k, display: 'flex', gap: 10 * k, alignItems: 'center'}}>
        {avion ? <Plane {...icono} /> : <Wifi {...icono} />}
        <BatteryFull {...icono} size={34 * k} />
      </div>
    </div>
  );
};

/**
 * Teléfono con la grabación real dentro: entra con resorte, corta entre segmentos con un fundido corto,
 * resalta cada toque en el punto exacto (de los logs de Maestro) y hace zoom suave sobre un punto de la pantalla.
 */
export const Telefono: React.FC<{
  segmentos: Segmento[];
  ancho: number; // ancho de la pantalla en px
  zooms?: Zoom[];
  toques?: boolean;
  style?: React.CSSProperties;
}> = ({segmentos, ancho, zooms = [], toques = true, style}) => {
  const frame = useCurrentFrame();
  const {fps} = useVideoConfig();
  const alto = (ancho * 1600) / 720;
  const marco = ancho * 0.035;

  // Segmento activo: qué toma y qué segundo se ve ahora (para la barra de estado).
  let off = 0;
  let activo = {clip: segmentos[0].clip, t: 0};
  const piezas: React.ReactNode[] = [];
  segmentos.forEach((seg, i) => {
    const desdeF = Math.round(off * fps);
    const durF = Math.round(largo(seg) * fps);
    if (frame >= desdeF && frame < desdeF + durF) {
      activo = esFoto(seg) ? {clip: seg.clip, t: seg.t} : {clip: seg.clip, t: seg.desde + ((frame - desdeF) / fps) * (seg.vel ?? 1)};
    }
    const ultimo = i === segmentos.length - 1;
    const relleno = {objectFit: 'cover' as const};
    piezas.push(
      <Sequence key={`s${i}`} from={desdeF} durationInFrames={durF + (ultimo ? 0 : FUNDIDO)} layout="none">
        <AbsoluteFill style={{opacity: i === 0 ? 1 : interpolate(frame - desdeF, [0, FUNDIDO], [0, 1], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'})}}>
          {esFoto(seg) ? (
            <Img src={staticFile(seg.foto)} style={{width: '100%', height: '100%', ...relleno}} />
          ) : (
            <Video
              src={staticFile(`capturas/${seg.clip}.mp4`)}
              trimBefore={Math.round(seg.desde * fps)}
              playbackRate={seg.vel ?? 1}
              muted
              objectFit="cover"
              style={{width: '100%', height: '100%'}}
            />
          )}
        </AbsoluteFill>
      </Sequence>,
    );
    if (toques && !esFoto(seg)) {
      const lista = (marcas as Record<string, {marcas: {toque?: {s: number; x: number; y: number}}[]}>)[seg.clip].marcas;
      lista.forEach((m, j) => {
        if (!m.toque || m.toque.s < seg.desde || m.toque.s >= seg.hasta - 0.2) return;
        const enF = desdeF + Math.round(((m.toque.s + 0.1 - seg.desde) / (seg.vel ?? 1)) * fps);
        piezas.push(
          <Sequence key={`t${i}-${j}`} from={enF} durationInFrames={Math.round(0.6 * fps)} layout="none">
            <Toque x={m.toque.x} y={m.toque.y} ancho={ancho} />
          </Sequence>,
        );
      });
    }
    off += largo(seg);
  });

  // Zoom: escala alrededor de un punto de la pantalla, con entrada y salida suaves.
  let escala = 1;
  let origen = '50% 50%';
  for (const z of zooms) {
    const a = z.en * fps;
    const b = (z.en + z.dur) * fps;
    if (frame < a || frame > b) continue;
    const p = interpolate(frame, [a, a + 0.7 * fps, b - 0.7 * fps, b], [0, 1, 1, 0], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: suave});
    escala = 1 + (z.escala - 1) * p;
    origen = `${marco + z.x * ancho}px ${marco + z.y * alto}px`;
  }

  return (
    <div
      style={{
        position: 'absolute',
        width: ancho + marco * 2,
        height: alto + marco * 2,
        borderRadius: ancho * 0.13,
        background: '#121014',
        padding: marco,
        boxShadow: '0 40px 80px rgba(61,0,80,0.25), 0 0 0 2px #2a2530 inset',
        scale: String(escala),
        transformOrigin: origen,
        ...style,
      }}
    >
      <div style={{position: 'relative', width: ancho, height: alto, borderRadius: ancho * 0.1, overflow: 'hidden', background: '#000'}}>
        {piezas}
        <BarraEstado clip={activo.clip} t={activo.t} ancho={ancho} />
      </div>
    </div>
  );
};
