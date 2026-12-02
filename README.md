# EzBox 📦

**EzBox** es una aplicación Android para registrar ingresos y egresos de stock escaneando el código de barras o QR
de cada artículo. Funciona sin conexión (*offline first*): guarda los movimientos en el teléfono y los sincroniza con
un servidor central cuando vuelve la red, resolviendo en el servidor los conflictos entre dispositivos. Tiene un
único perfil de usuario: el operario.

## Entregables

Todos los entregables del proyecto se encuentran en la carpeta [`entrega final/`](entrega%20final/): el documento
final, la app compilada (`.apk`) y su [guía de instalación](entrega%20final/README.md).

## Repositorio

```
EzBox/
├── entrega final/      Entregables: documento final, APK e instrucciones de instalación
├── app/EzBox/
│   ├── android/        App Android (Kotlin + Jetpack Compose)
│   ├── servidor/       API REST (Spring Boot 3 + Kotlin)
│   ├── db/init.sql     Esquema de la base, usuarios de prueba y catálogo
│   ├── docker-compose.yml
│   └── docs/           RESULTADOS.md (validación), capturas y códigos de prueba
├── document/           Consigna (TPOA_2026.pdf) y documento del proyecto
├── figma/              Exportación del diseño UX/UI
└── video/              Video demo (Remotion), guion y flujos de grabación
```

## Instrucciones de ejecución

1. Levantar el servidor y la base con Docker:

   ```bash
   git clone https://github.com/JUANITOsvg/EzBox.git
   cd EzBox/app/EzBox
   cp .env.example .env              # completar EZBOX_DB_PASSWORD y EZBOX_JWT_SECRETO (32 caracteres o más)
   docker compose up --build --wait  # API en http://localhost:8080
   ```

2. Instalar la app:
   - **Sin compilar:** usar la APK de [`entrega final/apk/`](entrega%20final/apk/) que corresponda (emulador o
     teléfono por USB). Los pasos están en [`entrega final/README.md`](entrega%20final/README.md).
   - **Compilando:** con el emulador encendido, `cd android && ./gradlew :app:installDebug`.
3. Ingresar con `juan.perez@ezbox.com` / `ezbox123`.

La guía completa (teléfono por Wi-Fi, usuarios, catálogo, contrato de la API y pruebas) está en
[`app/EzBox/README.md`](app/EzBox/README.md).

## Arquitectura final

```
 App Android (MVVM + Clean Architecture)                Servidor                     Base central
┌───────────────────────────────────────┐   HTTP+JWT   ┌──────────────────────┐ JDBC ┌──────────────┐
│ presentation  Compose + ViewModels    │  ─────────▶  │ Spring Boot 3        │ ───▶ │ PostgreSQL 16│
│ domain        casos de uso, modelos   │  ◀─────────  │ Spring Security+JWT  │      │              │
│ data          Room · DataStore ·      │   Retrofit   │ reglas de stock y    │      │              │
│               Retrofit · WorkManager  │              │ conflictos           │      │              │
│               CameraX + ML Kit        │              └──────────────────────┘      └──────────────┘
└───────────────────────────────────────┘                    Docker Compose
```

- **Presentación:** pantallas en Jetpack Compose y ViewModels que exponen el estado con `StateFlow`. La navegación
  usa Navigation Compose.
- **Dominio:** Kotlin puro, sin dependencias de Android. Contiene los modelos, las interfaces de repositorio y los
  casos de uso: `IniciarSesion`, `RegistrarMovimiento`, `ConsultarStock`, `ConsultarHistorial` y
  `SincronizarMovimientos`.
- **Datos:** implementa los repositorios. Room es la fuente de verdad local, DataStore guarda la sesión y los
  cursores de sincronización, y Retrofit habla con la API. WorkManager envía los pendientes cuando hay red.
- **Servidor:** recibe lotes de movimientos, actualiza el stock en la misma transacción y marca los conflictos. Los
  movimientos son inmutables: un trigger de la base impide editarlos o borrarlos.

Las figuras de flujo de datos y de topología están en el documento final.

## Tecnologías utilizadas

| Capa | Tecnología | Para qué |
|---|---|---|
| App | Kotlin, Android nativo (minSdk 26, targetSdk 35) | Lenguaje y plataforma |
| UI | Jetpack Compose (Material 3), Navigation Compose | Pantallas y navegación |
| Estado | ViewModel + `StateFlow` | La UI reacciona sola a los cambios de datos |
| Persistencia local | Room, DataStore | Movimientos y catálogo; sesión y cursores |
| Red | Retrofit + interceptor JWT | Comunicación con la API |
| Sincronización | WorkManager | Envío en segundo plano con red disponible y espera exponencial |
| Escaneo | CameraX + Google ML Kit | Lectura de códigos de barras y QR |
| Servidor | Spring Boot 3 (Kotlin), Spring Security, JWT, JDBC | API REST |
| Base central | PostgreSQL 16 | Stock y movimientos de todos los dispositivos |
| Entorno | Docker Compose | Levanta base y servidor con un comando |
| Pruebas | JUnit, Robolectric, Testcontainers, pruebas instrumentadas | Validación de la app y del servidor |

## Funcionalidades implementadas

- **Inicio de sesión** contra el servidor, con la sesión guardada entre aperturas de la app.
- **Ingreso y egreso de stock** en 4 pasos: elegir la operación, escanear, indicar la cantidad y confirmar.
- **Escáner** con la cámara (CameraX + ML Kit) e ingreso manual del código como alternativa.
- **Validaciones:** cantidad inválida, egreso mayor al stock y artículo no registrado.
- **Inventario** con búsqueda, ficha del artículo y **conteo rápido** por escaneo.
- **Historial** de movimientos con detalle y filtro «Requiere revisión».
- **Modo offline:** indicador Online/Offline, movimientos PENDIENTES guardados en el teléfono y sincronización
  automática o manual («Sincronizar Ahora»).
- **Conflictos entre dispositivos:** si dos egresos dejan el stock negativo, el servidor acepta ambos y marca el
  último para revisión.
- **Estados de pantalla:** carga, contenido, vacío, error, sin conexión y sin permiso de cámara.

## Requisitos funcionales alcanzados

| Requisito | Estado | Validación |
|---|---|---|
| RF01 Autenticación | Cumplido | P10, P11, P13 |
| RF02 Registro de ingresos y egresos por escaneo | Cumplido | P01–P04 |
| RF03 Consulta de stock e historial | Cumplido | P05 |
| RF04 Registro offline y sincronización | Cumplido | P06–P09 |

Los requisitos no funcionales RNF01–RNF08 también se cumplen. Los casos de prueba P01–P13, los riesgos R1–R9 y
las mediciones están en [`app/EzBox/docs/RESULTADOS.md`](app/EzBox/docs/RESULTADOS.md).

## Decisiones relevantes

- **Offline first con Room como fuente de verdad.** Todo movimiento se guarda primero en el teléfono como PENDIENTE.
  La UI nunca espera a la red.
- **Movimientos idempotentes.** Cada movimiento lleva un UUID generado en el teléfono. Un reenvío responde DUPLICADO
  y el stock cambia una sola vez, aunque la conexión se corte durante el envío.
- **Conflictos resueltos en el servidor.** El servidor no rechaza un egreso que deja el stock negativo: lo acepta con
  `requiereRevision = true`. Así no se pierde una operación que ya ocurrió físicamente.
- **Movimientos inmutables.** El stock es siempre la suma de los movimientos aceptados. Por eso el stock de apertura
  se carga como movimientos de una cuenta técnica.
- **Usuario tomado del token.** El servidor ignora el usuario del cuerpo del pedido y usa el del JWT.
- **Inyección de dependencias manual** (`AppContainer`), sin Hilt ni Koin, por el tamaño del proyecto.
- **Alcance según el documento.** La app usa email para el acceso y no tiene alta de artículos, aunque el prototipo
  de Figma los muestra.

## Limitaciones conocidas

- **Lectura con cámara real (R1).** La decodificación se validó con 20 códigos generados en emulador y teléfono. Con
  la cámara solo se probó un QR en pantalla. Falta el lote completo de códigos impresos.
- **HTTP solo en el entorno local.** La app acepta HTTP únicamente hacia `10.0.2.2`, `localhost`, `127.0.0.1` y la
  IP de red local configurada. Un despliegue real requiere publicar el servidor con HTTPS.
- **URL del servidor fija al compilar.** Para otra red o servidor hay que recompilar la app con `-Pezbox.apiUrl`.
- **Las APK son debug.** Están firmadas con la clave de depuración y no se publicaron en una tienda.
- **Un solo perfil.** No hay administración de usuarios, alta de artículos, compras, ventas ni reportes (fuera de
  alcance).
- **Code 39 sin dígito verificador.** Puede dar lecturas erróneas con el código girado. Conviene usar EAN/UPC,
  Code 128 o QR.

## Diseño UX/UI (Figma)

El diseño de las pantallas vive en Figma y es la referencia visual para el desarrollo de la app.

* **Prototipo:** [EzBox en Figma](https://www.figma.com/proto/fnn6acapUgBSw99g7ezTnu/EzBox?node-id=6-319)
  (hace falta permiso de vista sobre el archivo).
* **Exportación en el repositorio:** [`figma/EzBox-vistas.png`](figma/EzBox-vistas.png), una imagen con todos los
  frames del archivo.

### Cómo leer el archivo de diseño

El lienzo está ordenado en filas. Cada fila es una pantalla o un flujo, y cada columna es un **estado** distinto de esa
pantalla (vacía, con datos, con error, cargando, sin conexión, etc.). Diseñar cada estado por separado permite
verificar después que la app los cubra todos.

| Fila | Contenido |
|---|---|
| 1 | Componentes |
| 2 | Inicio de sesión |
| 3 | Inicio |
| 4 | Escáner |
| 5 | Ingreso y egreso de stock |
| 6 | Conteo rápido |
| 7 | Información del producto |
| 8 | Buscar stock |
| 9 | Movimientos |
| 10 | Detalle del movimiento |

### Componentes (fila 1)

La hoja *EzBox · Componentes* reúne los elementos reutilizables que usan todas las pantallas:

* **Botones primarios** (relleno violeta oscuro) y **secundarios** (contorno), cada uno en tres estados:
  normal, deshabilitado y una tercera variante de interacción (presionado o con foco). Ejemplo de texto:
  *Confirmar ingreso*.
* **Botones circulares** `+` (relleno) y `−` (contorno), usados para ajustar cantidades.
* **Campos de texto:** correo electrónico, contraseña (con ícono para mostrar u ocultar) y buscador por nombre o
  código con acceso al escáner.
* **Banners de estado**, con ícono y color según el significado:
  * Verde: *Movimiento sincronizado* y *Cantidad actualizada*.
  * Ámbar: *Modo Offline - Guardando en dispositivo*, *Requiere revisión*, *Pendiente de sincronización*,
    *Incluye movimientos pendientes* y *Sin conexión*.
  * Rojo: *RECHAZADO*, con el motivo (por ejemplo `ARTICULO_INEXISTENTE`).
* **Tarjeta de artículo:** nombre, código, descripción y cantidad *DISPONIBLE* (con la nota *incluye pendientes*
  cuando corresponde).
* **Barra de navegación inferior** con tres destinos: *Inicio*, *Historial* e *Inventario*, mostrada con cada uno
  como destino activo.
* **Íconos sueltos:** confirmación (check), escáner, menos y artículo (caja).

### Inicio de sesión (fila 2)

Pantalla con el logo *EzBox. Inventario simple*, la bajada *Inventario y logística, siempre en movimiento.* y el
formulario *Iniciar sesión* (correo electrónico y contraseña). Seis estados:

1. **Vacía:** campos sin completar y botón *Ingresar como operario* deshabilitado.
2. **Completa:** campos con datos y botón habilitado.
3. **Credenciales inválidas:** mensaje en rojo *Correo o contraseña incorrectos, o usuario inactivo*.
4. **Sin conexión:** mensaje en rojo *Se requiere conexión con el servidor para iniciar sesión*.
5. **Ingresando:** el botón muestra un indicador de carga.
6. **Cargando:** pantalla en blanco con indicador de progreso.

### Inicio (fila 3)

Pantalla principal del operario (por ejemplo *Hola, Juan · Operario · Turno tarde*, con avatar de iniciales).
Incluye:

* Indicador de conexión: **Online** (verde) u **Offline** (ámbar).
* Banner *Actividad de hoy* con el contador de movimientos del día.
* Dos tarjetas de acción, *Ingreso de Stock* ("Registrá mercadería recibida") y *Egreso de Stock* ("Prepará una
  salida"), y el botón *Consultar Stock*.
* Leyenda *N movimiento pendiente de sincronizar* cuando hay movimientos guardados en el dispositivo.

Ocho estados:

1. Sin movimientos (0), online.
2. Con 1 movimiento, online.
3. Con 1 movimiento pendiente, offline, con el banner *Modo Offline - Guardando en dispositivo*.
4. Sesión vencida: banner *La sesión venció* ("Tus movimientos siguen guardados. Volvé a ingresar para
   sincronizarlos") con la acción *Ingresar*.
5. Menú del avatar desplegado con la opción *Cerrar sesión*.
6. Aviso emergente (toast) tras registrar un ingreso: *Ingreso de 2 registrado. Stock: 12*.
7. Aviso emergente tras registrar un egreso: *Egreso de 1 registrado. Stock: 1*.
8. Aviso emergente de un ingreso hecho sin conexión, con el agregado *Modo Offline - Guardado en dispositivo*.

La barra inferior (*Inicio*, *Historial*, *Inventario*) está presente en todas las pantallas principales.

### Escáner (fila 4)

Pantalla a pantalla completa con fondo oscuro, marco de enfoque con línea de escaneo y la leyenda *Centrá el código
en el marco*. El título indica el propósito del escaneo: *Escanear ingreso*, *Escanear egreso* o *Consultar stock*.
Abajo hay una hoja con *Apuntá al código de barras o QR* ("La lectura se realizará automáticamente") y el botón
*Ingresar Manualmente*. Doce estados:

* **Escaneo en curso** para cada uno de los tres propósitos (ingreso, egreso y consulta).
* **Sin permiso de cámara:** aviso *Sin permiso de cámara. Podés ingresar el código manualmente.*
* **Ingreso manual:** la hoja pasa a *Ingresar código* con un campo de texto, el botón *Buscar* (deshabilitado
  mientras el campo está vacío) y el enlace *Volver a escanear*. Se muestra vacía (en ingreso) y con un código
  completado en ingreso, egreso y consulta.
* **Artículo no registrado:** mensaje en rojo con el código leído y el botón *Escanear de nuevo*.
* **Lectura fallida:** aviso en ámbar indicando que no se pudo leer el código.
* **Buscando:** la hoja muestra que se está buscando el artículo.

### Ingreso y egreso de stock (fila 5)

Pantalla con cabecera violeta (*Ingreso de stock* o *Egreso de stock*, con la leyenda *Código identificado*) que
sigue a la lectura del código. Muestra:

* La etiqueta *Producto encontrado*, el nombre del artículo y su código y descripción (por ejemplo *Caja de cartón
  40x30x30* o *Notebook Lenovo V15*).
* El selector **Cantidad a ingresar / egresar**, con botones `−` y `+` y el valor en *unidades*.
* El *Stock actual* del artículo, el botón *Confirmar ingreso* o *Confirmar egreso* y la acción *Cancelar*.

Estados contemplados: cantidad en 0, cantidad válida, error de validación en rojo (*La cantidad debe ser un número
entero mayor que 0*), banner de *Modo Offline*, egreso con **stock insuficiente** (*Stock insuficiente. Disponible: 2.
Última sincronización: 01/12/2026 18:12*), envío en curso (el botón muestra un indicador de carga), pantalla de
carga y artículo no encontrado.

### Conteo rápido (fila 6)

Resultado de escanear un artículo con el propósito *Consultar stock*. Muestra la etiqueta *Producto identificado*,
el nombre del artículo y una tarjeta destacada **Stock disponible** (en rojo si es negativo, por ejemplo `-1`).
Debajo hay cuatro datos: *Confirmado por el servidor*, *Pendientes*, *Última sincronización* y *Último movimiento*.
Luego, *¿Qué querés hacer?* con los botones *Ingreso*, *Egreso* y *Ver información*.

Al pie aparece un banner según el caso: *Cantidad actualizada* (verde), *Incluye movimientos pendientes* o
*Sin conexión* (ámbar). Siete estados: stock confirmado sin pendientes, con +2 pendientes online, con pendientes sin
conexión, stock negativo, artículo sin movimientos, carga y artículo que todavía no está en el catálogo del
dispositivo (*Sincronizá y volvé a intentar*).

### Información del producto (fila 7)

Ficha de inventario de un artículo: tarjeta con nombre y código, bloque violeta con **Stock total** y
**Confirmado**, y la sección *Datos del producto* (código, descripción, pendientes y última sincronización). Cierra
con el *Último movimiento* (por ejemplo *Ingreso · 2 unidades*, con operario y hora) o el texto *Todavía no hay
movimientos de este artículo*, y los botones *Ingreso* y *Egreso*. Cinco estados: sin pendientes, con un movimiento
sin sincronizar, sin movimientos, carga y artículo no encontrado en el dispositivo.

### Buscar stock (fila 8)

Pestaña *Inventario*: buscador por nombre o código (con acceso al escáner), el conteo de resultados
(*6 productos encontrados*) y la fecha de *Última sincronización*. Cada resultado es una tarjeta de artículo con su
cantidad *DISPONIBLE*. Cinco estados: listado completo, búsqueda filtrada (por ejemplo *Caja*), sin resultados
(*No hay productos que coincidan con… Probá con el código o escaneá el artículo*), carga y listado con un stock
negativo resaltado en rojo.

### Movimientos (fila 9)

Pestaña *Historial*, con la fecha del día (*Hoy, 1 de diciembre*) y dos solapas: **Movimientos recientes** y
**Requiere revisión**. Cada movimiento es una tarjeta con ícono de estado, artículo, código, hora, tipo (ingreso o
egreso), operario, cantidad con signo (`+2`, `-8`) y una etiqueta de estado:

| Etiqueta | Significado | Color |
|---|---|---|
| `SINCRONIZADO` | Confirmado por el servidor | Verde |
| `PENDIENTE` | Guardado en el dispositivo, falta sincronizar | Ámbar |
| `REVISIÓN` | Requiere revisión | Ámbar |
| `RECHAZADO` | El servidor lo rechazó (con el motivo, por ejemplo `ARTICULO_INEXISTENTE`) | Rojo |

Cuando hay movimientos pendientes se muestra el bloque *N movimiento pendiente* ("Sincronización automática
disponible") con el botón **Sincronizar Ahora**. Doce estados, entre ellos:

* Listado con todos los tipos de movimiento y la solapa *Requiere revisión* con y sin elementos.
* Sin movimientos todavía (*Registrá un ingreso o egreso desde Inicio*).
* Sin conexión: el botón *Sincronizar Ahora* se deshabilita y avisa que se enviará al recuperar la conexión.
* Sincronización en curso (el botón muestra un indicador de carga) y carga de la pantalla.
* Avisos emergentes tras intentar sincronizar: éxito (*1 sincronizados*), *Sin conexión. Se reintentará
  automáticamente.*, error del servidor (*El servidor no respondió (500). Se reintentará automáticamente.*) y sesión
  vencida (*La sesión venció. Volvé a iniciar sesión para sincronizar.*).

### Detalle del movimiento (fila 10)

Se abre al tocar un movimiento (*Información de la operación*). Arriba muestra el banner de estado
(*Pendiente de sincronización*, *Movimiento sincronizado*, *Requiere revisión* o *RECHAZADO* con su motivo), luego
la tarjeta del artículo y una grilla con:

| Campo | Ejemplo |
|---|---|
| Tipo | Ingreso / Egreso |
| Cantidad | `+2 unidades`, `−8 unidades` |
| Fecha de la operación | 1 dic · 18:12 |
| Recepción en el servidor | `Pendiente` o la fecha de recepción |
| Operario | Juan Pérez |
| Dispositivo | `EzBox-B944B1` |

Cinco estados: pendiente, sincronizado, requiere revisión, rechazado (artículo sin código) y carga.

### Criterios de diseño que se repiten

* **Offline-first visible:** el estado de conexión y los movimientos pendientes se muestran en Inicio, Conteo rápido,
  Buscar stock y Movimientos, siempre con los mismos banners y colores.
* **Color con significado:** violeta oscuro para acciones y datos principales, verde para lo confirmado, ámbar para lo
  pendiente o a revisar y rojo para errores y rechazos.
* **Todos los estados diseñados:** cada pantalla contempla vacío, carga, error y sin conexión, además del caso normal.

## Flujo de trabajo con Git

El repositorio usa una versión adaptada de GitFlow:

| Rama | Uso |
|---|---|
| `main` | Entregas oficiales e hitos del cuatrimestre (protegida) |
| `develop` | Integración continua: acá se consolida el código validado |
| `feature/*` | Una tarea, pantalla o módulo por rama, creada desde `develop` |
| `fix/*` | Correcciones puntuales detectadas durante la integración |

El detalle completo está en [`CONTRIBUTING.md`](CONTRIBUTING.md).

### Commits y Pull Requests

Los commits siguen [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/)
(`feat`, `fix`, `docs`, `refactor`, `test`, `build`, `ci`, `chore`), por ejemplo:
`feat(scanner): agrega lectura de EAN-13 con ML Kit`.

Todo cambio entra a `develop` mediante Pull Request, con revisión técnica y verificación de alcance junto con la
Product Owner y el diseñador UX/UI.

### Finales de línea (Windows)

El archivo [`.gitattributes`](.gitattributes) fija LF en `gradlew`, `*.sh` y `*.sql` (necesario para que funcionen
dentro de Docker/Linux) y CRLF en `*.bat`, de modo que esos archivos no se rompan al clonar el repositorio en Windows.


## Equipo

* **Maite Natali** — *Product Owner*
* **Tomas Regueira** — *UX/UI Designer*
* **Juan Ignacio Suazo Verger** — *Developer*
