# Matriz de requisitos — video demo EzBox

Fuente de los requisitos: `document/TPOA_2026.pdf` (consigna del TPO, v1.0).
Fuente de "cómo funciona": `app/EzBox` (app Android, servidor y base).
Guion de voces de referencia del equipo: `document/GUION_VIDEO.md` (10:00, tres voces).

Los requisitos de la consigna se numeran **C01…C32** para no confundirlos con los riesgos técnicos R1–R9 ni con
los RF01–RF04 que ya usa el proyecto.

Estado en el código: **COMPLETO**, **PARCIAL** o **AUSENTE**. Las columnas de escena y timecode se completan en la
fase 7, después del render.

## Fase 1 — Requisitos de la consigna

### Etapa 1 · Análisis y diseño (lo que el video tiene que contar)

| ID | Requisito (consigna) | Implícito / cómo se prueba en video |
|---|---|---|
| C01 | 4.1 Problema real, en términos del usuario | Mostrar el problema antes que la tecnología (principio rector, sección 3) |
| C02 | 4.2 Usuario y contexto de uso (movimiento, una mano, conectividad intermitente, mirada de Weiser) | Mostrar al operario en su contexto |
| C03 | 4.3 Propuesta de solución y por qué móvil y no web/escritorio | Relacionar cámara, almacenamiento local y sincronización con el contexto |
| C04 | 4.4 Propuesta de valor: Problema → Usuario → Solución → Valor | Placa con la cadena completa |
| C05 | 4.5 Alcance y fuera de alcance | Placa con ambos listados |
| C06 | 4.6 Entre 3 y 4 RF con id, descripción, usuario y criterio de aceptación | RF01–RF04 en pantalla con su criterio |
| C07 | 4.7 RNF observables/verificables | RNF con su métrica medida |
| C08 | 4.8 Diseño UI/UX/CX en Figma: pantallas, navegación, jerarquía, estados | Prototipo de Figma (material externo) + app real |
| C09 | 4.9 Flujo de pantallas: entrada, pantallas, decisiones, operaciones críticas, finales | Diagrama de flujo (Figura 1 del documento) |
| C10 | 4.10 Tecnologías con justificación (Kotlin, Android, Compose, Room, Retrofit, DataStore…) | Cada tecnología con su "por qué" |
| C11 | 4.11 Arquitectura MVVM + Clean; diagrama de flujo de datos **y** de topología | Capas Presentación/Dominio/Datos y topología de infraestructura |
| C12 | 4.12 Persistencia: entidades, relaciones, datos locales; Room | Entidades reales de `Entidades.kt` |
| C13 | 4.13 Offline First: con conexión, pierde, recupera, datos desactualizados, sin datos locales; conflictos | Los cinco casos + conflicto |
| C14 | 4.14 Repositorio y forma de trabajo (URL, ramas, commits/PR) | URL del repositorio y su historia |
| C15 | 4.15 Integrantes, roles y responsabilidades | Créditos con roles; cada integrante habla |

### Etapa 2 · Implementación y entrega final (lo que el video tiene que demostrar funcionando)

| ID | Requisito (consigna) | Implícito / cómo se prueba en video |
|---|---|---|
| C16 | 7.1 RF01 Iniciar sesión contra el servidor | Login real; la sesión sigue al reabrir |
| C17 | 7.1 RF02 Registrar ingreso/egreso escaneando | Flujo completo; "las operaciones deben producir efectos reales": el stock cambia |
| C18 | 7.1 RF03 Consultar stock e historial | Inventario, ficha, historial, detalle, filtro |
| C19 | 7.1 RF04 Registrar sin conexión y sincronizar con conflictos | Modo avión → registro → reconexión → SINCRONIZADO; dos dispositivos → «requiere revisión» |
| C20 | 7.1 Kotlin, Android, Jetpack Compose | Código real + app corriendo |
| C21 | 7.1 Navegación (Navigation Compose) | Recorrido entre pantallas + `EzBoxNavegacion.kt` |
| C22 | 7.1 Estado, ViewModel, StateFlow | La UI cambia sola de PENDIENTE a SINCRONIZADO + código del ViewModel |
| C23 | 7.1 Repositorios y principios de Clean Architecture | Interfaces de dominio + implementaciones en datos |
| C24 | 7.1 Persistencia con Room | Datos sobreviven a cerrar la app (force-stop + reapertura) |
| C25 | 7.1 Retrofit para la comunicación remota | `EzBoxApi.kt` + sincronización real contra el servidor |
| C26 | 7.1 / 7.2 Manejo de errores | Cantidad inválida, egreso mayor al stock, artículo no registrado, credenciales inválidas |
| C27 | 7.1 / 7.2 Funcionamiento offline / conectividad limitada | Modo avión real en el emulador |
| C28 | 7.1 Sensores o capacidades del dispositivo cuando aporten valor | Cámara + ML Kit |
| C29 | 7.2 Navegación consistente, estado correcto, consistencia UI ↔ datos | El stock mostrado coincide con el servidor tras sincronizar |
| C30 | 7.3 Estados: carga, contenido, vacío, error, sin conectividad, permisos rechazados, recuperación | Un plano por estado |
| C31 | 7.4 Entrega técnica: README, instrucciones, arquitectura, limitaciones conocidas; validación | README + `RESULTADOS.md` + pruebas en verde + pendientes honestos |
| C32 | 7.5 Demo con la estructura Problema → Escenario → Acción → Respuesta → Valor; todos los integrantes explican | El orden de las escenas sigue esa cadena; tres voces |

Fuera del video: la sección 8 (uso de IA) se responde en la defensa oral, no requiere una escena.

## Fase 2 — Auto-descubrimiento de la app

**Ficha técnica.** `com.boxco.ezbox` · minSdk 26 · targetSdk 35 · Kotlin + Jetpack Compose (Material 3) · MVVM con
capas `presentation / domain / data` · DI manual (`di/AppContainer.kt`, sin Hilt ni Koin) · Navigation Compose
(`presentation/navigation/EzBoxNavegacion.kt`, con transiciones en `Transiciones.kt`) · Room (`AppDatabase`,
`ArticuloEntity`, `MovimientoEntity`) · DataStore (`PreferenciasStore`: sesión y cursores) · Retrofit
(`EzBoxApi`, interceptor con JWT) · WorkManager (`SyncWork`, red requerida y backoff exponencial) · CameraX +
ML Kit (`BarcodeAnalyzer`) · `AndroidConnectivityObserver` para el indicador Online/Offline.
Servidor Spring Boot 3 (Kotlin, Spring Security + JWT) sobre PostgreSQL 16, con Docker Compose.
Permiso declarado: `CAMERA` (+ `INTERNET`, `ACCESS_NETWORK_STATE`).
Pruebas: 13 unitarias + e2e en la app, 26 de integración en el servidor, 4 instrumentadas (ver `docs/RESULTADOS.md`).

**Credenciales seed** (`db/init.sql`, documentadas en el README): `juan.perez@ezbox.com`, `pedro.gomez@ezbox.com`,
`laura.diaz@ezbox.com` (contraseña `ezbox123`) e `inactivo@ezbox.com` (inactivo). Catálogo de 7 artículos reales
(Caja de cartón 40x30x30 `7790001000019` con stock 10, Monitor Samsung 24”, Teclado Logitech K120, etc.).

### Mapa pantalla → funcionalidad → requisito

| Pantalla (archivo) | Funcionalidades | Requisitos |
|---|---|---|
| Acceso (`login/LoginScreen.kt`) | Login contra `POST /auth/login`, mostrar contraseña, error de credenciales, aviso de primer inicio sin red | C16, C26, C30 |
| Inicio (`inicio/InicioScreen.kt`) | Saludo, Online/Offline, pendientes, «Sincronizar Ahora», actividad de hoy, movimientos recientes | C19, C22, C27, C30 |
| Escáner (`escaner/EscanerScreen.kt`) | CameraX + ML Kit, ingreso manual, «Artículo no registrado», sin permiso de cámara | C17, C26, C28, C30 |
| Cantidad (`cantidad/CantidadScreen.kt`) | Cantidad vacía con foco, validación, bloqueo de egreso mayor al stock | C17, C26 |
| Inventario (`inventario/InventarioScreen.kt`) | Lista con stock, búsqueda, «Incluye movimientos pendientes» | C18 |
| Información del producto / Conteo rápido (`inventario/FichaArticuloScreens.kt`) | Ficha, último movimiento, consulta por escaneo | C18 |
| Historial (`historial/HistorialScreen.kt`) | Lista por fecha, estados PENDIENTE/SINCRONIZADO/REVISIÓN, filtro «Requiere revisión», vacío | C18, C19, C30 |
| Detalle del movimiento (`historial/DetalleMovimientoScreen.kt`) | Datos de la operación, recepción en el servidor | C18 |
| (no visual) `domain/usecase/*`, `data/*`, `SyncWork`, servidor | Reglas, repositorios, sincronización, conflictos, seguridad | C11, C12, C13, C20–C25 |

### Estado de cada requisito en el código

| ID | Estado | Evidencia en `/app` | Escena | Timecode |
|---|---|---|---|---|
| C01 | COMPLETO | Documento + guion 1.1 | E02 Problema | 0:08–0:50 |
| C02 | COMPLETO | Documento + guion 1.2 | E03 Usuario | 0:50–1:16 |
| C03 | COMPLETO | Documento + guion 1.2 | E03 Usuario («El sistema va a la mercadería») | 1:16–1:40 |
| C04 | COMPLETO | Documento + guion 1.3 | E04 Propuesta | 1:40–2:30 |
| C05 | COMPLETO | Documento + guion 1.4; la app no tiene compras, ventas, admin ni reportes | E05 Alcance | 2:30–2:48 |
| C06 | COMPLETO | RF01–RF04 en el documento y en el README | E05 Alcance (RF01–RF04 con criterio) | 2:48–3:20 |
| C07 | COMPLETO | RNF01–RNF08 medidos en `RESULTADOS.md` | E06 contador de interacciones (RNF02) · E15 métricas medidas | 3:28–3:41 · 9:12–9:40 |
| C08 | COMPLETO | `Figma/EzBox-vistas.png`: componentes y todas las vistas con sus estados (carga, contenido, vacío, error, offline) | E06 Experiencia (vistas y estados en Figma) | 3:41–4:05 |
| C09 | COMPLETO | Figura 1 del `.docx` final | E06 Experiencia (Figura 1) | 3:20–3:41 |
| C10 | COMPLETO | `build.gradle.kts`, README §5 | E13 «por qué» de cada tecnología · E14 servidor | 8:13–8:30 · 8:30–8:39 |
| C11 | COMPLETO | Paquetes `presentation/domain/data`; Figuras 2 y 3 del `.docx` | E13 capas + Figura 2 · E14 Figura 3 (topología) | 7:40–8:30 · 8:30–8:39 |
| C12 | COMPLETO | `data/local/entity/Entidades.kt`, `AppDatabase.kt` | E13 `MovimientoEntity` (Room) | 8:07–8:14 |
| C13 | COMPLETO | `SyncWork.kt`, `SyncRepositoryImpl.kt`, `AndroidConnectivityObserver.kt`, servidor | E07 primer inicio sin red · E11 sin conexión · E12 conflicto | 4:05–4:13 · 6:10–6:40 · 6:40–7:40 |
| C14 | COMPLETO | GitFlow adaptado en `CONTRIBUTING.md` (`main`, `develop`, `feature/*`, `fix/*`), Conventional Commits, 9 pull requests integrados y 5 autores en la historia | E16 repositorio, GitFlow y 9 PR | 9:46–10:00 |
| C15 | COMPLETO | README raíz y guion | Placas de Maite, Tomás y Juan · E16 créditos | 0:02 · 3:21 · 6:41 · 9:49–10:00 |
| C16 | COMPLETO | `LoginScreen`, `IniciarSesion`, `POST /auth/login` | E07 Login | 4:05–4:25 |
| C17 | COMPLETO | `EscanerScreen`, `CantidadScreen`, `RegistrarMovimiento` | E08 Egreso (10 → 7) | 4:25–5:05 |
| C18 | COMPLETO | `InventarioScreen`, `HistorialScreen`, `DetalleMovimientoScreen` | E10 Consultas | 5:40–6:10 |
| C19 | COMPLETO | `SyncWork`, `POST /movimientos`, `requiereRevision` | E08 sincronizado · E11 pendiente · E12 dos dispositivos y «requiere revisión» | 4:52 · 6:10–6:40 · 6:40–7:40 |
| C20 | COMPLETO | Todo el módulo `app` | E13 código Kotlin real · app Compose en E07–E12 | 7:47–8:14 · 4:05–7:40 |
| C21 | COMPLETO | `EzBoxNavegacion.kt` | E10 recorrido Inventario → ficha → Historial → detalle | 5:40–6:10 |
| C22 | COMPLETO | ViewModels con `StateFlow` | E13 `CantidadViewModel` con StateFlow · E08 la UI pasa a SINCRONIZADO | 7:47–7:57 · 4:52 |
| C23 | COMPLETO | `domain/repository/Repositorios.kt` + `data/repository/RepositoriosImpl.kt` | E13 capa de datos con repositorios | 8:07–8:14 |
| C24 | COMPLETO | Room, prueba R4 de reinicio | E11 cierre forzado y reapertura con el pendiente · E13 entidad Room | 6:30–6:40 · 8:07–8:14 |
| C25 | COMPLETO | `data/remote/EzBoxApi.kt`, `RemoteDataSource.kt` | E12 envío de pendientes al servidor · E13 capa de datos (Retrofit) | 7:00–7:25 · 8:07–8:14 |
| C26 | COMPLETO | Validaciones en `RegistrarMovimiento` y mensajes de UI | E07 sin red y contraseña incorrecta · E09 stock insuficiente y no registrado | 4:05–4:20 · 5:05–5:32 |
| C27 | COMPLETO | Indicador «Modo Offline - Guardando en dispositivo» | E11 modo avión real | 6:10–6:40 |
| C28 | COMPLETO | `BarcodeAnalyzer.kt` (ML Kit), `EscanerScreen.kt` (CameraX) | E08 cámara + ML Kit leyendo el QR · E09 permiso rechazado | 4:31–4:43 · 5:32–5:40 |
| C29 | COMPLETO | Pruebas e2e: stock local = servidor tras sincronizar | E12 todos ven −2 (servidor, Juan y Pedro) | 7:20–7:40 |
| C30 | COMPLETO | Carga (`CircularProgressIndicator`), vacío («No hay movimientos que requieran revisión.»), error, offline, sin permiso de cámara («Sin permiso de cámara. Podés ingresar el código manualmente.») | E07 carga y error · E09 error, permiso rechazado y recuperación · E10 vacío · E11 offline | 4:05–4:25 · 5:05–5:40 · 6:06 · 6:10 |
| C31 | COMPLETO | README + `docs/RESULTADOS.md` + pendientes declarados | E15 Validación (59 pruebas, métricas, pendientes) | 9:05–9:40 |
| C32 | COMPLETO | `GUION_VIDEO.md` sigue la cadena; tres integrantes | Video completo: Problema → Escenario → Acción → Respuesta → Valor, tres voces | 0:00–10:00 |

**Nada AUSENTE ni PARCIAL.** Los 32 requisitos tienen escena y timecode en `out/demo.mp4`.
