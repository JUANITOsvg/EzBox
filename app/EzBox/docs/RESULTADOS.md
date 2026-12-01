# Resultados de validación

Ejecución del 1 de diciembre de 2026 sobre el circuito completo: app Android ↔ servidor Spring Boot ↔ PostgreSQL 16,
con la base inicializada por `db/init.sql`.

**Cómo se ejecutó**

- **Servidor y base**: el servidor corrió como jar, con las mismas variables que usa Docker Compose.
- **App**: corrió en la JVM con Robolectric, usando sus repositorios, Room, DataStore, Retrofit y WorkManager reales.
- **Cortes de red**: se simularon con un proxy controlable entre la app y el servidor. El proxy rechaza conexiones
  (modo avión o servidor apagado) o deja pasar el pedido y corta antes de la respuesta (corte durante el envío).

- **Docker** (29.1): se levantó el stack con el `docker-compose.yml` del repositorio y se corrió la app contra él.
  Las pruebas del servidor también corrieron con Testcontainers.

**Emulador (1 de diciembre de 2026, segunda corrida).** Pixel 6 virtual, Android 17 (API 37, x86_64, KVM). Se
midieron RNF01 y RNF03, se forzó el cierre de la app y se reinició el emulador con pendientes (RNF04), la app se
comunicó con el servidor por 10.0.2.2 (R9) y se leyeron 20 códigos con ML Kit en el dispositivo (R1, imágenes
generadas). **Sigue pendiente** la lectura con la cámara real y la prueba en un dispositivo físico.

| Conjunto | Pruebas | Resultado |
|---|---|---|
| Integración del backend (`servidor/src/test`), con Testcontainers sobre Docker 29 y con PostgreSQL local | 26 | 26 pasan en ambos modos |
| Unitarias de la app (dominio y contrato de la API) | 13 | 13 pasan |
| Mediciones locales (`sharedTest/RendimientoLocalTest`, en la JVM) | 2 | 2 pasan |
| Punta a punta app ↔ servidor real (`e2e/CircuitoCompletoTest`) | 8 | 8 pasan con el servidor como jar y 8 pasan contra el stack de `docker compose` |
| Sin conexión app ↔ proxy ↔ servidor real (`e2e/SinConexionTest`) | 5 | 5 pasan |
| Recorrido de las vistas con capturas (`e2e/CapturasTest`) | 1 | pasa (13 capturas en `docs/capturas`) |
| Mediciones en el emulador (`RendimientoLocalTest`, `connectedDebugAndroidTest`) | 2 | 2 pasan |
| Lectura de 20 códigos con ML Kit en el emulador (`androidTest/LecturaCodigosTest`) | 1 | pasa |
| Cierre forzado y reinicio del emulador (`scripts/reinicio-emulador.sh`) | 2 fases | pasa |
| App en el emulador ↔ servidor en 10.0.2.2 (`androidTest/ConexionServidorTest`) | 1 | pasa |
| Teléfono físico (moto g75 5G, Android 16): `connectedDebugAndroidTest` completo | 3 | 3 pasan |
| Teléfono físico ↔ servidor por la red local (`ConexionServidorTest`) | 1 | pasa |

## Entorno de ejecución con Docker Compose

| Verificación | Resultado |
|---|---|
| `docker compose up --wait` con `.env` creado desde `.env.example` | `db` y `servidor` quedan *running (healthy)* |
| `init.sql` en el primer arranque | Tablas creadas, 7 artículos, contraseñas con BCrypt (`$2b$10$…`), stock igual a la suma de los movimientos |
| Reinicio del stack | Los datos persisten en el volumen y `init.sql` no se vuelve a ejecutar (siguen siendo 7 artículos) |
| API con `curl` | 401 sin token, con credenciales inválidas y con el usuario inactivo; login 200 con `expiraEn: 86400` |
| Lote del ejemplo del documento | Egreso ACEPTADO con `requiereRevision: true`; artículo 99 RECHAZADO con `ARTICULO_INEXISTENTE`. El reenvío vuelve DUPLICADO, el lote mal formado da 400 y el código inexistente 404 |
| App contra el stack | `CircuitoCompletoTest`: 8 de 8 (P06, P07, P08, P10, P13 con `EZBOX_JWT_VIGENCIA=30s`, R6, RNF08 483 ms y caso 5) |
| Seguridad del contenedor | El servidor corre como usuario sin privilegios (`ezbox`) y los logs registran intentos fallidos, lotes y marcas de revisión sin contraseñas ni tokens |

## Plan de pruebas (P01–P13)

| Caso | Resultado | Evidencia |
|---|---|---|
| P01 RF02 Egreso válido | **Pasa** | `RegistrarMovimientoTest`: stock 10, egreso 3 → PENDIENTE, stock mostrado 7, en el historial. Capturas 04–05 contra el servidor. |
| P02 RF02 Cantidad inválida | **Pasa** | `RegistrarMovimientoTest`: vacía, 0, −1, 2,5, 2.5, texto y desbordamiento → error de validación, no se registra. |
| P03 RF02 Egreso mayor al stock | **Pasa** | `RegistrarMovimientoTest` (stock 10, egreso 11) y captura 06: bloquea e informa el stock disponible y la última sincronización. |
| P04 RF02 Código no registrado o ilegible | **Pasa** (no registrado) / **Pasa en emulador** (código dañado) / **Pendiente** con cámara | Captura 07 y `caso5_…`: si no está en el catálogo local se consulta `GET /articulos/{codigo}`; si tampoco existe, «Artículo no registrado» sin permitir el movimiento. `LecturaCodigosTest`: con rayón y mancha se leen 18 de 20 (fallan los 2 QR, sin lectura errónea). Falta con la cámara real (R1). |
| P05 RF03 Consulta sin conexión | **Pasa** | `SinConexionTest.p05_…`: sin red, el indicador pasa a offline. Funcionan la consulta de stock por lista y por código, el historial (el más reciente primero) y el filtro «requiere revisión». Un registro queda PENDIENTE y el stock mostrado lo incluye. Intentar sincronizar no pierde nada. |
| P06 RF04 Sincronización | **Pasa** | `p06_…`: 5 pendientes pasan a SINCRONIZADO y el stock del servidor y el confirmado local suben en 5. |
| P07 RF04 Corte durante el envío | **Pasa** | `SinConexionTest.p07_…`: el proxy corta la conexión después de que el servidor registró el lote; los 3 movimientos siguen PENDIENTES. Al restablecerse la red vuelven DUPLICADO y el stock cambia una sola vez. |
| P08 RF04 Dos dispositivos | **Pasa** | `ReglasDeConsistenciaIT` (stock 10, A −3, B −8 → −1; marcado el último) y `p08_…`: la marca «requiere revisión» llega a la app que envió el último egreso y aparece en el filtro. |
| P09 RF04 Reenvío de un lote | **Pasa** | `ReglasDeConsistenciaIT`: el segundo envío responde DUPLICADO en todos y el stock cambia una sola vez. |
| P10 RF01 Autenticación | **Pasa** | `p10_…` y `AutenticacionIT`: credenciales válidas entran y descargan el catálogo; inválidas e inactivo no acceden. `SinConexionTest.p10_…`: el primer inicio sin conexión informa que se requiere conexión y no pasa al menú. |
| P11 RF01 Acceso a la API | **Pasa** | `AccesoApiIT`: sin token, vencido, alterado y con firma de otra clave → 401 en los 4 endpoints, sin registrar nada. |
| P12 RNF06 Concurrencia en el servidor | **Pasa** | `ConcurrenciaIT`, 5 repeticiones: 12 hilos × 5 lotes × 10 movimientos más reenvíos simultáneos. El stock final es la suma exacta en todas. El mismo UUID enviado por 8 hilos se registra una sola vez (3 repeticiones). |
| P13 RF01 Sesión vencida con pendientes | **Pasa** | `p13_…` con el servidor en `EZBOX_JWT_VIGENCIA=30s`: después del vencimiento real el servidor responde 401, los movimientos siguen PENDIENTES y se sincronizan al volver a iniciar sesión. |

## Riesgos técnicos (R1–R9)

| Riesgo | Estado | Evidencia |
|---|---|---|
| R1 Lectura de códigos | **Validado en emulador** (decodificación) / **Pendiente** con cámara | `LecturaCodigosTest`: 20 códigos (6 EAN-13, 3 EAN-8, 3 UPC-A, 4 Code 128, 2 Code 39, 2 QR) generados y leídos con el mismo lector de ML Kit que usa la cámara. Ver la tabla de lectura. Falta la cámara real con códigos impresos y en pantalla. Si el dispositivo no tiene cámara o ML Kit no inicia, la app no se cierra y ofrece el ingreso manual. |
| R2 Corte durante la sincronización | **Validado** | P07: 0 perdidos y 0 duplicados con un corte real de la conexión durante el envío. R4: los pendientes se conservan al cerrar. |
| R3 Dos dispositivos sin conexión | **Validado** | P08. |
| R4 Persistencia al cerrar o reiniciar | **Validado** | `SinConexionTest.r4_…` en la JVM y `scripts/reinicio-emulador.sh` en el emulador: 5 pendientes guardados en la base real de la app siguen PENDIENTES después de `am force-stop` y `adb reboot`. |
| R5 Token vencido sin conexión | **Validado** | P13, con un vencimiento real a los 30 s. |
| R6 API sin protección | **Validado** | P11 y `r6_…`. |
| R7 Tiempo de sincronización | **Validado en JVM** | 30 pendientes: 458, 474 y 581 ms en tres corridas (límite 5 s). |
| R8 Lotes simultáneos | **Validado** | P12. |
| R9 Comunicación en el entorno de desarrollo | **Validado** | La app se comunicó por HTTP con el servidor levantado con Docker Compose (circuito completo, 8 de 8). `network_security_config.xml` permite HTTP hacia 10.0.2.2 y la IP de la red local. Desde el emulador (10.0.2.2) y desde un teléfono físico en la misma red Wi-Fi (`http://<IP del equipo>:8080/`): `ConexionServidorTest` inicia sesión, sincroniza y busca un artículo. |

## Requisitos no funcionales

| Requisito | Estado | Detalle |
|---|---|---|
| RNF01 Tiempo de respuesta | **Cumple** (JVM y emulador) | 20 repeticiones con 1000 artículos (límite 2000 ms). Emulador: consulta por código máx. 1 ms, guardar un movimiento máx. 1 ms, listar 1000 con stock máx. 12 ms. JVM: 29, 18 y 162 ms. |
| RNF02 Usabilidad | **Cumple** | Elegir ingreso o egreso → escanear → indicar la cantidad → confirmar: 4 interacciones (máximo 5). El campo de cantidad arranca vacío y con foco, y no hay pasos extra. |
| RNF03 Almacenamiento local | **Cumple** (JVM y emulador) | 30 movimientos en 9–13 ms en el emulador y 66 ms en la JVM (límite 5 s), todos disponibles tras cerrar y reabrir la base. |
| RNF04 Persistencia offline | **Cumple** (JVM y emulador) | Ver R4. |
| RNF05 Seguridad | **Cumple** | JWT HS256 de 24 h, BCrypt, 401 en todos los endpoints salvo el login (P11) y usuario tomado del token. HTTP solo hacia el entorno local; HTTPS para cualquier otro host. |
| RNF06 Consistencia | **Cumple** | P09 y P12. En cada prueba el stock coincide con la suma de los movimientos aceptados. |
| RNF07 Tolerancia a fallos | **Cumple** | `SinConexionTest.rnf07_…`: con el servidor inaccesible, `SyncWorker` devuelve `retry()` (WorkManager aplica la espera exponencial) y nada se pierde; al restablecerse devuelve `success()` y sincroniza. P07 cubre el corte durante el envío. |
| RNF08 Tiempo de sincronización | **Cumple en JVM** | Ver R7. |

## Lectura de códigos en el emulador (R1)

`LecturaCodigosTest`, 20 códigos por condición. Las imágenes se generan con ZXing sobre un fondo gris de 960×720
y se leen con `crearLector()` (las mismas opciones que la cámara). Tiempo por lectura: mediana 115–122 ms, máximo 145 ms.

| Condición | Leídos | Fallas |
|---|---|---|
| Normal | 20/20 | — |
| Poca luz (35 % del brillo) | 20/20 | — |
| Sobreexpuesta | 20/20 | — |
| Inclinada 15° | 20/20 | — |
| Con ruido | 20/20 | — |
| Girada 90° | 19/20 | Code 39 `EZ-0001` leído como `EZ70001` (lectura errónea) |
| Dañada (rayón y mancha) | 18/20 | Los 2 QR, sin lectura |
| Desenfocada | 14/20 | Code 128 y Code 39, sin lectura |
| Lejos (30 % del tamaño, menos de 2 px por barra) | 6/20 | Solo leen QR, EAN-13 y EAN-8 cercanos al límite |

En el teléfono físico el mismo lote da los mismos resultados, con lecturas de mediana 27–32 ms.

**Cámara real (teléfono físico).** QR `EZBOX-SP-ERG1` en pantalla: 3 de 3 lecturas correctas, ML Kit 33–50 ms,
1,1 a 3,8 s desde que se abre el escáner (incluye apuntar). Falta el lote completo de 20 códigos impresos con la
cámara (`docs/codigos-prueba/codigos-prueba.html`).

Normal, poca luz e inclinada son obligatorias en la prueba; las demás se informan. Code 39 no lleva dígito verificador:
conviene preferir EAN/UPC, Code 128 o QR en las etiquetas propias.

## Errores encontrados durante la validación (corregidos)

- **Inicio antes del catálogo.** Inicio aparecía antes de terminar la descarga del catálogo, y un escaneo inmediato
  daba «artículo no registrado». Ahora la UI pasa a Inicio recién con el catálogo descargado.
- **Base recreada con cursor viejo.** Si la base local se recreaba (por ejemplo, por una migración) pero DataStore
  conservaba el cursor de sincronización, la descarga incremental dejaba el catálogo incompleto. Ahora se descarga
  todo cuando la base local está vacía.
- **Actividad de hoy.** Contaba también los movimientos de otros operarios; ahora cuenta solo los del operario
  con sesión.
- **Escáner sin cámara.** Sin cámara o sin ML Kit, el escáner podía cerrar la app; ahora queda el ingreso manual.
- **Puerto 5432 ocupado.** `docker compose up` fallaba si el equipo ya tenía PostgreSQL en el 5432. Ahora la base
  no publica su puerto: el servidor la usa por la red interna.
- **Testcontainers y Docker 29.** Testcontainers 1.19 (el que trae Spring Boot 3.3) no funcionaba con Docker 29:
  usa la API 1.32 y Docker exige como mínimo la 1.44. Se actualizó a 1.21.4.
- **Servidor sin healthcheck.** Se agregó, así `docker compose up --wait` espera a que esté listo.
- **EAN-13 que empieza con 0.** ML Kit lo informa como UPC-A de 12 dígitos (`196800411204`), y el artículo aparecía
  como no registrado. Ahora la búsqueda prueba las dos formas. Encontrado con `LecturaCodigosTest`.
- **Código semilla inválido.** `0196800411205` tenía mal el dígito verificador; el correcto es `0196800411204`.
- **Aviso de error de lectura.** El escáner nunca mostraba «No se pudo leer el código»: el error de ML Kit no llegaba
  a la vista.

## Pendientes para el equipo

1. **Lectura con cámara (R1).** Lote completo de 20 códigos impresos, en pantalla y dañados, con distintas condiciones
   de luz y distancias (hoja en `docs/codigos-prueba`; lecturas en `adb logcat -s EzBoxMedicion`).
