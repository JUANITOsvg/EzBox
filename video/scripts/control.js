// Servidor de control local para las grabaciones (FASE 4).
// Los flows de Maestro lo llaman con http.get(...) desde evalScript, así cada escena es un único flow continuo.
//
//   GET /pose/inicio    cámara virtual del emulador en la sala, mirando hacia un costado (sin código a la vista)
//   GET /pose/caminar   recorrido de 9 s: gira de a poco hacia el QR de la caja (póster "wall") y se acerca
//                       hasta leerlo; responde enseguida y camina en segundo plano
//   GET /rec/start?serial=..&name=..   empieza a grabar
//   GET /rec/stop?serial=..&name=..    termina y deja la toma en video/capturas-crudas/
//   GET /marca?serial=..&label=..      anota el segundo de la toma en que pasa algo (toques, lecturas),
//                                      en capturas-crudas/<name>.marcas.json, para animar en Remotion
//   GET /reverse/on|off?serial=..      abre o cierra el túnel adb reverse del teléfono (su "red" hacia el servidor)
//   GET /airplane/on|off?serial=..     modo avión real del dispositivo
//   GET /modo/ensayo | /modo/grabar    en ensayo, /rec/* y /marca no hacen nada (para probar los flows)
//
// Emulador: graba el host (adb emu screenrecord): 30 fps constantes y sin cargar al sistema invitado.
// Teléfono: adb shell screenrecord (cuadros solo cuando cambia la pantalla; se normaliza al convertir).
//
// Uso: node video/scripts/control.js   (escucha en 127.0.0.1:7777)
const http = require('http');
const fs = require('fs');
const path = require('path');
const { execFileSync, spawn } = require('child_process');

const SDK = path.join(process.env.HOME, 'Android/Sdk');
const ADB = path.join(SDK, 'platform-tools/adb');
const CRUDAS = path.join(__dirname, '..', 'capturas-crudas');
fs.mkdirSync(CRUDAS, { recursive: true });

// Cliente gRPC del emulador (pose del modelo físico que mueve la cámara de la escena virtual).
const grpc = require('@grpc/grpc-js');
const loader = require('@grpc/proto-loader');
const runDir = `/run/user/${process.getuid()}/avd/running`;
function cliente() {
  const ini = fs.readdirSync(runDir).find((f) => f.endsWith('.ini'));
  const txt = fs.readFileSync(path.join(runDir, ini), 'utf8');
  const port = txt.match(/grpc\.port=(\d+)/)[1];
  const token = txt.match(/grpc\.token=(\S+)/)[1];
  const lib = path.join(SDK, 'emulator/lib');
  const def = loader.loadSync(path.join(lib, 'emulator_controller.proto'), { includeDirs: [lib], enums: String });
  const pkg = grpc.loadPackageDefinition(def).android.emulation.control;
  const md = new grpc.Metadata();
  md.add('authorization', 'Bearer ' + token);
  return { c: new pkg.EmulatorController('127.0.0.1:' + port, grpc.credentials.createInsecure()), md };
}
function fijar(target, data, interpolation) {
  const { c, md } = cliente();
  return new Promise((ok, mal) =>
    c.setPhysicalModel({ target, value: { data }, interpolation }, md, (e) => (e ? mal(e) : ok())),
  );
}
// Recorrido de la cámara virtual (posiciones medidas sobre la macro Walk_to_image_room del emulador):
// arranca dentro de la sala del póster y termina de frente al QR. El giro avanza más rápido que el paso,
// así el código queda encuadrado antes de estar lo bastante cerca para leerse.
const INICIO = { pos: [-3.971, 0.966, 0.854], rot: [0, -108, 0] };
const FIN = { pos: [-3.099, 0.966, 2.086], rot: [3, -147.2, 0] };
const CAMINATA_MS = 9000;
const suave = (t) => -(Math.cos(Math.PI * t) - 1) / 2;
const mezcla = (a, b, k) => a.map((v, i) => v + (b[i] - v) * k);
let caminando = 0;
async function caminar() {
  const id = ++caminando;
  const t0 = Date.now();
  for (;;) {
    if (id !== caminando) return; // otra orden de pose interrumpe esta caminata
    const t = Math.min(1, (Date.now() - t0) / CAMINATA_MS);
    await fijar('POSITION', mezcla(INICIO.pos, FIN.pos, suave(t)), 'STEP');
    await fijar('ROTATION', mezcla(INICIO.rot, FIN.rot, suave(Math.min(1, t * 1.4))), 'STEP');
    if (t >= 1) return;
    await espera(33);
  }
}

const adb = (serial, ...args) => execFileSync(ADB, ['-s', serial, ...args], { encoding: 'utf8' });
const esEmulador = (serial) => serial.startsWith('emulator-');
const espera = (ms) => new Promise((r) => setTimeout(r, ms));
const demo = (serial, cmd, ...args) =>
  adb(serial, 'shell', 'am', 'broadcast', '-a', 'com.android.systemui.demo', '-e', 'command', cmd, ...args);

let ensayo = false;
const tomas = {}; // serial -> { name, inicio, marcas, proceso }

const rutas = {
  '/modo/ensayo': () => { ensayo = true; },
  '/modo/grabar': () => { ensayo = false; },
  '/pose/inicio': async () => {
    caminando++;
    await fijar('POSITION', INICIO.pos, 'STEP');
    await fijar('ROTATION', INICIO.rot, 'STEP');
  },
  '/pose/caminar': () => { caminar(); },
  '/rec/start': async ({ serial, name }) => {
    // El reloj de la barra (modo demo) muestra la hora real, así coincide con la hora de los movimientos.
    const d = new Date();
    demo(serial, 'clock', '-e', 'hhmm', String(d.getHours()).padStart(2, '0') + String(d.getMinutes()).padStart(2, '0'));
    if (ensayo) return;
    const toma = { name, marcas: [] };
    if (esEmulador(serial)) {
      adb(serial, 'emu', 'screenrecord', 'start', '--fps', '30', '--bit-rate', '16000000', path.join(CRUDAS, `${name}.webm`));
    } else {
      const p = spawn(ADB, ['-s', serial, 'shell', 'screenrecord', '--bit-rate', '10000000', `/sdcard/${name}.mp4`]);
      toma.fin = new Promise((r) => p.on('exit', r));
      await espera(400); // screenrecord tarda en entregar el primer cuadro
    }
    toma.inicio = Date.now();
    tomas[serial] = toma;
  },
  '/marca': ({ serial, label }) => {
    const toma = tomas[serial];
    if (ensayo || !toma) return;
    toma.marcas.push({ label, s: +((Date.now() - toma.inicio) / 1000).toFixed(2) });
  },
  '/rec/stop': async ({ serial, name }) => {
    if (ensayo) return;
    const toma = tomas[serial];
    if (esEmulador(serial)) {
      adb(serial, 'emu', 'screenrecord', 'stop');
      await espera(2500); // el emulador termina de escribir el webm
    } else {
      // screenrecord solo escribe cuadros cuando la pantalla cambia: un cambio mínimo en la barra de estado
      // fuerza un último cuadro y conserva la cola quieta de la toma.
      demo(serial, 'network', '-e', 'wifi', 'show', '-e', 'level', '3', '-e', 'fully', 'true');
      await espera(150);
      demo(serial, 'network', '-e', 'wifi', 'show', '-e', 'level', '4', '-e', 'fully', 'true');
      await espera(300);
      adb(serial, 'shell', 'pkill', '-INT', 'screenrecord');
      await (toma?.fin || Promise.resolve());
      await espera(800);
      adb(serial, 'pull', `/sdcard/${name}.mp4`, path.join(CRUDAS, `${name}.mp4`));
      adb(serial, 'shell', 'rm', `/sdcard/${name}.mp4`);
    }
    if (toma) {
      const duracion = +((Date.now() - toma.inicio) / 1000).toFixed(2);
      fs.writeFileSync(path.join(CRUDAS, `${name}.marcas.json`), JSON.stringify({ serial, duracion, marcas: toma.marcas }, null, 2));
    }
    delete tomas[serial];
  },
  '/reverse/on': ({ serial }) => adb(serial, 'reverse', 'tcp:8080', 'tcp:8080'),
  '/reverse/off': ({ serial }) => adb(serial, 'reverse', '--remove', 'tcp:8080'),
  '/airplane/on': ({ serial }) => adb(serial, 'shell', 'cmd', 'connectivity', 'airplane-mode', 'enable'),
  '/airplane/off': ({ serial }) => adb(serial, 'shell', 'cmd', 'connectivity', 'airplane-mode', 'disable'),
};

http
  .createServer(async (req, res) => {
    const u = new URL(req.url, 'http://x');
    const f = rutas[u.pathname];
    const t = new Date().toISOString().slice(11, 23);
    try {
      if (!f) throw new Error('ruta desconocida');
      await f(Object.fromEntries(u.searchParams));
      console.log(t, ensayo ? 'ensayo' : 'ok', req.url);
      res.end('ok');
    } catch (e) {
      console.log(t, 'ERROR', req.url, e.message);
      res.statusCode = 500;
      res.end(String(e.message));
    }
  })
  .listen(7777, '127.0.0.1', () => console.log('control en 127.0.0.1:7777'));
