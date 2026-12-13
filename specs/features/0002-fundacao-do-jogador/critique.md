# Crítica — [0002] Fundação do jogador

- Confiança: **alta** (premissas checadas por javap nos jars do Fabric API 0.155.3 e nas fontes 26.1.2)
- Veredito: **GO com ajustes**

Nenhuma invariante quebrada por design. Os ajustes abaixo são de API (1–2 não compilam como escritos) e de correção/performance de pequeno porte.

## Premissas confirmadas
- `AttachmentTarget.removeAttached(type)` existe e é `setAttached(type, null)` (javap `AttachmentTarget`). A remoção **é sincronizada**: `AttachmentTargetsMixin.setAttached` cria `AttachmentChange(target, type, null)` e chama `fabric_syncChange`.
- Sync só na mudança: `setAttached` faz `Objects.equals(old, new)` e só então `markChanged` + sync (bytecode offset 95–150). Valor igual não gera pacote.
- `targetOnly()` existe em `AttachmentSyncPredicate`. `Builder.persistent(Codec)`, `copyOnDeath()`, `syncWith(StreamCodec<? super RegistryFriendlyByteBuf,A>, pred)` existem; `ByteBufCodecs.FLOAT` serve.
- Morte: `AttachmentTargetImpl.transfer(old, new, isDeath)` copia só `copyOnDeath` quando é morte; saída do End copia tudo. Troca de dimensão mantém o mesmo `ServerPlayer`; no cliente, `ClientPacketListenerMixin.copyAttachmentsOnClientRespawn` transfere os attachments para o novo `LocalPlayer`. Comportamento do plano está correto.
- `StatusBarHeightProvider`: `int getStatusBarHeight(Player)`. `CommandRegistrationCallback.register(CommandDispatcher<CommandSourceStack>, CommandBuildContext, Commands.CommandSelection)`. `Identifier.CODEC` existe (`Identifier.java:18`). `FabricRegistryBuilder.create(ResourceKey)` ok. `DefaultAttributes.java:150` tem `EntityType.PLAYER`, então `MODIFY` se aplica.

## Achados
1. **`ModifyConsumer` tem 2 parâmetros** — javap: `accept(EntityType<? extends LivingEntity>, AttributeSupplier.Builder)`. O plano escreve `builder -> builder.add(...)` (não compila).
   Ajuste: `ctx.modify(EntityType.PLAYER, (type, builder) -> builder.add(MAX_STAMINA).add(STAMINA_REGEN))`.
2. **Permissão de comando mudou no 26.1** — `CommandSourceStack` não tem `hasPermission(int)` (só `permissions()`, linha 378). Padrão vanilla: `.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))` (`AttributeCommand.java:45`, `Commands.java:164,537`).
   Ajuste: usar exatamente isso no plano; remover o ⚠️.
3. **`stamina_regen_delay` decrementado nunca termina** — o plano não remove/limita o attachment: após chegar a 0 continua `setAttached` a cada 5 ticks para todo jogador que já gastou, e o atraso real fica entre 15 e 20 ticks (depende da fase de `tick % 5`).
   Ajuste: trocar por `regen_resume_tick` (long, transiente) = `server.getTickCount() + 20` gravado só em `trySpend`; no tick, `if (now >= resume)` regenera. Zero escrita por ciclo, atraso exato. Remover junto com `stamina` ao encher.
4. **Altura reservada da HUD precisa ser dinâmica e usada pelo elemento** — o registro congela em `CLIENT_STARTED` (`HudStatusBarHeightRegistryImpl`, "Height provider registry already frozen!"). Se o provider devolver altura fixa, as bolhas de ar flutuam acima de uma barra invisível.
   Ajuste: registrar em `onInitializeClient`; provider retorna 0 quando oculta (criativo/espectador/cheia há 40 ticks) e ~4–5 px quando visível; o elemento calcula o `y` com `HudStatusBarHeightRegistry.getHeight(ID)`, sem fixar a posição.
5. **Interpolação/visibilidade no cliente** — a "lerp por frame" depende do FPS se não usar delta; o valor pode chegar acima do máximo (login com máximo menor, até o clamp de 5 ticks) e a remoção do attachment faz o alvo pular para "cheio".
   Ajuste: lerp exponencial com `deltaTracker.getRealtimeDeltaTicks()`, alvo = `attached == null ? max : min(v, max)`, fração com clamp em [0,1], encaixe quando |diff| < 0,01. Contador de 40 ticks acumula `getRealtimeDeltaTicks()` (float primitivo), sem `System.currentTimeMillis`.
6. **Criativo/espectador no servidor não definido** — a HUD some, mas `trySpend` ainda gastaria. Isso afeta a 0004 (dash em criativo).
   Ajuste: em `trySpend`, criativo/espectador retorna `true` sem gastar (como a fome). O comando `set` continua funcionando para testes.
7. **Máximo sobe com estamina "cheia implícita"** — fica cheia na hora (ausência = máx); com valor explícito, ela regenera até o novo máximo. Os dois comportamentos são aceitáveis, mas estão inconsistentes e não documentados. Ajuste: documentar no plano como intencional.
8. **"Zero alocação" não é literal** — cada mudança aloca `Float` (sem cache), `AttachmentChange`, a coleção de `PlayerLookup.tracking` + lambda (`EntityMixin.fabric_syncChange`) e o pacote. Isso dá ~4/s por jogador regenerando, o que é desprezível.
   Ajuste: reescrever a invariante como "sem alocação própria por tick; alocação do Fabric só na mudança". Iterar `getPlayers()` a cada 5 ticks com `for` indexado está OK.
9. **Cooldowns transientes** — `ability_cooldowns` não persiste, então relogar zera o cooldown. Com mapa mutável no attachment, `setAttached` da mesma instância não marca mudança.
   Ajuste: aceitar e documentar (cooldowns curtos) ou persistir como `regen_resume_tick`, em ticks do servidor. Se um dia sincronizar para a HUD, usar valor imutável.
10. **Escrita do premissa de attachment** — o plano cita `builder.persistent()` sem argumento e `initializer()`. Correto: `persistent(Codec.FLOAT)`.
    **Não** colocar `initializer` em `stamina`: com `getAttachedOrCreate`, ele criaria e sincronizaria o valor para todos, quebrando "ausência = cheia". Usar `getAttachedOrElse`. Initializer só em `player_data`.
11. **Tasks↔plano** — as tasks não citam o registro de `ServerTickEvents.END_SERVER_TICK` nem o provider de altura dinâmico. O comando `spend` deve passar por `StaminaService.trySpend`, não por `set`.
    Ajuste: acrescentar nas tasks de `StaminaService`/`StaminaHud`/`FronteiraCommands`. Usar `FloatArgumentType.floatArg(0)` nos argumentos.

## Escopo / invariantes
- Servidor autoridade: ok (não há C2S, escrita só em serviços). Separação cliente: ok (HUD em `src/client`; common não toca `Minecraft`/`LocalPlayer`).
- Classes: máx/regen como atributos `setSyncable(true)` são sincronizados ao dono via `ServerEntity.java:274` (`getSyncableAttributes`), então a HUD lê o máximo no cliente.
- Constantes de gameplay ainda fixas no código (delay 20 ticks, regen a cada 5): aceitável na v0.1. Candidatas a atributo (`stamina_regen_delay`) quando houver vocações.
