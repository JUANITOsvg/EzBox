import {Boxes, ScanBarcode, TrendingUp, UserRound} from 'lucide-react';
import React from 'react';
import {Img, interpolate, staticFile, useCurrentFrame, useVideoConfig} from 'remotion';
import {fundido, resorte} from '../comun/anim';
import {Escena} from '../comun/Escena';
import {Flecha} from '../comun/Flecha';
import {Seccion, Tarjeta, Titulo} from '../comun/Textos';
import {C, SANS} from '../tema';

const MODULOS = ['Panel', 'Artículos', 'Compras', 'Ventas', 'Proveedores', 'Clientes', 'Ubicaciones', 'Etiquetas', 'Reportes', 'Usuarios y roles', 'Alertas', 'Integraciones'];

/** Maqueta genérica, rotulada como ejemplo: no reproduce ninguna marca ni producto real. */
const PlataformaEjemplo: React.FC<{p: number}> = ({p}) => (
  <div style={{width: 900, height: 560, background: C.blanco, borderRadius: 20, border: `2px solid ${C.borde}`, overflow: 'hidden', display: 'flex', opacity: p, translate: `0px ${(1 - p) * 30}px`, fontFamily: SANS}}>
    <div style={{width: 230, background: '#F1F1F4', padding: 18, display: 'flex', flexDirection: 'column', gap: 9}}>
      {MODULOS.map((m) => (
        <div key={m} style={{fontSize: 19, color: '#55525A', padding: '5px 10px', borderRadius: 8, background: m === 'Panel' ? '#DCDCE3' : 'transparent'}}>
          {m}
        </div>
      ))}
    </div>
    <div style={{flex: 1, padding: 24, display: 'flex', flexDirection: 'column', gap: 16}}>
      <div style={{display: 'flex', gap: 14}}>
        {['Valor total', 'Órdenes', 'Bajo stock'].map((t) => (
          <div key={t} style={{flex: 1, height: 90, borderRadius: 12, background: '#F1F1F4', padding: 12, fontSize: 17, color: '#77737C'}}>
            {t}
          </div>
        ))}
      </div>
      <div style={{flex: 1, borderRadius: 12, background: '#F6F6F8', display: 'flex', alignItems: 'flex-end', gap: 14, padding: 20}}>
        {[50, 80, 35, 95, 60, 70, 40, 85].map((h, i) => (
          <div key={i} style={{flex: 1, height: `${h}%`, background: '#D5D3DA', borderRadius: 6}} />
        ))}
      </div>
      <div style={{display: 'flex', gap: 10}}>
        {['Filtros', 'Exportar', 'Importar', 'Configurar'].map((t) => (
          <div key={t} style={{fontSize: 17, color: '#77737C', border: '2px solid #E2E1E6', borderRadius: 8, padding: '6px 12px'}}>
            {t}
          </div>
        ))}
      </div>
    </div>
  </div>
);

// 1.3 · 1:40–2:30 · Propuesta de valor y diferencia con plataformas de gestión.
export const E04Propuesta: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const cadena = fundido(f, 0, 25.5 * fps, 14);
  const comp = resorte(f, fps, 26 * fps);
  const ez = resorte(f, fps, 33 * fps);
  return (
    <Escena>
      <Seccion numero="1.3" texto="Propuesta de valor" />
      <div style={{opacity: cadena}}>
        <Titulo en={1} style={{position: 'absolute', left: 96, top: 150, width: 1700}}>
          Del problema al valor
        </Titulo>
        <div style={{position: 'absolute', left: 96, top: 380, display: 'flex', alignItems: 'center', gap: 10}}>
          {[
            {en: 3, t: 'Problema', b: 'Papel lento y con errores', i: <Boxes size={40} />, c: C.rojo},
            {en: 7.5, t: 'Usuario', b: 'El operario en movimiento', i: <UserRound size={40} />, c: C.ciruela},
            {en: 10, t: 'Solución', b: 'Escanear, registrar, sincronizar', i: <ScanBarcode size={40} />, c: C.ciruela},
            {en: 15.5, t: 'Valor', b: 'Menos tiempo, menos errores, historial', i: <TrendingUp size={40} />, c: C.verde},
          ].map((x, i) => (
            <React.Fragment key={x.t}>
              {i > 0 ? <Flecha en={x.en - 0.6} ancho={56} /> : null}
              <Tarjeta en={x.en} color={x.c} icono={x.i} titulo={x.t} bajada={x.b} style={{width: 370, flexDirection: 'column', alignItems: 'flex-start', minHeight: 300}} />
            </React.Fragment>
          ))}
        </div>
      </div>

      <div style={{opacity: interpolate(f, [25.5 * fps, 26 * fps], [0, 1], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'})}}>
        <Titulo en={26} tam={60} style={{position: 'absolute', left: 96, top: 150, width: 1700}}>
          Mucha gestión para quien solo registra
        </Titulo>
        <div style={{position: 'absolute', left: 96, top: 300}}>
          <PlataformaEjemplo p={comp} />
          <div style={{fontFamily: SANS, fontSize: 22, color: C.textoSuave, marginTop: 14, opacity: comp}}>
            Ejemplo ilustrativo, no es captura real
          </div>
        </div>
        <div style={{position: 'absolute', left: 1120, top: 270, display: 'flex', gap: 40, alignItems: 'center', opacity: ez, translate: `${(1 - ez) * 40}px 0px`}}>
          <div style={{width: 300, height: 667, borderRadius: 36, border: '10px solid #121014', overflow: 'hidden', boxShadow: '0 30px 60px rgba(61,0,80,0.2)'}}>
            <Img src={staticFile('fotos/inicio.png')} style={{width: '100%'}} />
          </div>
          <div style={{fontFamily: SANS, display: 'flex', flexDirection: 'column', gap: 22, width: 360}}>
            {['Circuito corto', 'Un solo perfil', 'Funciona sin conexión', 'Precio para PyMEs'].map((t, i) => {
              const p = resorte(f, fps, (37 + i * 2.6) * fps);
              return (
                <div key={t} style={{fontSize: 34, fontWeight: 700, color: C.ciruela, opacity: p, translate: `${(1 - p) * 30}px 0px`, display: 'flex', gap: 14, alignItems: 'center'}}>
                  <div style={{width: 14, height: 14, borderRadius: 7, background: C.verde}} />
                  {t}
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </Escena>
  );
};
