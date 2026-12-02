import React from 'react';
import {E01Apertura} from './E01Apertura';
import {E02Problema} from './E02Problema';
import {E03Usuario} from './E03Usuario';
import {E04Propuesta} from './E04Propuesta';
import {E05Alcance} from './E05Alcance';
import {E06Experiencia} from './E06Experiencia';
import {E12Conflicto} from './E12Conflicto';
import {E13Arquitectura} from './E13Arquitectura';
import {E14Servidor} from './E14Servidor';
import {E15Validacion} from './E15Validacion';
import {E16Cierre} from './E16Cierre';
import {E07Login, E08Egreso, E09Errores, E10Consultas, E11SinConexion} from './Demos';

// Orden, duración y voz de cada escena (documents/GUION_VIDEO.md). La suma da 600 s.
export const ESCENAS: {id: string; segundos: number; componente: React.FC; voz: string; bloque: string}[] = [
  {id: 'E01-Apertura', segundos: 8, componente: E01Apertura, voz: 'Maite', bloque: '1.1'},
  {id: 'E02-Problema', segundos: 42, componente: E02Problema, voz: 'Maite', bloque: '1.1'},
  {id: 'E03-Usuario', segundos: 50, componente: E03Usuario, voz: 'Maite', bloque: '1.2'},
  {id: 'E04-Propuesta', segundos: 50, componente: E04Propuesta, voz: 'Maite', bloque: '1.3'},
  {id: 'E05-Alcance', segundos: 50, componente: E05Alcance, voz: 'Maite', bloque: '1.4'},
  {id: 'E06-Experiencia', segundos: 45, componente: E06Experiencia, voz: 'Tomás', bloque: '2.1'},
  {id: 'E07-Login', segundos: 20, componente: E07Login, voz: 'Tomás', bloque: '2.2'},
  {id: 'E08-Egreso', segundos: 40, componente: E08Egreso, voz: 'Tomás', bloque: '2.3'},
  {id: 'E09-Errores', segundos: 35, componente: E09Errores, voz: 'Tomás', bloque: '2.4'},
  {id: 'E10-Consultas', segundos: 30, componente: E10Consultas, voz: 'Tomás', bloque: '2.5'},
  {id: 'E11-SinConexion', segundos: 30, componente: E11SinConexion, voz: 'Tomás', bloque: '2.6'},
  {id: 'E12-Conflicto', segundos: 60, componente: E12Conflicto, voz: 'Juan', bloque: '3.1'},
  {id: 'E13-Arquitectura', segundos: 50, componente: E13Arquitectura, voz: 'Juan', bloque: '3.2'},
  {id: 'E14-Servidor', segundos: 35, componente: E14Servidor, voz: 'Juan', bloque: '3.3'},
  {id: 'E15-Validacion', segundos: 35, componente: E15Validacion, voz: 'Juan', bloque: '3.4'},
  {id: 'E16-Cierre', segundos: 20, componente: E16Cierre, voz: 'Juan', bloque: '3.5'},
];
