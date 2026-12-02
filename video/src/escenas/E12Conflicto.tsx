import {Server} from 'lucide-react';
import React from 'react';
import {useCurrentFrame, useVideoConfig} from 'remotion';
import {resorte} from '../comun/anim';
import {Escena} from '../comun/Escena';
import {aEscena, Segmento, Telefono} from '../comun/Telefono';
import {Hablante, Pasos, Requisitos, Seccion} from '../comun/Textos';
import {C, SANS} from '../tema';

// Juan (emulador): pendiente sin red → recupera la red y sincroniza → ve el stock −2 en la ficha.
const JUAN: Segmento[] = [
  {clip: 'escena_07b', foto: 'fotos/07b_inicio.png', t: 0.3, dur: 30},
  {clip: 'escena_07b', desde: 0, hasta: 8.85},
  {clip: 'escena_07b', foto: 'fotos/07b_fin.png', t: 8.8, dur: 7.15},
  {clip: 'escena_07d', desde: 8.2, hasta: 22.2},
];
// Pedro (teléfono): sin red saca 6 (conocía 7) → espera → recupera la red y recibe «requiere revisión».
const PEDRO: Segmento[] = [
  {clip: 'escena_07a', desde: 1.5, hasta: 9.6},
  {clip: 'escena_07a', desde: 18.2, hasta: 21.2},
  {clip: 'escena_07a', desde: 27.5, hasta: 42.2, vel: 2.5},
  {clip: 'escena_07a', desde: 42.2, hasta: 55.22},
  {clip: 'escena_07a', foto: 'fotos/07a_fin.png', t: 55, dur: 8},
  {clip: 'escena_07c', desde: 2.0, hasta: 24.0},
];

const t = (segs: Segmento[], clip: string, s: number) => aEscena(segs, clip, s)!;
const PEDRO_CONFIRMA = t(PEDRO, 'escena_07a', 52.9);
const JUAN_SINCRONIZA = t(JUAN, 'escena_07b', 4.33);
const PEDRO_REVISION = t(PEDRO, 'escena_07c', 6.71);
const JUAN_FICHA = t(JUAN, 'escena_07d', 15.3);

const Estado: React.FC<{texto: string; color: string; fondo: string; en: number}> = ({texto, color, fondo, en}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = resorte(f, fps, en * fps, 14);
  return (
    <div style={{fontFamily: SANS, fontSize: 22, fontWeight: 700, color, background: fondo, borderRadius: 999, padding: '6px 18px', whiteSpace: 'nowrap', opacity: p, scale: String(0.85 + 0.15 * p)}}>
      {texto}
    </div>
  );
};

const Dispositivo: React.FC<{nombre: string; detalle: string; segs: Segmento[]; left: number; estados: {en: number; hasta: number; texto: string; color: string; fondo: string}[]}> = ({nombre, detalle, segs, left, estados}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const e = resorte(f, fps, 0, 20);
  const s = f / fps;
  const actual = estados.filter((x) => s >= x.en && s < x.hasta);
  return (
    <>
      <div style={{position: 'absolute', left, top: 130, width: 354, textAlign: 'center', fontFamily: SANS, opacity: e}}>
        <div style={{fontSize: 34, fontWeight: 800, color: C.texto}}>{nombre}</div>
        <div style={{fontSize: 22, fontWeight: 500, color: C.textoSuave}}>{detalle}</div>
      </div>
      <Telefono segmentos={segs} ancho={330} style={{left, top: 220, opacity: e, translate: `0px ${(1 - e) * 100}px`}} />
      <div style={{position: 'absolute', left: left - 100, top: 996, width: 554, display: 'flex', justifyContent: 'center'}}>
        {actual.map((x) => (
          <Estado key={x.texto} {...x} />
        ))}
      </div>
    </>
  );
};

// 3.1 · 6:40–7:40 · Offline-first y conflicto entre dos dispositivos (60 s).
export const E12Conflicto: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const s = f / fps;
  const stock = s < JUAN_SINCRONIZA ? 7 : s < PEDRO_REVISION - 0.6 ? 4 : -2;
  const cambio = s < JUAN_SINCRONIZA ? 0 : s < PEDRO_REVISION - 0.6 ? JUAN_SINCRONIZA : PEDRO_REVISION - 0.6;
  const pop = cambio ? resorte(f, fps, cambio * fps, 10) : 1;
  const servidor = resorte(f, fps, 0.5 * fps);
  const regla = resorte(f, fps, 50 * fps);
  return (
    <Escena>
      <Seccion numero="3.1" texto="Offline first · dos dispositivos, un conflicto" />
      <Dispositivo
        nombre="Juan"
        detalle="emulador"
        segs={JUAN}
        left={150}
        estados={[
          {en: 1, hasta: JUAN_SINCRONIZA, texto: '−3 · PENDIENTE', color: C.ambar, fondo: C.ambarFondo},
          {en: JUAN_SINCRONIZA, hasta: 99, texto: '−3 · SINCRONIZADO', color: C.verde, fondo: C.verdeFondo},
        ]}
      />
      <Dispositivo
        nombre="Pedro"
        detalle="teléfono · conocía stock 7"
        segs={PEDRO}
        left={1416}
        estados={[
          {en: PEDRO_CONFIRMA, hasta: PEDRO_REVISION, texto: '−6 · PENDIENTE', color: C.ambar, fondo: C.ambarFondo},
          {en: PEDRO_REVISION, hasta: 99, texto: '−6 · REQUIERE REVISIÓN', color: C.rojo, fondo: '#FDECEC'},
        ]}
      />
      <div style={{position: 'absolute', left: 610, top: 150, width: 700, display: 'flex', flexDirection: 'column', alignItems: 'center', fontFamily: SANS, opacity: servidor}}>
        <div style={{display: 'flex', alignItems: 'center', gap: 14, fontSize: 30, fontWeight: 700, color: C.ciruelaSuave}}>
          <Server size={36} /> Servidor · Caja de cartón
        </div>
        <div
          style={{
            fontSize: 190,
            fontWeight: 800,
            letterSpacing: -6,
            color: stock < 0 ? C.rojo : C.ciruela,
            scale: String(0.85 + 0.15 * pop),
            lineHeight: 1.1,
          }}
        >
          {stock < 0 ? `−${-stock}` : stock}
        </div>
        <div style={{fontSize: 26, color: C.textoSuave, fontWeight: 500}}>stock en el servidor</div>
      </div>
      <Pasos
        max={4}
        style={{position: 'absolute', left: 610, top: 560, width: 720}}
        pasos={[
          {en: 1.2, texto: 'Los dos conocían 7'},
          {en: 5, texto: 'Pedro, sin red, saca 6'},
          {en: PEDRO_CONFIRMA, texto: 'Válido para lo que conoce', tono: 'alerta'},
          {en: JUAN_SINCRONIZA - 0.8, texto: 'Juan reconecta: 7 − 3 = 4', tono: 'ok'},
          {en: PEDRO_REVISION - 1.2, texto: 'Pedro reconecta: 4 − 6 = −2'},
          {en: PEDRO_REVISION, texto: 'Se acepta y se marca', tono: 'error'},
          {en: JUAN_FICHA, texto: 'Todos ven el mismo −2'},
        ]}
      />
      <div
        style={{
          position: 'absolute',
          left: 560,
          right: 560,
          bottom: 60,
          textAlign: 'center',
          fontFamily: SANS,
          fontSize: 32,
          fontWeight: 800,
          color: C.ciruela,
          opacity: regla,
          translate: `0px ${(1 - regla) * 20}px`,
        }}
      >
        La app previene; el servidor registra y señala
      </div>
      <Hablante nombre="Juan Ignacio Suazo Verger" rol="Developer" en={1} dur={6} left={640} />
      <Requisitos arriba items={['RF04', 'Consistencia', 'Room', 'WorkManager']} />
    </Escena>
  );
};
