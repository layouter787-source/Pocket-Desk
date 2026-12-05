# Matriz de compatibilidade

> Estado: **nenhuma aplicação foi testada ainda.** Cada linha só recebe resultado depois de um teste real, com versão do runtime, aparelho e Android registrados. Nada aqui é promessa de suporte.

O repositório não contém instaladores nem binários de terceiros. Quem testa fornece o próprio instalador, de fonte oficial.

## Aparelho de referência

Redmi A5 (modelo 25028RN03Y), Android 15, SoC UMS9230E, 2,72 GiB de RAM total, Android Go. Dados completos em `docs/FASE0-viabilidade.md`.

## Aplicações candidatas

| Aplicação | Categoria / prioridade | Expectativa (hipótese, não resultado) | Runtime | Resultado | Data |
|---|---|---|---|---|---|
| Utilitário Win32 simples (a escolher) | Utilitários simples, P0 | Único alvo realista no aparelho | — | não testado | — |
| OpenToonz (versão Windows oficial do projeto; licença a verificar) | Aplicação 3D/2D pesada, P3 | Muito difícil com ~1 GiB de RAM livre e GPU Mali | — | não testado | — |
| Google Antigravity | IDE moderna, P2 | Improvável neste aparelho; testar só como caso de estudo | — | não testado | — |

## Como registrar um teste

1. Versão do app PocketDesk e do runtime usados.
2. Aparelho, versão do Android e RAM livre antes do teste.
3. Resultado: instalou, abriu, usável, travou, fechou controlado.
4. Logs relevantes, sem dados pessoais.
