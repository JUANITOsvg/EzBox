import React from 'react';
import {useCurrentFrame, useVideoConfig} from 'remotion';
import {C, SANS} from '../tema';
import {resorte} from './anim';
import {Escena} from './Escena';
import {aEscena, duracion, Segmento, Telefono} from './Telefono';
import {Pasos, Requisitos, Seccion, Titulo} from './Textos';

export type PasoToma = {clip: string; s: number; texto: string; tono?: 'ok' | 'alerta' | 'error'};
export type ZoomToma = {clip: string; s: number; dur: number; escala: number; x: number; y: number};

const enEscena = (segs: Segmento[], clip: string, s: number) => {
  const t = aEscena(segs, clip, s);
  if (t === null) throw new Error(`El segundo ${s} de ${clip} no está en los segmentos`);
  return t;
};

/** Contador de interacciones del flujo principal (RNF02: máximo 5). */
const Interacciones: React.FC<{momentos: number[]}> = ({momentos}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const n = momentos.filter((m) => f / fps >= m).length;
  const e = resorte(f, fps, (momentos[0] ?? 0) * fps);
  return (
    <div style={{display: 'flex', alignItems: 'center', gap: 14, fontFamily: SANS, fontSize: 30, fontWeight: 700, color: C.ciruela, opacity: e}}>
      Interacciones
      {[0, 1, 2, 3, 4].map((i) => {
        const on = i < n;
        const p = on ? resorte(f, fps, momentos[i] * fps, 12) : 0;
        return (
          <div
            key={i}
            style={{
              width: 40,
              height: 40,
              borderRadius: 20,
              border: `3px solid ${i === 4 ? C.borde : C.ciruela}`,
              background: on ? C.ciruela : 'transparent',
              color: C.blanco,
              fontSize: 22,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              scale: String(on ? 0.8 + 0.2 * p : 1),
            }}
          >
            {on ? i + 1 : ''}
          </div>
        );
      })}
      <span style={{fontSize: 24, color: C.textoSuave, fontWeight: 500}}>máximo 5</span>
    </div>
  );
};

/**
 * Escena de demostración: grabación real en el teléfono a la derecha, y a la izquierda el titular,
 * los pasos sincronizados con la toma y los requisitos que prueba.
 */
export const Demo: React.FC<{
  numero: string;
  seccion: string;
  titulo: string;
  segmentos: Segmento[];
  pasos: PasoToma[];
  zooms?: ZoomToma[];
  requisitos: string[];
  interacciones?: {clip: string; s: number}[];
}> = ({numero, seccion, titulo, segmentos, pasos, zooms = [], requisitos, interacciones}) => {
  const f = useCurrentFrame();
  const {fps, durationInFrames} = useVideoConfig();
  if (Math.abs(duracion(segmentos) * fps - durationInFrames) > 2) {
    throw new Error(`${numero}: los segmentos duran ${duracion(segmentos).toFixed(2)} s y la escena ${durationInFrames / fps} s`);
  }
  const entrada = resorte(f, fps, 0, 20);
  return (
    <Escena>
      <Seccion numero={numero} texto={seccion} />
      <Titulo en={0.4} tam={64} style={{position: 'absolute', left: 96, top: 150, width: 1000}}>
        {titulo}
      </Titulo>
      <Pasos style={{position: 'absolute', left: 96, top: 300, width: 1050}} pasos={pasos.map((p) => ({en: enEscena(segmentos, p.clip, p.s), texto: p.texto, tono: p.tono}))} />
      {interacciones ? (
        <div style={{position: 'absolute', left: 96, bottom: 130}}>
          <Interacciones momentos={interacciones.map((m) => enEscena(segmentos, m.clip, m.s))} />
        </div>
      ) : null}
      <Requisitos items={requisitos} izquierda />
      <Telefono
        segmentos={segmentos}
        ancho={410}
        zooms={zooms.map((z) => ({en: enEscena(segmentos, z.clip, z.s), dur: z.dur, escala: z.escala, x: z.x, y: z.y}))}
        style={{left: 1290, top: 68, translate: `0px ${(1 - entrada) * 120}px`, opacity: entrada}}
      />
    </Escena>
  );
};
