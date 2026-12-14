#!/usr/bin/env bash
# Corre dentro del emulador de CI: instala el APK, comprueba que la alarma diaria queda programada,
# reinicia el teléfono SIN abrir la app y comprueba que la alarma vuelve a estar programada.
set -euo pipefail

APK="${1:?uso: prueba_emulador.sh <apk>}"
PAQUETE="farmacia.app"
mkdir -p logs
exec > >(tee -a logs/3-emulador.log) 2>&1

falla() {
    echo "FALLA: $1"
    adb devices || true
    adb shell dumpsys alarm | grep -n -B2 -A6 "$PAQUETE" | head -60 || true
    adb shell "dumpsys package $PAQUETE | grep -iE 'stopped|BOOT_COMPLETED|ArranqueReceiver|firstInstallTime'" | head -20 || true
    adb shell "ps -A | grep farmacia" || echo "(el proceso de la app no está corriendo)"
    adb logcat -d 2>/dev/null | grep -E "FarmaciaAvisos|AndroidRuntime|farmacia\.app" | grep -v AppsFilter | tail -40 || true
    exit 1
}

hay_alarma() {
    local salida
    salida=$(adb shell dumpsys alarm || true)
    grep -qE "Alarm\{.*farmacia\.app" <<<"$salida"
}

echo "== Instalando $APK"
adb install -r "$APK" || falla "no se pudo instalar el APK"
adb shell pm grant "$PAQUETE" android.permission.POST_NOTIFICATIONS || echo "aviso: no se pudo conceder POST_NOTIFICATIONS"

echo "== Abriendo la app"
adb shell am start -W -n "$PAQUETE/.MainActivity" || falla "no se pudo abrir la app"
sleep 5

hay_alarma || falla "la alarma no quedó programada después de abrir la app"
echo "Alarma programada antes del reinicio: OK"

# Android guarda con retraso que la app ya fue abierta ("stopped=false"). Si se reinicia antes, el sistema
# la vuelve a ver como nunca abierta y no le entrega BOOT_COMPLETED: esperamos a que quede escrito.
for _ in $(seq 1 30); do
    estado=$(adb shell "dumpsys package $PAQUETE | grep -E 'stopped='" 2>/dev/null || true)
    grep -q "stopped=false" <<<"$estado" && break
    sleep 2
done
sleep 15
adb shell sync || true

echo "== Reiniciando el teléfono (sin abrir la app)"
adb reboot
# wait-for-device vuelve enseguida si el teléfono todavía no se apagó: primero esperamos a que se desconecte.
timeout 90 adb wait-for-disconnect || echo "aviso: no se vio la desconexión"
sleep 5
adb wait-for-device
listo=""
for _ in $(seq 1 120); do
    listo=$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)
    [ "$listo" = "1" ] && break
    sleep 2
done
[ "${listo:-}" = "1" ] || falla "el teléfono no terminó de arrancar"
sleep 10

# El receiver de arranque puede tardar en correr (desbloqueo del usuario, proceso en frío): esperamos hasta 90 s.
reprogramada=no
for _ in $(seq 1 30); do
    if hay_alarma; then reprogramada=si; break; fi
    sleep 3
done
[ "$reprogramada" = "si" ] || falla "la alarma no se reprogramó después de reiniciar"
echo "Alarma programada después del reinicio: OK"

adb logcat -d > logs/logcat-emulador.txt || true
if grep -A8 "FATAL EXCEPTION" logs/logcat-emulador.txt | grep -q "$PAQUETE"; then
    grep -A12 "FATAL EXCEPTION" logs/logcat-emulador.txt | head -40 || true
    falla "la app tuvo una excepción fatal"
fi

echo "EMULADOR OK"
