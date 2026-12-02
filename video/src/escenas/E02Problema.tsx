import {AlertTriangle, ClipboardList, Footprints, Monitor, SearchX} from 'lucide-react';
import React from 'react';
import {useCurrentFrame, useVideoConfig} from 'remotion';
import {resorte} from '../comun/anim';
import {Escena} from '../comun/Escena';
import {Flecha} from '../comun/Flecha';
import {Seccion, Tarjeta, Titulo} from '../comun/Textos';
import {C, SANS} from '../tema';

// 1.1 · 0:08–0:50 · El problema: doble registro, errores y falta de trazabilidad.
export const E02Problema: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const doble = resorte(f, fps, 17 * fps, 12);
  const desfase = resorte(f, fps, 28 * fps);
  return (
    <Escena>
      <Seccion numero="1.1" texto="El problema" />
      <Titulo en={1} style={{position: 'absolute', left: 96, top: 150, width: 1500}}>
        Anotar dos veces genera errores
      </Titulo>

      <div style={{position: 'absolute', left: 96, top: 330, display: 'flex', alignItems: 'center', gap: 28}}>
        <Tarjeta en={4} icono={<ClipboardList size={44} />} titulo="Anota en papel" bajada="junto a la mercadería" style={{width: 520}} />
        <div style={{display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10}}>
          <Footprints size={40} color={C.ciruelaSuave} style={{opacity: resorte(f, fps, 9 * fps)}} />
          <Flecha en={9} ancho={240} />
          <div
            style={{
              fontFamily: SANS,
              fontSize: 26,
              fontWeight: 700,
              color: C.ambar,
              background: C.ambarFondo,
              borderRadius: 999,
              padding: '6px 18px',
              opacity: doble,
              scale: String(0.8 + 0.2 * doble),
            }}
          >
            Doble trabajo
          </div>
        </div>
        <Tarjeta en={13} icono={<Monitor size={44} />} titulo="Lo carga en la PC" bajada="lejos del depósito" style={{width: 520}} />
      </div>

      <div style={{position: 'absolute', left: 96, top: 640, display: 'flex', gap: 28}}>
        <Tarjeta en={21} color={C.rojo} icono={<AlertTriangle size={44} />} titulo="Errores de carga" style={{width: 500}} />
        <Tarjeta en={24.5} color={C.rojo} icono={<span style={{fontFamily: SANS, fontWeight: 800, fontSize: 30}}>≠</span>} titulo="Stock registrado ≠ real" style={{width: 560}} />
        <Tarjeta en={30} color={C.rojo} icono={<SearchX size={44} />} titulo="¿Quién movió qué, y cuándo?" style={{width: 560}} />
      </div>

      <div
        style={{
          position: 'absolute',
          left: 96,
          top: 850,
          display: 'flex',
          gap: 40,
          fontFamily: SANS,
          fontSize: 30,
          fontWeight: 600,
          color: C.textoSuave,
          opacity: desfase,
        }}
      >
        <span>
          Registrado: <b style={{color: C.texto}}>10</b>
        </span>
        <span>
          En la estantería: <b style={{color: C.rojo}}>7</b>
        </span>
      </div>
    </Escena>
  );
};
