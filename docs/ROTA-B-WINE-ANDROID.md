# Rota B: Wine para o Android (sem glibc) — pesquisa e plano de marcos

> Pesquisa de 06/12/2026. Só fontes oficiais ou de projetos oficiais foram usadas como base. O que veio de terceiros está marcado. A seção "Andamento do B0" registra o que já foi medido nos builds.

## Por que esta rota

No Redmi A5, a glibc comum não inicia: o filtro de chamadas de sistema do Android bloqueia `set_robust_list` e outras (ver `docs/FASE0-viabilidade.md`). Programas feitos para o Android (bionic) usam só chamadas permitidas. A rota B tenta usar um Wine compilado para o próprio Android.

## O que foi verificado nas fontes oficiais

| Achado | Fonte |
|---|---|
| O Wine oficial tem um driver para Android, `dlls/wineandroid.drv` (arquivos como `WineActivity.java`, `window.c`, `opengl.c`, `keyboard.c`, `device.c`). | Espelho oficial `wine-mirror/wine` no GitHub |
| O `configure.ac` tem um modo de build Android que usa Gradle e gera um `wine-debug.apk`; o driver vem ligado por padrão em builds Android (`enable_wineandroid_drv=${enable_wineandroid_drv:-yes}`). | `configure.ac` do mesmo espelho |
| O app Android do Wine é configurado com `minSdkVersion 28` e **`targetSdkVersion 28`**, e o script exige Gradle 9.4.0+ e Android Gradle Plugin 9.1.0. | `dlls/wineandroid.drv/build.gradle.in` |
| O Wine empacota seus binários como bibliotecas nativas (`jniLibs`) e arquivos de assets dentro do APK. | mesmo arquivo |
| O código do Wine tem condicionais `__ANDROID__` em partes do `ntdll` (`env.c`, `file.c`, `loader.c`, `server.c`, `virtual.c`, `signal_arm.c`, `signal_i386.c`). O arquivo `signal_arm64.c` não apareceu na busca; o que isso significa para ARM64 é **a verificar**. | busca de código no espelho |
| Em 2017, patches na lista de desenvolvimento do Wine tratavam de fazer o Wine rodar em celulares Android ARM64. É histórico e **não prova o estado atual**. | Arquivo da lista wine-devel (winehq.org) |
| O Box64 tem uma opção de build `WOW64` ("build PE adicional") e a pasta `wine/wow64` com `wowbox64.c`. A opção `ARM64EC` está descrita como "sem emulação ainda". | `CMakeLists.txt` e `wine/wow64/CMakeLists.txt` do `ptitSeb/box64` |

## O que veio só de terceiros (não verificado)

- Forks do Winlator (projeto de terceiros) descrevem variantes "bionic, sem glibc" e o uso de `wowbox64`. Mostram que a ideia existe na comunidade, mas não são evidência de que funciona neste aparelho, e a origem de seus binários não foi verificada.

## Implicações para o PocketDesk

1. **`targetSdk 28` no Wine oficial.** O app Android do Wine mira a versão 28, provavelmente porque precisa executar arquivos da pasta de dados do app. O PocketDesk mira 35, e já medimos que executar direto da pasta de dados falha, mas que o `linker64` consegue executar cópias de programas feitos para o Android. Será preciso adaptar o Wine: colocar o `wine` e o `wineserver` na pasta de bibliotecas do APK, onde executam, e/ou iniciá-los pelo `linker64`. Isso exige alterações no Wine e deve ser tratado como **trabalho de engenharia com risco**.
2. **Programas x86/x64 do Windows precisam de emulação.** O Wine para ARM64 executa nativamente só programas Windows ARM64. Para o `.exe` x64 (como o pencil2d que você importou), é preciso um tradutor de CPU dentro do Wine: o `wowbox64` do Box64 é o candidato, a verificar.
3. **Compilação.** O Wine moderno compila módulos para Windows (PE) com um compilador cruzado (tipo `llvm-mingw`) e a parte Android com o NDK. O CI do GitHub tem a capacidade, mas é um build longo.
4. **Gráficos e RAM.** Continuam em aberto (Mali-G57, ~1 GiB livre).

## Marcos propostos (cada um testado no aparelho antes do próximo)

| Marco | Objetivo | Critério de sucesso |
|---|---|---|
| B0 | Compilar o Wine para Android ARM64 no CI e empacotar no app de teste. | O build termina e o `wine` executa `--version` no Redmi A5. |
| B1 | Executar um programa **Windows ARM64** de console, compilado por nós no CI (um "olá" mínimo). | Saída correta e encerramento controlado. Prova o Wine sem emulação. |
| B2 | Adicionar o `wowbox64` e executar um programa **Windows x64** de console, também compilado por nós. | Saída correta. Prova a tradução x64. |
| B3 | Programa gráfico leve com janela. | Janela aparece e aceita toque/teclado. **Precisa de um driver gráfico para Android; ver "Andamento do B0".** |
| B4 | Ligar o botão **Executar** da Biblioteca aos marcos anteriores. | Abrir um `.exe` leve importado, a partir da Biblioteca. |

Se o B0 ou o B1 falhar de forma sem solução, a conclusão honesta será que a execução local de programas Windows não é viável neste aparelho, e a rota C (desktop remoto) passa a ser a principal.

## Andamento do B0 (builds no GitHub Actions)

| Build | Resultado |
|---|---|
| 1º | Parou no `configure` das ferramentas do host: faltava o FreeType. Corrigido com `--without-freetype`. |
| 2º | Passou o host e o `configure` do Android, e começou a compilar os módulos Windows ARM64 com o `llvm-mingw`. Parou no `wrc` (`unable to load locale.nls`): os arquivos de idioma só existem em `wine-src/nls`. Corrigido copiando-os para `host-build/nls`. |
| 3º | **Todos os módulos Windows ARM64 compilaram.** Parou no driver gráfico Android do próprio Wine (`dlls/wineandroid.drv`), que **não compila no Wine 11.0**: a tabela de funções do driver tem uma assinatura desatualizada (`init.c`, linha 321) e `opengl.c` chama `set_window_opengl_drawable`, função que não está declarada. Ou seja, o driver Android do Wine está desatualizado em relação ao resto do código. |
| 4º | Pendente: build com o driver desativado (`--disable-wineandroid_drv`) e `make -k` para listar todos os erros restantes de uma vez. |

**Consequência para o B3:** o driver gráfico Android oficial do Wine não serve como está. Para exibir janelas será preciso (a) consertar esse driver para a versão atual do Wine, (b) escrever um driver próprio do PocketDesk, ou (c) usar outra estratégia de saída gráfica. Isso é uma decisão para depois do B1/B2, e provavelmente é o trabalho mais pesado da rota B.

## Licenças a tratar antes de qualquer distribuição

Wine: LGPL 2.1 ou posterior. Box64: MIT. Compilador cruzado e demais ferramentas: a verificar. Ver `docs/COMPONENTES.md` e `THIRD_PARTY_NOTICES.md`.
