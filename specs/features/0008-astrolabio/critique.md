# Crítica — [0008] Astrolábio

- Data: 2026-11-19 · Confiança: **média-alta** · Veredito: **GO com ajustes** (ajustes já aplicados no `plan.md`/`tasks.md`)

## Premissas de API (subagente adversarial, fontes 26.1.2)
15 premissas checadas. Confirmadas: assinaturas do mob, `ServerBossEvent`/cores/overlay, fase da lua e noite no
servidor, modificadores transitórios, `ThrowableItemProjectile`, fontes de dano e tags, save da casa (`BlockPos.CODEC`),
`submitCustomGeometry`/`RenderTypes`, `ThrownItemRenderer`, `AFTER_DEATH` antes do respawn, sons, `ServerLevel.players()`.

Falsificadas ou com risco, e o ajuste feito:
| # | Achado | Ajuste |
|---|---|---|
| 1 | `getBoundingBoxForCulling` não é do `Entity`, é do renderer | `shouldRender` no padrão do `GuardianRenderer`, caixa do feixe só com feixe ativo |
| 2 | `notInPeaceful` + `checkDespawn` apagaria o chefe único no Pacífico | Sem `notInPeaceful`; dorme no Pacífico; `removeWhenFarAway = false` |
| 3 | Esfera própria pode acertar o chefe depois do `leftOwner` | `canHitEntity` ignora `Astrolabe` enquanto o dono não é jogador |
| 4 | Rebote do `ParryService` mira +0,2×distância acima (compensação de gravidade): esfera sem gravidade passaria por cima | Compensação só se `getGravity() != 0` |
| 5 | `discard()` no acerto mataria a esfera antes do rebote (fim do tick) | `discard` só quando o dano entrou |
| 6 | `/data ... Health` não passa por `actuallyHurt` (roteiro de teste falharia) | Fase também conferida na checagem lenta |
| 7 | for-each em `players()`/`getPlayers()` aloca iterador | Loops por índice; membros da barra num `ArrayList` próprio |
| 8 | Corte manual da vida é redundante | Removido (`onAttributeUpdated` já corta) |
| 9 | Tempestade conta como noite; Escuridão limita névoa a ~15 blocos | Aceito/registrado como risco na spec |

## Dimensões
- **Experiência:** cada fase tem regra explicada (dica 1×) e todo ataque tem aviso ≥15 ticks. Objetivo ao chegar,
  bestiário ao despertar, objetivo pós-vitória, Cicatriz explicada. OK.
- **Servidor autoridade:** nenhum payload novo; cliente só desenha a partir de dados sincronizados. OK.
- **Classes:** Cicatriz por `AttributeModifier`; parry segue `Ability`. Nenhum número do jogador fixo. OK.
- **Performance:** por tick só o estado de ataque; feixe testa só membros da barra (conta de reta, sem AABB);
  checagens a cada 20 ticks; ≤3 esferas; Cicatriz só para quem tem. Lambda do feixe aloca como no vanilla, só
  com feixe ativo (aceito). OK.
- **Dados/i18n:** loot JSON, chefe no `.nbt`, textos em lang, números em `AstrolabeTuning`. OK.
- **Escopo:** grande para uma feature (chefe + projétil + cicatriz + render). Mitigação: tarefas em ordem de registro →
  servidor → cliente, commits pequenos; feixe tem plano B (partículas).
- **Tasks ↔ plano:** cobertas, incluindo os ajustes acima.

## Riscos que ficam
Balanceamento (palpites em `AstrolabeTuning`), legibilidade na Escuridão, render do feixe no 26.1, multiplayer sem
escala de vida.
