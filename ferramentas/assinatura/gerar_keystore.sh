#!/usr/bin/env bash
# Gera a keystore PERMANENTE do app Lib, no SEU computador (as senhas não passam por nenhum chat nem repositório).
# Requer o Java (comando keytool). Rode UMA vez; depois GUARDE o .jks e as senhas em backup.
set -e
ARQUIVO="${1:-lib_keystore.jks}"
ALIAS="${2:-lib}"
if [ -f "$ARQUIVO" ]; then
  echo "O arquivo $ARQUIVO já existe. Não vou sobrescrever (isso destruiria a chave). Escolha outro nome ou apague de propósito."
  exit 1
fi
echo "Vai pedir: senha da keystore, nome, organização etc., e a senha da chave (pode usar a mesma)."
keytool -genkeypair -v -keystore "$ARQUIVO" -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 10000
echo
echo "=== Impressão digital (SHA-256) do certificado. Anote: ela nunca pode mudar ==="
keytool -list -v -keystore "$ARQUIVO" -alias "$ALIAS" | grep -i "SHA256"
echo
echo "PRÓXIMOS PASSOS"
echo " 1) Guarde $ARQUIVO + as senhas + o alias ($ALIAS) em pelo menos 2 lugares fora do repositório."
echo " 2) Codemagic > Teams > Code signing identities > Android keystores > Upload: reference name = estudos_keystore"
echo " 3) Veja docs/ASSINATURA_E_ATUALIZACOES.md"
