# EzBox

Aplicación Android para registrar ingresos y egresos de stock escaneando el código de barras o QR de cada artículo.
Funciona sin conexión: los movimientos se guardan en el dispositivo y se sincronizan con un servidor central cuando
hay red. Los conflictos entre dispositivos se resuelven en el servidor.

Los entregables (documento final, APK, guía de instalación y video de demostración) están en [`entrega final/`](entrega%20final/).

## Problema

En muchos depósitos los movimientos de mercadería se anotan en papel o el operario tiene que ir hasta una
computadora para cargarlos. Eso duplica el trabajo, genera errores de carga y diferencias entre el stock registrado
y el real, y hace difícil seguir cada movimiento. EzBox permite registrar cada ingreso o egreso con el celular, en el
lugar y en el momento en que ocurre.

El único usuario es el operario: trabaja de pie y en movimiento, muchas veces con una mano ocupada, y el Wi-Fi del
depósito puede ser intermitente. Por eso la app prioriza el escaneo sobre el tipeo, pocos pasos y botones grandes, y
sigue funcionando sin conexión.

## Repositorio

| Ruta | Contenido |
|---|---|
| [`entrega final/`](entrega%20final/) | Documento final, APK, instrucciones de instalación y video de demostración |
| [`app/EzBox/`](app/EzBox/) | App Android, servidor, base de datos, pruebas y su documentación técnica |
| [`graphs/`](graphs/) | Diagramas de arquitectura (Excalidraw) |
| [`figma/`](figma/) | Diseño UX/UI ([prototipo en Figma](https://www.figma.com/proto/fnn6acapUgBSw99g7ezTnu/EzBox?node-id=6-317)) |
| [`document/`](document/) | Consigna y documento del proyecto |
| [`video/`](video/) | Fuentes del video de demostración |

## Ejecución

```bash
git clone https://github.com/JUANITOsvg/EzBox.git
cd EzBox/app/EzBox
cp .env.example .env              # definir EZBOX_DB_PASSWORD y EZBOX_JWT_SECRETO (32 caracteres o más)
docker compose up --build --wait  # API en http://localhost:8080
```

Luego instalar una APK de [`entrega final/apk/`](entrega%20final/apk/) o compilar con
`cd android && ./gradlew :app:installDebug`. Usuario de prueba: `juan.perez@ezbox.com` / `ezbox123`. El detalle
está en [`entrega final/README.md`](entrega%20final/README.md) y [`app/EzBox/README.md`](app/EzBox/README.md).

## Arquitectura

![Arquitectura y topología](graphs/arquitectura.svg)

La app sigue MVVM con capas de Clean Architecture. Room es la fuente de verdad local y WorkManager envía los
movimientos pendientes al servidor cuando hay red. El servidor actualiza el stock en la misma transacción que
registra cada movimiento.

![Capas de la app](graphs/capas-app.svg)

## Tecnologías

| Componente | Tecnología |
|---|---|
| App | Kotlin, Jetpack Compose, Navigation Compose, ViewModel + `StateFlow` |
| Persistencia local | Room, DataStore |
| Red y sincronización | Retrofit, WorkManager |
| Escaneo | CameraX (captura) + ML Kit (decodificación) |
| Servidor | Spring Boot 3 (Kotlin), Spring Security, JWT |
| Base de datos | PostgreSQL 16, Docker Compose |

## Funcionalidades

Inicio de sesión contra el servidor; registro de ingresos y egresos en cuatro pasos (operación, escaneo, cantidad,
confirmación) con ingreso manual del código como alternativa; consulta de stock por búsqueda o escaneo; historial con
detalle y filtro de movimientos que requieren revisión; operación completa sin conexión con sincronización automática
o manual.

## Requisitos funcionales

| Requisito | Estado |
|---|---|
| RF01 Autenticación | Cumplido |
| RF02 Registro de ingresos y egresos por escaneo | Cumplido |
| RF03 Consulta de stock e historial | Cumplido |
| RF04 Registro offline y sincronización | Cumplido |

## Requisitos no funcionales

| Requisito | Criterio | Resultado |
|---|---|---|
| RNF01 Tiempo de respuesta | Consultar stock, guardar un movimiento y procesar un escaneo en 2 s o menos, con 1000 artículos | Cumple: 12 ms como máximo en el emulador |
| RNF02 Usabilidad | Registrar un movimiento en 5 interacciones o menos | Cumple: 4 interacciones |
| RNF03 Almacenamiento local | 30 movimientos guardados en 5 s o menos | Cumple: 9–13 ms en el emulador |
| RNF04 Persistencia offline | Los pendientes sobreviven al cierre forzado y al reinicio | Cumple: 5 de 5 conservados |
| RNF05 Seguridad | JWT de 24 h, contraseñas con BCrypt y 401 sin token válido | Cumple |
| RNF06 Consistencia | Un UUID se cuenta una sola vez; el stock es la suma exacta de los movimientos | Cumple, también con lotes concurrentes |
| RNF07 Tolerancia a fallos | Ningún movimiento se pierde ante cortes de red o del servidor | Cumple |
| RNF08 Tiempo de sincronización | 30 pendientes sincronizados en 5 s o menos | Cumple en JVM: 458–581 ms |

## Riesgos técnicos

| Riesgo | Estado |
|---|---|
| R1 La lectura de códigos falla con poca luz, códigos dañados o a distancia | Decodificación validada en el emulador; pendiente con cámara real (ver limitaciones) |
| R2 Un corte durante la sincronización pierde o duplica movimientos | Validado: 0 perdidos y 0 duplicados |
| R3 Dos dispositivos sin conexión dejan un stock incorrecto | Validado: stock final −1 y el último egreso marcado para revisión |
| R4 Los movimientos se pierden al cerrar la app o reiniciar | Validado: 5 de 5 conservados |
| R5 Un token vencido sin conexión bloquea la sincronización | Validado con vencimiento a los 30 s |
| R6 La API puede usarse sin sesión | Validado: 401 sin token, vencido o alterado |
| R7 La sincronización no cumple el tiempo esperado | Validado en JVM: 30 pendientes en menos de 0,6 s |
| R8 Lotes simultáneos pierden una actualización de stock | Validado: stock igual a la suma exacta en todas las repeticiones |
| R9 La app no se comunica con el servidor de desarrollo | Validado desde el emulador y desde un teléfono físico |

Casos de prueba, riesgos y mediciones en [`RESULTADOS.md`](app/EzBox/docs/RESULTADOS.md).

## Decisiones relevantes

- Cada movimiento lleva un UUID generado en el dispositivo: un reenvío no altera el stock dos veces.
- Un egreso que deja el stock negativo se acepta y se marca para revisión, porque la salida física ya ocurrió.
- El stock es siempre la suma de movimientos inmutables; el servidor toma el usuario del JWT, no del pedido.
- Inyección de dependencias manual (`AppContainer`) en lugar de Hilt, por el tamaño del proyecto.

## Limitaciones conocidas

- La lectura con cámara real no está validada por completo. Con códigos generados se leyó el 100 % en condiciones
  normales, con poca luz e inclinados, pero el 90 % con códigos dañados, el 70 % desenfocados y el 30 % a distancia,
  debajo del 95 % fijado en el documento. Ante una falla, la app ofrece el ingreso manual.
- HTTP solo hacia el entorno local; un despliegue real requiere HTTPS. La URL del servidor se fija al compilar.
- Fuera de alcance: administración de usuarios, alta de artículos, compras, ventas y reportes.

## Equipo

Maite Natali (Product Owner), Tomas Regueira (UX/UI) y Juan Ignacio Suazo Verger (desarrollo). Forma de trabajo con
Git en [`CONTRIBUTING.md`](CONTRIBUTING.md).
