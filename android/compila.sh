#!/bin/bash
# Build di rilascio di Compagno d'Impresa: ridotta con R8, allineata e firmata.
#   ./compila.sh           ->  dist/Compagno-Impresa-Android-<versione>.apk
#   ./compila.sh --prova   ->  dist/prova.apk, firmata con la chiave di debug: solo per provarla nell'emulatore
# La chiave di firma sta FUORI dal progetto, in ~/.android/melchior-impresa/ (o nella cartella COMPAGNO_CHIAVE):
# impresa.p12 e password, leggibili solo dal proprietario. È la stessa della 0.1.0. Va conservata: senza,
# gli aggiornamenti non si installano sopra l'app già presente sul telefono.
set -euo pipefail
cd "$(dirname "$0")"
. ~/Android/env.sh
KEYDIR=${COMPAGNO_CHIAVE:-~/.android/melchior-impresa}
if [ "${1:-}" = --prova ]; then
  # Gradle la mette in una delle due cartelle, secondo come è impostata la macchina.
  DEBUG=$(ls ~/.android/debug.keystore ~/.config/.android/debug.keystore 2>/dev/null | head -1 || true)
  APK=dist/prova.apk; CHIAVE=(--ks "$DEBUG" --ks-key-alias androiddebugkey --ks-pass pass:android)
else
  [ -f "$KEYDIR/impresa.p12" ] && [ -f "$KEYDIR/password" ] || { echo "manca la chiave di firma in $KEYDIR (vedi README.md)"; exit 1; }
  APK="dist/Compagno-Impresa-Android-$(grep -o 'versionName = "[^"]*"' app/build.gradle.kts | cut -d'"' -f2).apk"
  CHIAVE=(--ks "$KEYDIR/impresa.p12" --ks-type PKCS12 --ks-pass "file:$KEYDIR/password")
fi
BT=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
./gradlew -q :app:assembleRelease --max-workers=4
./gradlew --stop >/dev/null 2>&1 || true
mkdir -p dist
"$BT/zipalign" -f -p 4 app/build/outputs/apk/release/app-release-unsigned.apk dist/allineato.apk
"$BT/apksigner" sign "${CHIAVE[@]}" --out "$APK" dist/allineato.apk
rm -f dist/allineato.apk "$APK.idsig"
"$BT/apksigner" verify "$APK" && echo "firmato: $APK ($(du -h "$APK" | cut -f1))"
