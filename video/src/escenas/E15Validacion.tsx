import {CheckCircle2, Clock3} from 'lucide-react';
import React from 'react';
import {interpolate, useCurrentFrame, useVideoConfig} from 'remotion';
import {resorte, suave} from '../comun/anim';
import {Escena} from '../comun/Escena';
import {Requisitos, Seccion, Tarjeta, Titulo} from '../comun/Textos';
import {C, SANS} from '../tema';

// Resultados de las corridas del 1/12/2026 (video/material/pruebas.md).
const CONJUNTOS = [
  {nombre: 'App: dominio, API y rendimiento', n: 21},
  {nombre: 'App contra el servidor real', n: 7},
  {nombre: 'Cortes de red con proxy', n: 5},
  {nombre: 'Servidor con PostgreSQL real', n: 26},
];

// 3.4 · 9:05–9:40 · Validación: pruebas, riesgos y métricas, y lo que queda pendiente.
export const E15Validacion: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const total = Math.round(interpolate(f, [1 * fps, 4 * fps], [0, 59], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: suave}));
  return (
    <Escena>
      <Seccion numero="3.4" texto="Validación" />
      <Titulo en={0.6} tam={60} style={{position: 'absolute', left: 96, top: 150}}>
        Pruebas en verde, cero fallas
      </Titulo>
      <div style={{position: 'absolute', left: 96, top: 290, fontFamily: SANS, display: 'flex', alignItems: 'baseline', gap: 24}}>
        <span style={{fontSize: 170, fontWeight: 800, color: C.verde, letterSpacing: -6}}>{total}</span>
        <span style={{fontSize: 40, fontWeight: 700, color: C.texto}}>pruebas pasan · 0 fallas</span>
      </div>
      <div style={{position: 'absolute', left: 96, top: 530, width: 780, display: 'flex', flexDirection: 'column', gap: 20, fontFamily: SANS}}>
        {CONJUNTOS.map((c, i) => {
          const p = interpolate(f, [(2 + i * 0.6) * fps, (3.2 + i * 0.6) * fps], [0, 1], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: suave});
          return (
            <div key={c.nombre}>
              <div style={{display: 'flex', justifyContent: 'space-between', fontSize: 26, fontWeight: 600, color: C.texto, opacity: p}}>
                <span>{c.nombre}</span>
                <span>{c.n}</span>
              </div>
              <div style={{height: 14, borderRadius: 7, background: C.borde, marginTop: 8}}>
                <div style={{height: 14, borderRadius: 7, background: C.verde, width: `${(c.n / 26) * 100 * p}%`}} />
              </div>
            </div>
          );
        })}
        <div style={{fontSize: 22, color: C.textoSuave, opacity: resorte(f, fps, 5 * fps)}}>P01–P13 y R1–R9: ver RESULTADOS.md</div>
      </div>
      <div style={{position: 'absolute', left: 980, top: 290, width: 850, display: 'flex', flexDirection: 'column', gap: 20}}>
        <Tarjeta en={7} color={C.verde} icono={<CheckCircle2 size={40} />} titulo="Red cortada al enviar" bajada="0 perdidos, 0 duplicados" />
        <Tarjeta en={11} color={C.verde} icono={<CheckCircle2 size={40} />} titulo="12 hilos en paralelo" bajada="Stock final exacto, siempre" />
        <Tarjeta en={15} color={C.verde} icono={<CheckCircle2 size={40} />} titulo="30 movimientos sincronizados" bajada="0,46–0,58 s · límite 5 s" />
        <Tarjeta en={23} color={C.ambar} fondo={C.ambarFondo} icono={<Clock3 size={40} />} titulo="Pendiente" bajada="20 códigos impresos · HTTPS al desplegar" />
      </div>
      <Requisitos items={['Validación', 'RNF medidos', 'Limitaciones']} />
    </Escena>
  );
};
