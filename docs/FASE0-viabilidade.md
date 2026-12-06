# Fase 0 — Relatório de viabilidade (rascunho v0.6)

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

**Testes de execução sem root** (app com `targetSdk` 35):

| Teste | Resultado |
|---|---|
| Programa nativo no APK executa como processo separado | OK, código 0 |
| `mmap` leitura+escrita+execução / `mprotect` RW para RX | OK / OK |
| Execução direta de cópia na pasta de dados do app | **FALHOU**: `error=13, Permission denied` |
| Execução da mesma cópia via `/system/bin/linker64` | **OK**, código 0 |
| Carregador glibc (glibc 2.43 do Ubuntu) executa a partir do APK, `--version` | **OK**, código 0 |
| Carregador glibc executa a `libc.so.6` copiada para a pasta de dados | **FALHOU**: código 159 (SIGSYS provável) |
| O mesmo com `GLIBC_TUNABLES=glibc.pthread.rseq=0` | **FALHOU**: código 159 (SIGSYS provável) |
| Kernel / tamanho de página | 5.15.194-android13 / 4096 bytes |

**Levantamento do filtro de chamadas de sistema (seccomp) do Android neste aparelho.** Cada chamada foi feita em um processo filho, com argumentos zerados (só 17 chamadas foram testadas; não é a lista completa):

| Bloqueadas (SIGSYS) | Permitidas |
|---|---|
| `set_robust_list` (99), `rseq` (293), `openat2` (437), `faccessat2` (439), `futex_waitv` (449), `fchmodat2` (452), `mseal` (462) | `set_tid_address`, `sched_getaffinity`, `prlimit64`, `getrandom`, `membarrier`, `statx`, `pidfd_open`, `clone3`, `close_range`, `epoll_pwait2` |

**Interpretação** (explicação muito provável, ainda não provada por rastreamento direto):

- A glibc chama `set_robust_list` ao iniciar cada programa, segundo meu conhecimento da glibc (a confirmar). Essa chamada está bloqueada neste aparelho, o que explica o código 159 mesmo com `rseq` desativado. Não conheço opção de configuração da glibc que evite essa chamada.
- Também estão bloqueadas `faccessat2` e `rseq`, que a glibc moderna usa em outros pontos. Uma glibc **sem modificações** provavelmente não consegue rodar sob esse filtro neste aparelho.
- Programas feitos para o Android (bionic) usam só chamadas permitidas pelo filtro, como mostra o fato de o programa de teste e o `linker64` funcionarem.

**Teste da Biblioteca** (importação de EXE, sem executar): importar um `.exe` de 64 bits (3,5 MiB), exibir tipo, tamanho, origem e SHA-256, e desinstalar funcionaram no aparelho.

O que isso prova:

- Neste aparelho, um binário **empacotado no APK** executa como processo próprio, sem root, e o kernel permite os padrões de memória que tradutores de CPU costumam usar.
- O Android bloqueia a execução direta de arquivos da pasta de dados, mas deixa o `linker64` executar um programa copiado para lá (programas feitos para o Android).
- O filtro de chamadas de sistema bloqueia, neste aparelho, pelo menos as 7 chamadas listadas acima.

O que isso **não** prova:

- Que o Wine ou o Box64 funcionam, por qualquer rota.
- Que o mesmo comportamento vale em outros aparelhos ou versões do Android.
- Que esse caminho é aceito por lojas de aplicativos (não verificado).
- Que haverá RAM suficiente.

## 3. Riscos e hipóteses

| # | Hipótese / risco | Estado |
|---|---|---|
| 1 | RAM compartilhada com o Android é o principal limite; sobram cerca de 1 GiB livres. | Reforçada pelos números; não testada com programa real |
| 2 | A Mali-G57 pode exigir um caminho gráfico diferente do usado em GPUs Adreno, ou renderização por software. | A verificar |
| 3 | Restrições do Android moderno limitam a execução sem root. | Parcialmente superado neste aparelho (APK e `linker64` funcionam) |
| 4 | Tradução x86 para ARM64 tem custo alto de CPU. | A medir |
| 5 | Android Go pode encerrar processos pesados em segundo plano. | A testar |
| 6 | O filtro de chamadas de sistema depende do aparelho e da versão do Android. | A testar em outros aparelhos antes de prometer qualquer coisa |
| 7 | O filtro de chamadas de sistema do Android impede a glibc comum de iniciar. | **Medido** (7 chamadas bloqueadas, incluindo `set_robust_list`); impacto exato na glibc é explicação provável, não provada |

## 4. Rotas possíveis para executar programas Windows (a decidir)

| Rota | Descrição | Situação |
|---|---|---|
| A. glibc modificada | Compilar uma glibc sem as chamadas bloqueadas (ou obter uma já modificada de projeto confiável), e então Box64 e Wine para glibc. | Trabalho grande; binários de terceiros exigiriam verificação de origem, hash e licença |
| B. Sem glibc ("bionic") | Wine compilado para o sistema do Android, com o Box64 usado como biblioteca dentro do Wine ("wowbox64") ou outro tradutor. | Indício: forks do Winlator documentam variantes "bionic, sem glibc" e "wowbox64" (fontes de terceiros, resultados de busca, não verificadas). **A pesquisar:** Wine oficial compila para Android? o que é preciso modificar? |
| C. Desktop remoto | PC próprio ou nuvem; o app só transmite imagem e entrada. | Prevista na especificação; não depende deste aparelho executar Windows |

## 5. Próximos passos

- [x] Compilar o APK no GitHub Actions e instalar no Redmi A5
- [x] Coletar o diagnóstico do aparelho
- [x] Teste de execução de binário nativo sem root
- [x] Teste de execução a partir da pasta de dados do app (direto e via `linker64`)
- [x] Pesquisar licenças, versões e suporte a Android (Wine, Box64, Mesa)
- [x] Teste do carregador glibc e levantamento de chamadas de sistema bloqueadas
- [ ] Decidir a rota (A, B ou C) com o proprietário
- [ ] Se B: pesquisar nas fontes oficiais o suporte do Wine a Android e ao Arm64EC, e o `wowbox64` do Box64; só então planejar o build no CI
- [ ] Só depois: integrar o Wine
