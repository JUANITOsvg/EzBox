#!/usr/bin/env bash
# FASE 4 · Corre todas las escenas en el orden de la historia (el stock de la caja depende del orden:
# 10 → 7 → 4 → −2). Uso: grabar_todo.sh [ensayo|grabar] [desde_escena]
# Requisitos: scripts/emulador.sh (emulador con el póster), teléfono desbloqueado con la app compilada contra
# http://127.0.0.1:8080/, scripts/control.js corriendo y, para grabar, el stack recién creado
# (docker compose down -v && up) para que la caja arranque con stock 10.
set -euo pipefail
MODO=${1:-ensayo}; DESDE=${2:-}
cd "$(dirname "$0")/../flows"
export PATH="$PATH:$HOME/.maestro/bin:$HOME/Android/Sdk/platform-tools"
E=emulator-5554; T=${TELEFONO:-ZY22KSCPZF}
curl -fsS "127.0.0.1:7777/modo/$MODO" >/dev/null
adb -s $E shell cmd alarm set-timezone America/Argentina/Buenos_Aires
for d in $E $T; do adb -s $d shell cmd connectivity airplane-mode disable; done
adb -s $T reverse tcp:8080 tcp:8080 >/dev/null
adb -s $T shell svc power stayon usb
ANDROID_SERIAL=$E ../scripts/demo-mode.sh; ANDROID_SERIAL=$T ../scripts/demo-mode.sh
LOGS=$(mktemp -d)
correr() {
  [ -n "$DESDE" ] && [[ "$2" < "$DESDE" ]] && [[ "$2" != prep* ]] && return 0
  local t0=$SECONDS
  maestro --device "$1" test "$2.yaml" > "$LOGS/$2.log" 2>&1 \
    || { echo "FALLÓ $2 → $LOGS/$2.log"; grep -E "FAILED|Element" "$LOGS/$2.log" | head -3; exit 1; }
  echo "ok  $2  ($((SECONDS - t0)) s)"
}
correr $E escena_01_acceso
correr $E escena_02_egreso
correr $E escena_03_errores
correr $E escena_04_consultas
correr $E escena_05_permiso
correr $T prep_telefono_pedro
correr $E escena_06_offline
correr $T escena_07a_pedro_offline
correr $E escena_07b_juan_reconecta
correr $T escena_07c_pedro_reconecta
correr $E escena_07d_stock_final
echo "listo ($MODO)"
