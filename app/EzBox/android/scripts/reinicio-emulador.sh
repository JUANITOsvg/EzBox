#!/usr/bin/env bash
# RNF04 / R4: movimientos pendientes tras cierre forzado de la app y reinicio del emulador.
# Uso (con un emulador encendido): ./scripts/reinicio-emulador.sh [serial]
set -euo pipefail
cd "$(dirname "$0")/.."

ADB="${ANDROID_HOME:-$HOME/Android/Sdk}/platform-tools/adb"
[[ $# -gt 0 ]] && ADB="$ADB -s $1"
APP=com.boxco.ezbox
RUNNER=$APP.test/androidx.test.runner.AndroidJUnitRunner
CLASE=$APP.ReinicioEmuladorTest

fase() {
    local salida
    salida=$($ADB shell am instrument -w -r -e fase "$1" -e class "$CLASE#$1" "$RUNNER" | tr -d '\r')
    grep -E "^(OK|FAILURES|Tests run)" <<<"$salida" || true
    # -4 = prueba omitida (assumeTrue): no cuenta como aprobada.
    grep -q "^OK (1 test)" <<<"$salida" && ! grep -q "INSTRUMENTATION_STATUS_CODE: -4" <<<"$salida"
}

./gradlew -q :app:installDebug :app:installDebugAndroidTest

echo "== Fase 1: guardar movimientos pendientes"
fase preparar

echo "== Cierre forzado de la app"
$ADB shell am force-stop $APP

echo "== Reinicio del emulador"
$ADB reboot
$ADB wait-for-device
until [[ "$($ADB shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do sleep 2; done

echo "== Fase 2: verificar que siguen pendientes"
fase verificar
echo "RNF04 OK: los movimientos pendientes sobrevivieron al cierre forzado y al reinicio."
