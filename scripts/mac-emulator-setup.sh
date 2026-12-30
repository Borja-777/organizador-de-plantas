#!/usr/bin/env bash
set -euo pipefail

# Script ligero para macOS (sin Android Studio) que configura SDK, crea un emulador,
# compila Bodega & Pedidos y lo instala automáticamente.

if [[ "$(uname -s)" != "Darwin" ]]; then
  echo "Este script está pensado para macOS."
  exit 1
fi

if ! command -v brew >/dev/null 2>&1; then
  echo "Necesitas Homebrew instalado en tu Mac: https://brew.sh"
  exit 1
fi

echo "==> 1. Instalando Java 17 y Android Command Line Tools (sin Android Studio)..."
brew install openjdk@17
brew install --cask android-commandlinetools

export JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || echo /opt/homebrew/opt/openjdk@17)"
export ANDROID_HOME="${HOME}/Library/Android/sdk"
mkdir -p "${ANDROID_HOME}"

CMDLINE_BIN="/opt/homebrew/share/android-commandlinetools/cmdline-tools/latest/bin"
if [[ ! -d "${CMDLINE_BIN}" ]]; then
  CMDLINE_BIN="/usr/local/share/android-commandlinetools/cmdline-tools/latest/bin"
fi
export PATH="${CMDLINE_BIN}:${ANDROID_HOME}/platform-tools:${ANDROID_HOME}/emulator:${PATH}"

ARCH="$(uname -m)"
if [[ "${ARCH}" == "arm64" ]]; then
  SYS_IMAGE="system-images;android-35;google_apis;arm64-v8a"
else
  SYS_IMAGE="system-images;android-35;google_apis;x86_64"
fi

echo "==> 2. Aceptando licencias y descargando emulador (${SYS_IMAGE})..."
yes | sdkmanager --sdk_root="${ANDROID_HOME}" --licenses >/dev/null || true
sdkmanager --sdk_root="${ANDROID_HOME}" \
  "platform-tools" \
  "platforms;android-35" \
  "build-tools;35.0.0" \
  "emulator" \
  "${SYS_IMAGE}"

AVD_NAME="BodegaPixel"
if ! avdmanager list avd -c | grep -qx "${AVD_NAME}"; then
  echo "==> 3. Creando emulador ${AVD_NAME}..."
  echo "no" | avdmanager create avd \
    --name "${AVD_NAME}" \
    --package "${SYS_IMAGE}" \
    --device "pixel_6"
fi

echo "==> 4. Iniciando emulador ${AVD_NAME}..."
nohup "${ANDROID_HOME}/emulator/emulator" -avd "${AVD_NAME}" >/tmp/bodega-emulator.log 2>&1 &

echo "==> 5. Esperando a que Android termine de arrancar..."
adb wait-for-device
until [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do
  sleep 2
done

echo "==> 6. Compilando e instalando Bodega & Pedidos..."
./gradlew installDebug
adb shell monkey -p com.borja.bodegapedidos -c android.intent.category.LAUNCHER 1

echo "¡Listo! Bodega & Pedidos ya está abierto en el emulador."
