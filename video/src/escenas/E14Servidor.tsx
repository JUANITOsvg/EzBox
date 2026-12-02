import React from 'react';
import {Img, staticFile, useCurrentFrame, useVideoConfig} from 'remotion';
import {fundido} from '../comun/anim';
import {Codigo} from '../comun/Codigo';
import {Escena} from '../comun/Escena';
import {Pasos, Requisitos, Seccion, Titulo} from '../comun/Textos';
import {ATOMICO, IDEMPOTENCIA, TOKEN} from '../datos/codigo';
import {C, SANS} from '../tema';

// 3.3 · 8:30–9:05 · Servidor y seguridad: topología (Figura 3) y tres decisiones con el código real.
export const E14Servidor: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const panel = (a: number, b: number) => ({position: 'absolute' as const, left: 820, top: 170, width: 1010, opacity: fundido(f, a * fps, b * fps, 12)});
  return (
    <Escena>
      <Seccion numero="3.3" texto="Servidor y seguridad" />
      <Titulo en={0.6} tam={60} style={{position: 'absolute', left: 96, top: 150, width: 680}}>
        Idempotente, atómico y con token
      </Titulo>
      <Pasos
        style={{position: 'absolute', left: 96, top: 380, width: 680}}
        pasos={[
          {en: 1.5, texto: 'Spring Boot · PostgreSQL · Docker'},
          {en: 9, texto: '1. Reenviar no duplica: DUPLICADO', tono: 'ok'},
          {en: 17, texto: '2. UPDATE atómico: nadie pisa a nadie', tono: 'ok'},
          {en: 25, texto: '3. Sin token válido: 401', tono: 'ok'},
        ]}
      />
      <div style={{...panel(0.5, 9.2), display: 'flex', flexDirection: 'column', gap: 18}}>
        <Img src={staticFile('figuras/fig3_topologia.png')} style={{width: 1010, borderRadius: 20, background: C.blanco, border: `2px solid ${C.borde}`}} />
        <div style={{fontFamily: SANS, fontSize: 22, color: C.textoSuave}}>Figura 3 · Topología: teléfonos, API REST y PostgreSQL</div>
      </div>
      <div style={panel(9, 17.2)}>
        <Codigo en={9} resaltar={[2, 3, 10, 12]} resaltarEn={10.5} archivo="servidor · movimientos/Movimientos.kt" codigo={IDEMPOTENCIA} tam={21} />
      </div>
      <div style={panel(17, 25.2)}>
        <Codigo en={17} resaltar={[7, 8, 10, 14]} resaltarEn={18.5} archivo="servidor · movimientos/Movimientos.kt" codigo={ATOMICO} tam={19} />
      </div>
      <div style={panel(25, 35)}>
        <Codigo en={25} resaltar={[6, 10, 15]} resaltarEn={26.5} archivo="servidor · MovimientoController y config/Configuracion.kt" codigo={TOKEN} tam={19} />
      </div>
      <Requisitos items={['RNF05 Seguridad', 'RNF06 Consistencia']} />
    </Escena>
  );
};
