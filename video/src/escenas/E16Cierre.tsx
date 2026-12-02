import {Check, GitBranch} from 'lucide-react';
import React from 'react';
import {useCurrentFrame, useVideoConfig} from 'remotion';
import {resorte} from '../comun/anim';
import {Escena} from '../comun/Escena';
import {Seccion, Titulo} from '../comun/Textos';
import {C, MONO, SANS} from '../tema';

const EQUIPO = [
  {n: 'Maite Natali', r: 'Product Owner'},
  {n: 'Tomás Regueira', r: 'UX/UI'},
  {n: 'Juan Ignacio Suazo Verger', r: 'Developer'},
];

// 3.5 · 9:40–10:00 · Cierre: consigna cubierta, repositorio y equipo.
export const E16Cierre: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const repo = resorte(f, fps, 6 * fps);
  return (
    <Escena fondo={C.ciruela}>
      <Seccion numero="3.5" texto="Cierre" claro />
      <Titulo en={0.6} tam={76} color={C.blanco} style={{position: 'absolute', left: 96, top: 150, width: 1400}}>
        Cuatro toques, con guantes y sin señal
      </Titulo>
      <div style={{position: 'absolute', left: 96, top: 360, display: 'grid', gridTemplateColumns: 'repeat(16, 52px)', gap: 12}}>
        {Array.from({length: 32}, (_, i) => {
          const p = resorte(f, fps, (2 + i * 0.09) * fps, 14);
          return (
            <div key={i} style={{width: 52, height: 52, borderRadius: 14, background: `rgba(14,159,110,${0.25 + 0.75 * p})`, display: 'flex', alignItems: 'center', justifyContent: 'center', scale: String(0.7 + 0.3 * p)}}>
              <Check size={30} color={C.blanco} strokeWidth={3} style={{opacity: p}} />
            </div>
          );
        })}
      </div>
      <div style={{position: 'absolute', left: 96, top: 510, fontFamily: SANS, fontSize: 28, fontWeight: 600, color: 'rgba(255,255,255,0.8)', opacity: resorte(f, fps, 5 * fps)}}>
        Los 32 puntos de la consigna, cubiertos
      </div>
      <div style={{position: 'absolute', left: 96, top: 620, fontFamily: SANS, opacity: repo, translate: `0px ${(1 - repo) * 20}px`}}>
        <div style={{fontFamily: MONO, fontSize: 44, fontWeight: 600, color: C.blanco}}>github.com/JUANITOsvg/EzBox</div>
        <div style={{display: 'flex', alignItems: 'center', gap: 12, fontSize: 26, color: 'rgba(255,255,255,0.75)', marginTop: 10}}>
          <GitBranch size={28} /> main · develop · feature/* · fix/* · 9 pull requests
        </div>
      </div>
      <div style={{position: 'absolute', left: 96, right: 96, bottom: 90, display: 'flex', gap: 80, fontFamily: SANS}}>
        {EQUIPO.map((p, i) => {
          const e = resorte(f, fps, (9 + i * 0.6) * fps);
          return (
            <div key={p.n} style={{opacity: e, translate: `0px ${(1 - e) * 20}px`}}>
              <div style={{fontSize: 34, fontWeight: 700, color: C.blanco}}>{p.n}</div>
              <div style={{fontSize: 24, color: 'rgba(255,255,255,0.7)'}}>{p.r}</div>
            </div>
          );
        })}
        <div style={{marginLeft: 'auto', textAlign: 'right', opacity: resorte(f, fps, 12 * fps)}}>
          <div style={{fontSize: 60, fontWeight: 800, color: C.blanco, letterSpacing: -2}}>
            EzBox<span style={{color: C.verde}}>.</span>
          </div>
          <div style={{fontSize: 24, color: 'rgba(255,255,255,0.7)'}}>por BoxCo · Gracias</div>
        </div>
      </div>
    </Escena>
  );
};
