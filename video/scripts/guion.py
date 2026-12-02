"""Genera out/guion_voces.md y out/guion_voces.srt.

Textos tomados de documents/GUION_VIDEO.md y ajustados a lo que muestra cada escena y a un ritmo de
2,3 palabras por segundo, dejando 1 s de respiro al inicio y al final de cada escena.
Uso: python3 scripts/guion.py
"""
import json, os, re

RITMO = 2.3
RITMO_MAX = 2.8

# Segundo de la escena en que empieza cada frase, para que la voz caiga sobre lo que se ve
# (tiempos sacados de los toques de las capturas y de las animaciones de cada escena).
ANCLAS = {
    'E12': [('Ahora Pedro', 17.5), ('Para su', 24.5), ('Cuando vuelve', 31.5), ('Los dispositivos', 35.3),
            ('así que', 39.0), ('El servidor no', 44.3), ('La app previene', 52.0)],
    'E13': [('Presentación', 8.0), ('Dominio', 17.0), ('Datos', 27.0), ('Room, porque', 33.6),
            ('DataStore, para', 36.2), ('WorkManager, porque', 38.6), ('ML Kit', 42.5)],
    'E14': [('Tres decisiones', 7.5), ('El stock', 17.0), ('Y el usuario', 25.0)],
    'E15': [('Cortando', 6.0), ('Con 12', 11.0), ('Sincronizar', 15.0), ('Queda', 23.0)],
    'E16': [('Somos Maite', 9.0), ('Gracias', 14.5)],
}
RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

ESCENAS = [
    ('E01', '1.1', 'Apertura', 'Maite', 8,
     'Hola, somos BoxCo y esto es EzBox, Inventario Simple. Soy Maite, Product Owner.'),
    ('E02', '1.1', 'El problema', 'Maite', 42,
     'Partimos de un problema, no de una tecnología. En muchos depósitos los movimientos se anotan en papel, '
     'o en una computadora que está lejos de la mercadería. El operario hace el trabajo dos veces: anota en el lugar '
     'y después lo pasa al sistema. En el medio aparecen errores de carga, diferencias entre el stock registrado y el real, '
     'y se pierde la trazabilidad: después nadie sabe quién movió qué, ni cuándo.'),
    ('E03', '1.2', 'Usuario y contexto', 'Maite', 50,
     'Nuestro usuario es el operario. Trabaja de pie y en movimiento, muchas veces con una mano ocupada o con guantes, '
     'y registra en interacciones de pocos segundos. Además, el Wi-Fi del depósito falla: las estructuras metálicas '
     'y las zonas sin cobertura cortan la conexión. Por eso la solución tiene que ser móvil: hay que llevar el sistema '
     'a la mercadería. El celular aporta la cámara para escanear, almacenamiento local para seguir sin red '
     'y sincronización en segundo plano.'),
    ('E04', '1.3', 'Propuesta de valor', 'Maite', 50,
     'Nuestra propuesta se resume así. Problema: registrar en papel es lento y genera errores. Usuario: el operario '
     'en movimiento. Solución: escanear, registrar en el momento, funcionar sin conexión y sincronizar. Valor: menos '
     'tiempo, menos errores y un historial confiable. Analizamos BoxHero y Sortly: son buenas plataformas, pero mezclan '
     'la gestión con el registro. EzBox apuesta a un circuito corto, con un solo perfil, que funciona sin conexión '
     'y con un precio pensado para PyMEs y organizaciones sociales.'),
    ('E05', '1.4', 'Alcance y requisitos', 'Maite', 50,
     'El alcance es acotado a propósito: preferimos un producto chico, coherente y completo. Dejamos afuera compras '
     'y ventas, el rol administrador, los reportes y el IoT, que quedan en la hoja de ruta. Entran cuatro requisitos '
     'funcionales. RF01: iniciar sesión contra el servidor. RF02: registrar ingresos y egresos escaneando el código. '
     'RF03: consultar el stock y el historial. RF04: registrar sin conexión y sincronizar después. Cada criterio de '
     'aceptación se convirtió en una prueba. Ahora Tomás les muestra cómo se usa.'),
    ('E06', '2.1', 'Diseño de la experiencia', 'Tomás', 45,
     'Soy Tomás, diseñador UX/UI. El flujo principal es: elegir ingreso o egreso, escanear, indicar la cantidad '
     'y confirmar. Son cuatro interacciones, y el requisito de usabilidad fija un máximo de cinco. Diseñamos para alguien '
     'con guantes y apurado: botones grandes, jerarquía clara y reconocimiento antes que recuerdo. Y el diseño contempla '
     'los finales alternativos: código no reconocido, cantidad inválida, egreso mayor al stock y primer inicio sin conexión.'),
    ('E07', '2.2', 'Inicio de sesión', 'Tomás', 20,
     'La primera vez hace falta conexión, y la app lo avisa con claridad. Si la contraseña es incorrecta, '
     'el mensaje lo dice. Con los datos correctos entra, y la sesión queda guardada.'),
    ('E08', '2.3', 'Registrar un egreso', 'Tomás', 40,
     'El operario toca Egreso y se abre el escáner. Apunta a la caja y la cámara la reconoce sola, sin escribir nada. '
     'La cantidad arranca vacía y con el cursor listo: pone 3 y confirma. Son cuatro interacciones. El stock pasó '
     'de 10 a 7, y el movimiento ya figura sincronizado en el historial, con quién lo hizo, cuándo y desde qué dispositivo.'),
    ('E09', '2.4', 'Prevención de errores', 'Tomás', 35,
     'Ahora un error típico: alguien escribe 11 en lugar de 1. La app bloquea el egreso y muestra cuánto hay disponible '
     'y cuándo fue la última sincronización. Si el código no está en el catálogo, informa «Artículo no registrado». '
     'Y si se rechaza el permiso de cámara, la app no se cierra: ofrece el ingreso manual.'),
    ('E10', '2.5', 'Consultas', 'Tomás', 30,
     'Desde Inventario se ve el stock de cada artículo, con sus pendientes y la última sincronización. El historial '
     'muestra primero lo más reciente, con el operario y el estado. Los movimientos no se editan ni se borran: '
     'una corrección es un movimiento nuevo.'),
    ('E11', '2.6', 'Sin conexión', 'Tomás', 30,
     'Ahora el operario entra en una zona sin señal. La app avisa que está offline y sigue igual: registra un egreso '
     'de 3 y el stock baja a 4, pendiente. Aunque se cierre la app, el pendiente sigue ahí. ¿Y si otra persona movió '
     'la misma caja? Eso lo explica Juan.'),
    ('E12', '3.1', 'Offline-first y conflicto', 'Juan', 60,
     'Soy Juan, el desarrollador. Esto es offline-first: todo movimiento se guarda primero en Room, con un UUID generado '
     'en el teléfono y estado pendiente, haya red o no. La app nunca espera al servidor. Ahora Pedro, en otro dispositivo y sin red, saca 6 cajas. '
     'Su egreso también queda pendiente. Para su teléfono es válido, porque conocía un stock de 7: no sabe lo que hizo Juan. Cuando vuelve la red, WorkManager envía los pendientes. Los '
     'dispositivos mandan movimientos, nunca el stock final, así que el servidor suma: 7 menos 3 menos 6 da menos 2. '
     'El servidor no rechaza ese egreso, porque la mercadería ya salió: lo acepta y lo marca para revisión. La app '
     'previene lo que sabe que está mal; el servidor registra lo que ocurrió y lo señala.'),
    ('E13', '3.2', 'Arquitectura', 'Juan', 50,
     'La app sigue MVVM con Clean Architecture, en tres capas que se prueban por separado. Presentación: pantallas en Compose y ViewModels que '
     'exponen el estado con StateFlow, así la pantalla solo dibuja lo que recibe. Dominio: Kotlin puro, con casos de uso como RegistrarMovimiento, donde vive la '
     'regla del egreso, probada sin celular. Datos: repositorios sobre Room, DataStore y la API, que esconden de dónde viene cada dato. Room, porque los datos '
     'son relacionales. DataStore, para la sesión. WorkManager, porque espera la red y reintenta. ML Kit con CameraX, '
     'porque lee los códigos sin conexión.'),
    ('E14', '3.3', 'Servidor y seguridad', 'Juan', 35,
     'El servidor usa Spring Boot y PostgreSQL, y se levanta con Docker Compose. Tres decisiones: el UUID único '
     'vuelve idempotente el envío, y un reenvío vuelve como duplicado, sin sumar dos veces. El stock se actualiza con un UPDATE atómico que devuelve el saldo nuevo, '
     'así dos lotes no se pisan. Y el usuario sale del token: sin token válido, responde 401. Ningún dispositivo puede registrar a nombre de otro.'),
    ('E15', '3.4', 'Validación', 'Juan', 35,
     'Pasan cincuenta y nueve pruebas, sin fallas. Cortando la red a mitad del envío: cero perdidos y cero duplicados. '
     'Con 12 hilos en paralelo, el stock final dio exacto siempre. Sincronizar 30 movimientos tarda alrededor de medio '
     'segundo, con un límite de cinco: diez veces por debajo. Queda pendiente el lote de códigos impresos y el despliegue con HTTPS. Son tareas de despliegue, no del producto.'),
    ('E16', '3.5', 'Cierre', 'Juan', 20,
     'EzBox lleva el registro a donde está la mercadería: cuatro toques, con guantes y sin señal. Somos Maite, Tomás y Juan, de BoxCo, '
     'y esto fue EzBox. Gracias.'),
]

def tc(s, srt=False):
    h, r = divmod(s, 3600); m, r = divmod(r, 60)
    return f'{int(h):02d}:{int(m):02d}:{int(r):02d},{int(round((r % 1) * 1000)):03d}' if srt else f'{int(m)}:{r:05.2f}'

md = ['# Guion de voces · video EzBox (10:00)', '',
      'Locución en español rioplatense, a unas 2,3 palabras por segundo. Cada escena deja 1 s de silencio al inicio y al final.',
      'Los tiempos son del video `out/demo.mp4`. Texto basado en `documents/GUION_VIDEO.md`, ajustado a lo que muestra cada escena.', '',
      '| Escena | Bloque | Video | Voz | Quién | Palabras | Holgura |', '|---|---|---|---|---|---|---|']
cuerpo, srt, n, t0 = [], [], 1, 0.0
karaoke = []  # para el teleprompter: cada frase con el tiempo de cada palabra
for id_, bloque, titulo, quien, dur, texto in ESCENAS:
    palabras = len(texto.split())
    voz = palabras / RITMO
    a, b = t0 + 1, t0 + 1 + voz
    assert voz <= dur - 2, f'{id_}: {palabras} palabras ({voz:.1f} s) no entran en {dur - 2} s'
    md.append(f'| {id_} {titulo} | {bloque} | {tc(t0)}–{tc(t0 + dur)} | {tc(a)}–{tc(b)} | {quien} | {palabras} | {dur - 2 - voz:.1f} s |')
    cuerpo += [f'## {id_} · {titulo} · {tc(a)} · {quien}', '', texto, '']
    # Bloques anclados a lo que pasa en pantalla (ANCLAS): cada bloque arranca en su segundo de la escena,
    # al ritmo normal; si no entra antes del bloque siguiente, se acelera hasta RITMO_MAX.
    cortes = [(0, 1.0)] + sorted((texto.index(pre), seg) for pre, seg in ANCLAS.get(id_, []))
    bloques = [(texto[c:(cortes[i + 1][0] if i + 1 < len(cortes) else None)].strip(), seg) for i, (c, seg) in enumerate(cortes)]
    t = a
    for i, (bl, seg) in enumerate(bloques):
        t = max(t0 + seg, t + 0.3) if i else t
        meta = t0 + (bloques[i + 1][1] - 0.2 if i + 1 < len(bloques) else dur - 1)
        ritmo = min(RITMO_MAX, max(RITMO, len(bl.split()) / max(0.1, meta - t)))
        # subtítulos: frases agrupadas hasta ~14 palabras, con tiempo proporcional a las palabras
        grupos, g = [], ''
        for fr in re.findall(r'[^.?!:]+[.?!:]?', bl):
            if g and len((g + fr).split()) > 14:
                grupos.append(g.strip()); g = ''
            g += fr
        grupos.append(g.strip())
        for g in grupos:
            d = len(g.split()) / ritmo
            # dentro de la frase, las palabras seguidas de coma o punto se sostienen un poco más
            pesos = [1 + (0.6 if w[-1] in ',;' else 1.0 if w[-1] in '.:?!' else 0) for w in g.split()]
            k, u, palabras_t = d / sum(pesos), t, []
            for w, pz in zip(g.split(), pesos):
                palabras_t.append({'w': w, 'a': round(u, 3), 'b': round(u + pz * k, 3)})
                u += pz * k
            karaoke.append({'escena': id_, 'titulo': titulo, 'quien': quien, 'inicioEscena': t0, 'finEscena': t0 + dur,
                            'a': round(t, 3), 'b': round(t + d, 3), 'palabras': palabras_t})
            srt += [str(n), f'{tc(t, True)} --> {tc(t + d, True)}', f'{quien.upper()}: {g}', '']
            n += 1; t += d
    assert t <= t0 + dur - 0.5, f'{id_}: la voz termina en {t - t0:.1f} s de {dur}'
    t0 += dur
assert t0 == 600
open(f'{RAIZ}/out/guion_voces.md', 'w').write('\n'.join(md + [''] + cuerpo))
open(f'{RAIZ}/out/guion_voces.srt', 'w').write('\n'.join(srt))
json.dump(karaoke, open(f'{RAIZ}/src/datos/guion.json', 'w'), ensure_ascii=False)
print('\n'.join(md[6:]))
