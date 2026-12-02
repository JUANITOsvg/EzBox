# Guion de voces · video EzBox (10:00)

Locución en español rioplatense, a unas 2,3 palabras por segundo. Cada escena deja 1 s de silencio al inicio y al final.
Los tiempos son del video `out/demo.mp4`. Texto basado en `documents/GUION_VIDEO.md`, ajustado a lo que muestra cada escena.

| Escena | Bloque | Video | Voz | Quién | Palabras | Holgura |
|---|---|---|---|---|---|---|
| E01 Apertura | 1.1 | 0:00.00–0:08.00 | 0:01.00–0:06.65 | Maite | 13 | 0.3 s |
| E02 El problema | 1.1 | 0:08.00–0:50.00 | 0:09.00–0:40.30 | Maite | 72 | 8.7 s |
| E03 Usuario y contexto | 1.2 | 0:50.00–1:40.00 | 0:51.00–1:24.91 | Maite | 78 | 14.1 s |
| E04 Propuesta de valor | 1.3 | 1:40.00–2:30.00 | 1:41.00–2:14.48 | Maite | 77 | 14.5 s |
| E05 Alcance y requisitos | 1.4 | 2:30.00–3:20.00 | 2:31.00–3:06.22 | Maite | 81 | 12.8 s |
| E06 Diseño de la experiencia | 2.1 | 3:20.00–4:05.00 | 3:21.00–3:50.57 | Tomás | 68 | 13.4 s |
| E07 Inicio de sesión | 2.2 | 4:05.00–4:25.00 | 4:06.00–4:19.91 | Tomás | 32 | 4.1 s |
| E08 Registrar un egreso | 2.3 | 4:25.00–5:05.00 | 4:26.00–4:53.39 | Tomás | 63 | 10.6 s |
| E09 Prevención de errores | 2.4 | 5:05.00–5:40.00 | 5:06.00–5:30.35 | Tomás | 56 | 8.7 s |
| E10 Consultas | 2.5 | 5:40.00–6:10.00 | 5:41.00–5:59.70 | Tomás | 43 | 9.3 s |
| E11 Sin conexión | 2.6 | 6:10.00–6:40.00 | 6:11.00–6:33.17 | Tomás | 51 | 5.8 s |
| E12 Offline-first y conflicto | 3.1 | 6:40.00–7:40.00 | 6:41.00–7:38.39 | Juan | 132 | 0.6 s |
| E13 Arquitectura | 3.2 | 7:40.00–8:30.00 | 7:41.00–8:22.30 | Juan | 95 | 6.7 s |
| E14 Servidor y seguridad | 3.3 | 8:30.00–9:05.00 | 8:31.00–9:01.43 | Juan | 70 | 2.6 s |
| E15 Validación | 3.4 | 9:05.00–9:40.00 | 9:06.00–9:34.70 | Juan | 66 | 4.3 s |
| E16 Cierre | 3.5 | 9:40.00–10:00.00 | 9:41.00–9:53.17 | Juan | 28 | 5.8 s |

## E01 · Apertura · 0:01.00 · Maite

Hola, somos BoxCo y esto es EzBox, Inventario Simple. Soy Maite, Product Owner.

## E02 · El problema · 0:09.00 · Maite

Partimos de un problema, no de una tecnología. En muchos depósitos los movimientos se anotan en papel, o en una computadora que está lejos de la mercadería. El operario hace el trabajo dos veces: anota en el lugar y después lo pasa al sistema. En el medio aparecen errores de carga, diferencias entre el stock registrado y el real, y se pierde la trazabilidad: después nadie sabe quién movió qué, ni cuándo.

## E03 · Usuario y contexto · 0:51.00 · Maite

Nuestro usuario es el operario. Trabaja de pie y en movimiento, muchas veces con una mano ocupada o con guantes, y registra en interacciones de pocos segundos. Además, el Wi-Fi del depósito falla: las estructuras metálicas y las zonas sin cobertura cortan la conexión. Por eso la solución tiene que ser móvil: hay que llevar el sistema a la mercadería. El celular aporta la cámara para escanear, almacenamiento local para seguir sin red y sincronización en segundo plano.

## E04 · Propuesta de valor · 1:41.00 · Maite

Nuestra propuesta se resume así. Problema: registrar en papel es lento y genera errores. Usuario: el operario en movimiento. Solución: escanear, registrar en el momento, funcionar sin conexión y sincronizar. Valor: menos tiempo, menos errores y un historial confiable. Analizamos BoxHero y Sortly: son buenas plataformas, pero mezclan la gestión con el registro. EzBox apuesta a un circuito corto, con un solo perfil, que funciona sin conexión y con un precio pensado para PyMEs y organizaciones sociales.

## E05 · Alcance y requisitos · 2:31.00 · Maite

El alcance es acotado a propósito: preferimos un producto chico, coherente y completo. Dejamos afuera compras y ventas, el rol administrador, los reportes y el IoT, que quedan en la hoja de ruta. Entran cuatro requisitos funcionales. RF01: iniciar sesión contra el servidor. RF02: registrar ingresos y egresos escaneando el código. RF03: consultar el stock y el historial. RF04: registrar sin conexión y sincronizar después. Cada criterio de aceptación se convirtió en una prueba. Ahora Tomás les muestra cómo se usa.

## E06 · Diseño de la experiencia · 3:21.00 · Tomás

Soy Tomás, diseñador UX/UI. El flujo principal es: elegir ingreso o egreso, escanear, indicar la cantidad y confirmar. Son cuatro interacciones, y el requisito de usabilidad fija un máximo de cinco. Diseñamos para alguien con guantes y apurado: botones grandes, jerarquía clara y reconocimiento antes que recuerdo. Y el diseño contempla los finales alternativos: código no reconocido, cantidad inválida, egreso mayor al stock y primer inicio sin conexión.

## E07 · Inicio de sesión · 4:06.00 · Tomás

La primera vez hace falta conexión, y la app lo avisa con claridad. Si la contraseña es incorrecta, el mensaje lo dice. Con los datos correctos entra, y la sesión queda guardada.

## E08 · Registrar un egreso · 4:26.00 · Tomás

El operario toca Egreso y se abre el escáner. Apunta a la caja y la cámara la reconoce sola, sin escribir nada. La cantidad arranca vacía y con el cursor listo: pone 3 y confirma. Son cuatro interacciones. El stock pasó de 10 a 7, y el movimiento ya figura sincronizado en el historial, con quién lo hizo, cuándo y desde qué dispositivo.

## E09 · Prevención de errores · 5:06.00 · Tomás

Ahora un error típico: alguien escribe 11 en lugar de 1. La app bloquea el egreso y muestra cuánto hay disponible y cuándo fue la última sincronización. Si el código no está en el catálogo, informa «Artículo no registrado». Y si se rechaza el permiso de cámara, la app no se cierra: ofrece el ingreso manual.

## E10 · Consultas · 5:41.00 · Tomás

Desde Inventario se ve el stock de cada artículo, con sus pendientes y la última sincronización. El historial muestra primero lo más reciente, con el operario y el estado. Los movimientos no se editan ni se borran: una corrección es un movimiento nuevo.

## E11 · Sin conexión · 6:11.00 · Tomás

Ahora el operario entra en una zona sin señal. La app avisa que está offline y sigue igual: registra un egreso de 3 y el stock baja a 4, pendiente. Aunque se cierre la app, el pendiente sigue ahí. ¿Y si otra persona movió la misma caja? Eso lo explica Juan.

## E12 · Offline-first y conflicto · 6:41.00 · Juan

Soy Juan, el desarrollador. Esto es offline-first: todo movimiento se guarda primero en Room, con un UUID generado en el teléfono y estado pendiente, haya red o no. La app nunca espera al servidor. Ahora Pedro, en otro dispositivo y sin red, saca 6 cajas. Su egreso también queda pendiente. Para su teléfono es válido, porque conocía un stock de 7: no sabe lo que hizo Juan. Cuando vuelve la red, WorkManager envía los pendientes. Los dispositivos mandan movimientos, nunca el stock final, así que el servidor suma: 7 menos 3 menos 6 da menos 2. El servidor no rechaza ese egreso, porque la mercadería ya salió: lo acepta y lo marca para revisión. La app previene lo que sabe que está mal; el servidor registra lo que ocurrió y lo señala.

## E13 · Arquitectura · 7:41.00 · Juan

La app sigue MVVM con Clean Architecture, en tres capas que se prueban por separado. Presentación: pantallas en Compose y ViewModels que exponen el estado con StateFlow, así la pantalla solo dibuja lo que recibe. Dominio: Kotlin puro, con casos de uso como RegistrarMovimiento, donde vive la regla del egreso, probada sin celular. Datos: repositorios sobre Room, DataStore y la API, que esconden de dónde viene cada dato. Room, porque los datos son relacionales. DataStore, para la sesión. WorkManager, porque espera la red y reintenta. ML Kit con CameraX, porque lee los códigos sin conexión.

## E14 · Servidor y seguridad · 8:31.00 · Juan

El servidor usa Spring Boot y PostgreSQL, y se levanta con Docker Compose. Tres decisiones: el UUID único vuelve idempotente el envío, y un reenvío vuelve como duplicado, sin sumar dos veces. El stock se actualiza con un UPDATE atómico que devuelve el saldo nuevo, así dos lotes no se pisan. Y el usuario sale del token: sin token válido, responde 401. Ningún dispositivo puede registrar a nombre de otro.

## E15 · Validación · 9:06.00 · Juan

Pasan cincuenta y nueve pruebas, sin fallas. Cortando la red a mitad del envío: cero perdidos y cero duplicados. Con 12 hilos en paralelo, el stock final dio exacto siempre. Sincronizar 30 movimientos tarda alrededor de medio segundo, con un límite de cinco: diez veces por debajo. Queda pendiente el lote de códigos impresos y el despliegue con HTTPS. Son tareas de despliegue, no del producto.

## E16 · Cierre · 9:41.00 · Juan

EzBox lleva el registro a donde está la mercadería: cuatro toques, con guantes y sin señal. Somos Maite, Tomás y Juan, de BoxCo, y esto fue EzBox. Gracias.
