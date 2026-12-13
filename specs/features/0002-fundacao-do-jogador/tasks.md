# Tarefas — [0002] Fundação do jogador

- [x] Criar a branch `feat/0002-fundacao-do-jogador` a partir de `main`

## Comum / servidor
- [x] `ModAttributes`: `max_stamina` e `stamina_regen` registrados e adicionados ao jogador via `MODIFY` com `(type, builder)` — `/attribute` reconhece os dois — invariante: classes
- [x] `ModAttachments` + `PlayerData`: `stamina` (persistente `Codec.FLOAT`, sync targetOnly, **sem initializer**), `regen_resume_tick` (transiente), `player_data` (persistente, copyOnDeath, vocação `fronteira:adventurer`), `ability_cooldowns` (transiente) — invariante: servidor/classes
- [x] `StaminaService`: get (`getAttachedOrElse`)/max/trySpend/set com clamp; criativo/espectador não gasta; `regen_resume_tick` só no trySpend — invariante: servidor
- [x] `StaminaService.tick` registrado em `ServerTickEvents.END_SERVER_TICK`, a cada 5 ticks, só para quem tem attachment; limita ao novo máximo; remove ao encher — invariante: performance
- [x] `Ability` + registro `fronteira:ability` + `AbilityService.tryUse` (cooldown → canUse → estamina → execute) — invariante: classes/servidor
- [x] `FronteiraCommands`: `/fronteira stamina spend|set <n>` com `floatArg(0)`, `Commands.hasPermission(LEVEL_GAMEMASTERS)`, `spend` via `trySpend`, mensagens via lang — invariante: dados/servidor

## Cliente
- [x] `StaminaHud` registrado no `onInitializeClient`: altura dinâmica (`addRight`, 0 quando oculta), y via `getHeight(id)`, ausente = cheio, fração [0,1], lerp por `getRealtimeDeltaTicks()`, timer `float` de 40 ticks, oculta em criativo/espectador, sem alocação por frame — invariante: performance/guiado

## Recursos
- [x] Lang `pt_br`/`en_us`: nomes dos atributos e mensagens do comando — invariante: dados

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: roteiro "Como testar no jogo" do plan.md
- [x] `./gradlew runServer` sobe sem crash
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Revisão de performance: nada por tick fora do intervalo de 5; nenhuma alocação por frame no HUD
