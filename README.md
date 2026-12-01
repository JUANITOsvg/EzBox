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

## Flujo de trabajo con Git

El repositorio usa una versión adaptada de GitFlow:

| Rama | Uso |
|---|---|
| `main` | Entregas oficiales e hitos del cuatrimestre (protegida) |
| `develop` | Integración continua: acá se consolida el código validado |
| `feature/*` | Una tarea, pantalla o módulo por rama, creada desde `develop` |
| `fix/*` | Correcciones puntuales detectadas durante la integración |

El detalle completo está en [`CONTRIBUTING.md`](CONTRIBUTING.md).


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