# Fase 0 — Relatório de viabilidade (rascunho v0.3)

> Estado: **rascunho**. Itens marcados como *hipótese* ou *a verificar* não são fatos. A seção 2 contém apenas medições reais.

## 1. Dispositivo-alvo

Redmi A5 (fonte da ficha: Xiaomi e GSMArena; dados reais: app de diagnóstico, seção 2):

- SoC Unisoc T7250 segundo a ficha pública; o aparelho reporta UMS9230E (relação entre os dois nomes a confirmar)
- GPU Mali-G57 MP1 (segundo a ficha pública)
- RAM de 3 a 6 GB conforme a versão; neste aparelho, 2,72 GiB totais
- Android 15 (Go Edition)

## 2. Medições reais (app PocketDesk, 05/12/2026)

**Diagnóstico do aparelho** (modelo 25028RN03Y):

| Item | Valor medido |
|---|---|
| Android | 15 (API 35) |
| ABIs | arm64-v8a, armeabi-v7a, armeabi |
| Processo de 64 bits | sim (`os.arch` = aarch64; libs em `lib/arm64`) |
| SoC | Spreadtrum UMS9230E, 8 núcleos |
| RAM total / livre na hora | 2,72 GiB / 1,09 GiB |
| Android Go (`isLowRamDevice`) | sim |
| Armazenamento livre | 6,93 GiB |
| Vulkan (valor codificado) | 4206592 (nível 1) |
| OpenGL ES (valor codificado) | 196610 |

Os valores de Vulkan e OpenGL ES são o que o aparelho declara; não provam que o driver funciona bem.

**Teste de execução sem root** (programa nativo `libpdprobe.so`, compilado de `app/native/probe.c`, app com `targetSdk` 35):

| Teste | Resultado |
|---|---|
| Arquivo existe em `lib/arm64` | OK |
| Marcado como executável | OK |
| Execução como processo separado (a partir da pasta de libs do APK) | OK, código de saída 0 |
| `mmap` com leitura+escrita+execução | OK |
| `mprotect` de leitura+escrita para leitura+execução | OK |
| Execução direta de uma cópia na pasta de dados do app | **FALHOU**: `error=13, Permission denied` |
| Execução da mesma cópia via `/system/bin/linker64` | **OK**, código de saída 0 (com `mmap` e `mprotect` também OK) |
| Kernel / tamanho de página | 5.15.194-android13 / 4096 bytes |

**Teste da Biblioteca** (importação de EXE, sem executar): importar um `.exe` de 64 bits (3,5 MiB), exibir tipo, tamanho, origem e SHA-256, e desinstalar funcionaram no aparelho.

O que isso prova:

- Neste aparelho, um binário **empacotado no APK** executa como processo próprio, sem root, e o kernel permite os dois padrões de memória que tradutores de CPU com compilação dinâmica costumam usar.
- O Android **bloqueia a execução direta** de arquivos da pasta de dados do app, mas, neste aparelho, **deixa o carregador do sistema (`linker64`) executar** um programa copiado para lá. Portanto, programas baixados depois da instalação podem rodar por esse caminho, ao menos para programas feitos para o Android.

O que isso **não** prova:

- Que o Wine ou o Box64 funcionam: eles usam glibc (não o sistema de bibliotecas do Android) e o `linker64` não foi testado com eles.
- Que o mesmo comportamento vale em outros aparelhos ou versões do Android. É uma medição de um aparelho; o Android pode fechar essa brecha em outras versões.
- Que esse caminho é aceito por lojas de aplicativos (não verificado).
- Que haverá RAM suficiente.

## 3. Riscos e hipóteses

| # | Hipótese / risco | Estado |
|---|---|---|
| 1 | RAM compartilhada com o Android é o principal limite; sobram cerca de 1 GiB livres. IDEs baseadas em Electron/Chromium provavelmente não cabem. | Reforçada pelos números; não testada com programa real |
| 2 | A Mali-G57 pode exigir um caminho gráfico diferente do usado em GPUs Adreno, ou renderização por software (mais lenta). | A verificar |
| 3 | Restrições do Android moderno (W^X) limitam a execução sem root. | **Em grande parte validado neste aparelho:** binário no APK executa; binário baixado executa via `linker64`. **Em aberto:** funciona com programas glibc (Box64/Wine)? |
| 4 | Tradução x86 para ARM64 tem custo alto de CPU nos núcleos do aparelho. | A medir |
| 5 | Android Go pode encerrar processos pesados em segundo plano. | A testar em sessão longa |
| 6 | A execução via `linker64` depende do comportamento deste aparelho e versão do Android. | A testar em outros aparelhos antes de prometer qualquer coisa |

## 4. Componentes a avaliar

Ver `docs/COMPONENTES.md` (licenças, versões e observações de Wine, Box64 e Mesa, pesquisa de 05/12/2026).

## 5. Rota alternativa

Se a execução local não for viável neste aparelho, a rota de desktop remoto (PC próprio ou nuvem, com transmissão de imagem e entrada) continua prevista como módulo separado e identificada claramente como remota.

## 6. Próximos passos

- [x] Compilar o APK no GitHub Actions e instalar no Redmi A5
- [x] Coletar o diagnóstico do aparelho
- [x] Teste de execução de binário nativo sem root
- [x] Teste de execução a partir da pasta de dados do app (direto e via `linker64`)
- [x] Pesquisar licenças, versões e suporte a Android (Wine, Box64, Mesa)
- [ ] Teste do caminho glibc: levar só o carregador glibc de 64 bits ARM no APK (hipótese: executa direto da pasta de libs) e, com ele, executar um programa glibc simples copiado para a pasta de dados
- [ ] Se o teste glibc funcionar: prova de conceito do Box64 com um programa x86_64 de teste
- [ ] Só depois: integrar o Wine
