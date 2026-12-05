# Componentes candidatos: licenças, versões e observações

> Pesquisa feita em 05/12/2026 em fontes oficiais ou espelhos oficiais. Não é aconselhamento jurídico: antes de qualquer distribuição, consultar um advogado e reconferir a licença exata da versão empacotada (ver `THIRD_PARTY_NOTICES.md`).

## Resumo

| Componente | Licença encontrada | Versão encontrada | Fonte |
|---|---|---|---|
| Wine | LGPL 2.1 ou posterior | Estável 11.0 (13/01/2026) | Arquivo `LICENSE` do espelho `wine-mirror/wine` no GitHub; anúncio `ANNOUNCE.md` da versão 11.0 e imprensa especializada |
| Box64 | MIT | v0.4.4 (02/08/2026) | Página do repositório `ptitSeb/box64` e API de releases do GitHub |
| Mesa | MIT na maior parte; alguns arquivos têm licença própria | 26.3.1 (18/11/2026) e 26.2.8 (25/11/2026) | `www.mesa3d.org` e `docs.mesa3d.org/license.html` |

Limitações da pesquisa:

- O GitLab oficial do Wine bloqueou o acesso automático; por isso a licença foi lida no espelho oficial do GitHub. Existem versões de desenvolvimento do Wine mais novas que a 11.0; elas não foram verificadas.
- A página de licença do Mesa manda consultar o identificador SPDX de cada arquivo e a pasta `licenses/`. Isso ainda não foi feito para nenhum componente específico.
- Nenhuma dependência foi baixada ou fixada. Versões, hashes e SBOM ficam para quando houver integração.

## Observações por componente

### Wine

- Versão 11.0: o modo WoW64 novo é considerado totalmente suportado, o que permite executar programas Windows de 32 e 64 bits com um único Wine de 64 bits.
- No Windows em ARM64 é preciso um tradutor de CPU para programas x86; o projeto Box64 documenta Wine WoW64 em ambientes só com Box64 como experimental.
- Suporte oficial do Wine a Android sem root: **não confirmado nesta pesquisa**.
- Ao redistribuir (LGPL): avisos de copyright, texto da licença e disponibilização do código-fonte das versões usadas e de eventuais modificações. Detalhes a validar com advogado.

### Box64

- É descrito como emulador de programas Linux x86_64 para dispositivos ARM64 (e outros), com compilação dinâmica (DynaRec) que o projeto diz ser de 5 a 10 vezes mais rápida que o interpretador.
- Usa as bibliotecas nativas do sistema (libc, libm, SDL, OpenGL) e exige bibliotecas de 64 bits no sistema hospedeiro. O alvo documentado é **Linux**. O repositório tem uma pasta `x64android`, mas o suporte a Android sem root **não foi confirmado**.
- O projeto documenta o uso com Wine e menciona o modo WoW64 do Wine como experimental, mas funcional na maioria dos casos.
- Já foram medidos no Redmi A5 os pré-requisitos de memória (`mmap` com execução e `mprotect`), mas **nenhuma execução do Box64 foi testada**.

### Mesa

- Conjunto de implementações de OpenGL, OpenGL ES e Vulkan. A própria página avisa que nem todas as combinações de driver e API são formalmente conformes.
- Lista o driver Panfrost para GPUs Mali Midgard, Bifrost e Valhall. Que a Mali-G57 seja Valhall é conhecimento meu, a confirmar.
- Também lista o Zink (OpenGL sobre Vulkan) e o LLVMpipe (renderização por software). Esses dois são candidatos de caminho gráfico neste aparelho, que declara Vulkan, mas isso é hipótese: o driver Vulkan real da Mali do aparelho ainda não foi testado.
- Hipótese a verificar: drivers de hardware do Mesa costumam depender de um driver de kernel compatível, que um app sem root não consegue usar em aparelhos com driver proprietário da Mali.

## O que isso muda para a Fase 0

1. **Estratégia de execução.** Wine e Box64 são projetos de Linux e esperam um userspace Linux. Rodá-los no Android sem root exige decidir onde ficam os binários e como são executados (risco 3 de `docs/FASE0-viabilidade.md`).
2. **Gráficos.** O caminho mais plausível a testar primeiro é Zink sobre o Vulkan do aparelho, com LLVMpipe como alternativa lenta.
3. **RAM.** Continua sendo o maior limite, independentemente dos componentes.

## Próximos passos

- [ ] Ler `x64android` e `docs/COMPILE.md` do Box64 e a documentação Android do Mesa (`docs.mesa3d.org/android.html`) para confirmar o que é suportado
- [ ] Prova de conceito: compilar o Box64 no GitHub Actions e executar no app um programa x86_64 de teste simples
- [ ] Só depois: integrar o Wine
