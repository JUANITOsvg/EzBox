// Fotogramas de control: node scripts/stills.mjs <carpeta> Composicion:segundo [Composicion:segundo ...]
import {bundle} from '@remotion/bundler';
import {renderStill, selectComposition} from '@remotion/renderer';
import path from 'node:path';

const [salida, ...pedidos] = process.argv.slice(2);
const serveUrl = await bundle({entryPoint: path.resolve('src/index.ts'), onProgress: () => {}});
for (const p of pedidos) {
  const [id, s] = p.split(':');
  const composition = await selectComposition({serveUrl, id});
  const frame = Math.min(composition.durationInFrames - 1, Math.round(Number(s) * 30));
  const out = path.join(salida, `${id}_${s}.png`);
  await renderStill({composition, serveUrl, output: out, frame, imageFormat: 'png', scale: 0.5});
  console.log(out);
}
