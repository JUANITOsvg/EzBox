# EzBox

Aplicación Android para registrar ingresos y egresos de stock escaneando el código de barras o QR de cada artículo.
Tras el primer inicio de sesión, que requiere conexión, funciona sin red: los movimientos se guardan en el dispositivo
y se sincronizan con un servidor central cuando hay red. Los conflictos entre dispositivos se resuelven en el servidor.

Los entregables (documento final, APK y guía de instalación) están en [`entrega final/`](entrega%20final/).

## Repositorio

| Ruta | Contenido |
|---|---|
| [`entrega final/`](entrega%20final/) | Documento final, APK e instrucciones de instalación |
| [`app/EzBox/`](app/EzBox/) | App Android, servidor, base de datos, pruebas y su documentación técnica |
| [`graphs/`](graphs/) | Diagramas de arquitectura (Excalidraw) |
| [`figma/`](figma/) | Diseño UX/UI |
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
detalle y filtro de movimientos que requieren revisión; registro y consulta sin conexión con sincronización automática
o manual (el inicio de sesión sí requiere conexión).

## Requisitos funcionales

| Requisito | Estado |
|---|---|
| RF01 Autenticación | Cumplido |
| RF02 Registro de ingresos y egresos por escaneo | Cumplido (lectura con cámara real validada solo en parte; ver limitaciones) |
| RF03 Consulta de stock e historial | Cumplido |
| RF04 Registro offline y sincronización | Cumplido |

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
