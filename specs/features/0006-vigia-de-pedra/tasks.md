# Tarefas — [0006] Vigia de Pedra

> Primeira tarefa: criar a branch `feat/0006-vigia-de-pedra` a partir de `staging`.

## Comum / servidor
- [x] Branch `feat/0006-vigia-de-pedra` a partir de `staging` — `git branch --show-current` confere
- [x] `SentinelTuning` + `SentinelState` (byte ↔ enum) — números num lugar só — invariante: classes
- [x] `StoneSentinel` (atributos, `DATA_STATE`, `setState` só se mudou, `clientStateStartAge`, sons, XP, goals) — build ok — invariante: servidor/performance
- [x] `ModEntities` (tipo + atributos Fabric) e `init()` antes de `ModItems` — `/summon fronteira:stone_sentinel` funciona — invariante: servidor
- [x] `SentinelChargeGoal`: aviso → investida (só caixa do alvo, `intersects` com doubles) → recuperação / tonto / atordoado. Ajustes da crítica: `canUse` por `gameTime` (não contador); alvo capturado no `start` e checado no `tick`; gira `yRot/yBodyRot/yHeadRot`; contato encerra a investida (1 `hurtServer`, STUNNED do parry se mantém); parede ignorada no 1º tick; `stop()` põe recarga, nunca zero; knockback com vetor sentinela−alvo — investida esquivável e telegrafada — invariante: guiado/performance
- [x] `ParryService.onMeleeParry` → `StoneSentinel.onParried` (só em `CHARGE`) — parry na investida atordoa, no soco não — invariante: servidor
- [x] `HintService.FIRST_SENTINEL_CHARGE` + anotação `bestiary/stone_sentinel` na 1ª investida contra um jogador — uma vez por jogador — invariante: guiado
- [x] Ovo `stone_sentinel_spawn_egg` (`spawnEgg(type)`) na aba de ovos — aparece no criativo — invariante: guiado

## Cliente
- [x] `StoneSentinelRenderState` (+ `attackTime = getAttackAnim`) + `StoneSentinelModel` (`createBodyLayer`, `createEyesLayer` só com a cabeça, `setupAnim` por estado e balanço do soco, sem alocação) — anima andar/soco/aviso/investida/atordoado — invariante: performance
- [x] `StoneSentinelRenderer` + `LivingEntityEmissiveLayer` dos olhos (alfa 1 só em aviso/investida) — olhos acendem só no aviso/investida
- [x] `ModEntityRenderers` (`ModelLayerRegistry` MAIN/EYES + `EntityRenderers.register` do vanilla; o `EntityRendererRegistry` da Fabric está obsoleto) chamado no `FronteiraClient` — sem crash ao spawnar

## Recursos
- [x] Script `tools/textures/stone_sentinel_0006.py` (`--preview`) + `stone_sentinel.png`, `stone_sentinel_eyes.png` (64×64) e ovo 16×16, paleta `arte.md`, UVs iguais ao modelo — sem textura roxa/preta, olhos alinhados
- [x] `items/stone_sentinel_spawn_egg.json` + `models/item/stone_sentinel_spawn_egg.json` — ovo com textura no inventário
- [x] `loot_table/entities/stone_sentinel.json`: 1 Fragmento de Núcleo + Pilhagem (0–1), `killed_by_player` — cai ao matar — invariante: dados
- [x] Lang `pt_br` e `en_us`: entidade, ovo, dica (teclas via `%s` + `Component.keybind`, nunca "V"/"R" literais), título/corpo do bestiário — sem chave crua no jogo — invariante: dados

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: roteiro "Como testar no jogo" do plano validado pelo Augusto
- [x] `./gradlew runServer` sobe sem crash (para na EULA = ok; não aceitar por ele)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
- [x] Spec marcada `concluída`; merge `--no-ff` em `staging` só após aprovação
