---
name: spec-critique
description: Validador adversarial do planejamento (spec+plan+tasks) de uma feature do mod Fronteira. Tenta FALSIFICAR premissas (APIs que não existem no 26.1, lógica no lado errado, custo por tick escondido, jogador sem pista) e grava o veredito GO | GO com ajustes | NO-GO em critique.md. Não altera os artefatos nem escreve código.
---

# spec-critique

Objetivo: provar que o planejamento está errado antes de virar código.

1. Leia `spec.md`, `plan.md`, `tasks.md` + `specs/system/invariantes.md` e `arquitetura.md`.
2. Para premissas de API, dispare **um** subagente leitor (Agent tool) com mandato de falsificar,
   checando nas fontes do Minecraft 26.1/Fabric. Só use mais de um se a feature for grande.
3. Dimensões:
   - **Experiência**: o jogador entende sozinho? Há telegrafia/pista/Diário?
   - **Servidor autoridade**: algum valor vem do cliente sem validação?
   - **Classes**: algum número de gameplay do jogador ficou fixo em vez de atributo/habilidade?
   - **Performance**: o que roda por tick/frame, alocações, varreduras, sync desnecessário.
   - **Dados/i18n**: strings literais visíveis? Dados que deveriam ser JSON?
   - **Escopo, tasks↔plano, riscos.**
4. Grave `critique.md` com confiança (`alta|média|baixa`) e veredito. Qualquer invariante não garantida ⇒ **NO-GO**.
