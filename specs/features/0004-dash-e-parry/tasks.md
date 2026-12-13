# Tarefas — [0004] Dash e parry

> Primeira tarefa: criar a branch `feat/0004-dash-e-parry` a partir de `staging`.

## Comum / servidor
- [x] Branch `feat/0004-dash-e-parry` a partir de `staging` — `git branch --show-current` confere
- [x] `CombatTuning` (custos, cooldowns, conversão do dash, knockback/stun do parry) — constantes centralizadas — invariante: classes
- [x] Atributos `dash_distance` (4) e `parry_window` (8) adicionados ao jogador — `/attribute @s fronteira:dash_distance get` = 4 — invariante: classes
- [x] `PlayerData.hints` (codec opcional, stream codec, `withHint`, limite 64) — mundo da 0003 carrega sem erro — invariante: dados
- [x] `ModAttachments.PARRY_UNTIL` (só servidor, não salvo) — compila — invariante: servidor
- [x] `AbilityResult` + `AbilityService.tryUse` retorna resultado — mesma ordem de validação — invariante: servidor
- [x] `DashAbility` (condições, direção por `Input`, recua sem input, som/partícula) — dash no chão só — invariante: servidor
- [x] `ModTags.PARRYABLE` + `parryable.json` (mob_attack, mob_attack_no_aggro, player_attack, mace_smash) — creeper/thorns não são aparáveis — invariante: dados
- [x] `ParryAbility` + `ParryService` (ALLOW_DAMAGE: tag aparável, de frente, dentro da janela; knockback para longe + `hurtMarked`) — golpe anulado e atacante empurrado/lento — invariante: servidor, performance
- [x] `ModAbilities`: registra `dash`/`parry`, remove `none` — registro sem `none` — invariante: classes
- [x] `HintService` + dicas (`combat_basics` via AFTER_DAMAGE de `Enemy`, `first_dash`, `first_parry`, `out_of_stamina`) + anotação `combat/basics` — cada dica uma vez — invariante: guiado
- [x] `UseAbilityPayload` + `ModNetworking` (registro + receptor com reação ao `AbilityResult`) — id desconhecido ignorado — invariante: servidor
- [x] `/fronteira hints reset` — dicas aparecem de novo — invariante: guiado
- [x] `Fronteira.java` chama `ParryService.init`, `HintService.init`, `ModNetworking.init` — entrypoint só com registros

## Cliente
- [x] `AbilityKeys`: categoria "Fronteira", Esquivar (V) e Aparar (R), envio no END_CLIENT_TICK com payload estático — sem alocação por tecla
- [x] `FronteiraClient` registra as teclas

## Recursos
- [x] Lang `pt_br` + `en_us`: teclas, categoria, atributos, dicas, `ability.fronteira.no_stamina`,
      `journal.entry.fronteira.combat.basics.title/.body`, comando

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: fluxo da spec validado no jogo (roteiro do plano)
- [x] `./gradlew runServer` sobe sem crash (tocou rede e cliente)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
