---
name: kickoff
description: Orquestrador ponta-a-ponta de uma task do mod Fronteira. Recebe a task em linguagem livre, gera spec+plan+tasks sem gates intermediários, auto-valida com spec-critique, para em UM gate go/no-go e, após o "ok", implementa na branch feat/NNNN-slug.
---

# kickoff — da task ao código com 1 gate

1. **Situar:** leia `specs/system/*` (visão, invariantes, arquitetura, roadmap) e o handoff aberto, se houver.
   Pergunte só o essencial.
2. **Gerar** spec → plan → tasks seguindo `spec-new`, `spec-plan`, `spec-tasks` (sem parar entre eles).
3. **Validar:** rode `/spec-critique`. NO-GO ⇒ corrija e valide de novo.
4. **GATE ÚNICO:** apresente enxuto: o que muda para o jogador, arquivos principais, veredito, riscos.
   Peça um "ok". Sem ok: nada de branch nem código.
5. **Implementar:** status `em implementação`; branch `feat/NNNN-slug` a partir de `staging`; siga `tasks.md`.
   Commits pequenos, Conventional Commits em PT-BR.
6. **Entregar:** Definition of Done (build + teste no jogo). Após o Augusto testar e aprovar: merge `--no-ff` em `staging`. Nunca merge em `main` nem push sem pedido explícito.
   Se a sessão ficou longa, `/handoff out` antes de encerrar.
