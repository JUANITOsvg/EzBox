import React from 'react';
import {Freeze, interpolate, Sequence, Series, useCurrentFrame} from 'remotion';
import ajustes from './datos/ajustes.json';
import {ESCENAS} from './escenas';

const FPS = 30;

// El video sigue a la voz grabada: para cada escena, scripts/voces.py deja su duración nueva y un mapa de tiempo
// (segundo del video final → segundo de la escena original) con un punto en cada frase. Entre puntos la escena
// se acelera o se frena de forma pareja, así lo que aparece en pantalla cae cuando se lo nombra.
type Ajuste = {segundos: number; puntos: [number, number][]};
const AJUSTES = ajustes as unknown as Record<string, Ajuste>;
export const segundosEscena = (id: string, segundos: number) => AJUSTES[id]?.segundos ?? segundos;

const Ajustada: React.FC<{componente: React.FC; segundos: number; ajuste?: Ajuste}> = ({componente: C, segundos, ajuste}) => {
  const f = useCurrentFrame();
  if (!ajuste) return <C />;
  const total = segundos * FPS;
  const nuevo = ajuste.puntos.map((p) => p[0] * FPS);
  const original = ajuste.puntos.map((p) => p[1] * FPS);
  const cuadro = Math.min(total - 1, Math.round(interpolate(f, nuevo, original, {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'})));
  // la escena ve siempre su duración original (fundidos y comprobaciones de las demos no cambian)
  return (
    <Freeze frame={cuadro}>
      <Sequence durationInFrames={total}>
        <C />
      </Sequence>
    </Freeze>
  );
};

/** Video completo: las 16 escenas en orden, a 30 fps, al ritmo de las voces. */
export const Main: React.FC = () => (
  <Series>
    {ESCENAS.map((e) => (
      <Series.Sequence key={e.id} name={e.id} durationInFrames={Math.round(segundosEscena(e.id, e.segundos) * FPS)}>
        <Ajustada componente={e.componente} segundos={e.segundos} ajuste={AJUSTES[e.id]} />
      </Series.Sequence>
    ))}
  </Series>
);
