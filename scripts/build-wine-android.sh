#!/usr/bin/env bash
#
# Marco B0 — compila o Wine para Android ARM64 (bionic, sem glibc).
# Pensado para rodar no Ubuntu do GitHub Actions (workflow em docs/build-wine.yml).
#
# STATUS: em depuração.
#  1º build: o configure do host falhou por falta do FreeType (corrigido com --without-freetype).
#  2º build: parou no wrc ("unable to load locale.nls"); corrigido copiando wine-src/nls para host-build/nls.
#  3º build: todos os módulos Windows ARM64 compilaram; parou no driver gráfico Android do próprio Wine
#            (dlls/wineandroid.drv), que não compila no Wine 11.0 (assinatura de função desatualizada e
#            função set_window_opengl_drawable inexistente). Para o marco B0 o driver não é necessário:
#            desativado com --disable-wineandroid_drv. Um driver gráfico para Android fica para o marco B3.
#            O make agora usa -k para listar TODOS os erros de uma vez.
# Os logs ficam em wine-logs/ e são publicados pelo workflow mesmo quando o build falha.
#
# Saída: wine-android-arm64/ (bin/, lib/, share/, licenses/, BUILD-INFO.txt),
# que o app PocketDesk importa como .zip (aba Diagnóstico, "Runtime do Wine").
#
set -Eeuo pipefail

ROOT="$(pwd)"
WORK="$ROOT/wine-work"
OUT="$ROOT/wine-android-arm64"
LOGS="$ROOT/wine-logs"

# Versões fixadas (nada de "latest")
WINE_REPO="https://github.com/wine-mirror/wine.git"
WINE_TAG="wine-11.0"
WINE_COMMIT="db11d0fe6a169c457e23d007e20404643d067aa8"   # commit do tag wine-11.0 (assinado por A. Julliard)
LLVM_MINGW_TAG="20260324"
ANDROID_API="28"

rm -rf "$WORK" "$OUT" "$LOGS"
mkdir -p "$WORK" "$OUT" "$LOGS"

step() { echo; echo "=== $* ==="; }

on_error() {
  echo "ERRO na linha $1. Últimas linhas dos logs:" >&2
  for f in "$LOGS"/*.log; do
    if [ -f "$f" ]; then
      echo "--- $f ---" >&2
      tail -n 60 "$f" >&2
    fi
  done
}
trap 'on_error $LINENO' ERR

step "Dependências do sistema"
sudo apt-get update -qq
sudo apt-get install -y -qq build-essential flex bison gettext pkg-config jq xz-utils git curl

step "Código-fonte do Wine ($WINE_TAG, commit fixado)"
cd "$WORK"
git init -q wine-src
cd wine-src
git remote add origin "$WINE_REPO"
git fetch -q --depth 1 origin "$WINE_COMMIT"
git checkout -q FETCH_HEAD
if [ "$(git rev-parse HEAD)" != "$WINE_COMMIT" ]; then
  echo "O commit baixado não é o esperado ($WINE_COMMIT)." >&2
  exit 1
fi
cd "$WORK"

step "llvm-mingw $LLVM_MINGW_TAG (compilador cruzado para os módulos Windows)"
AUTH=()
if [ -n "${GITHUB_TOKEN:-}" ]; then
  AUTH=(-H "Authorization: Bearer ${GITHUB_TOKEN}")
fi
curl -fsSL "${AUTH[@]}" -H "Accept: application/vnd.github+json" \
  "https://api.github.com/repos/mstorsjo/llvm-mingw/releases/tags/${LLVM_MINGW_TAG}" \
  -o llvm-release.json
ASSET_NAME="$(jq -r '[.assets[] | select(.name | test("ucrt.*ubuntu.*x86_64\\.tar\\.xz$"))][0].name' llvm-release.json)"
ASSET_URL="$(jq -r '[.assets[] | select(.name | test("ucrt.*ubuntu.*x86_64\\.tar\\.xz$"))][0].browser_download_url' llvm-release.json)"
ASSET_DIGEST="$(jq -r '[.assets[] | select(.name | test("ucrt.*ubuntu.*x86_64\\.tar\\.xz$"))][0].digest' llvm-release.json)"
if [ -z "$ASSET_NAME" ] || [ "$ASSET_NAME" = "null" ]; then
  echo "Não encontrei o pacote do llvm-mingw para Ubuntu x86_64 no release $LLVM_MINGW_TAG." >&2
  exit 1
fi
if [ -z "$ASSET_DIGEST" ] || [ "$ASSET_DIGEST" = "null" ]; then
  echo "O release não publica o hash (digest) do pacote; não vou usar um arquivo sem verificação." >&2
  exit 1
fi
curl -fsSL "$ASSET_URL" -o "$ASSET_NAME"
echo "${ASSET_DIGEST#sha256:}  $ASSET_NAME" | sha256sum -c -
mkdir llvm-mingw
tar -xJf "$ASSET_NAME" -C llvm-mingw --strip-components=1
export LLVM_MINGW="$WORK/llvm-mingw"
export PATH="$LLVM_MINGW/bin:$PATH"

step "Ferramentas do Wine para o computador (host)"
mkdir host-build
cd host-build
# --without-freetype: sem isso o configure para com erro (1º build). Para as ferramentas do host não precisamos de fontes.
../wine-src/configure --enable-win64 --without-x --without-freetype --disable-tests \
  > "$LOGS/host-configure.log" 2>&1
make -j"$(nproc)" __tooldeps__ > "$LOGS/host-make.log" 2>&1
# O wrc (compilador de recursos) procura locale.nls e c_*.nls em <host-build>/nls (2º build: "unable to load locale.nls").
# Num build fora da árvore de código esses arquivos ficam só em wine-src/nls, então copiamos.
mkdir -p nls
cp "$WORK"/wine-src/nls/*.nls nls/
cd "$WORK"

step "Wine para Android ARM64 (NDK, API $ANDROID_API)"
NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [ -z "$NDK" ] || [ ! -d "$NDK" ]; then
  echo "NDK não encontrado (ANDROID_NDK_HOME / ANDROID_NDK_ROOT)." >&2
  exit 1
fi
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
TOOLCHAIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
export PATH="$TOOLCHAIN/bin:$PATH"
export CC="aarch64-linux-android${ANDROID_API}-clang"
export CXX="aarch64-linux-android${ANDROID_API}-clang++"
export AR="llvm-ar"
export RANLIB="llvm-ranlib"
export STRIP="llvm-strip"

mkdir android-build
cd android-build
# ac_cv_path_GRADLE=/bin/true: só queremos as bibliotecas, não o APK do Wine; isso satisfaz a verificação do configure.
# --disable-wineandroid_drv: o driver gráfico Android do Wine 11.0 não compila (3º build); fica para o marco B3.
../wine-src/configure \
  --host=aarch64-linux-android \
  --with-wine-tools=../host-build \
  --enable-archs=aarch64 \
  --prefix=/ \
  --disable-tests \
  --disable-wineandroid_drv \
  --without-x --without-wayland --without-freetype --without-gnutls \
  --without-gstreamer --without-pulse --without-alsa --without-cups \
  --without-sdl --without-usb --without-v4l2 --without-pcap \
  --without-opencl --without-oss --without-sane --without-krb5 \
  --without-unwind --without-fontconfig --without-gphoto --without-capi \
  CFLAGS="-O2" CROSSCFLAGS="-O2" \
  ac_cv_path_GRADLE=/bin/true \
  > "$LOGS/android-configure.log" 2>&1

# make -k: continua depois do primeiro erro, para o log listar todos os problemas de uma vez.
if ! make -k -j"$(nproc)" > "$LOGS/android-make.log" 2>&1; then
  grep -n -E "error:|\*\*\*|Error [0-9]+" "$LOGS/android-make.log" | cut -c1-300 | head -100 \
    > "$LOGS/android-erros-resumo.log" || true
  echo "make falhou. Resumo dos erros:" >&2
  cat "$LOGS/android-erros-resumo.log" >&2
  exit 1
fi
make install DESTDIR="$OUT" > "$LOGS/android-install.log" 2>&1
cd "$WORK"

step "Pós-processamento"
cd "$OUT"
# O zip do artefato não preserva links simbólicos: troca cada link por uma cópia do arquivo.
find . -type l -exec sh -c 'for l; do t="$(readlink -f "$l")"; rm "$l"; cp -r "$t" "$l"; done' sh {} +
find . -name '*.so' -type f -exec llvm-strip --strip-unneeded {} + 2>/dev/null || true
find lib -path '*-windows*' -type f -exec llvm-strip --strip-debug {} + 2>/dev/null || true

if [ ! -f bin/wine ]; then
  echo "O build terminou, mas bin/wine não existe." >&2
  exit 1
fi
readelf -h bin/wine | grep -E 'Class|Machine'
if ! readelf -h bin/wine | grep -q 'AArch64'; then
  echo "bin/wine não é um binário AArch64." >&2
  exit 1
fi

mkdir -p licenses
cp "$WORK/wine-src/LICENSE" "$WORK/wine-src/COPYING.LIB" "$WORK/wine-src/AUTHORS" licenses/ 2>/dev/null || true
{
  echo "PocketDesk - runtime do Wine para Android (marco B0)"
  echo "Gerado em: $(date -u +%Y-%m-%dT%H:%M:%SZ)"
  echo "Wine: $WINE_TAG, commit $WINE_COMMIT (sem patches; driver wineandroid.drv desativado)"
  echo "Codigo-fonte: $WINE_REPO"
  echo "llvm-mingw: $LLVM_MINGW_TAG ($ASSET_NAME, $ASSET_DIGEST)"
  echo "NDK: $(basename "$NDK"), API $ANDROID_API"
  echo "Licenca do Wine: LGPL 2.1 ou posterior (ver licenses/)"
} > BUILD-INFO.txt

du -sh "$OUT"
step "Concluído (isso NÃO significa que o Wine funciona: falta testar no aparelho)"
