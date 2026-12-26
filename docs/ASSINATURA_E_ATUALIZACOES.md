# Assinatura e atualizações do Lib

## Por que isso importa
O Android só instala uma versão nova **por cima** da antiga (mantendo os dados) se as duas forem assinadas com a **mesma chave** e a nova tiver `VERSION_CODE` **maior**.
Os APKs de *debug* do Codemagic são assinados com uma chave temporária que muda a cada build, por isso a atualização por cima falhava.
Agora o app é gerado em *release*, assinado com a **sua keystore permanente**.

## Como está configurado
- `codemagic.yaml`: um workflow, `android-release`, que usa a keystore cadastrada no Codemagic com o **Reference name** `estudos_keystore`
  (linha `android_signing`; se você usar outro nome, troque só essa linha e o nome no Codemagic, que precisam ser idênticos).
- `app/build.gradle.kts`: lê **somente** as variáveis do Codemagic `CM_KEYSTORE_PATH`, `CM_KEYSTORE_PASSWORD`, `CM_KEY_ALIAS`, `CM_KEY_PASSWORD`. Sem `CM_KEYSTORE_PATH` (build local) o release sai sem assinatura.
- `version.properties` (raiz): `VERSION_NAME` e `VERSION_CODE`, único lugar para mudar a versão. A tela Configurações mostra a versão lida do APK instalado.
- O build confere a assinatura (`apksigner verify`) e imprime a linha **certificate SHA-256 digest**. Falha se o APK não estiver assinado.
- Nenhuma senha nem `.jks` está no código. O `.gitignore` bloqueia `*.jks`, `*.keystore`, `*.p12` e `key.properties`.

## Primeira vez (uma vez só)
1. **Gere a keystore no seu computador:** `ferramentas/assinatura/gerar_keystore.sh` (Mac/Linux) ou `gerar_keystore.bat` (Windows). Precisa do Java (comando `keytool`). Anote o **alias** (padrão `lib`) e as **senhas**.
   A keystore não vem pronta de propósito: quem cria a chave deve ser quem conhece as senhas.
2. **Guarde o arquivo `.jks` + senhas + alias em 2 lugares fora do repositório** (por exemplo, pen drive e um cofre de senhas). Sem eles, nunca mais será possível atualizar o app por cima.
3. **Codemagic > Teams > Code signing identities > Android keystores > Upload keystore:** envie o `.jks`; preencha *Keystore password*, *Key alias*, *Key password* e **Reference name = `estudos_keystore`** (maiúsculas e minúsculas importam).
   A keystore precisa estar no mesmo dono (time ou conta pessoal) do app.
4. Rode o build `android-release`. No log, no passo "Verificar a assinatura do APK", aparece a linha **certificate SHA-256 digest**. **Anote-a** na tabela abaixo.

## Se você já tem o Lib instalado (de builds de debug)
A primeira instalação assinada com a chave nova **não consegue atualizar por cima** da versão de debug (as chaves são diferentes). Faça uma vez:
1. No app antigo: Configurações > Importar e exportar > **Exportar (ZIP)**. Copie o ZIP para fora do celular.
2. Desinstale o app antigo.
3. Instale o APK de release.
4. Configurações > Importar e exportar > **Importar ZIP** e escolha o ZIP salvo.
Depois disso, todas as versões futuras atualizam por cima, sem desinstalar e sem perder dados.

## Rotina para cada versão nova
1. Em `version.properties`: aumente `VERSION_CODE` (sempre +1 ou mais, nunca igual ou menor) e ajuste `VERSION_NAME` (ex.: 1.0.1).
2. Faça o push para a branch `main` (ou `master`). O Codemagic gera o APK.
3. Confira no log que o **SHA-256 é idêntico** ao anotado. Se mudou, a keystore errada foi usada: **não distribua esse APK**.
4. Baixe o APK (os artefatos do Codemagic ficam disponíveis por tempo limitado; guarde o APK importante) e instale por cima.

## Registro do certificado (preencha e guarde)
| Campo | Valor |
|---|---|
| applicationId | `br.com.estudos.app` |
| Reference name no Codemagic | `estudos_keystore` |
| Arquivo da keystore | `lib_keystore.jks` (PKCS12; guardado fora do repositório) |
| Alias | `lib` |
| SHA-256 do certificado | `28:8C:5C:BD:B5:8D:6D:09:7E:68:F7:50:84:CD:D9:A8:74:A5:25:CA:2F:12:98:52:90:04:D1:7C:91:16:71:8D` (no log do Codemagic: `288c5cbdb58d6d097e68f75084cdd9a874a525ca2f1298529004d17c9116718d`) |
| Data de criação | 23/12/2026 (válida até 10/05/2054) |
| Último VERSION_CODE publicado | |

## Problemas comuns
| Mensagem ou sintoma | Causa e solução |
|---|---|
| O build falha em "Gerar APK de release" com "Compilation error" | É erro de código, não de assinatura. No fim do log do passo aparece o bloco "ERROS DE COMPILAÇÃO" com as linhas `e: arquivo:linha mensagem`. Copie esse bloco inteiro. Os arquivos `build_release.log` e `build_testes.log` também ficam nos artefatos. |
| Build para com "a keystore não chegou ao build" | O Reference name no Codemagic não é igual ao `android_signing` do YAML, ou a keystore está em outro time/conta. |
| "Aplicativo não instalado" / "conflito com pacote existente" | O app instalado foi assinado com outra chave (debug ou keystore diferente). Exporte o ZIP, desinstale e instale de novo (veja acima). |
| "Aplicativo não instalado" com a mesma chave | `VERSION_CODE` igual ou menor que o instalado. Aumente em `version.properties`. |
| O SHA-256 do log mudou | A keystore usada não é a original. Não distribua. Refaça o upload da keystore correta no Codemagic. |
| "ERRO: o APK NÃO está assinado" | Faltou `android_signing` no YAML ou a keystore não está cadastrada. |
| Perdi o `.jks` ou as senhas | Não há como recuperar. O Android não aceita atualizar com outra chave: será preciso exportar o ZIP, desinstalar e instalar um app novo assinado com uma chave nova. Por isso o backup é obrigatório. |

## Conferir a assinatura de um APK manualmente
- `apksigner verify --print-certs app-release.apk` (vem no Android SDK, em `build-tools`), ou
- `keytool -printcert -jarfile app-release.apk` (vem no Java).
Compare o SHA-256 com o da tabela.

## Sobre minificação (R8)
O release está com `isMinifyEnabled = false` de propósito: ligar R8 sem testar pode quebrar o app (Compose/Room). Se um dia quiser um APK menor, ligue `isMinifyEnabled` e `isShrinkResources`, gere o APK e faça o checklist completo antes de distribuir.
