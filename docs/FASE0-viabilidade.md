# Fase 0 — Relatório de viabilidade (rascunho v0.1)

> Estado: **rascunho**. Nada aqui foi testado no aparelho ainda. Itens marcados como *hipótese* ou *a verificar* não são fatos.

## 1. Dispositivo-alvo

Redmi A5 (fonte: fichas oficiais da Xiaomi e GSMArena):

- SoC Unisoc T7250, 12 nm, octa-core (2 × Cortex-A75 até 1,8 GHz + 6 × Cortex-A55)
- GPU Mali-G57 MP1
- RAM de 3 a 6 GB conforme a versão (com "extensão de memória" que usa o armazenamento)
- Armazenamento eMMC 5.1
- Android 15 (Go Edition)
- ABI: aarch64 (informado pelo proprietário; o app de diagnóstico confirma)

## 2. Riscos e hipóteses (a validar no aparelho)

| # | Hipótese / risco | Como validar |
|---|---|---|
| 1 | RAM compartilhada com o Android é o principal limite; IDEs baseadas em Electron/Chromium provavelmente não cabem. | Medir RAM livre real com o app de diagnóstico e depois com um programa de teste. |
| 2 | Drivers gráficos usados por projetos similares são pensados para GPUs específicas; a Mali-G57 pode exigir outro caminho (ou renderização por software, mais lenta). | Verificar versão de Vulkan/OpenGL ES no diagnóstico; testar backends. |
| 3 | Restrições do Android moderno para executar binários fora das bibliotecas nativas do APK (W^X) podem limitar o caminho sem root. | Testar execução de um binário de teste empacotado como biblioteca nativa; documentar o resultado. |
| 4 | Tradução x86 para ARM64 tem custo alto de CPU em núcleos A55/A75. | Medir com programa de teste simples; não prometer desempenho. |
| 5 | Android Go e gerenciamento agressivo de memória podem encerrar processos pesados em segundo plano. | Testes de sessão longa. |

## 3. Componentes a avaliar (fontes oficiais, licenças e versões a verificar)

- Wine
- Box64 / Box86
- Mesa e drivers gráficos compatíveis
- Winlator (apenas como referência de arquitetura; não copiar produto ou marca)

Para cada um: licença exata da versão usada, estado de manutenção, suporte a Android sem root, obrigações de redistribuição. **Nenhuma dessas verificações foi concluída nesta versão.**

## 4. Prova de conceito mínima (proposta)

1. App de diagnóstico (este repositório, pasta `app/`): coleta ABI, RAM, armazenamento, Vulkan e OpenGL ES.
2. Teste de execução de um binário nativo empacotado no APK (sem root).
3. Só depois: tentar um backend de compatibilidade com um programa Windows de teste livre.

## 5. Rota alternativa

Se a execução local não for viável neste aparelho, a rota de desktop remoto (PC próprio ou nuvem, com transmissão de imagem e entrada) continua prevista como módulo separado e identificada claramente como remota.

## 6. Próximos passos

- [ ] Mover `docs/android.yml` para `.github/workflows/android.yml` e conferir se o Actions compila o APK
- [ ] Instalar no Redmi A5 e colar aqui o relatório do diagnóstico
- [ ] Verificar licenças e versões nas fontes oficiais
- [ ] Definir o teste de execução sem root
