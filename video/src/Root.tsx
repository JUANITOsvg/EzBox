import React from 'react';
import {Composition, Folder} from 'remotion';
import {ESCENAS} from './escenas';
import {Karaoke} from './Karaoke';
import {Main, segundosEscena} from './Main';

const total = Math.round(ESCENAS.reduce((a, e) => a + segundosEscena(e.id, e.segundos), 0) * 30);

export const RemotionRoot: React.FC = () => (
  <>
    <Composition id="Main" component={Main} durationInFrames={total} fps={30} width={1920} height={1080} />
    <Composition id="Karaoke" component={Karaoke} durationInFrames={total} fps={30} width={1920} height={1080} />
    <Folder name="Escenas">
      {ESCENAS.map((e) => (
        <Composition key={e.id} id={e.id} component={e.componente} durationInFrames={e.segundos * 30} fps={30} width={1920} height={1080} />
      ))}
    </Folder>
  </>
);
