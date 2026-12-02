import React from 'react';
import {Img, interpolate, staticFile, useCurrentFrame, useVideoConfig} from 'remotion';
import {fundido, resorte, suave} from '../comun/anim';
import {Escena} from '../comun/Escena';
import {Hablante, Pasos, Seccion, Titulo} from '../comun/Textos';
import {C, SANS} from '../tema';

const Contador: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const pasos = [
    {t: 'Egreso', en: 8},
    {t: 'Escanear', en: 9.2},
    {t: 'Cantidad', en: 10.4},
    {t: 'Confirmar', en: 11.6},
  ];
  const max = resorte(f, fps, 13.5 * fps);
  return (
    <div style={{display: 'flex', alignItems: 'center', gap: 16, fontFamily: SANS}}>
      {pasos.map((p, i) => {
        const e = resorte(f, fps, p.en * fps, 14);
        return (
          <div key={p.t} style={{display: 'flex', alignItems: 'center', gap: 12, background: C.blanco, border: `2px solid ${C.borde}`, borderRadius: 999, padding: '10px 22px 10px 10px', opacity: e, scale: String(0.85 + 0.15 * e)}}>
            <div style={{width: 46, height: 46, borderRadius: 23, background: C.ciruela, color: C.blanco, display: 'flex', alignItems: 'center', justifyContent: 'center', fontWeight: 800, fontSize: 26}}>{i + 1}</div>
            <span style={{fontSize: 30, fontWeight: 700, color: C.texto}}>{p.t}</span>
          </div>
        );
      })}
      <div style={{fontSize: 30, fontWeight: 700, color: C.verde, opacity: max, marginLeft: 12}}>4 de máximo 5</div>
    </div>
  );
};

/** Recorrido horizontal por una fila de vistas del archivo de Figma. */
const Fila: React.FC<{src: string; ancho: number; desde: number; hasta: number}> = ({src, ancho, desde, hasta}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const visible = 1728;
  const x = interpolate(f, [desde * fps, hasta * fps], [0, -(ancho - visible)], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: suave});
  return (
    <div style={{position: 'absolute', left: 96, top: 300, width: visible, height: 700, overflow: 'hidden', borderRadius: 24, background: '#1E1E1E', opacity: fundido(f, desde * fps - 10, hasta * fps + 30, 12)}}>
      <Img src={staticFile(src)} style={{position: 'absolute', height: 700, width: ancho, translate: `${x}px 0px`}} />
    </div>
  );
};

// 2.1 · 3:20–4:05 · Diseño de la experiencia: flujo (Figura 1), cuatro interacciones y estados en Figma.
export const E06Experiencia: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const flujo = fundido(f, 0, 21 * fps, 14);
  const z = interpolate(f, [1 * fps, 20 * fps], [1, 1.12], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'});
  return (
    <Escena>
      <Seccion numero="2.1" texto="Diseño de la experiencia" />
      <div style={{opacity: flujo}}>
        <Titulo en={1} style={{position: 'absolute', left: 96, top: 140}}>
          Cuatro toques, con guantes
        </Titulo>
        <div style={{position: 'absolute', left: 96, top: 260, width: 1728, height: 640, borderRadius: 24, overflow: 'hidden', background: C.blanco, border: `2px solid ${C.borde}`}}>
          <Img src={staticFile('figuras/fig1_flujo.png')} style={{width: '100%', height: '100%', objectFit: 'contain', scale: String(z)}} />
        </div>
        <div style={{position: 'absolute', left: 96, top: 930}}>
          <Contador />
        </div>
      </div>
      <Fila src="figuras/figma_cantidad.jpg" ancho={6256} desde={21} hasta={31.5} />
      <Fila src="figuras/figma_escaner.jpg" ancho={4454} desde={32} hasta={43} />
      <Pasos
        soloActual
        style={{position: 'absolute', left: 96, top: 170}}
        pasos={[
          {en: 21.5, texto: 'Botones grandes, jerarquía clara'},
          {en: 26, texto: 'Reconocer antes que recordar'},
          {en: 32, texto: 'También los finales alternativos', tono: 'alerta'},
        ]}
      />
      <Hablante nombre="Tomás Regueira" rol="UX/UI" en={1} dur={6} />
      <div style={{position: 'absolute', right: 96, top: 1010, fontFamily: SANS, fontSize: 20, color: C.textoSuave, opacity: fundido(f, 21 * fps, 45 * fps)}}>
        Vistas y estados del prototipo en Figma
      </div>
    </Escena>
  );
};
