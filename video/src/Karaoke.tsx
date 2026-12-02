import React from 'react';
import {AbsoluteFill, interpolate, useCurrentFrame, useVideoConfig} from 'remotion';
import guion from './datos/guion.json';
import {Main} from './Main';
import {C, SANS} from './tema';

type Palabra = {w: string; a: number; b: number};
type Frase = {escena: string; titulo: string; quien: string; inicioEscena: number; finEscena: number; a: number; b: number; palabras: Palabra[]};
const FRASES = guion as Frase[];

const COLOR: Record<string, string> = {Maite: '#0E9F6E', 'Tomás': '#C2410C', Juan: '#7A1FA2'};
const mmss = (s: number) => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, '0')}`;

/** Una frase con resaltado palabra por palabra. */
const Linea: React.FC<{frase: Frase; t: number; tam: number; activa: boolean}> = ({frase, t, tam, activa}) => (
  <div style={{fontFamily: SANS, fontSize: tam, fontWeight: activa ? 700 : 500, lineHeight: 1.3, color: activa ? '#5E5866' : '#8E8896'}}>
    {frase.palabras.map((p, i) => {
      const k = activa ? interpolate(t, [p.a, Math.min(p.b, p.a + 0.25)], [0, 1], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'}) : 0;
      return (
        <span key={i} style={{color: k > 0 ? `rgba(255,255,255,${0.45 + 0.55 * k})` : undefined}}>
          {p.w}{' '}
        </span>
      );
    })}
  </div>
);

/**
 * Teleprompter para grabar las voces: el video arriba a la izquierda, quién habla y una cuenta regresiva
 * arriba a la derecha, y abajo la frase actual iluminándose palabra por palabra (2,3 palabras/s).
 */
export const Karaoke: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const t = f / fps;
  const iActual = FRASES.findIndex((x) => t < x.b + 0.15);
  const actual = FRASES[iActual === -1 ? FRASES.length - 1 : iActual];
  const siguiente = FRASES[(iActual === -1 ? FRASES.length : iActual) + 1];
  const hablando = t >= actual.a && t <= actual.b + 0.15;
  const falta = actual.a - t;
  const color = COLOR[actual.quien];
  const escena = FRASES.find((x) => t >= x.inicioEscena && t < x.finEscena) ?? actual;
  return (
    <AbsoluteFill style={{background: '#16121A'}}>
      <div style={{position: 'absolute', left: 0, top: 0, width: 1920, height: 1080, scale: '0.5', transformOrigin: '0 0'}}>
        <Main />
      </div>
      <div style={{position: 'absolute', left: 1000, top: 50, width: 870, fontFamily: SANS, color: C.blanco}}>
        <div style={{fontSize: 30, color: '#B8B2BF'}}>
          {escena.escena} · {escena.titulo}
        </div>
        <div style={{fontSize: 110, fontWeight: 800, color, letterSpacing: -3, lineHeight: 1.1, marginTop: 10}}>{actual.quien}</div>
        <div style={{fontSize: 44, fontWeight: 700, marginTop: 18, color: hablando ? color : '#F5EDF8'}}>
          {hablando ? '● Hablando' : falta > 0 && falta < 4 ? `Empezá en ${Math.ceil(falta)}…` : 'Silencio'}
        </div>
        <div style={{fontSize: 30, color: '#B8B2BF', marginTop: 30}}>
          Video {mmss(t)} · escena {mmss(t - escena.inicioEscena)} de {mmss(escena.finEscena - escena.inicioEscena)}
        </div>
        <div style={{height: 10, borderRadius: 5, background: '#3A3340', marginTop: 16}}>
          <div style={{height: 10, borderRadius: 5, background: color, width: `${Math.min(100, ((t - escena.inicioEscena) / (escena.finEscena - escena.inicioEscena)) * 100)}%`}} />
        </div>
      </div>
      <div style={{position: 'absolute', left: 70, right: 70, top: 600, display: 'flex', flexDirection: 'column', gap: 34}}>
        <div style={{borderLeft: `10px solid ${color}`, paddingLeft: 30}}>
          <Linea frase={actual} t={t} tam={58} activa />
        </div>
        {siguiente ? (
          <div style={{paddingLeft: 40}}>
            <div style={{fontFamily: SANS, fontSize: 24, color: COLOR[siguiente.quien], fontWeight: 700, marginBottom: 6}}>
              {siguiente.quien !== actual.quien ? `Después: ${siguiente.quien}` : 'Sigue'}
            </div>
            <Linea frase={siguiente} t={t} tam={38} activa={false} />
          </div>
        ) : null}
      </div>
    </AbsoluteFill>
  );
};
