# EzBox 📦

**EzBox** es una aplicación móvil nativa para Android diseñada para la gestión rápida y eficiente de inventario y control de stock, integrando escaneo de códigos de barras y almacenamiento local para un funcionamiento *offline-first*.


## Funcionalidades Principales

* **Gestión de Inventario:** Alta, modificación y control general de productos y categorías.
* **Escaneo de Códigos de Barras:** Identificación rápida mediante cámara utilizando ML Kit.
* **Almacenamiento Local:** Persistencia de datos en el dispositivo para operar sin conexión a internet, ademas de cloud-syncs en momentos de disponibilidad de red.

## Tecnologías

* **Lenguaje:** Kotlin
* **Plataforma:** Android Nativo
* **Arquitectura:** MVVM (Model-View-ViewModel)
* **Base de Datos:** Room
* **Escáner:** Google ML Kit / CameraX

## Diseño UX/UI (Figma)

El diseño de las pantallas vive en Figma y es la referencia visual para el desarrollo de la app.

* **Prototipo:** [EzBox en Figma](https://www.figma.com/proto/fnn6acapUgBSw99g7ezTnu/EzBox?node-id=6-319)
  (hace falta permiso de vista sobre el archivo).
* **Exportación en el repositorio:** [`Figma/EzBox-vistas.png`](Figma/EzBox-vistas.png), una imagen con todos los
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

## Instalación y Uso

1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/JUANITOsvg/EzBox.git
   ```
2. **Seguir la puesta en marcha** (servidor con Docker, variables de entorno y compilación de la app) en
   [`app/EzBox/README.md`](app/EzBox/README.md).