# Plano — [0004] Dash e parry

## Design técnico

### Rede (padrão "intenção" da arquitetura)
- `network/UseAbilityPayload(Identifier ability)` — record `CustomPacketPayload`, `Identifier.STREAM_CODEC`.
  Registrado em `PayloadTypeRegistry.serverboundPlay()`. Receptor em `ServerPlayNetworking.registerGlobalReceiver`
  (roda na thread do servidor): `ModAbilities.REGISTRY.getValue(id)`; `null` ⇒ ignora; senão `AbilityService.tryUse`.
- Um payload genérico (não um por habilidade): vocações futuras só concedem ids.

### `AbilityService.tryUse` → `AbilityResult`
Enum `USED | COOLDOWN | UNAVAILABLE | NO_STAMINA | UNKNOWN` (sem alocação). Mesma ordem de validação da 0002.
O receptor reage ao resultado: `NO_STAMINA` ⇒ action bar `ability.fronteira.no_stamina` + dica `out_of_stamina`.
Habilidade usada ⇒ dica de primeiro uso (`first_dash`; a do parry só no sucesso real).

### Dash (`ability/DashAbility`)
- `canUse`: vivo, não espectador, `onGround()`, não `isPassenger()`, não `isFallFlying()`, não `isInWater()`/`isSwimming()`,
  não `isSleeping()`.
- Direção: `player.getLastClientMoveIntent()` (vanilla: lê o `Input` de WASD, gira pelo `yRot` do servidor e
  normaliza; `Vec3.ZERO` sem input). Sem input ⇒ para trás do olhar (XZ).
- Velocidade horizontal `v = dash_distance * CombatTuning.DASH_DISTANCE_TO_SPEED` (≈ 1 − atrito do chão 0,546,
  calibrado no teste), **sem impulso vertical** (`DASH_LIFT = 0`: no ar o atrito é 0,91 e a distância
  deixaria de bater com o atributo). `setDeltaMovement` + `hurtMarked = true`
  (o `ServerEntity` envia `ClientboundSetEntityMotionPacket` para o próprio jogador: mesmo caminho do knockback).
- Feedback: `level.playSound(null, ..., BREEZE_JUMP, PLAYERS)` + `sendParticles(POOF, 6)` nos pés.
- `staminaCost` = `CombatTuning.DASH_COST` (20); `cooldownTicks` = `DASH_COOLDOWN_TICKS` (12).

### Parry (`ability/ParryAbility` + `combat/ParryService`)
- `execute`: grava `ModAttachments.PARRY_UNTIL` (Integer, só servidor, não salvo) = `tick + parry_window`;
  `swing(MAIN_HAND, true)`; som `PLAYER_ATTACK_SWEEP` baixo. Custo 15, cooldown 20 ticks.
- `canUse`: vivo, não espectador, não dormindo.
- `ParryService` ouve `ServerLivingEntityEvents.ALLOW_DAMAGE`:
  1. `entity instanceof ServerPlayer` ⇒ senão `true` (caminho comum, custo de um instanceof).
  2. `PARRY_UNTIL` presente e `now < until`; senão `true`.
  3. Golpe aparável: `source.is(ModTags.PARRYABLE)` (tag data-driven `data/fronteira/tags/damage_type/parryable.json`
     com `mob_attack`, `mob_attack_no_aggro`, `player_attack`, `mace_smash`) **e** `source.getEntity() instanceof LivingEntity attacker`.
     A tag evita aparar explosão de creeper e thorns (ambos têm causa = fonte direta).
  4. Atacante à frente: produto escalar (olhar XZ · direção ao atacante XZ) ≥ `CombatTuning.PARRY_MIN_DOT` (0 = 180°).
  5. Sucesso ⇒ retorna `false` (dano anulado);
     `attacker.knockback(PARRY_KNOCKBACK, player.getX() - attacker.getX(), player.getZ() - attacker.getZ())`
     (o vanilla subtrai o vetor, então isso empurra para longe do jogador) + `attacker.hurtMarked = true`
     (sem isso um atacante jogador não recebe o empurrão); `addEffect(new MobEffectInstance(SLOWNESS, PARRY_STUN_TICKS=30, 1))`;
     som `SHIELD_BLOCK` pitch 1,4 + `sendParticles(ELECTRIC_SPARK, 8)`; dica `first_parry`.
     A janela continua aberta (vários atacantes no mesmo instante).
- Onde o evento dispara (javap do mixin): depois de criativo/invulnerável/Pacífico e **antes** do escudo e do
  `invulnerableTime`. Logo, em criativo o parry nunca dispara (testar em sobrevivência) e um 2º golpe dentro
  da invulnerabilidade vanilla também é "aparado" (aceitável).
- Feedback de negação: `NO_STAMINA` tem action bar; `COOLDOWN`/`UNAVAILABLE` ficam silenciosos (cooldowns curtos;
  dash no ar simplesmente não sai). Revisar após o teste.

### Dicas (`hint/HintService`)
- `PlayerData` ganha `List<Identifier> hints` (codec opcional, padrão vazio; `MAX_HINTS = 64`) e `withHint`.
- `HintService.show(player, id, args...)`: se ainda não viu ⇒ marca no `PlayerData` e manda no chat
  `Component.translatable("hint.fronteira.<path>", args)` em cinza com prefixo "Dica:". Uma vez por jogador.
- `combat_basics`: `ServerLivingEntityEvents.AFTER_DAMAGE`, vítima `ServerPlayer`, `source.getEntity() instanceof Enemy`,
  `!blocked` ⇒ dica com `Component.keybind("key.fronteira.dash")`/`("key.fronteira.parry")` (o cliente
  resolve a tecla real) + `JournalService.unlockEntry(fronteira:combat/basics)`.
- `/fronteira hints reset` limpa a lista (teste).

### Atributos
`fronteira:dash_distance` (4.0, 0–16; teto baixo contra atravessar penhasco/parede) e `fronteira:parry_window` (8.0 ticks, 0–40), adicionados ao jogador no
mesmo `FabricDefaultAttributeRegistry.MODIFY` da 0002. Não sincronizados (só o servidor lê).

### Cliente (`client/input/AbilityKeys`)
- `KeyMapping.Category.register(Fronteira.id("main"))` → rótulo `key.category.fronteira.main`.
- `KeyMappingHelper.registerKeyMapping(new KeyMapping("key.fronteira.dash", InputConstants.KEY_V, CATEGORY))` e parry (`InputConstants.KEY_R`).
  Nenhuma tecla vanilla usa V ou R (Ctrl esq. é correr) (`Options.java`).
- `ClientTickEvents.END_CLIENT_TICK`: `while (key.consumeClick())` ⇒ se `player != null` e
  `ClientPlayNetworking.canSend(UseAbilityPayload.TYPE)` ⇒ `send(new UseAbilityPayload(id))`. Payloads com id
  constante podem ser instâncias estáticas (zero alocação por tecla).

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Dica no 1º golpe com tecla real; dicas de 1º uso; anotação no Diário; som/partícula; action bar sem estamina | `HintService`, `Component.keybind`, `JournalService.unlockEntry` |
| Servidor autoridade | Payload só com id; validação em `AbilityService`; direção via `Input` do vanilla; parry no evento de dano do servidor | `UseAbilityPayload`, `AbilityResult`, `ParryService` |
| Preparado para classes | Atributos `dash_distance`/`parry_window`; custo/cooldown por método que recebe o jogador; payload genérico por id | `ModAttributes`, `CombatTuning`, `Ability` |
| Performance | Sem tick novo no servidor; ALLOW_DAMAGE sai no `instanceof`; payload estático no cliente; sync só ao marcar dica | `ParryService`, `AbilityKeys`, `PlayerData.withHint` |
| Data-driven/i18n | Teclas, categoria, atributos, dicas, action bar, anotação via lang | `pt_br.json`, `en_us.json` |

## Verificação de premissas
- ✅ `KeyMapping(String, int, KeyMapping.Category)` e `record KeyMapping.Category(Identifier)` com
  `static register(Identifier)`; rótulo via `id.toLanguageKey("key.category")` — `.mc-sources/.../client/KeyMapping.java:87,198-225`.
- ✅ `KeyMappingHelper.registerKeyMapping(KeyMapping)` — javap `fabric-key-mapping-api-v1 2.0.4`.
- ✅ `PayloadTypeRegistry.serverboundPlay()`; `ServerPlayNetworking.registerGlobalReceiver(Type, PlayPayloadHandler)`
  com `Context.player()`; `ClientPlayNetworking.send/canSend(Type)` — javap `fabric-networking-api-v1 6.3.2`.
- ✅ `ServerLivingEntityEvents.ALLOW_DAMAGE (LivingEntity, DamageSource, float) → boolean` e
  `AFTER_DAMAGE (entity, source, baseTaken, taken, blocked)`, injetados em `LivingEntity.hurtServer` — javap `fabric-entity-events-v1 5.0.2`.
- ✅ `ClientTickEvents.END_CLIENT_TICK` — javap `fabric-lifecycle-events-v1`.
- ✅ `ServerPlayer.getLastClientInput()` → `record Input(forward, backward, left, right, jump, shift, sprint)` — `ServerPlayer.java:2174`, `Input.java`.
- ✅ `hurtMarked` ⇒ `ClientboundSetEntityMotionPacket` para rastreadores **e o próprio** — `ServerEntity.java:216-218`.
- ✅ `Component.keybind(String)` — `Component.java:170`.
- ✅ `SoundEvents.BREEZE_JUMP`, `PLAYER_ATTACK_SWEEP` (SoundEvent), `SHIELD_BLOCK` (Holder) — `SoundEvents.java`.
- ✅ `ParticleTypes.POOF`, `ELECTRIC_SPARK`; `ServerLevel.sendParticles`; `LivingEntity.knockback(double,double,double)`,
  `swing(hand, boolean)`; `MobEffects.SLOWNESS`; `DamageTypeTags.BYPASSES_SHIELD`; `world/entity/monster/Enemy`.
- ✅ `InputConstants.KEY_V` (86) e `KEY_R` (82); `ServerPlayer.getLastClientMoveIntent()` (`ServerPlayer.java:2182`);
  `DamageTypes.MOB_ATTACK/MOB_ATTACK_NO_AGGRO/PLAYER_ATTACK/MACE_SMASH`; `Registry.getValue(Identifier)`; `Identifier.STREAM_CODEC`.
- ✅ Receptor da Fabric roda via `MinecraftServer.execute` (thread principal), na mesma fila do pacote de input:
  o `Input` já está atualizado quando o pedido de dash chega.
- ✅ Cliente aplica o impulso no próprio jogador (`ClientPacketListener` → `lerpMotion`); a checagem de velocidade
  do servidor desconta o `deltaMovement`, então o dash não é rejeitado.

## Arquivos (criar/alterar)
### comum (`src/main`)
- criar `ability/AbilityResult.java`, `ability/DashAbility.java`, `ability/ParryAbility.java`
- alterar `ability/AbilityService.java` (retorna `AbilityResult`), `ability/ModAbilities.java` (dash/parry, remove `none`)
- criar `combat/CombatTuning.java`, `combat/ParryService.java`
- criar `hint/HintService.java`, `registry/ModTags.java` (`PARRYABLE`)
- criar `network/UseAbilityPayload.java`, `network/ModNetworking.java` (registro + receptor)
- alterar `player/PlayerData.java` (`hints`), `player/ModAttachments.java` (`PARRY_UNTIL`)
- alterar `registry/ModAttributes.java`, `command/FronteiraCommands.java` (`hints reset`), `Fronteira.java`
### cliente (`src/client`)
- criar `client/input/AbilityKeys.java`; alterar `FronteiraClient.java`
### recursos
- `lang/pt_br.json`, `lang/en_us.json`
- `data/fronteira/tags/damage_type/parryable.json`

## Ordem de execução
CombatTuning + atributos → PlayerData.hints + PARRY_UNTIL → AbilityResult/AbilityService → Dash/Parry + ModAbilities
→ ParryService → HintService → payload + receptor → comando → teclas no cliente → lang → build → teste.

## Como testar no jogo
1. `runClient`, mundo novo (sobrevivência). Opções > Controles: categoria "Fronteira" com Esquivar/Aparar.
2. Dash parado (recua), com W/A/S/D (direções certas), pulando (não sai), na água (não sai).
3. Gastar toda a estamina com dashes: action bar + dica de falta de estamina (só na 1ª vez).
4. Noite, deixar um zumbi bater: dica com as teclas reais + "Diário atualizado"; abrir o Diário e ler "Esquiva e aparar".
5. Parry na hora do golpe do zumbi: sem dano, faíscas, zumbi empurrado e lento; dica só na 1ª vez.
   Parry cedo demais: leva o golpe. Zumbi pelas costas: leva o golpe.
6. Criativo: dash sem gastar estamina. `/fronteira hints reset` e repetir para rever as dicas.
7. `runServer` sobe sem crash (código de cliente isolado).

## Ajustes após o teste (ver spec)
- Atributos novos `dash_cost` (30, 5–1024), `dash_cooldown` (12 ticks, 10–200), `parry_cooldown` (20 ticks, 10–200);
  `dash_distance` agora 3 (0–5). `CombatTuning` mantém só `PARRY_COST` e as constantes de física/efeito.
- `AbilityService.resetCooldown(player, id)`; `ParryService.onParry` zera o cooldown do parry.
- Atenção: o Minecraft **salva o valor base** de cada atributo já usado pelo jogador. Mudar o padrão depois não afeta
  jogadores existentes (teste em mundo novo). Por isso evolução/classes devem usar `AttributeModifier`, nunca mudar a base.

### Parry de projéteis (pedido no teste)
- Tag ganha `arrow`, `trident`, `mob_projectile`. Checagem "à frente" usa `source.getDirectEntity()` (o projétil).
- Sem mixin: no `ALLOW_DAMAGE` anula o dano e enfileira o projétil. O vanilla, ao falhar o dano, já faz a flecha
  quicar (`AbstractArrow.onHitEntity` → `deflect(REVERSE)` + `scale(0.2)`) e chama `setOwner(owner antigo)`.
  Por isso o redirecionamento roda depois, em `END_SERVER_TICK`: se o projétil ainda existe, `setOwner(jogador)` +
  `shoot(...)` mirando no atirador (mesma compensação de queda do esqueleto: `dy + distância × 0,2`), mantendo a
  velocidade original. Sem atirador vivo/no mesmo mundo: volta na direção oposta à que veio.
- Performance: `END_SERVER_TICK` só testa uma lista vazia (O(1)); alocação só no parry de projétil.
- Tridente: o vanilla marca `dealtDamage` ao bater, então ele volta mas não fere. Aceito (bloqueio).

## Riscos / rollback
- Calibrar `DASH_DISTANCE_TO_SPEED`/`DASH_LIFT` no jogo (constantes em `CombatTuning`).
- `onGround()` no servidor vem do pacote de movimento do cliente (vanilla). Abusar disso só dá dash no ar,
  ainda limitado por cooldown e estamina.
- Rollback: reverter a branch; `hints` é campo opcional no codec (mundos antigos carregam sem ele).
