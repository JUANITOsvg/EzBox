# Guía de contribución

Este documento resume cómo trabajamos con Git en EzBox.

## Estrategia de ramificación

Para salvaguardar la estabilidad del sistema y aislar las etapas de desarrollo, se implementa una versión
adaptada del patrón GitFlow:

| Rama | Propósito |
|---|---|
| `main` | Protegida de forma estricta. Solo almacena versiones consolidadas, probadas y libres de errores. Corresponde a las entregas oficiales e hitos académicos del cuatrimestre. |
| `develop` | Rama principal de integración continua. Es el punto de encuentro donde se consolida el código validado antes de ser promovido a producción. |
| `feature/*` | Cada tarea, pantalla o módulo técnico se desarrolla en una rama aislada creada a partir de `develop` (por ejemplo, `feature/barcode-scanner`, `feature/room-database`, `feature/backend-api` o `feature/sync-worker`). Una vez completado y testeado el módulo, se solicita su integración. |
| `fix/*` | Resolución puntual de inconsistencias, errores visuales o desajustes lógicos detectados durante la integración, sin interrumpir el flujo de las ramas de desarrollo. |

```text
main      ●─────────────────────────────●   (entregas)
           \                           /
develop     ●────●─────────●──────●───●
                  \       /        \
feature/*          ●──●──●          ● fix/*
```

## Commits

Cada confirmación de código sigue el estándar de [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/),
con avances incrementales y trazables:

```text
<tipo>(<alcance opcional>): <descripción corta en imperativo>
```

| Tipo | Cuándo usarlo |
|---|---|
| `feat` | Nueva funcionalidad |
| `fix` | Corrección de un error |
| `docs` | Cambios solo de documentación |
| `style` | Formato sin cambios de lógica (espacios, imports) |
| `refactor` | Reestructura de código sin cambiar su comportamiento |
| `test` | Agrega o corrige pruebas |
| `build` | Gradle, dependencias, Docker |
| `ci` | Workflows de GitHub Actions |
| `chore` | Tareas de mantenimiento que no tocan `app/` ni los tests |

Ejemplos:

```text
feat(scanner): agrega lectura de EAN-13 con ML Kit
fix(sync): evita duplicar movimientos pendientes al reintentar
docs: documenta estrategia de ramificacion
```

## Pull Requests

La incorporación de código desde cualquier rama de funcionalidad hacia `develop` se realiza exclusivamente
mediante Pull Request. Esta instancia contempla:

1. **Revisión técnica** del código por parte del desarrollador.
2. **Verificación de alcance** junto con la Product Owner y el diseñador UX/UI, para garantizar que el cambio
   funcione a nivel lógico, respete fielmente el diseño visual y responda a los objetivos estratégicos del producto.

Pasar de `develop` a `main` ocurre solo al cerrar un hito o entrega del cuatrimestre.
