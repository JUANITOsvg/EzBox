import {Database, Footprints, Hand, RefreshCw, ScanBarcode, Timer, WifiOff} from 'lucide-react';
import React from 'react';
import {Escena} from '../comun/Escena';
import {Seccion, Tarjeta, Titulo} from '../comun/Textos';
import {C} from '../tema';

// 1.2 · 0:50–1:40 · Usuario, contexto de uso y por qué la solución tiene que ser móvil.
export const E03Usuario: React.FC = () => (
  <Escena>
    <Seccion numero="1.2" texto="Usuario y contexto de uso" />
    <div style={{position: 'absolute', left: 96, top: 150, width: 820}}>
      <Titulo en={1} tam={64}>
        Nuestro usuario: el operario
      </Titulo>
      <div style={{display: 'flex', flexDirection: 'column', gap: 22, marginTop: 44}}>
        <Tarjeta en={4} icono={<Footprints size={42} />} titulo="De pie y en movimiento" />
        <Tarjeta en={8} icono={<Hand size={42} />} titulo="Una mano ocupada, o guantes" />
        <Tarjeta en={11.5} icono={<Timer size={42} />} titulo="Registros de pocos segundos" />
        <Tarjeta en={16} color={C.ambar} fondo={C.ambarFondo} icono={<WifiOff size={42} />} titulo="Wi-Fi intermitente" bajada="estanterías metálicas, zonas sin señal" />
      </div>
    </div>
    <div style={{position: 'absolute', left: 1010, top: 150, width: 820}}>
      <Titulo en={26} tam={64}>
        El sistema va a la mercadería
      </Titulo>
      <div style={{display: 'flex', flexDirection: 'column', gap: 22, marginTop: 44}}>
        <Tarjeta en={34} color={C.verde} icono={<ScanBarcode size={42} />} titulo="Cámara para escanear" />
        <Tarjeta en={38} color={C.verde} icono={<Database size={42} />} titulo="Guarda en el teléfono, sin red" />
        <Tarjeta en={42} color={C.verde} icono={<RefreshCw size={42} />} titulo="Sincroniza en segundo plano" />
      </div>
    </div>
  </Escena>
);
