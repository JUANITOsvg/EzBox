# Storyboard — video demo EzBox (10:00 · 1920×1080 · 30 fps · sin voz)

Sigue los bloques y tiempos de `documents/GUION_VIDEO.md`: Maite (0:00–3:20), Tomás (3:20–6:40), Juan (6:40–10:00).
Cada escena deja 1 s de respiro al inicio y al final para cortar la voz. Textos en pantalla: máximo 8 palabras.
Paleta de `Tema.kt`: Ciruela #3D0050, Lavanda #F5EDF8, Verde #0E9F6E, Ámbar #9A5B00, Rojo #E0151F.

| # | Tiempo | Dur. | Requisitos | Contenido visual | Texto en pantalla | Voz (s) | Quién |
|---|---|---|---|---|---|---|---|
| 1 | 0:00–0:08 | 8 s | C32 | Logo EzBox animado (punto verde que "cae" en su lugar) | EzBox · Inventario simple | 6 | Maite |
| 2 | 0:08–0:50 | 42 s | C01 | Motion graphics: planilla de papel → PC lejana → doble carga; contadores de error | Anotar dos veces genera errores | 40 | Maite |
| 3 | 0:50–1:40 | 50 s | C02, C03 | Tarjeta "Operario" con íconos (de pie, guantes, una mano, Wi-Fi intermitente) → "¿Por qué móvil?": cámara · local · sincronización | El sistema va a la mercadería | 48 | Maite |
| 4 | 1:40–2:30 | 50 s | C04 | Cadena animada Problema → Usuario → Solución → Valor; comparación en texto con BoxHero y Sortly (sin logos ni capturas) | Circuito corto, un perfil, sin conexión | 48 | Maite |
| 5 | 2:30–3:20 | 50 s | C05, C06, C07 | Dos columnas Alcance / Fuera de alcance; tarjetas RF01–RF04 con su criterio de aceptación; RNF con métrica | Cuatro requisitos, todos verificables | 48 | Maite |
| 6 | 3:20–4:05 | 45 s | C08, C09 | Figura 1 (flujo) recorrida con zoom; recorrido por `Figma/EzBox-vistas.png` (componentes y estados: carga, contenido, vacío, error, offline); contador de interacciones 1-2-3-4 (máx. 5) | Cuatro toques, con guantes | 43 | Tomás |
| 7 | 4:05–4:25 | 20 s | C16, C26, C30, C13 | **Captura 01** (emulador): primer inicio sin red → aviso; contraseña errónea → error; ingreso | RF01 · Iniciar sesión | 23 | Tomás |
| 8 | 4:25–5:05 | 40 s | C17, C28, C22, C19, C29 | **Captura 02**: Egreso → la cámara camina hacia el QR → lectura → 3 → ✓ → stock 10→7 → SINCRONIZADO → detalle. Zoom a la cámara y al stock | RF02 · Egreso escaneando | 38 | Tomás |
| 9 | 5:05–5:40 | 35 s | C26, C30 | **Captura 03**: 11 > stock → bloqueo con disponible y última sincronización; código fuera del catálogo → «Artículo no registrado». **Captura 05** (fragmento): permiso de cámara rechazado → ingreso manual | La app previene, no castiga | 33 | Tomás |
| 10 | 5:40–6:10 | 30 s | C18, C21, C30 | **Captura 04**: Inventario → búsqueda → ficha; Historial → detalle; filtro «Requiere revisión» vacío | RF03 · Stock e historial | 28 | Tomás |
| 11 | 6:10–6:40 | 30 s | C27, C24, C13 | **Captura 06**: modo avión → Offline → egreso 3 (7→4) PENDIENTE → cierre forzado y reapertura → sigue PENDIENTE y con sesión | Sin señal, sigue trabajando | 28 | Tomás |
| 12 | 6:40–7:40 | 60 s | C19, C13, C29 | **Capturas 07a–d** en pantalla dividida (Juan: emulador, Pedro: teléfono). Contador central animado 7 → 4 → 1 → −2; la marca «REVISIÓN» viaja del servidor al teléfono | RF04 · Dos dispositivos, un conflicto | 58 | Juan |
| 13 | 7:40–8:30 | 50 s | C10, C11, C12, C20–C25 | Diagrama de capas animado armado desde los paquetes reales (`presentation / domain / data`) + fragmentos reales: `RegistrarMovimiento`, ViewModel con `StateFlow`, `@Entity` de Room, `EzBoxApi` (Retrofit), `SyncWork`. Figura 2 de cierre | MVVM + Clean, en tres capas | 48 | Juan |
| 14 | 8:30–9:05 | 35 s | C10, C11 | Figura 3 (topología) + tres decisiones con código real del servidor: UUID idempotente (DUPLICADO), `UPDATE … RETURNING` atómico, JWT → 401 | Idempotente, atómico y con token | 33 | Juan |
| 15 | 9:05–9:40 | 35 s | C31, C07 | Contadores: 59 pruebas pasan, 0 fallas (21 app, 7 e2e, 5 sin conexión, 26 servidor); RNF medidos; limitaciones conocidas | 59 pruebas en verde, cero fallas | 30 | Juan |
| 16 | 9:40–10:00 | 20 s | C14, C15, C32 | Checklist C01–C32 tildándose; repo `github.com/JUANITOsvg/EzBox` con GitFlow (main · develop · feature/* · fix/*) y 9 PR; tres nombres y roles | Problema resuelto, en el depósito | 14 | Juan |

## Capturas disponibles (todas reales, en `capturas-crudas/`)

| Captura | Dispositivo | Qué muestra |
|---|---|---|
| 01 | Emulador | Primer inicio sin red, contraseña errónea, ingreso de Juan |
| 02 | Emulador | Egreso de 3 con la cámara (caminata hacia el QR), 10→7, sincronizado, detalle |
| 03 | Emulador | Egreso de 11 bloqueado; código 7790001999998 «Artículo no registrado» |
| 04 | Emulador | Inventario, búsqueda, ficha, historial, detalle, filtro vacío |
| 05 | Emulador | Permiso de cámara rechazado → ingreso manual → artículo encontrado |
| 06 | Emulador | Modo avión, egreso offline 7→4 PENDIENTE, cierre forzado y reapertura |
| 07a | Teléfono (moto g75) | Pedro sin red saca 6 (conocía 7): stock local 1 |
| 07b | Emulador | Juan recupera la red: su pendiente se sincroniza |
| 07c | Teléfono | Pedro recupera la red: «REVISIÓN», filtro y detalle «Requiere revisión» |
| 07d | Emulador | Ficha de la caja con stock −2 en el servidor |

Cada captura tiene un `.marcas.json` con el segundo exacto de cada toque y lectura (para animar toques y zooms).

## Decisiones (aprobadas)

- **Sin fotos de depósito**: los bloques de Maite van en motion graphics (íconos y tipografía).
- **Competidores**: maqueta genérica rotulada «Ejemplo ilustrativo de una plataforma de gestión», sin logos, nombres
  comerciales en la interfaz ni colores de marca; BoxHero y Sortly se nombran solo en el texto de la comparación.
- **Figma**: `Figma/EzBox-vistas.png` (vistas y estados alineados con la app).
- **Barra de estado**: se reemplaza por una barra limpia dibujada en el mockup (hora y avión coherentes con cada toma).
- **Música**: sin música, para no competir con las voces. Se puede sumar en pista aparte a −24 LUFS.
- **Tiempos de las capturas**: las esperas largas (sincronización, arranque de cámara) se aceleran o se cortan; las
  acciones van a velocidad real.
