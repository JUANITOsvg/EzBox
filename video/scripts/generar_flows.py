#!/usr/bin/env python3
"""Genera los flows de Maestro de cada escena (video/flows/*.yaml).

Todas las acciones siguen el mismo patrón, para que la grabación vaya al ritmo real de la app:
  1. esperar a que el elemento esté visible,
  2. esperar a que termine la animación de la pantalla,
  3. anotar una marca en la toma (control.js /marca: segundo exacto del toque, para animar en Remotion),
  4. recién ahí tocar o escribir.
Las pausas de lectura van después de que la pantalla se asentó. No se usa hideKeyboard (si el teclado ya
está cerrado, Maestro manda BACK y saca a la app de la pantalla): el teclado se cierra con su propia tecla
de acción (Siguiente / Listo / ✓) o navegando.

Uso: python3 video/scripts/generar_flows.py
"""
from pathlib import Path
from urllib.parse import quote

FLOWS = Path(__file__).resolve().parent.parent / "flows"
EMU, TEL = "emulator-5554", "ZY22KSCPZF"
CTRL = "http://127.0.0.1:7777"


class Escena:
    def __init__(self, archivo, titulo, serial):
        self.archivo, self.titulo, self.s = archivo, titulo, serial
        self.l = []

    # ---- primitivas -------------------------------------------------------------------------------
    def raw(self, *lineas):
        self.l += lineas
        return self

    def get(self, ruta):
        return self.raw(f"- evalScript: ${{http.get('{CTRL}{ruta}')}}")

    def marca(self, etiqueta):
        return self.get(f"/marca?serial={self.s}&label={quote(etiqueta)}")

    def asentar(self, ms=2500):
        return self.raw(f"- waitForAnimationToEnd: {{ timeout: {ms} }}")

    def pausa(self, ms):
        return self.raw(f"- runFlow: {{ file: comun/pausa.yaml, env: {{ MS: {ms} }} }}")

    def ver(self, texto, ms=15000):
        return self.raw(f'- extendedWaitUntil: {{ visible: "{texto}", timeout: {ms} }}')

    def no_ver(self, texto, ms=15000):
        return self.raw(f'- extendedWaitUntil: {{ notVisible: "{texto}", timeout: {ms} }}')

    # ---- acciones ---------------------------------------------------------------------------------
    def tocar(self, texto, indice=None, marca=None):
        self.ver(texto).asentar().marca(marca or f"toque: {texto}")
        if indice is None:
            return self.raw(f'- tapOn: "{texto}"')
        return self.raw(f'- tapOn: {{ text: "{texto}", index: {indice} }}')

    def tocar_punto(self, punto, marca):
        return self.asentar().marca(marca).raw(f'- tapOn: {{ point: "{punto}" }}')

    def escribir(self, texto):
        return self.asentar(1500).marca(f"escribe: {texto}").raw(f'- inputText: "{texto}"').asentar(1500)

    def borrar(self, n):
        return self.raw(f"- eraseText: {n}")

    def tecla_accion(self, marca):
        """Tecla de acción del teclado (Siguiente / Listo / ✓)."""
        return self.asentar(1500).marca(marca).raw("- pressKey: Enter")

    def grabar(self):
        return self.get(f"/rec/start?serial={self.s}&name={self.nombre}")

    def cortar(self):
        return self.get(f"/rec/stop?serial={self.s}&name={self.nombre}")

    def abrir_inicio(self):
        """Fuera de cámara: app abierta en Inicio, con la sesión vigente."""
        return self.raw("- stopApp", "- launchApp").ver("Actividad de hoy").asentar()

    @property
    def nombre(self):
        return self.archivo.split("_")[0] + "_" + self.archivo.split("_")[1]

    def guardar(self):
        cab = [
            "# Generado por video/scripts/generar_flows.py — no editar a mano.",
            "appId: com.boxco.ezbox",
            f'name: "{self.titulo}"',
            "---",
        ]
        (FLOWS / f"{self.archivo}.yaml").write_text("\n".join(cab + self.l) + "\n", encoding="utf-8")


def escaneo_caminando(e, cantidad):
    """Egreso de Stock → la cámara camina hacia el QR de la caja → lo lee → cantidad → ✓ del teclado."""
    e.tocar("Egreso de Stock")
    e.ver("Apuntá al código de barras o QR").asentar(1500).pausa(1500)
    e.marca("camina hacia el QR").get("/pose/caminar")
    e.ver("Caja de cartón 40x30x30", 25000).marca("código leído").asentar().pausa(2500)
    e.escribir(cantidad).pausa(1200)
    e.tecla_accion("confirma con el teclado")


escenas = []

# 01 · Acceso: primer inicio sin red, contraseña equivocada y login (RF01) -------------------------------
e = Escena("escena_01_acceso", "Escena 01 · Acceso (RF01): primer inicio sin red, error y login", EMU)
e.get(f"/airplane/on?serial={EMU}").raw(
    '- setClipboard: "EzBox"',
    "- launchApp:", "    clearState: true", "    permissions: { camera: allow }",
).ver("Iniciar sesión").asentar()
e.grabar().pausa(1500)
e.tocar("nombre@empresa.com").escribir("juan.perez@ezbox.com").tecla_accion("siguiente campo")
e.escribir("ezbox123").tecla_accion("cierra el teclado").pausa(700)
e.tocar("Ingresar como operario")
e.ver("Se requiere conexión con el servidor para iniciar sesión").asentar().pausa(3500)
e.marca("vuelve la red").get(f"/airplane/off?serial={EMU}").pausa(2500)
for clave, resultado, ms in (("ezbox321", "Correo o contraseña incorrectos, o usuario inactivo", 15000),
                             ("ezbox123", "Actividad de hoy", 30000)):
    e.ver("Contraseña").tocar_punto("40%,70%", "toque: contraseña").borrar(12)
    e.escribir(clave).tecla_accion("cierra el teclado").pausa(700)
    e.tocar("Ingresar como operario").ver(resultado, ms).asentar().pausa(3500)
e.cortar()
escenas.append(e)

# 02 · Egreso escaneando (RF02) y sincronización (RF04) -------------------------------------------------
e = Escena("escena_02_egreso", "Escena 02 · Egreso escaneando (RF02) y sincronización (RF04)", EMU)
e.abrir_inicio().get("/pose/inicio")
e.grabar().pausa(2000)
escaneo_caminando(e, "3")
e.ver("Actividad de hoy").asentar().pausa(3000)
e.tocar("Historial").ver("SINCRONIZADO", 45000).asentar().pausa(2500)
e.tocar("Caja de cartón 40x30x30", indice=0).ver("Detalle del movimiento").asentar().pausa(4000)
e.cortar()
escenas.append(e)

# 03 · Prevención de errores: egreso mayor al stock y artículo no registrado ----------------------------
e = Escena("escena_03_errores", "Escena 03 · Prevención de errores: egreso mayor al stock y artículo no registrado", EMU)
e.abrir_inicio().get("/pose/inicio")
e.grabar().pausa(1500)
escaneo_caminando(e, "11")
e.ver("Stock insuficiente.*").marca("bloqueo por stock").asentar().pausa(4500)
e.tocar("Volver").ver("Actividad de hoy").asentar().pausa(1200)
e.get("/pose/inicio")
e.tocar("Egreso de Stock").ver("Apuntá al código de barras o QR").asentar(1500).pausa(1000)
e.tocar("Ingresar Manualmente").ver("Ingresar código").asentar()
e.tocar("Ej. 7798123456783").escribir("7790001999998").pausa(1000)
e.tocar("Buscar").ver("Artículo no registrado").marca("artículo no registrado").asentar().pausa(4500)
e.cortar().raw('- tapOn: "Cerrar"')
escenas.append(e)

# 04 · Consultas (RF03): inventario, ficha, historial, detalle y filtro ---------------------------------
e = Escena("escena_04_consultas", "Escena 04 · Consultas (RF03): inventario, ficha, historial, detalle y filtro", EMU)
e.abrir_inicio()
e.grabar().pausa(1500)
e.tocar("Inventario").ver("Buscar por nombre o código").asentar().pausa(2500)
e.tocar("Buscar por nombre o código").escribir("caja").pausa(1500)
e.tocar("Caja de cartón 40x30x30").ver("Información del producto").asentar().pausa(4000)
e.tocar("Volver").ver("Buscar stock").asentar().pausa(800)
e.tocar("Historial").ver("Movimientos recientes").asentar().pausa(2500)
e.tocar("Caja de cartón 40x30x30", indice=0).ver("Detalle del movimiento").asentar().pausa(4000)
e.tocar("Volver").ver("Movimientos recientes").asentar().pausa(1000)
e.tocar("Requiere revisión").ver("No hay movimientos que requieran revisión.").asentar().pausa(3500)
e.tocar("Requiere revisión").asentar().pausa(1500)
e.cortar()
escenas.append(e)

# 05 · Permiso de cámara rechazado y recuperación con ingreso manual ------------------------------------
e = Escena("escena_05_permiso", "Escena 05 · Permiso de cámara rechazado y recuperación con ingreso manual", EMU)
e.raw("- stopApp", "- launchApp:", "    permissions: { camera: deny }").ver("Actividad de hoy").asentar()
e.grabar().pausa(1200)
e.tocar("Egreso de Stock").ver("Don.t allow").asentar().pausa(2000)
e.tocar("Don.t allow").ver("Sin permiso de cámara.*").marca("sin permiso").asentar(1500).pausa(3500)
e.tocar("Ingresar Manualmente").ver("Ingresar código").asentar()
e.tocar("Ej. 7798123456783").escribir("7790001000019").pausa(1000)
e.tocar("Buscar").ver("Caja de cartón 40x30x30").marca("encontrado por código").asentar().pausa(3000)
e.tocar("Volver").ver("Actividad de hoy").asentar().pausa(1000)
e.cortar().raw("- launchApp:", "    permissions: { camera: allow }")
escenas.append(e)

# Preparación del teléfono (fuera de cámara) -------------------------------------------------------------
e = Escena("prep_telefono_pedro", "Preparación · Dispositivo B (teléfono) con la sesión de Pedro", TEL)
e.raw('- setClipboard: "EzBox"', "- launchApp:", "    clearState: true", "    permissions: { camera: allow }")
e.ver("Iniciar sesión").asentar()
e.tocar("nombre@empresa.com").escribir("pedro.gomez@ezbox.com").tecla_accion("siguiente")
e.escribir("ezbox123").tecla_accion("cierra")
e.tocar("Ingresar como operario").ver("Actividad de hoy", 30000).asentar()
escenas.append(e)

# 06 · Sin conexión (RF04): registrar offline y persistencia al cerrar la app ---------------------------
e = Escena("escena_06_offline", "Escena 06 · Sin conexión (RF04): registrar offline y persistencia al cerrar la app", EMU)
e.abrir_inicio().ver("Online").get("/pose/inicio")
e.grabar().pausa(1500)
e.marca("modo avión").get(f"/airplane/on?serial={EMU}").ver("Offline").asentar().pausa(3000)
escaneo_caminando(e, "3")
e.ver("Actividad de hoy").asentar().pausa(3500)
e.tocar("Historial").ver("PENDIENTE").asentar().pausa(3500)
e.marca("cierre forzado").raw("- stopApp").pausa(2000)
e.marca("reapertura").raw("- launchApp").ver("Actividad de hoy").asentar().pausa(2500)
e.tocar("Historial").ver("PENDIENTE").asentar().pausa(3000)
e.cortar().get("/pose/inicio")
escenas.append(e)

# 07 · Conflicto entre dos dispositivos (RF04, P08), en cuatro tramos alternados ------------------------
e = Escena("escena_07a_pedro_offline", "Escena 07a · Pedro (teléfono) sin red saca 6 cajas: válido para lo que conoce (stock 7)", TEL)
e.ver("Actividad de hoy").asentar()
e.grabar().pausa(1500)
e.marca("sin red").get(f"/reverse/off?serial={TEL}").get(f"/airplane/on?serial={TEL}")
e.ver("Offline", 20000).asentar().pausa(2000)
e.tocar("Egreso de Stock").ver("Ingresar Manualmente").asentar(1500).pausa(800)
e.tocar("Ingresar Manualmente").ver("Ingresar código").asentar()
e.tocar("Ej. 7798123456783").escribir("7790001000019").pausa(800)
e.tocar("Buscar").ver("Caja de cartón 40x30x30").asentar().pausa(1500)
e.escribir("6").pausa(1000).tecla_accion("confirma con el teclado")
e.ver("Actividad de hoy").asentar().pausa(3500)
e.cortar()
escenas.append(e)

e = Escena("escena_07b_juan_reconecta", "Escena 07b · Juan (emulador) recupera la red: su egreso se sincroniza primero", EMU)
e.ver("Movimientos recientes").asentar()
e.grabar().pausa(1500)
e.marca("vuelve la red").get(f"/airplane/off?serial={EMU}")
e.no_ver("PENDIENTE", 60000).marca("sincronizado").asentar().pausa(3500)
e.cortar()
escenas.append(e)

e = Escena("escena_07c_pedro_reconecta", "Escena 07c · Pedro recupera la red: el servidor acepta y marca «requiere revisión»", TEL)
e.tocar("Historial").ver("PENDIENTE").asentar()
e.grabar().pausa(2000)
e.marca("vuelve la red").get(f"/airplane/off?serial={TEL}").get(f"/reverse/on?serial={TEL}")
e.ver("REVISIÓN", 90000).marca("marca de revisión").asentar().pausa(3000)
e.tocar("Requiere revisión").asentar().pausa(3000)
e.tocar("Caja de cartón 40x30x30", indice=0).ver("Detalle del movimiento").asentar().pausa(4500)
e.cortar()
escenas.append(e)

e = Escena("escena_07d_stock_final", "Escena 07d · Stock final en el servidor: 7 − 3 − 6 = −2", EMU)
e.abrir_inicio().pausa(4000)  # al abrirse, la app sincroniza y descarga el catálogo
e.grabar().pausa(1200)
e.tocar("Inventario").ver("Buscar por nombre o código").asentar()
e.tocar("Buscar por nombre o código").escribir("caja").pausa(1500)
e.tocar("Caja de cartón 40x30x30").ver("Información del producto").asentar().pausa(4500)
e.cortar()
escenas.append(e)

if __name__ == "__main__":
    for vieja in FLOWS.glob("*.yaml"):
        vieja.unlink()
    for esc in escenas:
        esc.guardar()
    print("\n".join(sorted(p.name for p in FLOWS.glob("*.yaml"))))
