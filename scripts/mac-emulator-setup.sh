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

echo "==> 1. Verificando Java 17 y Android Command Line Tools..."
if ! /usr/libexec/java_home -v 17 >/dev/null 2>&1; then
  brew install openjdk@17
fi
if ! command -v sdkmanager >/dev/null 2>&1 && [[ ! -d "/opt/homebrew/share/android-commandlinetools" ]] && [[ ! -d "/usr/local/share/android-commandlinetools" ]]; then
  brew install --cask android-commandlinetools
fi

export JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || echo /opt/homebrew/opt/openjdk@17)"
export ANDROID_HOME="${HOME}/Library/Android/sdk"
export ANDROID_SDK_ROOT="${ANDROID_HOME}"
mkdir -p "${ANDROID_HOME}"

CMDLINE_BIN="/opt/homebrew/share/android-commandlinetools/cmdline-tools/latest/bin"
if [[ ! -d "${CMDLINE_BIN}" ]]; then
  CMDLINE_BIN="/usr/local/share/android-commandlinetools/cmdline-tools/latest/bin"
fi
CMDLINE_ROOT="$(dirname "${CMDLINE_BIN}")"
mkdir -p "${ANDROID_HOME}/cmdline-tools"
if [[ -L "${ANDROID_HOME}/cmdline-tools/latest" ]]; then
  rm -f "${ANDROID_HOME}/cmdline-tools/latest"
fi
if [[ ! -d "${ANDROID_HOME}/cmdline-tools/latest" ]]; then
  cp -R "${CMDLINE_ROOT}" "${ANDROID_HOME}/cmdline-tools/latest"
fi
export PATH="${ANDROID_HOME}/cmdline-tools/latest/bin:${CMDLINE_BIN}:${ANDROID_HOME}/platform-tools:${ANDROID_HOME}/emulator:${PATH}"
AVDMANAGER_BIN="${ANDROID_HOME}/cmdline-tools/latest/bin/avdmanager"

ARCH="$(uname -m)"
if [[ "${ARCH}" == "arm64" ]]; then
  SYS_IMAGE="system-images;android-35;google_apis;arm64-v8a"
else
  SYS_IMAGE="system-images;android-35;google_apis;x86_64"
fi

echo "==> 2. Verificando SDK y paquetes del emulador (${SYS_IMAGE})..."
if [[ ! -d "${ANDROID_HOME}/platforms/android-35" ]] || [[ ! -d "${ANDROID_HOME}/emulator" ]] || [[ ! -d "${ANDROID_HOME}/system-images/android-35/google_apis" ]]; then
  yes | sdkmanager --sdk_root="${ANDROID_HOME}" --licenses >/dev/null || true
  sdkmanager --sdk_root="${ANDROID_HOME}" \
    "platform-tools" \
    "platforms;android-35" \
    "build-tools;35.0.0" \
    "emulator" \
    "${SYS_IMAGE}"
fi

# Asegurar local.properties para Gradle en macOS
if [[ ! -f "local.properties" ]]; then
  echo "sdk.dir=${ANDROID_HOME}" > local.properties
fi

AVD_NAME="BodegaPixel"
if ! "${AVDMANAGER_BIN}" list avd -c | grep -qx "${AVD_NAME}"; then
  echo "==> 3. Creando emulador ${AVD_NAME}..."
  if ! echo "no" | "${AVDMANAGER_BIN}" create avd \
    --name "${AVD_NAME}" \
    --package "${SYS_IMAGE}" \
    --device "pixel_6" 2>/dev/null; then
    echo "no" | "${AVDMANAGER_BIN}" create avd \
      --name "${AVD_NAME}" \
      --package "${SYS_IMAGE}"
  fi
fi

AVD_CONFIG="${HOME}/.android/avd/${AVD_NAME}.avd/config.ini"
KEYBOARD_CHANGED=0
if [[ -f "${AVD_CONFIG}" ]]; then
  if grep -q '^hw\.keyboard=' "${AVD_CONFIG}"; then
    if ! grep -q '^hw\.keyboard=yes$' "${AVD_CONFIG}"; then
      sed -i '' 's/^hw\.keyboard=.*/hw.keyboard=yes/' "${AVD_CONFIG}"
      KEYBOARD_CHANGED=1
    fi
  else
    echo "hw.keyboard=yes" >> "${AVD_CONFIG}"
    KEYBOARD_CHANGED=1
  fi
fi

echo "==> 4. Iniciando emulador ${AVD_NAME} (con teclado físico habilitado)..."
if [[ "${KEYBOARD_CHANGED}" == "1" ]] && adb devices | grep -q "emulator-"; then
  adb emu kill >/dev/null 2>&1 || true
  for _ in $(seq 1 15); do
    if ! adb devices | grep -q "emulator-" && ! pgrep -f "BodegaPixel" >/dev/null 2>&1; then
      break
    fi
    sleep 1
  done
  rm -f "${HOME}/.android/avd/${AVD_NAME}.avd/"*.lock 2>/dev/null || true
fi
if ! adb devices | grep -q "emulator-"; then
  nohup "${ANDROID_HOME}/emulator/emulator" -avd "${AVD_NAME}" >/tmp/bodega-emulator.log 2>&1 &
fi

echo "==> 5. Esperando a que Android termine de arrancar..."
adb wait-for-device
until [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do
  sleep 2
done

echo "==> 6. Compilando e instalando Bodega & Pedidos..."
./gradlew installDebug
adb shell monkey -p com.borja.bodegapedidos -c android.intent.category.LAUNCHER 1

echo "¡Listo! Bodega & Pedidos ya está abierto en el emulador."
