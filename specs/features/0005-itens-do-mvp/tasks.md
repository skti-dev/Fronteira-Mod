# Tarefas — [0005] Itens do MVP

> Primeira tarefa: criar a branch `feat/0005-itens-do-mvp` a partir de `staging`.

## Comum / servidor
- [x] Branch `feat/0005-itens-do-mvp` a partir de `staging` — `git branch --show-current` confere
- [x] `ModDataComponents.BLADE_CHARGE` (Unit, persistente + sincronizado + `ignoreSwapAnimation`) e `init()` antes de `ModItems` — build ok — invariante: servidor
- [x] `ModTags.BUILDERS_REPAIR_MATERIALS` + material `BUILDERS` (durabilidade 400) — build ok — invariante: dados
- [x] `CombatTuning`: `CLEFT_BLADE_CHARGED_BONUS`, `BREATH_AMULET_STAMINA` — valores num só lugar — invariante: classes
- [x] `LoreItem` (tooltip pela chave `<descriptionId>.tooltip`) — sem string literal — invariante: dados/guiado
- [x] `CleftBladeItem`: bônus lido em `getAttackDamageBonus`, gasto em `hurtEnemy`, tooltip "Carregada", `charge(player)` — só o servidor escreve — invariante: servidor
- [x] Registrar os 7 itens + abas do criativo — aparecem no criativo — invariante: guiado
- [x] Amuleto com `AttributeModifier` em `max_stamina` na mão secundária — tooltip vanilla mostra +25 — invariante: classes
- [x] `ParryService.parryFeedback` → `CleftBladeItem.charge`; `HintService.FIRST_BLADE_CHARGE` — 1 chamada, sem custo por tick — invariante: performance/guiado

## Cliente
- [x] Nada em Java: modelo condicional `has_component` em `items/cleft_blade.json` — textura troca ao carregar

## Recursos
- [x] Script `tools/textures/items_0005.py` + 8 PNGs 16×16 (paleta `arte.md`) — legíveis no inventário
- [x] `items/*.json` (7) e `models/item/*.json` (8) — sem textura roxa/preta
- [x] Receitas `cleft_blade`, `breath_amulet` (`category: equipment`) + advancements de receita (desbloqueio com `core_fragment`) — aparecem no livro
- [x] Tag `tags/item/builders_repair_materials.json` (`core_fragment`) — repara na bigorna
- [x] Lâmina na tag `minecraft:swords` (`replace: false`) — golpe em área funciona; aceita Afiação/Inquebrável na mesa
- [x] Lang `pt_br` e `en_us`: 7 nomes, tooltips, "Carregada", dica — sem chave crua no jogo

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: roteiro "Como testar no jogo" do plano validado pelo Augusto
- [x] `./gradlew runServer` sobe sem crash (para na EULA = ok; não aceitar por ele)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
- [x] Spec marcada `concluída`; merge `--no-ff` em `staging` só após aprovação
