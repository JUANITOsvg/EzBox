import {Camera, Database, KeyRound, RefreshCw} from 'lucide-react';
import React from 'react';
import {Img, staticFile, useCurrentFrame, useVideoConfig} from 'remotion';
import {fundido, resorte} from '../comun/anim';
import {Codigo} from '../comun/Codigo';
import {Escena} from '../comun/Escena';
import {Requisitos, Seccion, Tarjeta, Titulo} from '../comun/Textos';
import {CASO_DE_USO, ENTIDAD, VIEWMODEL} from '../datos/codigo';
import {C, MONO, SANS} from '../tema';

const CAPAS = [
  {nombre: 'Presentación', paquete: 'presentation/', detalle: 'Compose · ViewModel · StateFlow', desde: 8, hasta: 17},
  {nombre: 'Dominio', paquete: 'domain/', detalle: 'Modelos · casos de uso · Kotlin puro', desde: 17, hasta: 27},
  {nombre: 'Datos', paquete: 'data/', detalle: 'Room · DataStore · Retrofit · WorkManager', desde: 27, hasta: 41},
];

const Capa: React.FC<{c: (typeof CAPAS)[number]; i: number}> = ({c, i}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = resorte(f, fps, (1.5 + i * 1.6) * fps);
  const s = f / fps;
  const activa = s >= c.desde && s < c.hasta;
  return (
    <div
      style={{
        width: 640,
        borderRadius: 24,
        padding: '26px 30px',
        fontFamily: SANS,
        background: activa ? C.ciruela : C.blanco,
        border: `2px solid ${activa ? C.ciruela : C.borde}`,
        opacity: p,
        translate: `0px ${(1 - p) * 40}px`,
        boxShadow: activa ? '0 20px 40px rgba(61,0,80,0.25)' : 'none',
      }}
    >
      <div style={{display: 'flex', justifyContent: 'space-between', alignItems: 'baseline'}}>
        <span style={{fontSize: 38, fontWeight: 800, color: activa ? C.blanco : C.texto}}>{c.nombre}</span>
        <span style={{fontFamily: MONO, fontSize: 22, color: activa ? 'rgba(255,255,255,0.75)' : C.textoSuave}}>{c.paquete}</span>
      </div>
      <div style={{fontSize: 26, fontWeight: 500, marginTop: 8, color: activa ? 'rgba(255,255,255,0.85)' : C.textoSuave}}>{c.detalle}</div>
    </div>
  );
};

// 3.2 · 7:40–8:30 · Arquitectura MVVM + Clean en tres capas, con el código real, y por qué cada tecnología.
export const E13Arquitectura: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const capas = fundido(f, 0, 41 * fps, 14);
  const fig = fundido(f, 41 * fps, 51 * fps, 14);
  const bloque = (a: number, b: number) => ({position: 'absolute' as const, left: 820, top: 150, width: 1010, opacity: fundido(f, a * fps, b * fps, 12)});
  return (
    <Escena>
      <Seccion numero="3.2" texto="Arquitectura" />
      <div style={{opacity: capas}}>
        <Titulo en={0.6} tam={60} style={{position: 'absolute', left: 96, top: 150, width: 700}}>
          MVVM + Clean, en tres capas
        </Titulo>
        <div style={{position: 'absolute', left: 96, top: 360, display: 'flex', flexDirection: 'column', gap: 24}}>
          {CAPAS.map((c, i) => (
            <Capa key={c.nombre} c={c} i={i} />
          ))}
        </div>
      </div>
      <div style={{position: 'absolute', left: 96, top: 150, opacity: fig}}>
        <Img src={staticFile('figuras/fig2_arquitectura.png')} style={{height: 820, borderRadius: 16, background: C.blanco}} />
      </div>

      <div style={bloque(7.5, 17.2)}>
        <Codigo en={7.5} resaltar={[3, 5, 12]} resaltarEn={10} archivo="presentation/cantidad/CantidadViewModel.kt" codigo={VIEWMODEL} tam={23} />
      </div>
      <div style={bloque(17, 27.2)}>
        <Codigo en={17} resaltar={[8, 9, 15, 17, 19]} resaltarEn={19.5} archivo="domain/usecase/RegistrarMovimiento.kt" codigo={CASO_DE_USO} tam={19} />
      </div>
      <div style={bloque(27, 33.6)}>
        <Codigo en={27} resaltar={[1, 7, 16, 18]} resaltarEn={28.5} archivo="data/local/entity/Entidades.kt · Room" codigo={ENTIDAD} tam={19} />
      </div>
      <div style={{position: 'absolute', left: 1000, top: 150, width: 830, display: 'flex', flexDirection: 'column', gap: 22}}>
        <div style={{opacity: fundido(f, 33.4 * fps, 51 * fps, 12), display: 'flex', flexDirection: 'column', gap: 22}}>
          <Tarjeta en={33.6} icono={<Database size={40} />} titulo="Room" bajada="Catálogo y movimientos son relacionales" />
          <Tarjeta en={36.2} icono={<KeyRound size={40} />} titulo="DataStore" bajada="La sesión: pocos pares clave-valor" />
          <Tarjeta en={38.6} icono={<RefreshCw size={40} />} titulo="WorkManager" bajada="Espera la red y reintenta" />
          <Tarjeta en={42.5} icono={<Camera size={40} />} titulo="ML Kit + CameraX" bajada="Lee códigos sin red" />
        </div>
      </div>
      <Requisitos items={['MVVM + Clean', 'StateFlow', 'Room', 'Repositorios']} />
    </Escena>
  );
};
