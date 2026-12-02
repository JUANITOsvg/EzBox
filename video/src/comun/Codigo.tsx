import React from 'react';
import {interpolate, useCurrentFrame, useVideoConfig} from 'remotion';
import {C, MONO, SANS} from '../tema';
import {resorte} from './anim';

// Resaltado mínimo de Kotlin y SQL: comentarios, cadenas, anotaciones, palabras clave y números.
const REGLAS: [RegExp, string][] = [
  [/^\/\/.*|^\/\*\*?.*|^\s*\*.*/, '#8A7F94'],
  [/^"""[\s\S]*?"""|^"(?:[^"\\]|\\.)*"/, '#0E7A55'],
  [/^@\w+/, '#B4540A'],
  [/^\b(?:class|data|val|var|fun|private|return|if|else|suspend|override|companion|object|const|import|is|null|true|false|when|in|UPDATE|SET|WHERE|RETURNING|INSERT|INTO|VALUES|ON|CONFLICT|DO|NOTHING|SELECT|FROM)\b/, '#7A1FA2'],
  [/^\b\d+\b/, '#C2410C'],
  [/^[A-Z]\w*/, '#3D0050'],
];

const colorear = (linea: string) => {
  const partes: React.ReactNode[] = [];
  let resto = linea;
  let k = 0;
  while (resto.length) {
    let hecho = false;
    for (const [re, color] of REGLAS) {
      const m = resto.match(re);
      if (m && m[0].length) {
        partes.push(<span key={k++} style={{color}}>{m[0]}</span>);
        resto = resto.slice(m[0].length);
        hecho = true;
        break;
      }
    }
    if (!hecho) {
      const m = resto.match(/^[\s\S][a-z_0-9]*/)!;
      partes.push(<span key={k++}>{m[0]}</span>);
      resto = resto.slice(m[0].length);
    }
  }
  return partes;
};

/** Panel de código real del repositorio, con la ruta del archivo y líneas resaltadas. */
export const Codigo: React.FC<{
  archivo: string;
  codigo: string;
  resaltar?: number[]; // líneas (desde 1) a resaltar
  en?: number;
  resaltarEn?: number;
  tam?: number;
  style?: React.CSSProperties;
}> = ({archivo, codigo, resaltar = [], en = 0, resaltarEn, tam = 24, style}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = resorte(f, fps, en * fps);
  const r = interpolate(f, [(resaltarEn ?? en + 0.8) * fps, ((resaltarEn ?? en + 0.8) + 0.5) * fps], [0, 1], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'});
  return (
    <div
      style={{
        background: C.blanco,
        borderRadius: 24,
        border: `2px solid ${C.borde}`,
        boxShadow: '0 24px 60px rgba(61,0,80,0.12)',
        overflow: 'hidden',
        opacity: p,
        translate: `0px ${(1 - p) * 40}px`,
        ...style,
      }}
    >
      <div style={{fontFamily: SANS, fontSize: 20, fontWeight: 600, color: C.textoSuave, padding: '16px 28px', borderBottom: `2px solid ${C.borde}`, background: C.lavanda}}>
        {archivo}
      </div>
      <div style={{padding: '20px 0', fontFamily: MONO, fontSize: tam, lineHeight: 1.55, color: C.texto, whiteSpace: 'pre'}}>
        {codigo.split('\n').map((l, i) => {
          const on = resaltar.includes(i + 1);
          return (
            <div
              key={i}
              style={{
                padding: '0 28px',
                background: on ? `rgba(14,159,110,${0.14 * r})` : 'transparent',
                boxShadow: on ? `inset ${6 * r}px 0 0 ${C.verde}` : 'none',
                opacity: resaltar.length && !on ? 1 - 0.45 * r : 1,
              }}
            >
              {colorear(l) }
              {l.length === 0 ? ' ' : null}
            </div>
          );
        })}
      </div>
    </div>
  );
};
