# PocketDesk (nome de trabalho interno: Desktop Bridge)

Aplicativo Android para importar, configurar e tentar executar aplicações de desktop Windows/Linux compatíveis, usando componentes de compatibilidade existentes (a avaliar: Wine, Box64/Box86, Mesa) integrados de forma legal.

## Estado atual: Fase 0 (viabilidade)

Ainda **não** executa nenhum programa Windows. O único objetivo agora é provar, com dados reais do aparelho, o que é viável.

- `app/`: app mínimo de **diagnóstico** (ABI, RAM, armazenamento, Vulkan/OpenGL ES). Não é o produto final.
- `docs/FASE0-viabilidade.md`: relatório de viabilidade, riscos e itens a verificar.
- `.github/workflows/android.yml`: compila o APK debug no GitHub Actions.

## Como obter o APK de teste

1. Abra a aba **Actions** do repositório.
2. Abra a execução mais recente do workflow **Android CI**.
3. Baixe o artefato `pocketdesk-debug-apk`, extraia o ZIP e instale o `.apk`.

## Regras do projeto

- Nenhuma afirmação de teste ou compatibilidade sem evidência.
- Sem root por padrão.
- Sem Windows, instaladores ou software proprietário no repositório.
- Sem chaves, tokens ou keystores no Git.

Especificação completa: ver o PDF "Especificação técnica — Desktop Bridge" (versão 1.0, 03/12/2026).
