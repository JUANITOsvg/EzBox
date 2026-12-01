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

**Qué no se pudo ejecutar.** En este entorno no había KVM para el emulador ni cámara. Por eso no se midió en el
dispositivo virtual de Android Studio ni se probó la lectura con cámara. Esos puntos figuran como **Pendiente**.
Donde el documento pide medir en el emulador, se dejan los números de la JVM como referencia.

| Conjunto | Pruebas | Resultado |
|---|---|---|
| Integración del backend (`servidor/src/test`), con Testcontainers sobre Docker 29 y con PostgreSQL local | 26 | 26 pasan en ambos modos |
| Unitarias de la app (dominio y contrato de la API) | 13 | 13 pasan |
| Mediciones locales (`sharedTest/RendimientoLocalTest`, en la JVM) | 2 | 2 pasan |
| Punta a punta app ↔ servidor real (`e2e/CircuitoCompletoTest`) | 8 | 8 pasan con el servidor como jar y 8 pasan contra el stack de `docker compose` |
| Sin conexión app ↔ proxy ↔ servidor real (`e2e/SinConexionTest`) | 5 | 5 pasan |
| Recorrido de las vistas con capturas (`e2e/CapturasTest`) | 1 | pasa (13 capturas en `docs/capturas`) |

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
| P04 RF02 Código no registrado o ilegible | **Pasa** (no registrado) / **Pendiente** (código dañado) | Captura 07 y `caso5_…`: si no está en el catálogo local se consulta `GET /articulos/{codigo}`; si tampoco existe, «Artículo no registrado» sin permitir el movimiento. La lectura de un código dañado con la cámara queda para R1. |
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
| R1 Lectura de códigos | **Pendiente** | Requiere la cámara: 20 códigos (impresos, en pantalla y dañados) en 2 dispositivos virtuales y distintas condiciones de luz. Si el dispositivo no tiene cámara o ML Kit no inicia, la app no se cierra y ofrece el ingreso manual. |
| R2 Corte durante la sincronización | **Validado** | P07: 0 perdidos y 0 duplicados con un corte real de la conexión durante el envío. R4: los pendientes se conservan al cerrar. |
| R3 Dos dispositivos sin conexión | **Validado** | P08. |
| R4 Persistencia al cerrar o reiniciar | **Validado en JVM** | `SinConexionTest.r4_…`: 5 pendientes registrados sin red se conservan al cerrar la base y reabrir el archivo. Falta forzar el cierre de la app y reiniciar el emulador. |
| R5 Token vencido sin conexión | **Validado** | P13, con un vencimiento real a los 30 s. |
| R6 API sin protección | **Validado** | P11 y `r6_…`. |
| R7 Tiempo de sincronización | **Validado en JVM** | 30 pendientes: 458, 474 y 581 ms en tres corridas (límite 5 s). |
| R8 Lotes simultáneos | **Validado** | P12. |
| R9 Comunicación en el entorno de desarrollo | **Validado en parte** | La app se comunicó por HTTP con el servidor levantado con Docker Compose (circuito completo, 8 de 8). `network_security_config.xml` permite HTTP hacia 10.0.2.2 y la IP de la red local. Falta repetirlo desde el emulador (10.0.2.2) y desde un dispositivo físico en la misma red. |

## Requisitos no funcionales

| Requisito | Estado | Detalle |
|---|---|---|
| RNF01 Tiempo de respuesta | **Cumple en JVM** / **Pendiente** en emulador | 20 repeticiones con 1000 artículos. Consulta por código: máx. 29 ms. Guardar un movimiento: máx. 18 ms. Listar 1000 con stock: máx. 162 ms (límite 2000 ms). Repetir en el emulador con `connectedDebugAndroidTest`. |
| RNF02 Usabilidad | **Cumple** | Elegir ingreso o egreso → escanear → indicar la cantidad → confirmar: 4 interacciones (máximo 5). El campo de cantidad arranca vacío y con foco, y no hay pasos extra. |
| RNF03 Almacenamiento local | **Cumple en JVM** / **Pendiente** en emulador | 30 movimientos en 66 ms (límite 5 s), todos disponibles tras cerrar y reabrir la base. |
| RNF04 Persistencia offline | **Cumple en JVM** / **Pendiente** en emulador | Ver R4. |
| RNF05 Seguridad | **Cumple** | JWT HS256 de 24 h, BCrypt, 401 en todos los endpoints salvo el login (P11) y usuario tomado del token. HTTP solo hacia el entorno local; HTTPS para cualquier otro host. |
| RNF06 Consistencia | **Cumple** | P09 y P12. En cada prueba el stock coincide con la suma de los movimientos aceptados. |
| RNF07 Tolerancia a fallos | **Cumple** | `SinConexionTest.rnf07_…`: con el servidor inaccesible, `SyncWorker` devuelve `retry()` (WorkManager aplica la espera exponencial) y nada se pierde; al restablecerse devuelve `success()` y sincroniza. P07 cubre el corte durante el envío. |
| RNF08 Tiempo de sincronización | **Cumple en JVM** | Ver R7. |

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

## Pendientes para el equipo (requieren Docker, emulador o cámara)

1. **Mediciones en el emulador.** Con el emulador encendido, correr `cd android && ./gradlew :app:connectedDebugAndroidTest`.
   Mide RNF01 y RNF03 en el dispositivo virtual, como pide el documento.
2. **Cierre forzado y reinicio del emulador** con movimientos pendientes (RNF04).
3. **Lectura con cámara (R1).** Usar 20 códigos con distintas condiciones de luz y distancias.
4. **Dispositivo físico en la misma red (R9).** Configurar `ezbox.apiUrl` y `ezbox.hostLan` en `android/gradle.properties`.
