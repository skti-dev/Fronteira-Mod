# Crítica — [0007] Observatório Soterrado · 2026-11-19

Veredito: **GO com ajustes** (aplicados) · Confiança: **alta**

Um subagente leitor tentou falsificar as premissas nas fontes 26.1.2 (`.mc-sources`) e nos dados vanilla do jar.

## Premissas de API
| # | Premissa | Resultado |
|---|---|---|
| 1 | Jigsaw vertical `down_north` ↔ `up_north` com `aligned` mantém a rotação | Confirmada (`JigsawBlock:85-92`, `JigsawPlacement:309,357,381`); `joint` precisa ser explícito (`StructureTemplate:766-771`) |
| 2 | Filha logo abaixo da mãe, arena mais larga que o andar 1 | Confirmada (`JigsawPlacement:315,389,410`); **jigsaw tem de estar na camada externa** (`attachInsideSource`, `:330-334`) |
| 3 | `single_pool_element` coloca ar; `legacy_*` não | Confirmada (`LegacySinglePoolElement:37`, `SinglePoolElement:164-181`) |
| 4 | Entidades do NBT nascem com `finalizeSpawn(STRUCTURE)`; override com `setPersistenceRequired` | Confirmada (`StructureTemplate:463-498`, `Mob:1051,1066`); Pacífico remove os Vigias (`Mob:655`) |
| 5 | `spawn_overrides` com `spawns: []` bloqueia monstros | Confirmada (`WeightedList:92`, `ChunkGenerator.getMobsAt:420-440`); morcegos ainda nascem |
| 6 | Campos do `JigsawStructure` | **Refutada em parte**: `use_expansion_hack` é obrigatório (`JigsawStructure:43`). Demais valores válidos; distâncias dentro de 64 |
| 7 | `getStructureWithPieceAt(BlockPos, Structure)`, `Registry.getValue` | Confirmada (`StructureManager:129`, `Registry:65`); custo baixo |
| 8 | Formato NBT (DataVersion 4790, chaves do jigsaw, `LootTable`) | Confirmada; prioridades e `final_state` têm padrão |
| 9 | Structure Block carrega templates de mod; `random_spread` 36/12 | Confirmada (`StructureTemplateManager:43-46`, `RandomSpreadStructurePlacement:32`) |

## Ajustes aplicados ao plano
1. `use_expansion_hack: false` no JSON da estrutura.
2. Jigsaws na camada externa (dome ↓ y=0; halls ↑ y=8 / ↓ y=0; arena ↑ y=13); removida a "saia" abaixo de y=0.
3. Tabela com `name`/`target`/`pool` de cada jigsaw; `joint: aligned` sempre explícito.
4. Portas da cúpula em y=4..6 (nível do chão = y local 4 com `start_height -3`).
5. Escadas de mão no mesmo deslocamento XZ do jigsaw em todas as peças.
6. Risco do Pacífico registrado na spec e no plano.

## Outras dimensões
- **Experiência:** objetivo atual + cúpula visível + objetivo novo ao entrar + dica/bestiário dos Vigias. Ok.
- **Servidor autoridade:** tudo no servidor, sem pacote novo. Ok.
- **Classes:** nada muda no jogador. Ok.
- **Performance:** 1 consulta por segundo só para jogadores em `find_ruins`, apenas no chunk atual; worldgen esparso. Ok.
- **Dados/i18n:** worldgen, loot e tag em JSON; peças trocáveis; texto via lang. Ok.
- **Escopo/tasks:** coerentes com o plano.
