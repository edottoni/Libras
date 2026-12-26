#!/usr/bin/env bash
# Verifica a camada de DOMÍNIO do Lib sem Android SDK:
#  - compila regras, parsers e importação (app/src/main/java/.../domain + Entities.kt) com o Kotlin 2.0.21;
#  - roda todos os testes unitários (app/src/test) com um executor mínimo;
#  - opcional: passe um ZIP como argumento para rodar o PLANEJADOR DE IMPORTAÇÃO real sobre ele.
# NÃO compila a interface (Compose), o Room nem os ViewModels: isso só o Codemagic/Android Studio faz.
# Requisitos: Java 17+ (java), curl e unzip (só na primeira vez, para baixar o compilador).
# Uso:  ferramentas/verificacao_dominio/rodar_verificacao.sh [arquivo.zip]
set -euo pipefail
AQUI="$(cd "$(dirname "$0")" && pwd)"
PROJ="$(cd "$AQUI/../.." && pwd)"
APP="$PROJ/app/src/main/java/br/com/estudos/app"
TESTES="$PROJ/app/src/test/java"
CACHE="${LIB_CACHE:-$HOME/.cache/lib_verificacao}"
KOTLIN_VERSION="2.0.21"
KOTLINC="${KOTLINC:-$CACHE/kotlinc/bin/kotlinc}"

if [ ! -x "$KOTLINC" ]; then
  echo "== Baixando o compilador Kotlin $KOTLIN_VERSION (uma vez só, uns 85 MB)"
  mkdir -p "$CACHE"
  curl -fL -o "$CACHE/kotlinc.zip" "https://github.com/JetBrains/kotlin/releases/download/v${KOTLIN_VERSION}/kotlin-compiler-${KOTLIN_VERSION}.zip"
  unzip -q -o "$CACHE/kotlinc.zip" -d "$CACHE"
  rm -f "$CACHE/kotlinc.zip"
fi
STDLIB="$(cd "$(dirname "$KOTLINC")/../lib" && pwd)/kotlin-stdlib.jar"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT

CLASSES=""
while IFS= read -r f; do
  pkg="$(grep -m1 '^package' "$f" | awk '{print $2}')"
  cls="$(grep -m1 -o '^class [A-Za-z0-9_]*' "$f" | awk '{print $2}')"
  CLASSES="$CLASSES $pkg.$cls"
done < <(grep -rl '@Test' "$TESTES")

echo "== Compilando domínio + testes"
"$KOTLINC" -nowarn -d "$OUT/verificacao.jar" \
  "$AQUI/RoomStubs.kt" "$AQUI/JUnitStubs.kt" "$AQUI/RunTests.kt" "$AQUI/PlanejadorMain.kt" \
  "$APP/domain" "$APP/data/Entities.kt" "$TESTES"

echo "== Rodando os testes unitários"
java -cp "$OUT/verificacao.jar:$STDLIB" RunTestsKt $CLASSES

if [ "$#" -ge 1 ]; then
  echo "== Planejador de importação real sobre: $1"
  java -cp "$OUT/verificacao.jar:$STDLIB" PlanejadorMainKt "$1"
fi
echo "== Verificação concluída"
