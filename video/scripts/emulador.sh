#!/usr/bin/env bash
# Arranca el emulador para grabar: teclado en pantalla (sin teclado físico) y el QR de la caja como póster
# de la escena virtual de la cámara trasera.
set -e
AVD=${AVD:-Pixel_6_-_API_3.7.1_-_A_17.0}
CFG=~/.android/avd/$AVD.avd/config.ini
QR=$(cd "$(dirname "$0")/../../app/EzBox/docs/codigos-prueba" && pwd)/qr-7790001000019.png
sed -i 's/^hw.keyboard=.*/hw.keyboard=no/' "$CFG"
nohup ~/Android/Sdk/emulator/emulator -avd "$AVD" -no-snapshot-load -no-boot-anim \
  -virtualscene-poster wall="$QR" > /tmp/emulador-ezbox.log 2>&1 &
~/Android/Sdk/platform-tools/adb -s emulator-5554 wait-for-device
until [ "$(~/Android/Sdk/platform-tools/adb -s emulator-5554 shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do sleep 2; done
~/Android/Sdk/platform-tools/adb -s emulator-5554 shell cmd alarm set-timezone America/Argentina/Buenos_Aires
echo listo
