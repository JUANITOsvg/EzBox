import React from 'react';
import {Series} from 'remotion';
import {ESCENAS} from './escenas';

/** Video completo: las 16 escenas en orden, 10:00 a 30 fps. */
export const Main: React.FC = () => (
  <Series>
    {ESCENAS.map((e) => (
      <Series.Sequence key={e.id} name={e.id} durationInFrames={e.segundos * 30}>
        <e.componente />
      </Series.Sequence>
    ))}
  </Series>
);
