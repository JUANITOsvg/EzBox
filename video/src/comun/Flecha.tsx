import React from 'react';
import {interpolate, useCurrentFrame, useVideoConfig} from 'remotion';
import {C} from '../tema';
import {suave} from './anim';

/** Flecha horizontal que se dibuja de izquierda a derecha. */
export const Flecha: React.FC<{en: number; ancho: number; color?: string; style?: React.CSSProperties}> = ({en, ancho, color = C.ciruelaSuave, style}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = interpolate(f, [en * fps, (en + 0.7) * fps], [0, 1], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: suave});
  return (
    <svg width={ancho} height={40} style={{overflow: 'visible', ...style}}>
      {p > 0.02 ? (
        <line x1={0} y1={20} x2={(ancho - 16) * p} y2={20} stroke={color} strokeWidth={5} strokeLinecap="round" strokeDasharray="2 12" />
      ) : null}
      <path d={`M ${ancho - 22} 6 L ${ancho} 20 L ${ancho - 22} 34`} fill="none" stroke={color} strokeWidth={5} strokeLinecap="round" strokeLinejoin="round" opacity={p > 0.95 ? 1 : 0} />
    </svg>
  );
};
