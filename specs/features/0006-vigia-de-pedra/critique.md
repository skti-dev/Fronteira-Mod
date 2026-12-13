# Critique — [0006] Vigia de Pedra

- Data: 2026-11-19 · Confiança: **alta** (premissas checadas nas fontes 26.1.2 em `.mc-sources/minecraft` e com `javap`
  nos jars da Fabric API 0.155.3: `fabric-entity-events-v1 5.0.2`, `fabric-rendering-v1 23.3.1`, `fabric-object-builder-api-v1 23.1.1`)
- Veredito: **GO com ajustes** (nenhuma invariante quebrada por desenho; 7 ajustes obrigatórios de lógica/visual
  que, se ignorados, viram bug no teste: investida que bate várias vezes, NPE, investida "de lado", soco sem balanço)

## Premissas de API
| # | Premissa | Resultado | Evidência |
|---|---|---|---|
| 1 | Investida (prio 1, MOVE+LOOK, não interrompível) preempta o `MeleeAttackGoal` (prio 2) | Confirmada | `WrappedGoal.canBeReplacedBy:16-17` (`isInterruptable && prio menor`); `GoalSelector.tick:80-89` para o goal dono das flags |
| 2 | `FloatGoal` (JUMP) segue rodando | Confirmada | `FloatGoal.java:12` só JUMP; sem conflito de flag |
| 3 | Goal não interrompível é parado quando `canContinueToUse()` vira falso | Confirmada (com ≤1 tick de atraso) | `GoalSelector.tick:70-73` chama `stop()` sem olhar `isInterruptable`; só roda nos ticks "cheios" |
| 4 | `requiresUpdateEveryTick()` ⇒ `tick()` todo tick | Confirmada | `Mob.serverAiStep:686-700` + `GoalSelector.tickRunningGoals:100-103` |
| 5 | `canUse` com contador próprio "a cada 10 ticks" | **Falsa como escrita** | `canUse` só é chamado no tick cheio do seletor, que acontece **a cada 2 ticks** pela paridade de `tickCount + getId()` (`Mob.java:686-700`, `GoalSelector.java:81`). Contador por chamada = 20 ticks; `tickCount % 10` = **nunca** para ids ímpares |
| 6 | `setDeltaMovement(dir·0,8, y, …)` no goal move ~0,8 bloco/tick | Confirmada | `LivingEntity.aiStep:3002` (`serverAiStep`) roda **antes** do `travel` do mesmo tick; `handleRelativeFrictionAndCalculateMovement:2604-2607` move pelo delta e só depois aplica atrito (`travelInAir:2414,2433`). `MoveControl` em WAIT zera `zza` (`MoveControl.java:112`) |
| 7 | `horizontalCollision` = "bateu na parede" | Confirmada, com ressalva | `Entity.move:762-764` (colisão em X ou Z). Degrau ≤ `STEP_HEIGHT` não conta. **Ressalva:** o valor lido no goal é o do `move` do tick anterior (recuo do aviso contra parede ⇒ tonto no 1º tick) |
| 8 | `target.hurtServer(...)` num `ServerPlayer` dispara `ALLOW_DAMAGE` (parry) | Confirmada | Mixin `@Inject` em `LivingEntity.hurtServer` no `isSleeping()` (javap), chamado via `Player.hurtServer:678` → `super`; dispara **antes** do escudo (`:1172`) e dos i-frames (`:1189`) |
| 9 | Cancelado ⇒ `hurtServer` devolve `false` | Confirmada | `cir.setReturnValue(false)` (javap `beforeDamage`). **Mas** também devolve `false` com escudo (`success = !blocked \|\| damage > 0`, `:1251/1273`), i-frames (`:1190-1191`), criativo (`Player.java:683`) |
| 10 | `getDirectEntity()` = o Vigia; `mob_attack` na tag `parryable` | Confirmada | `DamageSources.mobAttack:210-211`; `data/fronteira/tags/damage_type/parryable.json`; `ParryService.java:65-77` |
| 11 | `LivingEntityEmissiveLayer(parent, texFn, alphaFn, model, RenderTypes::eyes, boolean)`, pula quando alfa≈0 | Confirmada | `LivingEntityEmissiveLayer.java` (ctor + `alpha <= 1.0E-5F`), `RenderTypes.eyes:498` (memoizado `:231`), `CreakingRenderer.java` |
| 12 | "`createBodyLayer` nos dois, como o Creaking" | **Falsa** | Creaking usa `createEyesLayer()` com `retainExactParts(Set.of("head"))` (`CreakingModel.java:96-99`) |
| 13 | `MobRenderer<T extends Mob, S, M extends EntityModel<? super S>>`, `extractRenderState(T, S, float)`, `EntityModel(ModelPart)`, `setupAnim` reseta pose | Confirmada | `MobRenderer.java:9-10`, `LivingEntityRenderer.java:249`, `EntityModel.java:13`, `Model.java:48-49` |
| 14 | Balanço de braço vanilla no soco | **Não coberto pelo plano** | `MeleeAttackGoal.java:130` chama `swing`, mas `attackTime` mora em `ArmedEntityRenderState:23,48`, **não** em `LivingEntityRenderState` |
| 15 | `onSyncedDataUpdated` no cliente; sync só ao mudar | Confirmada | `SynchedEntityData.set:60-64` já compara e só suja se mudou; cliente: `assignValues:112` |
| 16 | `ModelLayerRegistry.registerModelLayer(ModelLayerLocation, TexturedLayerDefinitionProvider)`, `EntityRendererRegistry.register` | Confirmada | javap `fabric-rendering-v1`; provider = `LayerDefinition createLayerDefinition()` |
| 17 | `FabricDefaultAttributeRegistry.register(EntityType, AttributeSupplier.Builder)` | Confirmada | javap `fabric-object-builder-api-v1` |
| 18 | `Item.Properties.spawnEgg(type)` + `SpawnEggItem(Properties)` + `CreativeModeTabs.SPAWN_EGGS`; ovo sem tinta | Confirmada | `Item.java:543-544`, `SpawnEggItem.java:38`, `Items.registerSpawnEgg:2307-2310`, `CreativeModeTabs.java:97`; `items/creaking_spawn_egg.json` + `models/item/...` com `item/generated` (jar 26.1.2) |
| 19 | Ordem `ModEntities` antes de `ModItems` | Confirmada (e na prática irrelevante) | Acesso a `ModEntities.STONE_SENTINEL` no inicializador estático de `ModItems` força a carga de `ModEntities` (regra da JVM). Basta o `Registry.register` estar no inicializador do campo |
| 20 | Loot padrão `entities/<nome>`; `set_count`, `enchanted_count_increase` (`looting`), `killed_by_player`, `random_sequence` | Confirmada | `EntityType.java:1562-1563`, `LootItemFunctions.java:24,32`, `LootItemConditions.java:14`, `loot_table/entities/blaze.json` (vanilla 26.1.2, inclui `random_sequence`) |
| 21 | Sons/partículas citados existem como `SoundEvent`/`SimpleParticleType` | Confirmada | `SoundEvents.java:74,179,459,884-889,1330`; `ParticleTypes.java:22,135` |
| 22 | `EntityType.Builder` (`of/sized/eyeHeight/clientTrackingRange/notInPeaceful/build(key)`) | Confirmada | `EntityType.java:1574,1660,1680,1685`; padrão do Creaking `:336` |

## Ajustes obrigatórios
1. **Contato encerra a investida, sempre.** No 1º tick em que a caixa encosta no alvo: chamar `hurtServer` **uma vez**
   e sair de `CHARGE` com `return` imediato: se `onParried` já pôs `STUNNED`, mantém; senão `RECOVER` (com ou sem
   dano). Hoje o plano só trata "causou dano" e "parry": com **escudo**, i-frames ou totem, `hurtServer` dá `false`
   e o Vigia fica em `CHARGE` tentando acertar todo tick. Sem o `return`, o teste de `horizontalCollision` no mesmo
   tick pode trocar `STUNNED` por `DAZED`. Evidência: `LivingEntity.java:1172-1174,1189-1191,1251,1273`.
2. **Alvo capturado e checado.** Guardar o alvo no `start()` e, no `tick()`, tratar alvo nulo/morto/removido/criativo/
   espectador/outra dimensão: no `WINDUP` aborta para `RECOVER` (com recarga). No `CHARGE` só pula o teste de acerto.
   O `targetSelector` roda à parte e pode zerar/trocar o alvo no meio (`Mob.java:688-696`;
   `MeleeAttackGoal.stop:76-79` zera alvo criativo); o `canContinueToUse` do plano não olha o alvo ⇒ NPE.
3. **Intervalo do `canUse` por tempo de jogo**, não contador nem `tickCount % 10`: `if (gameTime < nextCheckTick) return false;
   nextCheckTick = gameTime + CHECK_INTERVAL;`. Evidência: premissa 5 (`Mob.java:686-700`).
4. **Virar o corpo.** No `WINDUP`, girar `yRot`/`yBodyRot`/`yHeadRot` para o alvo a cada tick (pode ser com passo
   máximo por tick). Na trava, fixar os três no ângulo de `chargeDir` e manter durante o `CHARGE`.
   O `LookControl` só gira a cabeça (limite 75°, `getMaxHeadYRot`), e o `BodyRotationControl` copia `yRot` para o corpo
   quando há movimento (`BodyRotationControl.java:19-20`). Como só o `MoveControl` em `MOVE_TO` mexe em `yRot`, sem isso
   o recuo e a investida saem com o corpo virado para onde ele andava antes, e o "encara o jogador" da telegrafia falha.
5. **Carência de colisão:** ignorar `horizontalCollision` no 1º tick de `CHARGE` (o valor vem do `move` do recuo,
   `Entity.java:764`); senão um Vigia com parede atrás fica tonto sem ter investido.
6. **`stop()` define a recarga, nunca zera:** `nextChargeTick = gameTime + RECHARGE`, `setState(IDLE)`, `stateTicks = 0`.
   "Zera a recarga" é ambíguo: zerar permitiria investir de novo no próximo tick cheio.
7. **Soco com balanço:** `StoneSentinelRenderState` ganha `float attackTime` (`entity.getAttackAnim(partialTicks)` no
   `extractRenderState`, como `ArmedEntityRenderState:48`) e o `setupAnim` usa no braço. Sem isso o critério "balanço de
   braço do vanilla" não é cumprido (modelo próprio não herda nada do `HumanoidModel`). Incluir na task do modelo.

## Ajustes recomendados (baixo custo)
8. Camada dos olhos com `createEyesLayer()` só com a cabeça (`retainExactParts(Set.of("head"))`), como o Creaking de
   verdade. Corrige a frase do plano e evita desenhar o corpo inteiro duas vezes.
9. Direção do empurrão no alvo: `target.knockback(K, getX() - target.getX(), getZ() - target.getZ())`, porque o vanilla
   empurra **para longe** do vetor (`LivingEntity.knockback:1602`; mesmo raciocínio do comentário em
   `ParryService.java:99`). O `hurtServer` já soma 0,4 de empurrão e `markHurt` (`:1215-1230`).
10. Acerto sem alocar: `AABB.intersects(minX-0.2, …)` (sobrecarga com doubles, `AABB.java:241`) em vez de `inflate`.
11. `KNOCKBACK_RESISTANCE 0,8` reduz a 20% o empurrão do parry no soco (`LivingEntity.java:1603`). Isso pesa no critério
    "parry no soco mantém empurrão + lentidão". Aceitar e registrar, ou baixar para ~0,5. O empurrão do parry na
    investida some de qualquer jeito porque o `STUNNED` zera X/Z (ok).
12. Dica com `%s` + `Component.keybind(...)` (padrão de `HintService.java:36-38`), nunca "V"/"R" literais no lang.
13. `Registry.register` do tipo **no inicializador do campo** de `ModEntities` (igual ao `ModItems`): o `EntityType` cria
    holder intrusivo e precisa estar registrado antes do congelamento. `init()` fica só com os atributos.
14. Campos de `StoneSentinel` usados pelo goal **sem inicializador explícito**: `registerGoals()` roda dentro do
    construtor de `Mob` (`Mob.java:150-152`), antes dos inicializadores da subclasse.

## Dimensões
- **Experiência:** aviso de 1 s (olhos, faíscas, som; recuo), dica com teclas no início do aviso, bestiário no Diário,
  tontura visível, tooltip do fragmento já aponta o Vigia. OK **com o ajuste 4** (encarar de fato) **e o 7** (soco legível).
  Observação: quem só luta de perto nunca recebe a anotação. Aceitável: a investida acontece de 4 a 12 blocos, quase sempre.
- **Servidor autoridade:** IA, dano, parry, loot, dica e Diário no servidor; cliente lê 1 byte. Nenhum payload novo. OK.
- **Classes:** defesa = parry/dash existentes (atributos); números do mob em atributos vanilla + `SentinelTuning`. OK.
- **Performance:** `canUse` espaçado (corrigido pelo ajuste 3); acerto = 1 AABB do alvo por ≤ 15 ticks; sync só na
  troca (o vanilla já garante); partículas poucas (o cliente aplica a config de partículas); render: lambdas criadas
  uma vez no construtor, `RenderTypes.eyes` memoizado, `resetPose` sem alocação. OK.
- **Dados/i18n:** loot JSON (formato igual ao vanilla), chaves `entity.fronteira.stone_sentinel` (de
  `Util.makeDescriptionId`, `EntityType.java:1565`), `journal.entry.fronteira.bestiary.stone_sentinel.title/.body`
  (de `JournalText.key`, `JournalText.java:18-19`), `hint.fronteira.first_sentinel_charge`. OK (ajuste 12).
- **Escopo / tasks↔plano:** coerentes. Faltam nas tasks: ajustes 1–7 (a task da investida e a do modelo devem citá-los).

## Resíduo (baixo risco)
- Monstro de ovo/`/summon` some com o jogador longe (`Mob.java:662-668`). Na 0007, decidir `setPersistenceRequired`
  para os Vigias do Observatório.
- `EntityType.Builder.build` chama `Util.fetchChoiceType` e pode logar aviso de "sem data fixer" para tipo de mod. Inofensivo.
- Investida só acerta o próprio alvo: outro jogador no caminho não leva dano (decisão de performance, aceitável no MP).
- `ALLOW_DAMAGE` dispara antes dos i-frames: um parry pode "gastar" num golpe que os i-frames já anulariam. Inofensivo.

## Ajustes aplicados (2026-11-19)
Obrigatórios 1–7 e recomendados 8–12 incorporados ao `plan.md` e ao `tasks.md` (resistência a empurrão 0,5). 13–14 ficam como regra de implementação no plano.
