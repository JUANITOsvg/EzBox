import React from 'react';
import {interpolate, useCurrentFrame, useVideoConfig} from 'remotion';
import {resorte, suave} from '../comun/anim';
import {Escena} from '../comun/Escena';
import {Hablante} from '../comun/Textos';
import {C, SANS} from '../tema';

// 1.1 (primera parte) · 0:00–0:08 · Placa con el logo.
export const E01Apertura: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const logo = resorte(f, fps, 0.4 * fps, 18);
  const punto = interpolate(f, [1.2 * fps, 1.9 * fps], [-260, 0], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: suave});
  const bajada = resorte(f, fps, 2.2 * fps);
  return (
    <Escena fondo={C.ciruela}>
      <div style={{position: 'absolute', inset: 0, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', fontFamily: SANS}}>
        <div style={{fontSize: 220, fontWeight: 800, letterSpacing: -8, color: C.blanco, scale: String(0.9 + 0.1 * logo), opacity: logo}}>
          EzBox<span style={{display: 'inline-block', color: C.verde, translate: `0px ${punto}px`}}>.</span>
        </div>
        <div style={{fontSize: 48, fontWeight: 500, color: 'rgba(255,255,255,0.8)', opacity: bajada, translate: `0px ${(1 - bajada) * 20}px`}}>
          Inventario simple · por BoxCo
        </div>
      </div>
      <Hablante nombre="Maite Natali" rol="Product Owner" en={2.5} dur={5} claro />
    </Escena>
  );
};
