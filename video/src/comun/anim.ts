import {Easing, interpolate, spring} from 'remotion';

/** Entrada con resorte (0 → 1) que empieza en el cuadro `desde`. */
export const resorte = (frame: number, fps: number, desde = 0, damping = 200) =>
  spring({frame: frame - desde, fps, config: {damping}, durationInFrames: Math.round(fps * 0.8)});

/** Aparece y desaparece con fundido: visible entre `desde` y `hasta` (cuadros). */
export const fundido = (frame: number, desde: number, hasta: number, dur = 10) =>
  interpolate(frame, [desde, desde + dur, hasta - dur, hasta], [0, 1, 1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.bezier(0.33, 0, 0.2, 1),
  });

export const suave = Easing.bezier(0.16, 1, 0.3, 1);
