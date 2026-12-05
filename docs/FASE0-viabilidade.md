# Fase 0 — Relatório de viabilidade (rascunho v0.5)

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
| Carregador glibc (`ld-linux-aarch64.so.1`, glibc 2.43 do Ubuntu) executa a partir do APK, `--version` | **OK**, código 0 |
| Carregador glibc executa a `libc.so.6` copiada para a pasta de dados | **FALHOU**: código 159 (SIGSYS provável), sem saída |
| O mesmo com `GLIBC_TUNABLES=glibc.pthread.rseq=0` | **FALHOU**: código 159 (SIGSYS provável), sem saída |
| Kernel / tamanho de página | 5.15.194-android13 / 4096 bytes |

**Interpretação** (hipóteses, não fatos):

- 159 = 128 + 31, e o sinal 31 é SIGSYS: uma chamada de sistema foi bloqueada. O Android aplica um filtro (seccomp) aos apps, e esse filtro é herdado pelos programas que o app executa.
- A suspeita inicial era a chamada `rseq`. Desativá-la **não mudou o resultado**, então a hipótese do `rseq` **não se confirmou**. Alguma outra chamada, usada pela glibc 2.43 ao iniciar, está sendo bloqueada.
- Possibilidade a investigar: a glibc 2.43 é muito nova; versões antigas da glibc (usadas por projetos como o Winlator e pelos pacotes glibc do Termux, segundo meu conhecimento, a confirmar) usam menos chamadas modernas.
- O próximo teste (levantamento de chamadas de sistema) mostra, uma a uma, quais chamadas o filtro bloqueia.

**Teste da Biblioteca** (importação de EXE, sem executar): importar um `.exe` de 64 bits (3,5 MiB), exibir tipo, tamanho, origem e SHA-256, e desinstalar funcionaram no aparelho.

O que isso prova:

- Neste aparelho, um binário **empacotado no APK** executa como processo próprio, sem root, e o kernel permite os padrões de memória que tradutores de CPU costumam usar.
- O Android bloqueia a execução direta de arquivos da pasta de dados, mas deixa o `linker64` executar um programa copiado para lá (programas feitos para o Android).
- O carregador glibc, empacotado no APK, executa. Ao inicializar a libc, o processo é encerrado por uma chamada de sistema bloqueada (causa exata ainda desconhecida).

O que isso **não** prova:

- Que o Wine ou o Box64 funcionam.
- Que o mesmo comportamento vale em outros aparelhos ou versões do Android.
- Que esse caminho é aceito por lojas de aplicativos (não verificado).
- Que haverá RAM suficiente.

## 3. Riscos e hipóteses

| # | Hipótese / risco | Estado |
|---|---|---|
| 1 | RAM compartilhada com o Android é o principal limite; sobram cerca de 1 GiB livres. | Reforçada pelos números; não testada com programa real |
| 2 | A Mali-G57 pode exigir um caminho gráfico diferente do usado em GPUs Adreno, ou renderização por software. | A verificar |
| 3 | Restrições do Android moderno limitam a execução sem root. | Parcialmente superado neste aparelho (APK e `linker64` funcionam). **Em aberto:** programas glibc terminam com SIGSYS |
| 4 | Tradução x86 para ARM64 tem custo alto de CPU. | A medir |
| 5 | Android Go pode encerrar processos pesados em segundo plano. | A testar |
| 6 | O comportamento do `linker64` e do filtro de chamadas de sistema depende do aparelho e da versão do Android. | A testar em outros aparelhos antes de prometer qualquer coisa |
| 7 | O filtro de chamadas de sistema do Android (seccomp) bloqueia alguma chamada usada pela glibc 2.43 (e talvez pelo Box64 e pelo Wine). | **Indício forte** (SIGSYS com e sem `rseq`); chamada exata a descobrir |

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
- [x] Teste do carregador glibc (executa do APK; SIGSYS ao rodar a `libc.so.6` da pasta de dados)
- [x] Repetir com `rseq` desativado (não resolveu)
- [ ] Levantamento das chamadas de sistema bloqueadas (já no APK de teste; aguardando resultado)
- [ ] Conforme o resultado: glibc mais antiga, ajuste de tunables, ou concluir que este caminho não é viável neste aparelho
- [ ] Se o glibc funcionar: compilar o Box64 (glibc) no CI e executar um programa x86_64 de teste
- [ ] Só depois: integrar o Wine
