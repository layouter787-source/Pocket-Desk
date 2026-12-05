# Fase 0 — Relatório de viabilidade (rascunho v0.2)

> Estado: **rascunho**. Itens marcados como *hipótese* ou *a verificar* não são fatos. A seção 2 contém apenas medições reais.

## 1. Dispositivo-alvo

Redmi A5 (fonte da ficha: Xiaomi e GSMArena; dados reais: app de diagnóstico, seção 2):

- SoC Unisoc T7250 segundo a ficha pública; o aparelho reporta UMS9230E (relação entre os dois nomes a confirmar)
- GPU Mali-G57 MP1 (segundo a ficha pública)
- RAM de 3 a 6 GB conforme a versão; neste aparelho, 2,72 GiB totais
- Android 15 (Go Edition)

## 2. Medições reais (app PocketDesk 0.0.2-fase0, 05/12/2026)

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

**Teste de execução sem root** (programa nativo `libpdprobe.so`, compilado de `app/native/probe.c`):

| Teste | Resultado |
|---|---|
| Arquivo existe em `lib/arm64` | OK |
| Marcado como executável | OK |
| Execução como processo separado | OK, código de saída 0 |
| `mmap` com leitura+escrita+execução | OK |
| `mprotect` de leitura+escrita para leitura+execução | OK |
| Kernel / tamanho de página | 5.15.194-android13 / 4096 bytes |

O que isso prova: neste aparelho, um binário **empacotado no APK** pode ser executado como processo próprio, sem root, e o kernel permite os dois padrões de memória que tradutores de CPU com compilação dinâmica costumam usar.

O que isso **não** prova: que o Wine ou o Box64 funcionam, que arquivos baixados depois da instalação podem ser executados, nem que haverá RAM suficiente.

## 3. Riscos e hipóteses

| # | Hipótese / risco | Estado |
|---|---|---|
| 1 | RAM compartilhada com o Android é o principal limite; sobram cerca de 1 GiB livres. IDEs baseadas em Electron/Chromium provavelmente não cabem. | Reforçada pelos números; não testada com programa real |
| 2 | A Mali-G57 pode exigir um caminho gráfico diferente do usado em GPUs Adreno, ou renderização por software (mais lenta). | A verificar |
| 3 | Restrições do Android moderno (W^X) limitam a execução sem root. | **Parcialmente validado:** executar binário empacotado no APK funciona. **Em aberto:** executar binários baixados depois (runtimes, Wine) a partir da pasta de dados do app, que o Android costuma bloquear para apps que miram versões novas. |
| 4 | Tradução x86 para ARM64 tem custo alto de CPU nos núcleos do aparelho. | A medir |
| 5 | Android Go pode encerrar processos pesados em segundo plano. | A testar em sessão longa |

## 4. Componentes a avaliar (fontes oficiais, licenças e versões a verificar)

- Wine
- Box64 / Box86
- Mesa e drivers gráficos compatíveis
- Winlator (apenas como referência de arquitetura; não copiar produto ou marca)

Para cada um: licença exata da versão usada, estado de manutenção, suporte a Android sem root, obrigações de redistribuição. **Nenhuma dessas verificações foi concluída.**

## 5. Rota alternativa

Se a execução local não for viável neste aparelho, a rota de desktop remoto (PC próprio ou nuvem, com transmissão de imagem e entrada) continua prevista como módulo separado e identificada claramente como remota.

## 6. Próximos passos

- [x] Compilar o APK no GitHub Actions e instalar no Redmi A5
- [x] Coletar o diagnóstico do aparelho
- [x] Teste de execução de binário nativo sem root
- [ ] Verificar licenças, versões e suporte a Android nas fontes oficiais (Wine, Box64, Mesa)
- [ ] Decidir onde os runtimes vão ficar (dentro do APK ou baixados) à luz do risco 3
- [ ] Prova de conceito do tradutor de CPU: compilar o Box64 no CI e executar um programa de teste simples
