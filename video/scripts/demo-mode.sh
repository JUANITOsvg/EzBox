#!/usr/bin/env bash
# Barra de estado limpia para grabar (FASE 3). Uso: ANDROID_SERIAL=emulator-5554 ./demo-mode.sh
set -e
d() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
adb shell settings put global sysui_demo_allowed 1
d enter
d clock -e hhmm 0900
d battery -e level 100 -e plugged false
d notifications -e visible false
d network -e wifi show -e level 4 -e fully true
d network -e mobile hide
