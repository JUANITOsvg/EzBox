# EzBox — Inventario Simple

Solución completa según el documento: **aplicación Android** (Kotlin + Jetpack Compose), **servidor** con API REST
(Spring Boot en Kotlin, Spring Security y JWT) y **base de datos central PostgreSQL**, con Docker Compose para el
entorno local de desarrollo y demostración. Un único perfil: el operario.

```
EzBox/
├── android/            App Android (Compose, Room, DataStore, Retrofit, WorkManager, ML Kit + CameraX)
├── servidor/           API REST (Spring Boot 3, Kotlin, Spring Security + JWT, JDBC, PostgreSQL)
├── db/init.sql         Crea las tablas y carga usuarios de prueba (BCrypt) y el catálogo
├── docker-compose.yml  PostgreSQL + servidor
├── .env.example        Variables de entorno (secretos fuera del repositorio)
└── docs/               RESULTADOS.md (P01–P13, R1–R9, RNF) y capturas de la app
```

## 0. Requisitos (Linux, macOS o Windows)

| Para | Instalar |
|---|---|
| Servidor y base | Docker Desktop (Windows/macOS) o Docker Engine con el plugin Compose (Linux) |
| Compilar la app | Android Studio (trae el JDK 17 y el SDK). Sin Android Studio: JDK 17 y el SDK con `sdkmanager "platforms;android-35" "platform-tools"` y `ANDROID_HOME` apuntando al SDK |
| Instalar en un teléfono | `adb` (viene en `platform-tools`) y en el teléfono: Opciones de desarrollador → Depuración USB |

**Windows**: clonar con finales de línea LF (`git config --global core.autocrlf input`) para que `gradlew` y
`init.sql` funcionen dentro de Docker. Usar `gradlew.bat` en lugar de `./gradlew`.

Puesta en marcha completa:

```bash
git clone https://github.com/JUANITOsvg/EzBox.git && cd EzBox/app/EzBox
cp .env.example .env                       # completar las dos claves (ver sección 1)
docker compose up --build --wait           # servidor en http://localhost:8080
cd android
./gradlew :app:installDebug                # emulador encendido: usa http://10.0.2.2:8080/
```

**Teléfono real en la misma red Wi-Fi** (sin tocar `gradle.properties`):

```bash
# IP del equipo que corre Docker:
#   Linux: ip -4 addr   ·   macOS: ipconfig getifaddr en0   ·   Windows: ipconfig (Dirección IPv4)
./gradlew :app:installDebug -Pezbox.apiUrl=http://<IP>:8080/ -Pezbox.hostLan=<IP>
```

- El firewall del equipo debe aceptar conexiones entrantes al puerto 8080 (Windows lo pregunta la primera vez que
  Docker publica el puerto; en Linux con `ufw`: `sudo ufw allow 8080/tcp`).
- Probar desde el navegador del teléfono: `http://<IP>:8080/auth/login` debe responder (un error 401 vacío es correcto); si no carga, es la
  red o el firewall, no la app.
- Redes que aíslan los dispositivos (Wi-Fi de invitados, facultad): conectar por USB y usar
  `adb reverse tcp:8080 tcp:8080`, compilando con `-Pezbox.apiUrl=http://127.0.0.1:8080/`.
- Con más de un dispositivo conectado, elegir uno con `ANDROID_SERIAL=<serial de adb devices>`.
- Para compartir el APK sin cable: `./gradlew :app:assembleDebug` y pasar
  `app/build/outputs/apk/debug/app-debug.apk` (instalar permitiendo «orígenes desconocidos»).

Códigos para escanear: `docs/codigos-prueba/codigos-prueba.html` (imprimir al 100 % o mostrar en otra pantalla) y
los QR sueltos `docs/codigos-prueba/qr-*.png`.

## 1. Levantar el servidor y la base de datos

Requiere Docker con Docker Compose.

```bash
cp .env.example .env              # completar EZBOX_DB_PASSWORD y EZBOX_JWT_SECRETO (32 caracteres o más)
docker compose up --build --wait  # espera a que la base y el servidor estén "healthy"
docker compose ps                 # db y servidor: running (healthy)
```

- La API queda en `http://localhost:8080`. El emulador de Android Studio la ve como `http://10.0.2.2:8080`.
- La base **no publica su puerto**: el servidor la alcanza por la red interna de Docker, así no choca con un
  PostgreSQL instalado en el equipo. Para inspeccionarla, descomentar `ports` en el servicio `db`
  (queda en `127.0.0.1:5433`) o usar `docker compose exec db psql -U ezbox -d ezbox`.
- Logs: `docker compose logs -f servidor` (inicios de sesión fallidos, lotes recibidos y movimientos marcados
  para revisión, sin contraseñas ni tokens).
- Si la red de la facultad o de la empresa intercepta HTTPS con un certificado propio, la compilación dentro de
  Docker puede fallar con `PKIX path building failed`. En ese caso hay que agregar ese certificado a la imagen de
  compilación, o compilar con `cd servidor && ./gradlew bootJar` en el equipo.
- `db/init.sql` se ejecuta solo la primera vez que se crea el volumen. Para volver a cargar los datos:
  `docker compose down -v && docker compose up --build`.
- Para la prueba de sesión vencida (R5 / P13) usar `EZBOX_JWT_VIGENCIA=1m` en `.env`.

Usuarios de prueba (contraseña de todos: `ezbox123`):

| Usuario | Email | Estado |
|---|---|---|
| Juan Pérez | juan.perez@ezbox.com | activo |
| Pedro Gómez | pedro.gomez@ezbox.com | activo |
| Laura Díaz | laura.diaz@ezbox.com | activo |
| Usuario Inactivo | inactivo@ezbox.com | inactivo (no puede iniciar sesión) |

`carga.inicial@ezbox.com` es una cuenta técnica inactiva: registra el stock de apertura como movimientos de ingreso,
así el stock del servidor siempre coincide con la suma de los movimientos aceptados (RNF06).

Catálogo (para el ingreso manual del código en el emulador):

| Artículo | Código | Stock inicial |
|---|---|---|
| Caja de cartón 40x30x30 | 7790001000019 | 10 (ejemplo del documento) |
| Monitor Samsung 24” | 7798123456783 | 36 |
| Teclado Logitech K120 | 5099206020870 | 118 |
| Mouse inalámbrico M280 | 5099206027299 | 74 |
| Notebook Lenovo V15 | 0196800411204 | 2 |
| Cable HDMI 2 m | 7798000210200 | 243 |
| Soporte monitor Ergo | EZBOX-SP-ERG1 | 21 |

## 2. Correr la app

1. Abrir la carpeta `android/` en Android Studio (Ladybug o posterior, JDK 17).
2. **Emulador**: no hace falta configurar nada; la app apunta a `http://10.0.2.2:8080/`.
   **Dispositivo físico** en la misma red: en `android/gradle.properties` poner
   `ezbox.apiUrl=http://<IP del equipo>:8080/` y `ezbox.hostLan=<IP del equipo>`.
3. Ejecutar la app (▶) e ingresar con `juan.perez@ezbox.com` / `ezbox123`.

**HTTP solo en la demo local.** Gradle genera `network_security_config.xml`, que permite HTTP únicamente hacia
`10.0.2.2`, `localhost`, `127.0.0.1` y la IP de la red local configurada. Para cualquier otro host la app exige
HTTPS (`RetrofitFactory` lo valida al iniciar). En un despliegue real se publica el servidor con HTTPS y se retira
la excepción.

## 3. Contrato de la API

| Método y ruta | Acceso | Respuestas |
|---|---|---|
| `POST /auth/login` `{email, password}` → `{token, expiraEn}` | Público | 200, 400, 401 |
| `GET /articulos?actualizadoDesde=<ISO-8601>` | Token | 200, 401 |
| `GET /articulos/{codigo}` | Token | 200, 401, 404 |
| `POST /movimientos` `{dispositivoId, movimientos[]}` → `{resultados[{id, estado, requiereRevision, motivo}]}` | Token | 200, 400, 401 |
| `GET /movimientos?desde=<ISO-8601>&requiereRevision=` | Token | 200, 401 |

- **Formato**: las fechas viajan en ISO-8601 con zona (`2026-11-27T14:03:11-03:00`).
- **Token**: el JWT (HS256, 24 h) lleva el id del usuario (`sub`) y su `nombre`. La app lo lee de ahí para mostrar el
  saludo y filtrar sus pendientes, y lo adjunta a cada solicitud con un interceptor de Retrofit. El servidor toma el
  usuario del token, nunca del cuerpo.
- **Estados por movimiento**: `ACEPTADO`, `DUPLICADO` (mismo UUID, el stock no cambia) o `RECHAZADO`. Los motivos de
  rechazo son `ARTICULO_INEXISTENTE`, `CANTIDAD_INVALIDA` y `TIPO_INVALIDO`.
- **Stock**: se actualiza con `UPDATE … SET stock_actual = stock_actual + ? … RETURNING` en la misma transacción que
  inserta el movimiento. Un egreso que deja el stock por debajo de cero se acepta con `requiereRevision = true`.
- **Movimientos inmutables**: un trigger de la base impide editarlos o borrarlos.

## 4. Pruebas

| Qué | Cómo |
|---|---|
| Integración del backend (P08, P09, P11, P12, R5, R6, R8, login, validaciones) | `cd servidor && ./gradlew test`. Con Docker en ejecución, Testcontainers levanta `postgres:16-alpine` con `db/init.sql`, igual que compose. Sin Docker, indicar en `EZBOX_TEST_DB_URL` una base inicializada con `db/init.sql`. |
| Unitarias de la app (P01–P03, contrato de la API) y mediciones RNF01 y RNF03 en la JVM | `cd android && ./gradlew test`. Las pruebas de punta a punta se omiten solas si no se indica un servidor. |
| Mediciones RNF01 y RNF03 y lectura de 20 códigos con ML Kit (R1) en el emulador | Con el emulador encendido: `./gradlew :app:connectedDebugAndroidTest`. Los tiempos y lecturas quedan en Logcat con la etiqueta `EzBoxMedicion`. Con más de un dispositivo conectado, elegir uno con `ANDROID_SERIAL=emulator-5554`. |
| Cierre forzado y reinicio del emulador con pendientes (RNF04, R4) | `./scripts/reinicio-emulador.sh [serial]` |
| App en el dispositivo ↔ servidor (R9) | Con el servidor en ejecución: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.servidor=1 -Pandroid.testInstrumentationRunnerArguments.class=com.boxco.ezbox.ConexionServidorTest` |
| Punta a punta contra el servidor real (P06, P08, P10, P13, R6, RNF08, caso 5) | Con el servidor en ejecución: `./gradlew :app:testDebugUnitTest --tests "*e2e.CircuitoCompletoTest" -Pezbox.apiUrl=http://127.0.0.1:8080/ -Dezbox.e2e=http://127.0.0.1:8080/`. Para P13, levantar el servidor con `EZBOX_JWT_VIGENCIA=30s` y agregar `-Dezbox.e2e.vigenciaSegundos=30`. |
| Sin conexión con un proxy que corta la red (P05, P07, P10 sin red, R2, R4, RNF07) | `./gradlew :app:testDebugUnitTest --tests "*e2e.SinConexionTest" -Pezbox.apiUrl=http://127.0.0.1:18080/ -Dezbox.e2e=http://127.0.0.1:8080/ -Dezbox.e2e.proxy=18080` |
| Capturas de las vistas | Igual que la prueba de punta a punta, con `--tests "*e2e.CapturasTest"`. Quedan en `app/build/capturas`. |

Los resultados están en [`docs/RESULTADOS.md`](docs/RESULTADOS.md).

## 5. Arquitectura de la app

```
presentation/  Pantallas Compose + ViewModels con StateFlow + Navigation Compose
domain/        Kotlin puro: modelos, interfaces y casos de uso (IniciarSesion, RegistrarMovimiento,
               ConsultarStock, ConsultarHistorial, SincronizarMovimientos)
data/          Room (primera escritura, PENDIENTE), DataStore (sesión), Retrofit + interceptor,
               WorkManager (red disponible, backoff exponencial), CameraX + ML Kit
```

Vistas del operario: Acceso → Inicio → Escáner → Cantidad; Consultar stock → Escáner → Conteo rápido;
Historial → Detalle del movimiento; Inventario → Información del producto. RNF02: el registro es elegir ingreso o
egreso, escanear, indicar la cantidad y confirmar (4 interacciones). El campo de cantidad arranca vacío y con el
cursor listo.

## 6. Notas para el documento

- **CameraX**: ML Kit necesita los cuadros de la cámara y la app los obtiene con CameraX. No figura en la tabla de
  Tecnologías Previstas; conviene agregarlo.
- **Respuesta de `GET /movimientos`**: además de los atributos de la entidad Movimiento, cada elemento trae
  `articuloCodigo`, `articuloNombre` y `usuarioNombre`, para mostrar el historial sin otra consulta. El documento no
  define el formato de esa respuesta; se puede agregar al contrato.
- **Prototipo de Figma**: muestra legajo, motivo, ubicación, categoría, stock mínimo y alta de artículos. La app
  sigue el documento (email, sin esos campos ni el alta). Si el prototipo se presenta junto al documento, conviene
  alinearlo.
- **Descarga incremental**: la app pide los cambios con 5 s de solapamiento respecto de la última marca de tiempo
  recibida, para no perder una transacción que confirmó tarde. Lo repetido se sobrescribe sin efecto.
