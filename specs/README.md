# Spec-Driven Development — Fronteira

Nenhuma feature nasce sem uma **spec aprovada**. Este diretório guarda o contexto do todo e o
histórico de decisões.

```
specs/
  system/                    # o "todo": visão, invariantes, arquitetura, roadmap, arte, glossário
  features/NNNN-slug/        # spec.md → plan.md → tasks.md (+ critique.md, handoff.md)
  _templates/
```

## Fluxo
**Granular (3 gates):** `/spec-new` → `/spec-plan` → `/spec-tasks` (+ `/spec-critique` opcional) → implementar.

**Rápido (`/kickoff`, 1 gate):** task em linguagem livre → spec+plan+tasks + auto-crítica → um "ok" → implementa.

**Entre sessões:** `/handoff out` fecha com o estado vivo; `/handoff in` retoma numa sessão limpa.

Status: `rascunho → aprovada → em implementação → concluída`. Só o humano aprova.
