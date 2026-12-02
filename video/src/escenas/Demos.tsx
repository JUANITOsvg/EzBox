import React from 'react';
import {Demo} from '../comun/Demo';

// Segmentos en segundos de cada toma real (public/capturas). Cada lista suma la duración de su escena.

// 2.2 · 4:05–4:25 · RF01 inicio de sesión (20 s).
export const E07Login: React.FC = () => (
  <Demo
    numero="2.2"
    seccion="Inicio de sesión"
    titulo="RF01 · Iniciar sesión"
    requisitos={['RF01', 'Errores claros', 'Estados']}
    segmentos={[
      {clip: 'escena_01', desde: 12.7, hasta: 20.8},
      {clip: 'escena_01', desde: 35.3, hasta: 40.8},
      {clip: 'escena_01', desde: 52.9, hasta: 59.3},
    ]}
    pasos={[
      {clip: 'escena_01', s: 12.8, texto: 'Primer inicio, sin conexión'},
      {clip: 'escena_01', s: 18.4, texto: 'Avisa: hace falta conexión', tono: 'alerta'},
      {clip: 'escena_01', s: 35.4, texto: 'Con red, contraseña incorrecta'},
      {clip: 'escena_01', s: 37.5, texto: 'Mensaje claro, sin bloquear', tono: 'error'},
      {clip: 'escena_01', s: 53.0, texto: 'Datos correctos'},
      {clip: 'escena_01', s: 55.0, texto: 'Adentro: la sesión queda guardada', tono: 'ok'},
    ]}
  />
);

// 2.3 · 4:25–5:05 · RF02 egreso escaneando con la cámara y sincronización (40 s).
export const E08Egreso: React.FC = () => (
  <Demo
    numero="2.3"
    seccion="Registrar un egreso"
    titulo="RF02 · Egreso escaneando"
    requisitos={['RF02', 'Cámara', 'StateFlow', 'RF04']}
    segmentos={[
      {clip: 'escena_02', desde: 0, hasta: 6.8},
      {clip: 'escena_02', desde: 11.55, hasta: 29.5},
      {clip: 'escena_02', desde: 30.0, hasta: 45.25},
    ]}
    interacciones={[
      {clip: 'escena_02', s: 4.7},
      {clip: 'escena_02', s: 18.0},
      {clip: 'escena_02', s: 22.2},
      {clip: 'escena_02', s: 25.7},
    ]}
    pasos={[
      {clip: 'escena_02', s: 3.6, texto: 'Toca Egreso'},
      {clip: 'escena_02', s: 5.2, texto: 'Se abre el escáner'},
      {clip: 'escena_02', s: 12.5, texto: 'Apunta a la caja'},
      {clip: 'escena_02', s: 18.0, texto: 'La cámara lee el código', tono: 'ok'},
      {clip: 'escena_02', s: 22.0, texto: 'Escribe 3 y confirma'},
      {clip: 'escena_02', s: 26.0, texto: 'Stock: de 10 a 7', tono: 'ok'},
      {clip: 'escena_02', s: 32.9, texto: 'Historial: ya sincronizado', tono: 'ok'},
      {clip: 'escena_02', s: 39.4, texto: 'Detalle: quién, cuándo, qué dispositivo'},
    ]}
    zooms={[
      {clip: 'escena_02', s: 12.6, dur: 5.8, escala: 1.3, x: 0.5, y: 0.32},
      {clip: 'escena_02', s: 26.0, dur: 3.4, escala: 1.4, x: 0.5, y: 0.86},
      {clip: 'escena_02', s: 33.2, dur: 4.2, escala: 1.45, x: 0.8, y: 0.27},
    ]}
  />
);

// 2.4 · 5:05–5:40 · Prevención de errores: stock insuficiente, código fuera del catálogo y permiso de cámara (35 s).
export const E09Errores: React.FC = () => (
  <Demo
    numero="2.4"
    seccion="Prevención de errores"
    titulo="La app previene, no castiga"
    requisitos={['RF02', 'Errores', 'Permiso rechazado']}
    segmentos={[
      {clip: 'escena_03', desde: 13.5, hasta: 29.0},
      {clip: 'escena_03', desde: 62.0, hasta: 74.0, vel: 3},
      {clip: 'escena_03', desde: 74.0, hasta: 81.5},
      {clip: 'escena_05', desde: 8.0, hasta: 12.5},
      {clip: 'escena_05', desde: 20.5, hasta: 24.0},
    ]}
    pasos={[
      {clip: 'escena_03', s: 14.0, texto: 'Escanea la misma caja'},
      {clip: 'escena_03', s: 20.3, texto: 'Escribe 11 en lugar de 1'},
      {clip: 'escena_03', s: 25.1, texto: 'Bloqueado: hay 7 disponibles', tono: 'error'},
      {clip: 'escena_03', s: 62.1, texto: 'Código fuera del catálogo'},
      {clip: 'escena_03', s: 76.7, texto: 'Artículo no registrado: no avanza', tono: 'error'},
      {clip: 'escena_05', s: 8.1, texto: 'Sin permiso de cámara', tono: 'alerta'},
      {clip: 'escena_05', s: 20.6, texto: 'Sigue con ingreso manual', tono: 'ok'},
    ]}
    zooms={[
      {clip: 'escena_03', s: 25.2, dur: 3.6, escala: 1.4, x: 0.5, y: 0.72},
      {clip: 'escena_03', s: 76.8, dur: 4.4, escala: 1.4, x: 0.5, y: 0.82},
    ]}
  />
);

// 2.5 · 5:40–6:10 · RF03 consultas: inventario, ficha, historial, detalle y filtro (30 s).
export const E10Consultas: React.FC = () => (
  <Demo
    numero="2.5"
    seccion="Consultas: stock e historial"
    titulo="RF03 · Stock e historial"
    requisitos={['RF03', 'Navegación', 'Estado vacío']}
    segmentos={[
      {clip: 'escena_04', desde: 2.5, hasta: 9.0},
      {clip: 'escena_04', desde: 12.0, hasta: 15.0},
      {clip: 'escena_04', desde: 19.0, hasta: 25.0},
      {clip: 'escena_04', desde: 32.2, hasta: 42.2},
      {clip: 'escena_04', desde: 51.5, hasta: 56.0},
    ]}
    pasos={[
      {clip: 'escena_04', s: 4.4, texto: 'Stock de cada artículo'},
      {clip: 'escena_04', s: 12.1, texto: 'Busca por nombre o código'},
      {clip: 'escena_04', s: 19.9, texto: 'Ficha: confirmado y pendientes'},
      {clip: 'escena_04', s: 32.8, texto: 'Historial: el más reciente primero'},
      {clip: 'escena_04', s: 39.4, texto: 'Detalle: no se edita ni borra'},
      {clip: 'escena_04', s: 52.2, texto: 'Filtro «requiere revisión»: vacío', tono: 'ok'},
    ]}
  />
);

// 2.6 · 6:10–6:40 · RF04 sin conexión y persistencia al cerrar la app (30 s).
export const E11SinConexion: React.FC = () => (
  <Demo
    numero="2.6"
    seccion="Sin conexión"
    titulo="Sin señal, sigue trabajando"
    requisitos={['RF04', 'Offline first', 'Room']}
    segmentos={[
      {clip: 'escena_06', desde: 1.5, hasta: 6.5},
      {clip: 'escena_06', desde: 18.5, hasta: 30.5},
      {clip: 'escena_06', desde: 36.0, hasta: 39.5},
      {clip: 'escena_06', desde: 41.5, hasta: 47.0},
      {clip: 'escena_06', desde: 51.8, hasta: 55.8},
    ]}
    pasos={[
      {clip: 'escena_06', s: 2.5, texto: 'Modo avión: sin señal', tono: 'alerta'},
      {clip: 'escena_06', s: 18.6, texto: 'La cámara lee igual'},
      {clip: 'escena_06', s: 25.0, texto: 'Egreso de 3: stock de 7 a 4'},
      {clip: 'escena_06', s: 36.4, texto: 'Queda PENDIENTE en el teléfono', tono: 'alerta'},
      {clip: 'escena_06', s: 41.9, texto: 'Cierre forzado de la app'},
      {clip: 'escena_06', s: 52.2, texto: 'Al volver, el pendiente sigue', tono: 'ok'},
    ]}
    zooms={[{clip: 'escena_06', s: 36.6, dur: 2.9, escala: 1.45, x: 0.8, y: 0.27}]}
  />
);
