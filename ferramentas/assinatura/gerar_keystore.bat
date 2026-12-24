@echo off
rem Gera a keystore PERMANENTE do app Lib, no SEU computador (requer o Java: comando keytool).
rem Rode UMA vez; depois GUARDE o .jks e as senhas em backup, fora do repositorio.
set ARQUIVO=lib_keystore.jks
set ALIAS=lib
if exist %ARQUIVO% (
  echo O arquivo %ARQUIVO% ja existe. Nao vou sobrescrever.
  exit /b 1
)
echo Vai pedir: senha da keystore, nome, organizacao etc., e a senha da chave (pode usar a mesma).
keytool -genkeypair -v -keystore %ARQUIVO% -alias %ALIAS% -keyalg RSA -keysize 2048 -validity 10000
echo.
echo === Impressao digital (SHA-256) do certificado. Anote: ela nunca pode mudar ===
keytool -list -v -keystore %ARQUIVO% -alias %ALIAS% | findstr /i "SHA256"
echo.
echo PROXIMOS PASSOS
echo  1) Guarde %ARQUIVO% + as senhas + o alias (%ALIAS%) em pelo menos 2 lugares fora do repositorio.
echo  2) Codemagic ^> Teams ^> Code signing identities ^> Android keystores ^> Upload: reference name = estudos_keystore
echo  3) Veja docs\ASSINATURA_E_ATUALIZACOES.md
pause
