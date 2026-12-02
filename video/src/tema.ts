// Paleta tomada de app/EzBox/android/.../presentation/theme/Tema.kt (EzColor).
import {loadFont as cargarInter} from '@remotion/google-fonts/Inter';
import {loadFont as cargarMono} from '@remotion/google-fonts/JetBrainsMono';

export const C = {
  ciruela: '#3D0050',
  ciruelaSuave: '#5B2A6E',
  lavanda: '#F5EDF8',
  verde: '#0E9F6E',
  verdeFondo: '#EDFAF4',
  ambar: '#9A5B00',
  ambarFondo: '#FFF6E5',
  rojo: '#E0151F',
  texto: '#16121A',
  textoSuave: '#6E6875',
  borde: '#E6E2EA',
  lineaEscaner: '#FF5A1F',
  blanco: '#FFFFFF',
};

export const {fontFamily: SANS} = cargarInter('normal', {weights: ['400', '500', '600', '700', '800'], subsets: ['latin']});
export const {fontFamily: MONO} = cargarMono('normal', {weights: ['400', '600'], subsets: ['latin']});

export const FPS = 30;
