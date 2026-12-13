# Plano — [0006] Vigia de Pedra

## Design técnico

### Registro (`registry/`)
- **`ModEntities`** (novo): `STONE_SENTINEL = EntityType.Builder.of(StoneSentinel::new, MobCategory.MONSTER)
  .sized(0.9F, 2.2F).eyeHeight(1.9F).clientTrackingRange(8).notInPeaceful().build(key)` registrado em
  `BuiltInRegistries.ENTITY_TYPE` (padrão do vanilla, `EntityType.java`). A loot table padrão sai da chave:
  `fronteira:entities/stone_sentinel`. `init()` registra os atributos com
  `FabricDefaultAttributeRegistry.register(STONE_SENTINEL, StoneSentinel.createAttributes())`.
  Chamado no entrypoint **antes** de `ModItems.init()` (o ovo referencia o tipo).
- **`ModItems`**: `STONE_SENTINEL_SPAWN_EGG = register("stone_sentinel_spawn_egg", SpawnEggItem::new,
  new Item.Properties().spawnEgg(ModEntities.STONE_SENTINEL))` (padrão de `Items.registerSpawnEgg`), na aba
  `CreativeModeTabs.SPAWN_EGGS`.

### Entidade (`entity/`)
- **`SentinelTuning`**: todas as constantes do Vigia num lugar só (vida 30, armadura 6, dano 4, velocidade 0,22,
  resistência a empurrão 0,5 (0,8 reduziria o empurrão do parry no soco a 20%, `LivingEntity:1603`), alcance 20, `STEP_HEIGHT` 1; investida: distância 4–12, aviso 20 ticks, investida
  máx. 15 ticks a 0,8 bloco/tick, dano 9, empurrão 1,2, recuperação 20, tonto 30, atordoado 40, recarga 100,
  intervalo de checagem 10; XP 10).
- **`StoneSentinel extends Monster`**:
  - `createAttributes()`: `Monster.createMonsterAttributes()` + `MAX_HEALTH`, `ARMOR`, `ATTACK_DAMAGE`,
    `MOVEMENT_SPEED`, `KNOCKBACK_RESISTANCE`, `FOLLOW_RANGE`, `STEP_HEIGHT` (`Attributes.*`, `Holder<Attribute>`).
  - Estado sincronizado: `DATA_STATE = SynchedEntityData.defineId(StoneSentinel.class, EntityDataSerializers.BYTE)`,
    definido em `defineSynchedData(SynchedEntityData.Builder)`. Valores em `SentinelState`
    (`IDLE, WINDUP, CHARGE, RECOVER, DAZED, STUNNED`). `setState` só escreve se mudou (o vanilla só sincroniza
    `EntityData` sujo). **Não é salvo**: ao recarregar volta a `IDLE` (sem `addAdditionalSaveData`).
  - Campos só do servidor: `stateTicks`, `chargeDirX/Z` (direção travada, dois `double`, sem `Vec3` por tick),
    `nextChargeTick` (tempo de jogo).
  - Cliente: `onSyncedDataUpdated` guarda `clientStateStartAge = tickCount` para a animação saber há quanto tempo
    está no estado (sem pacote extra).
  - `onParried(ServerPlayer)`: só tem efeito em `CHARGE` → `STUNNED` + partículas + som.
  - Goals (`registerGoals`): `FloatGoal`(0), `SentinelChargeGoal`(1), `MeleeAttackGoal(this, 1.0, false)`(2),
    `WaterAvoidingRandomStrollGoal(this, 0.8)`(5), `LookAtPlayerGoal(this, Player.class, 8)`(6),
    `RandomLookAroundGoal`(7). Alvo: `HurtByTargetGoal`(1), `NearestAttackableTargetGoal(this, Player.class, true)`(2).
  - Sons vanilla re-tunados: passo `IRON_GOLEM_STEP` (tom 1,3), dano `IRON_GOLEM_HURT`, morte `IRON_GOLEM_DEATH`,
    soco `IRON_GOLEM_ATTACK`. Aviso `BEACON_POWER_SELECT` (tom 1,6), arranque `RAVAGER_ATTACK`,
    impacto na parede `ANVIL_LAND` (volume baixo), atordoado `CREAKING_FREEZE`. Escolha final no teste.
  - `xpReward = SentinelTuning.XP`.
- **`SentinelChargeGoal extends Goal`** (flags `MOVE, LOOK`, sem `JUMP` para o `FloatGoal` seguir rodando na água;
  `requiresUpdateEveryTick() = true`, senão o goal só roda a cada 2 ticks; só importa enquanto ativo). **Uma máquina de estados num goal só** (aviso → investida → recuperação/tonto/atordoado):
  - `canUse()`: intervalo por **tempo de jogo** (`gameTime ≥ nextCheckTick`, depois `nextCheckTick = agora + 10`);
    o seletor só chama `canUse` a cada 2 ticks (paridade de `tickCount + id`, `Mob.java:686-700`), então contador
    local ou `tickCount % 10` falhariam. Alvo vivo, `gameTime ≥ nextChargeTick`, no chão, distância² entre 4² e 12²,
    `getSensing().hasLineOfSight(target)`.
  - `start()`: **captura o alvo** num campo do goal (o `targetSelector` roda à parte e o `MeleeAttackGoal.stop` zera o
    alvo), `navigation.stop()`, estado `WINDUP`, som de aviso. Se o alvo é `ServerPlayer`:
    `HintService.show(..., FIRST_SENTINEL_CHARGE, teclas)` + `JournalService.unlockEntry(..., BESTIARY_STONE_SENTINEL)`.
  - `tick()`: se o alvo capturado sumiu/morreu/está em criativo ou espectador durante `WINDUP`/`CHARGE` → `RECOVER`.
    - `WINDUP`: gira `yRot`, `yBodyRot` e `yHeadRot` para o alvo (o `LookControl` só gira a cabeça até 75° e o
      `BodyRotationControl` copia `yRot` ao andar; sem isso o recuo e a investida saem "de lado"); nos 5 primeiros
      ticks, empurrão leve para trás (recuo); `ELECTRIC_SPARK` nos olhos a cada 5 ticks (2 partículas). No fim, trava
      a direção horizontal para o alvo → `CHARGE` + som de arranque.
    - `CHARGE`: mantém `yRot/yBodyRot/yHeadRot` na direção travada; `setDeltaMovement(dirX·v, y atual, dirZ·v)`.
      Acerto = `target.getBoundingBox().intersects(minX−0,2, …, maxZ+0,2)` (sobrecarga de `doubles`, `AABB:241`, sem
      `inflate` alocando; **só o alvo**, nada de varrer entidades). **Contato encerra a investida sempre:** chama
      `target.hurtServer(level, damageSources().mobAttack(this), CHARGE_DAMAGE)` **uma vez** e sai do tick. Se causou
      dano: `target.knockback(K, getX() − target.getX(), getZ() − target.getZ())` (o vanilla empurra para longe do vetor,
      `LivingEntity:1602`) + `hurtMarked` → `RECOVER`. Se o parry anulou, o `ParryService` já pôs `STUNNED`: mantém.
      Escudo, i-frames ou totem também devolvem `false` → `RECOVER`. Parede: `horizontalCollision` → `DAZED` + som +
      partículas de pedra, **ignorado no 1º tick de `CHARGE`** (o valor ainda vem do movimento do recuo). Passou do
      tempo → `RECOVER`.
    - `RECOVER` / `DAZED` / `STUNNED`: parado (`navigation.stop()`, zera X/Z), conta o tempo. `DAZED/STUNNED`:
      `CRIT` sobre a cabeça a cada 10 ticks (3 partículas). Fim → `IDLE`.
  - `canContinueToUse()`: estado ≠ `IDLE` e vivo. `stop()`: estado `IDLE`, solta o alvo capturado e
    `nextChargeTick = agora + RECHARGE` (**nunca** zero: senão investiria de novo logo em seguida).
  - `isInterruptable() = false`: nada interrompe a investida/atordoamento no meio (é o que dá o ritmo justo).
    O `GoalSelector` ainda chama `stop()` quando `canContinueToUse` fica falso (`GoalSelector:70-73`).
  - Campos do goal e do Vigia usados pelo goal **sem inicializador explícito** (`registerGoals` roda dentro do
    construtor de `Mob`, `Mob:150-152`, antes dos inicializadores da subclasse).
- **`ParryService.onMeleeParry`**: `if (attacker instanceof StoneSentinel sentinel) sentinel.onParried(player);`
  (1 `instanceof` num evento raro). Parry no soco comum: efeito atual (empurrão + lentidão).

### Dicas e Diário
- `HintService.FIRST_SENTINEL_CHARGE` (`fronteira:first_sentinel_charge`), mostrada com os keybinds (mesmo
  padrão de `COMBAT_BASICS`).
- Anotação `fronteira:bestiary/stone_sentinel` (`JournalService.unlockEntry`): o padrão de ataque, como reagir e o drop.

### Cliente (`src/client`)
- **`StoneSentinelRenderState extends LivingEntityRenderState`**: `byte state`, `float stateAge`, `boolean eyesGlowing`,
  `float attackTime` (= `getAttackAnim(partialTick)`; esse campo só existe no `ArmedEntityRenderState`, então é nosso;
  o `MeleeAttackGoal` só chama `swing`, e sem isso o soco não tem balanço de braço).
- **`StoneSentinelModel extends EntityModel<StoneSentinelRenderState>`**: partes `body`, `head`, `left_arm`,
  `right_arm`, `left_leg`, `right_leg` (`MeshDefinition` + `CubeListBuilder` + `PartPose`, textura 64×64).
  `setupAnim`: `super` (reset), pernas/braços pelo `walkAnimationPos/Speed`, braço do soco pelo `attackTime`,
  cabeça pelo `yRot/xRot`; poses por estado
  (aviso: tronco para trás e braços recolhidos; investida: tronco para frente; tonto/atordoado: cabeça baixa e
  balançando). Transição suave com `stateAge` (sem alocação: só floats nos `ModelPart`).
- **`StoneSentinelRenderer extends MobRenderer<StoneSentinel, StoneSentinelRenderState, StoneSentinelModel>`**
  (sombra 0,6): `createRenderState`, `extractRenderState` (copia estado, `stateAge = tickCount − clientStateStartAge
  + partialTick`, `eyesGlowing = WINDUP|CHARGE`), `getTextureLocation`. Camada dos olhos:
  `LivingEntityEmissiveLayer<>(this, s -> EYES_TEX, (s, age) -> s.eyesGlowing ? 1F : 0F, eyesModel,
  RenderTypes::eyes, true)`, igual ao `CreakingRenderer` (pula o desenho quando alfa ≈ 0).
- **`ModEntityRenderers`** (novo): `ModelLayerRegistry.registerModelLayer` para `MAIN`
  (`StoneSentinelModel::createBodyLayer`) e `EYES` (`StoneSentinelModel::createEyesLayer`: mesma hierarquia de partes,
  mas só a cabeça tem cubos; padrão do `CreakingModel:96-99`) e `EntityRenderers.register` (vanilla; o `EntityRendererRegistry` da Fabric está obsoleto no 26.1).
  Chamado no `FronteiraClient`.

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Aviso de 1 s (olhos, recuo, faíscas, som) antes do único golpe forte; dica com teclas + anotação de bestiário na 1ª investida; tontura visível ao errar; tooltip do fragmento aponta o Vigia | `SentinelChargeGoal` (WINDUP), `HintService.FIRST_SENTINEL_CHARGE`, `bestiary/stone_sentinel`, camada emissiva |
| Servidor autoridade | IA, dano, estados, parry, loot, dica e Diário no servidor; cliente só lê 1 byte sincronizado | `DATA_STATE`, `ParryService` (servidor), loot table vanilla; nenhum payload novo |
| Preparado para classes | Nada fixo no jogador: a defesa é o dash/parry existentes (atributos de janela/custo/cooldown). Números do Vigia = atributos vanilla de mob + `SentinelTuning` | `StoneSentinel.createAttributes`, `SentinelTuning` |
| Performance | `canUse` só a cada 10 ticks; acerto da investida checa 1 caixa (alvo) por ≤15 ticks; sync só na troca de estado; partículas: 2 a cada 5 ticks no aviso, 3 a cada 10 no atordoamento; render sem `new` por frame | `SentinelChargeGoal`, `setState` com igualdade, `extractRenderState` só copia campos |
| Data-driven/i18n | Loot table JSON; nome, ovo, dica e anotação via lang `pt_br` + `en_us` | `loot_table/entities/stone_sentinel.json`, `lang/*.json` |

## Verificação de premissas
Conferido nas fontes 26.1.2 (`.mc-sources/minecraft`) e com `javap` nos jars da Fabric API 0.155.3:
- `EntityType.Builder.of(EntityFactory, MobCategory)`, `sized`, `eyeHeight`, `clientTrackingRange`, `notInPeaceful`,
  `build(ResourceKey<EntityType<?>>)`; loot padrão `entities/<nome>` derivado da chave (`EntityType.java` ~1562).
- `FabricDefaultAttributeRegistry.register(EntityType, AttributeSupplier.Builder)`
  (`net.fabricmc.fabric.api.object.builder.v1.entity`). `Monster.createMonsterAttributes()`; `Attributes.*` são `Holder<Attribute>`.
- `Monster(EntityType, Level)`, `registerGoals`, `GoalSelector.addGoal(int, Goal)`; `Goal` com `canUse/canContinueToUse/
  isInterruptable/start/stop/tick/requiresUpdateEveryTick/setFlags`; construtores de `MeleeAttackGoal`,
  `NearestAttackableTargetGoal(Mob, Class, boolean)`, `WaterAvoidingRandomStrollGoal`, `LookAtPlayerGoal`,
  `RandomLookAroundGoal`, `FloatGoal`, `HurtByTargetGoal`.
- `hurtServer(ServerLevel, DamageSource, float)`, `doHurtTarget(ServerLevel, Entity)`; `defineSynchedData(SynchedEntityData.Builder)`,
  `EntityDataSerializers.BYTE`, `onSyncedDataUpdated(EntityDataAccessor)`.
- `ServerLevel.sendParticles(T, x, y, z, count, dx, dy, dz, speed)`; `Entity.playSound(SoundEvent, float, float)`;
  sons citados existem como `SoundEvent` em `SoundEvents`.
- Cliente: `MobRenderer(Context, M, float)`; `createRenderState/extractRenderState/getTextureLocation`;
  `EntityModel(ModelPart)` + `setupAnim(S)`; `LayerDefinition.create(mesh, w, h)`; `ModelLayerLocation(Identifier, String)`;
  `LivingEntityEmissiveLayer(parent, texFn, alphaFn, model, RenderTypes::eyes, boolean)` (padrão `CreakingRenderer`).
- Fabric cliente: `EntityRendererRegistry.register` e **`ModelLayerRegistry`** (o antigo `EntityModelLayerRegistry`
  não existe mais), pacote `net.fabricmc.fabric.api.client.rendering.v1`.
- Ovo: `SpawnEggItem(Item.Properties)` + `Item.Properties.spawnEgg(EntityType)`; **sem tinta**: cada ovo tem textura própria.
- Loot: `minecraft:entity`, `set_count`, `enchanted_count_increase` (looting), condição `killed_by_player`.
- **Não confirmado (risco baixo):** `random_sequence` opcional na loot table (vamos incluí-lo para não depender disso).

## Arquivos (criar/alterar)
### comum (`src/main`)
- criar `registry/ModEntities.java`, `entity/StoneSentinel.java`, `entity/SentinelState.java`,
  `entity/SentinelTuning.java`, `entity/ai/SentinelChargeGoal.java`
- alterar `Fronteira.java` (`ModEntities.init()` antes de `ModItems`), `registry/ModItems.java` (ovo + aba),
  `combat/ParryService.java` (`onParried`), `hint/HintService.java` (nova dica + id do bestiário)
### cliente (`src/client`)
- criar `client/entity/StoneSentinelModel.java`, `StoneSentinelRenderState.java`, `StoneSentinelRenderer.java`,
  `ModEntityRenderers.java`; alterar `FronteiraClient.java`
### recursos (`assets/`, `data/`)
- `textures/entity/stone_sentinel/stone_sentinel.png` e `stone_sentinel_eyes.png` (64×64),
  `textures/item/stone_sentinel_spawn_egg.png` (16×16), via `tools/textures/stone_sentinel_0006.py --preview`
  (UVs do script iguais aos `texOffs` do modelo, documentados nos dois)
- `items/stone_sentinel_spawn_egg.json`, `models/item/stone_sentinel_spawn_egg.json`
- `data/fronteira/loot_table/entities/stone_sentinel.json`
- `lang/pt_br.json` e `en_us.json`: `entity.fronteira.stone_sentinel`, `item.fronteira.stone_sentinel_spawn_egg`,
  `hint.fronteira.first_sentinel_charge`, `journal.entry.fronteira.bestiary.stone_sentinel.title/.body`

## Ordem de execução
registro (`ModEntities`, tuning, estado) → entidade + goal (servidor) → hook no `ParryService` + dica/Diário →
ovo + loot → cliente (render state, modelo, renderer, camada, registro) → texturas (script) + lang → build → teste no jogo.

## Como testar no jogo
`runClient` em mundo **novo**, sobrevivência, dificuldade Normal (`/fronteira hints reset` se já viu as dicas).
1. Criativo → aba de ovos: o **Ovo de Vigia de Pedra** aparece com textura própria; nome traduzido.
2. Volte ao sobrevivência, `/summon fronteira:stone_sentinel ~ ~ ~10`. Ele anda devagar, olhos apagados, passos de pedra.
3. Afaste-se ~8 blocos: ele **para, os olhos acendem, recua, faíscas + som** por ~1 s → investe reto. Na 1ª vez:
   dica no chat com as teclas e "Diário atualizado"; o Diário mostra **Vigia de Pedra**.
4. Fique parado: leva dano forte e é empurrado; o Vigia fica ~1 s parado.
5. **Esquive para o lado** (V) no fim do aviso: ele passa reto. Coloque uma parede atrás de você: ele bate e fica **tonto**.
6. **Apare** (R) no impacto: sem dano, som de parry, o Vigia fica **atordoado ~2 s** (olhos apagados, cabeça baixa,
   partículas) e não ataca. Com a Lâmina Fendida na mão, ela carrega.
7. Chegue perto: soco comum fraco com o balanço do braço; aparar o soco = empurrão + lentidão (comportamento antigo).
8. Mate-o: cai **1 Fragmento de Núcleo** (+ XP). Com Pilhagem III, às vezes 2.
9. `/difficulty peaceful`: ele some. Saia e entre no mundo durante um aviso: ele volta em `IDLE`, sem travar.
10. `runServer` sobe sem crash (para na EULA = ok).

## Riscos / rollback
- **Movimento direto na investida** pode parar em quina/degrau → vira "tonto". Aceito; ajustar `STEP_HEIGHT` se irritar.
- **Acerto por caixa** em mob rápido pode "atravessar" o alvo entre ticks (0,8 bloco/tick < largura somada ~1,5): ok.
- **Modelo e textura** feitos por código podem ficar feios: 1ª versão; refino no Blockbench/editor depois.
- **Persistência:** Vigia de ovo/`/summon` some com o jogador longe (despawn de monstro). Na 0007, decidir
  `setPersistenceRequired` para os do Observatório.
- A investida só acerta o **próprio alvo**: outro jogador no caminho não leva dano (aceito; multiplayer é raro no MVP).
- Pode aparecer no log um aviso inofensivo de "sem data fixer" para a entidade nova.
- **Números** são palpites (calibrar no teste). Rollback: a feature é isolada na branch; remover o registro tira tudo.
