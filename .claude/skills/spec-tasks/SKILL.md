---
name: spec-tasks
description: Quebra um plan.md aprovado do mod Fronteira em um checklist executável (tasks.md), com critério de aceite e ponteiro de invariante por tarefa, mais a Definition of Done. NÃO escreve código.
---

# spec-tasks

1. Leia `plan.md` e `spec.md`.
2. Quebre em tarefas pequenas e verificáveis, agrupadas em comum/servidor → cliente → recursos.
   Cada uma com **critério de aceite** e a **invariante** que respeita.
3. Primeira tarefa: branch `feat/NNNN-slug` a partir de `staging`.
4. Inclua a Definition of Done do template (build, runClient, runServer, traduções, performance).
5. Gere `tasks.md` a partir do template. Resuma e peça aprovação.
