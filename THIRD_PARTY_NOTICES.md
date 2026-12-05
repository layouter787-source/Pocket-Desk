# Avisos de terceiros (rascunho)

## Material Symbols (Google)

Os ícones em `app/src/main/res/drawable/ic_*.xml` (search, add, close, computer, content_copy, delete, grid_view, info, layers, memory, settings, shield) vêm do repositório `google/material-design-icons`, variante Material Symbols Rounded, tamanho 24 px. O atributo `android:tint` foi removido, e o restante é igual ao original.

- Origem: https://github.com/google/material-design-icons
- Licença: Apache License 2.0 (a confirmar no arquivo LICENSE do repositório de origem antes de qualquer distribuição)

## GNU C Library (glibc), somente nos APKs de teste da Fase 0

Durante o build, o `app/build.gradle.kts` baixa o pacote `libc6-arm64-cross` do repositório Ubuntu (via `apt`, que confere as assinaturas) e inclui no APK de teste o carregador `ld-linux-aarch64.so.1` (como `libglibcld.so`) e a `libc.so.6`. A versão exata fica registrada no asset `glibc/glibc_version.txt` de cada APK.

- Licença: LGPL 2.1 ou posterior (a confirmar para a versão incluída)
- Redistribuição: exige aviso, texto da licença e oferta do código-fonte; **nenhum APK com glibc deve ser distribuído publicamente antes de resolver isso**. Por ora, só uso interno de teste.
- A versão vem do repositório Ubuntu no momento do build e **não está fixada**; fixar versão e hash é pendência da fase de distribuição.

## Pendente

- Inventário de dependências (SBOM) e licenças de Wine, Box64, Mesa e demais componentes, quando forem integrados. A pesquisa inicial está em `docs/COMPONENTES.md`.
