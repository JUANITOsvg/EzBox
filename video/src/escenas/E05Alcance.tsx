import {Check, X} from 'lucide-react';
import React from 'react';
import {interpolate, useCurrentFrame, useVideoConfig} from 'remotion';
import {fundido, resorte} from '../comun/anim';
import {Escena} from '../comun/Escena';
import {Seccion, Titulo} from '../comun/Textos';
import {C, SANS} from '../tema';

const Item: React.FC<{texto: string; en: number; dentro: boolean}> = ({texto, en, dentro}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = resorte(f, fps, en * fps);
  return (
    <div style={{display: 'flex', gap: 18, alignItems: 'center', fontFamily: SANS, fontSize: 38, fontWeight: 600, color: dentro ? C.texto : C.textoSuave, opacity: p, translate: `${(1 - p) * 30}px 0px`}}>
      <div style={{width: 52, height: 52, borderRadius: 14, display: 'flex', alignItems: 'center', justifyContent: 'center', background: dentro ? C.verdeFondo : '#EEEAF0', color: dentro ? C.verde : C.textoSuave}}>
        {dentro ? <Check size={32} strokeWidth={3} /> : <X size={32} strokeWidth={3} />}
      </div>
      <span style={{textDecoration: dentro ? 'none' : 'line-through', textDecorationThickness: 3}}>{texto}</span>
    </div>
  );
};

const RF: React.FC<{codigo: string; titulo: string; criterio: string; en: number}> = ({codigo, titulo, criterio, en}) => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const p = resorte(f, fps, en * fps);
  return (
    <div style={{width: 820, background: C.blanco, border: `2px solid ${C.borde}`, borderRadius: 28, padding: '30px 36px', fontFamily: SANS, opacity: p, translate: `0px ${(1 - p) * 40}px`, boxShadow: '0 12px 32px rgba(61,0,80,0.08)'}}>
      <div style={{display: 'flex', gap: 20, alignItems: 'center'}}>
        <span style={{background: C.ciruela, color: C.blanco, fontWeight: 800, fontSize: 28, borderRadius: 12, padding: '6px 16px'}}>{codigo}</span>
        <span style={{fontSize: 40, fontWeight: 700, color: C.texto}}>{titulo}</span>
      </div>
      <div style={{marginTop: 18, fontSize: 28, fontWeight: 500, color: C.verde, display: 'flex', gap: 12, alignItems: 'center'}}>
        <Check size={28} strokeWidth={3} /> {criterio}
      </div>
    </div>
  );
};

// 1.4 · 2:30–3:20 · Alcance, fuera de alcance y los cuatro requisitos funcionales.
export const E05Alcance: React.FC = () => {
  const f = useCurrentFrame();
  const {fps} = useVideoConfig();
  const alcance = fundido(f, 0, 18 * fps, 14);
  const rfs = interpolate(f, [18 * fps, 18.5 * fps], [0, 1], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'});
  const cierre = resorte(f, fps, 42 * fps);
  return (
    <Escena>
      <Seccion numero="1.4" texto="Alcance y requisitos" />
      <div style={{opacity: alcance}}>
        <Titulo en={1} style={{position: 'absolute', left: 96, top: 150}}>
          Chico, coherente y completo
        </Titulo>
        <div style={{position: 'absolute', left: 96, top: 330, display: 'flex', flexDirection: 'column', gap: 28}}>
          <div style={{fontFamily: SANS, fontSize: 28, fontWeight: 700, color: C.verde, letterSpacing: 2}}>ENTRA</div>
          <Item en={3} dentro texto="Ingresos y egresos con escaneo" />
          <Item en={4} dentro texto="Stock e historial" />
          <Item en={5} dentro texto="Trabajo sin conexión" />
          <Item en={6} dentro texto="Un perfil: el operario" />
        </div>
        <div style={{position: 'absolute', left: 1060, top: 330, display: 'flex', flexDirection: 'column', gap: 28}}>
          <div style={{fontFamily: SANS, fontSize: 28, fontWeight: 700, color: C.textoSuave, letterSpacing: 2}}>QUEDA AFUERA (HOJA DE RUTA)</div>
          <Item en={9.5} dentro={false} texto="Compras y ventas" />
          <Item en={10.5} dentro={false} texto="Rol administrador" />
          <Item en={11.5} dentro={false} texto="Reportes" />
          <Item en={12.5} dentro={false} texto="IoT" />
        </div>
      </div>
      <div style={{opacity: rfs}}>
        <Titulo en={18.5} style={{position: 'absolute', left: 96, top: 150}}>
          Cuatro requisitos funcionales
        </Titulo>
        <div style={{position: 'absolute', left: 96, top: 320, display: 'grid', gridTemplateColumns: '820px 820px', gap: 36}}>
          <RF en={21} codigo="RF01" titulo="Iniciar sesión" criterio="Sin red, avisa con claridad" />
          <RF en={23.5} codigo="RF02" titulo="Registrar escaneando" criterio="Egreso mayor al stock: bloqueado" />
          <RF en={27} codigo="RF03" titulo="Stock e historial" criterio="También sin conexión" />
          <RF en={30} codigo="RF04" titulo="Sincronizar después" criterio="Sin pérdidas ni duplicados" />
        </div>
        <div style={{position: 'absolute', left: 96, top: 820, fontFamily: SANS, fontSize: 44, fontWeight: 800, color: C.ciruela, opacity: cierre, translate: `0px ${(1 - cierre) * 20}px`}}>
          Cada criterio, una prueba automática
        </div>
      </div>
    </Escena>
  );
};
