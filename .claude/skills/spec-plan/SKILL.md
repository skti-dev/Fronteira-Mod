---
name: spec-plan
description: Gera o plano técnico (plan.md) de uma spec aprovada do mod Fronteira. Confirma as APIs reais do Minecraft 26.1/Fabric, preenche a tabela das invariantes e lista arquivos e ordem de execução. NÃO escreve código.
---

# spec-plan

1. Leia a `spec.md`, `specs/system/arquitetura.md` e `invariantes.md`.
2. **Confirme as APIs** (o Minecraft muda muito entre versões e não há mappings: nomes são os da Mojang).
   Fontes, em ordem: código do próprio projeto → fontes descompiladas do Loom
   (`./gradlew genSources`, ou os jars em `.gradle/loom-cache`) → docs da Fabric (docs.fabricmc.net)
   para 26.1. Não confie em tutorial de versão antiga. Cite a classe/método encontrado.
3. Preencha a tabela das **5 invariantes** com evidências. Performance: diga o que roda por tick/frame e o custo.
4. Liste arquivos (comum / cliente / recursos), a ordem de execução e **como testar no jogo**.
5. Gere `plan.md` a partir do template. Resuma e peça aprovação. Próximo: `/spec-tasks`.

Regra: dúvida real vira risco explícito, nunca suposição.
