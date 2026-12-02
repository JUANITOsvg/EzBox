import React from 'react';
import {interpolate, useCurrentFrame, useVideoConfig} from 'remotion';
import {C, SANS} from '../tema';
import {resorte, suave} from './anim';

/** Titular que sube y aparece con resorte. `en` en segundos de la escena. */
export const Titulo: React.FC<{
  children: React.ReactNode;
  en?: number;
  tam?: number;
  color?: string;
  style?: React.CSSProperties;
}> = ({children, en = 0, tam = 72, color = C.ciruela, style}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = resorte(f, fps, en * fps);
  return (
    <div
      style={{
        fontFamily: SANS,
        fontWeight: 800,
        fontSize: tam,
        lineHeight: 1.08,
        letterSpacing: -tam * 0.025,
        color,
        opacity: p,
        translate: `0px ${(1 - p) * 40}px`,
        ...style,
      }}
    >
      {children}
    </div>
  );
};

/** Etiqueta de sección arriba a la izquierda: número de bloque del guion y tema. */
export const Seccion: React.FC<{numero: string; texto: string; claro?: boolean}> = ({numero, texto, claro}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = resorte(f, fps, 6);
  return (
    <div
      style={{
        position: 'absolute',
        left: 96,
        top: 64,
        display: 'flex',
        alignItems: 'center',
        gap: 16,
        fontFamily: SANS,
        fontSize: 26,
        fontWeight: 600,
        color: claro ? 'rgba(255,255,255,0.85)' : C.ciruelaSuave,
        opacity: p,
        translate: `${(1 - p) * -30}px 0px`,
      }}
    >
      <span style={{background: claro ? 'rgba(255,255,255,0.15)' : C.ciruela, color: C.blanco, borderRadius: 10, padding: '6px 14px'}}>{numero}</span>
      {texto}
    </div>
  );
};

/** Chips de requisitos que prueba la escena (abajo a la derecha). */
export const Requisitos: React.FC<{items: string[]; claro?: boolean; izquierda?: boolean; arriba?: boolean}> = ({items, claro, izquierda, arriba}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  return (
    <div style={{position: 'absolute', ...(izquierda ? {left: 96} : {right: 96}), ...(arriba ? {top: 60} : {bottom: 56}), display: 'flex', gap: 12}}>
      {items.map((t, i) => {
        const p = resorte(f, fps, 12 + i * 4);
        return (
          <div
            key={t}
            style={{
              fontFamily: SANS,
              fontSize: 22,
              fontWeight: 600,
              color: claro ? C.blanco : C.ciruela,
              border: `2px solid ${claro ? 'rgba(255,255,255,0.4)' : C.ciruela}`,
              borderRadius: 999,
              padding: '6px 18px',
              opacity: p,
              translate: `0px ${(1 - p) * 16}px`,
            }}
          >
            {t}
          </div>
        );
      })}
    </div>
  );
};

/** Lista de pasos sincronizada con la grabación: el paso actual resaltado, los anteriores atenuados. */
export const Pasos: React.FC<{pasos: {en: number; texto: string; tono?: 'ok' | 'alerta' | 'error'}[]; soloActual?: boolean; max?: number; style?: React.CSSProperties}> = ({pasos, soloActual, max, style}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const t = f / fps;
  const todos = pasos.filter((p) => t >= p.en);
  const visibles = soloActual ? todos.slice(-1) : max ? todos.slice(-max) : todos;
  const actual = visibles.length - 1;
  const tonos = {ok: C.verde, alerta: C.ambar, error: C.rojo};
  return (
    <div style={{display: 'flex', flexDirection: 'column', gap: 18, ...style}}>
      {visibles.map((p, i) => {
        const e = resorte(f, fps, p.en * fps);
        const activo = i === actual;
        const color = p.tono ? tonos[p.tono] : C.ciruela;
        return (
          <div
            key={p.texto}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 20,
              fontFamily: SANS,
              fontSize: activo ? 44 : 32,
              fontWeight: activo ? 700 : 500,
              color: activo ? C.texto : C.textoSuave,
              opacity: e * (activo ? 1 : interpolate(i, [actual - 4, actual - 1], [0.25, 0.7], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'})),
              translate: `${(1 - e) * 40}px 0px`,
            }}
          >
            <div style={{width: 14, height: activo ? 52 : 34, borderRadius: 7, background: activo ? color : C.borde, flexShrink: 0}} />
            {p.texto}
          </div>
        );
      })}
    </div>
  );
};

/** Placa con nombre y rol de quien habla (aparece al inicio de cada bloque). */
export const Hablante: React.FC<{nombre: string; rol: string; en?: number; dur?: number; claro?: boolean; left?: number}> = ({nombre, rol, en = 1, dur = 6, claro, left = 96}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const a = en * fps;
  const b = (en + dur) * fps;
  const p = interpolate(f, [a, a + 18, b - 14, b], [0, 1, 1, 0], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: suave});
  return (
    <div
      style={{
        position: 'absolute',
        left,
        bottom: 64,
        display: 'flex',
        alignItems: 'stretch',
        gap: 18,
        opacity: p,
        translate: `${(1 - p) * -40}px 0px`,
        fontFamily: SANS,
      }}
    >
      <div style={{width: 8, borderRadius: 4, background: C.verde}} />
      <div>
        <div style={{fontSize: 34, fontWeight: 700, color: claro ? C.blanco : C.texto}}>{nombre}</div>
        <div style={{fontSize: 24, fontWeight: 500, color: claro ? 'rgba(255,255,255,0.75)' : C.textoSuave}}>{rol}</div>
      </div>
    </div>
  );
};

/** Tarjeta blanca con ícono, título y bajada. */
export const Tarjeta: React.FC<{
  icono?: React.ReactNode;
  titulo: string;
  bajada?: string;
  en: number;
  color?: string;
  fondo?: string;
  style?: React.CSSProperties;
}> = ({icono, titulo, bajada, en, color = C.ciruela, fondo = C.blanco, style}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = resorte(f, fps, en * fps);
  return (
    <div
      style={{
        background: fondo,
        border: `2px solid ${C.borde}`,
        borderRadius: 28,
        padding: '30px 34px',
        display: 'flex',
        gap: 24,
        alignItems: 'center',
        boxShadow: '0 12px 32px rgba(61,0,80,0.08)',
        opacity: p,
        translate: `0px ${(1 - p) * 40}px`,
        scale: String(0.96 + 0.04 * p),
        fontFamily: SANS,
        ...style,
      }}
    >
      {icono ? (
        <div style={{width: 76, height: 76, borderRadius: 20, background: C.lavanda, display: 'flex', alignItems: 'center', justifyContent: 'center', color, flexShrink: 0}}>
          {icono}
        </div>
      ) : null}
      <div>
        <div style={{fontSize: 36, fontWeight: 700, color: C.texto, lineHeight: 1.15}}>{titulo}</div>
        {bajada ? <div style={{fontSize: 26, fontWeight: 500, color: C.textoSuave, marginTop: 6}}>{bajada}</div> : null}
      </div>
    </div>
  );
};
