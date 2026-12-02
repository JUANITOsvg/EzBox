#!/usr/bin/env bash
# Hoja de contacto de una captura: un cuadro cada PASO segundos. Uso: hoja.sh video.mp4 salida.png [PASO]
set -e
V=$1; OUT=$2; PASO=${3:-3}
cd "$(dirname "$0")/.."
T=$(mktemp -d)
DUR=$(npx remotion ffprobe -v error -show_entries format=duration -of csv=p=0 "$V")
i=0; t=0
while (( $(echo "$t < $DUR" | bc -l) )); do
  npx remotion ffmpeg -v error -ss "$t" -i "$V" -frames:v 1 -vf scale=200:-1 "$T/$(printf %03d $i).png"
  i=$((i+1)); t=$(echo "$t + $PASO" | bc -l | sed "s|^\.|0.|")
done
python3 - "$T" "$OUT" "$PASO" <<'PY'
import sys,glob
from PIL import Image, ImageDraw
fs=sorted(glob.glob(sys.argv[1]+'/*.png')); ims=[Image.open(f) for f in fs]
w,h=ims[0].size; cols=min(10,len(ims)); rows=(len(ims)+cols-1)//cols
o=Image.new('RGB',(cols*w,rows*h),'white'); d=ImageDraw.Draw(o)
for i,im in enumerate(ims):
    x,y=(i%cols)*w,(i//cols)*h; o.paste(im,(x,y)); d.rectangle([x,y,x+44,y+16],fill='black'); d.text((x+3,y+2),f"{i*float(sys.argv[3]):.0f}s",fill='yellow')
o.save(sys.argv[2])
PY
rm -rf "$T"
