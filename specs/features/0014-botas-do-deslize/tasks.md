# Tarefas — [0014] Botas do Deslize

> Primeira tarefa: criar a branch `feat/0014-botas-do-deslize` a partir de `staging`.

## Comum / servidor
- [x] T1 Branch `feat/0014-botas-do-deslize`; spec `em implementação`.
- [x] T2 `ModAttributes.AIR_DASHES` (0..3, base 0) no jogador; `ModAttachments.AIR_DASHES_USED`;
      `CombatTuning.AIR_DASH_DISTANCE_TO_SPEED` — compila — invariante: classes.
- [x] T3 `DashAbility`: `canUse` aceita o ar com esquivas no ar restantes; `execute` usa o fator do ar e conta 1 usada;
      sem botas o comportamento não muda — invariante: servidor, classes.
- [x] T4 Recarga ao tocar o chão no laço do `StaminaService` (O(1), escreve só ao pousar) — invariante: performance.
- [x] T5 Material + `SLIDE_BOOTS` (armadura 2, +1 `air_dashes`, +3 `safe_fall_distance`, pés, reparo por Fragmento) +
      `SlideBootsItem` (1× por segundo no slot dos pés: dica e objetivo) — invariante: classes, guiado, performance.
- [x] T6 `act2/slide_boots` em `CanyonService` e `JournalPath`; `HintService.FIRST_SLIDE_BOOTS` — nunca pula/volta etapa.

## Cliente
- [x] T7 Nada de código: conferir o modelo no corpo pelo `equipment/slide_boots.json`.

## Recursos
- [x] T8 Texturas por script `tools/textures/slide_boots_0014.py` (ícone + `humanoid` 64×32).
- [x] T9 `equipment/slide_boots.json`, `items/`, `models/item/` das botas.
- [x] T10 Receita ` N ` / `FBF` + advancement de receita (Núcleo da Maré) + advancement `act2/slide_boots`.
- [x] T11 Lang `pt_br` + `en_us`: item + tooltip, atributo, objetivo novo, `tide_defeated` e tooltip do núcleo com a
      receita, dica, advancement — nenhuma chave crua.
- [x] T12 `roadmap.md`: v0.2 fechada.

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] Teste automático: mundo de teste + datapack que calça as botas no jogador e confere no log `air_dashes` = 1,
      `safe_fall_distance` = 6, receita carregada (sem erro de dados)
- [ ] `./gradlew runClient`: fluxo da spec validado no jogo pelo Augusto (esquiva no ar, recarga, queda, modelo)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
- [ ] Augusto testou e aprovou → merge `--no-ff` em `staging`
