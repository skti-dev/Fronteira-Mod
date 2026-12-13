# Critique — [0011] Polimento (fecha a v0.1)

- Veredito: **GO com ajustes** (ajustes já aplicados em spec/plan/tasks)
- Confiança: **alta** (premissas de API conferidas nas fontes do 26.1.2 por um subagente leitor com mandato de falsificar)

## Premissas de API
| Premissa | Resultado | Evidência |
|---|---|---|
| Gatilho próprio: `SimpleCriterionTrigger` + `SimpleInstance` com `ADVANCEMENT_CODEC.optionalFieldOf("player")`, registrado em `TRIGGER_TYPES` no init; `"trigger": "fronteira:journal_progress"` resolve | Confirmada | `SimpleCriterionTrigger:72-78`; `PlayerTrigger:23-27`; `CriteriaTriggers:55` (`byNameCodec`) |
| Ouvintes de advancement existem no `JOIN` | Confirmada | `ServerPlayer:368`; `PlayerAdvancements:126-127` |
| Prêmios dados no `JOIN` mostram toast | **Refutada** | 1º `flushDirty` vai com `isFirstPacket` (`PlayerAdvancements:267`); cliente pula toasts (`ClientAdvancements:55`). Chat de `goal`/`challenge` ainda sai (`PlayerAdvancements:178`). → spec/plano: recuperação silenciosa |
| `DisplayInfo` (`icon {"id"}`, `frame`, `hidden`, `show_toast`, `announce_to_chat` padrão `true`); fundo `fronteira:block/sealed_stone` → `textures/block/sealed_stone.png` | Confirmada | `DisplayInfo:16-23`; `ClientAsset:25-26` |
| `player_killed_entity` + `entity_properties`; `inventory_changed` | Confirmada | vanilla `end/kill_dragon.json`, `story/mine_stone.json` |
| Raiz com dois critérios vale como OU | **Arriscada** | sem `requirements` o padrão é E (`Advancement:50`) → `requirements` explícito |
| Vida máxima muda na hora; modificador transitório não é salvo; id repetido lança erro | Confirmada | `AttributeInstance:72-75, 139-145`; `pack()` só permanentes |
| Vida 260 alcança Astrolábios já gerados | **Refutada** | `base_value` salvo e reaplicado (`LivingEntity:724/773`) → `setBaseValue` ao carregar |
| `spawnAtLocation(ServerLevel, ItemStack)`; `getPlayerByUUID(UUID)` | Confirmada | `Entity:2128`; `EntityGetter:113` |
| `dropAllDeathLoot` dentro do `super.die` | Confirmada | `LivingEntity:1417-1445` |
| Corpo do `die` roda uma vez só | **Arriscada** | `super.die` sai cedo se `dead`, o override não → guarda explícita |
| Eventos de som: `type: event` multiplica volume/tom; legenda do nosso evento é usada; tom final limitado a 0,5–2,0 | Confirmada | `SoundManager:275, 291-316`; `SoundEngine:462` |
| Nome sem namespace no `sounds.json` resolve para `minecraft:` | Confirmada | `SoundEventRegistrationSerializer:50`; `Identifier:59-70` |
| `getSituationalMusic` devolve `@Nullable Music`; `gui`/`screen`/`player` públicos; `shouldPlayMusic` | Confirmada | `Minecraft:2676, 314/363/378`; `BossHealthOverlay:158` |
| `isPlayingMusic` compara pelo local do som (um `Music` estático serve) | Confirmada | `MusicManager:137-139` |
| Vanilla não para a nossa faixa depois da luta (precisa do stop no tick) | Confirmada | `MusicManager:42-43, 64-66` |
| Flag de música sincroniza | Confirmada | `ServerBossEvent:63-65`; `ClientboundBossEventPacket:18,72,127` |

## Dimensões
- **Experiência:** cada lutador ganha o Núcleo com mensagem; o Diário diz onde achar outro; a aba mostra o caminho e
  sinaliza segredos (o escondido só depois do primeiro passo); legendas em todo som; música marca a luta. Achado
  extra: `die()` fazia quem já estava no Ato 2 voltar para "O Núcleo do Astrolábio" ao vencer outro Astrolábio (bug
  existente, agravado pela dica de ir a outro Observatório) → corrigido com `JournalPath.reached`. OK.
- **Servidor autoridade:** nenhum pacote novo; tudo no servidor; cliente só escolhe a música pela flag vanilla. OK.
- **Classes:** nenhum número do jogador muda; escala do chefe por `AttributeModifier`. OK.
- **Performance:** participantes e escala só no `slowCheck` (20 ticks) e em eventos; gatilho só em eventos. Mixin
  cancelável aloca um `CallbackInfoReturnable` por tick do cliente (custo inerente do Mixin, desprezível): plano
  corrigido para não dizer "sem `new`". OK.
- **Dados/i18n:** advancements, condições do gatilho e sons em JSON; textos e legendas em lang; números em
  `AstrolabeTuning`. OK.
- **Escopo / tasks ↔ plano:** grande, mas cada bloco (A–F) é um commit independente. Tasks cobrem todos os ajustes.

## Ajustes aplicados
1. `readAdditionalSaveData` reescreve o `base_value` da vida (Astrolábios antigos ficavam com 200).
2. Raiz com `"requirements": [["journal", "progress"]]`.
3. Recuperação no login é silenciosa: spec, plano e roteiro de teste corrigidos; a raiz é silenciosa como no vanilla.
4. Objetivo no `die()` só avança se ainda não passou de `act1/astrolabe_defeated`.
5. Guarda contra `die()` repetido (sem Núcleos duplicados).
6. `parent` com id completo `fronteira:fronteira/...`.
7. `resetToSleep` remove o modificador antes de curar.
8. Nenhum tom final abaixo de 0,5; `music.astrolabe` com namespace explícito.
9. Núcleo de reserva no `/kill` ignora `doMobLoot` (item de progresso), registrado no plano.
10. Afirmação de performance do mixin corrigida.

## Riscos que ficam
- Música de outro mod com barra de chefe fora do End tocaria a nossa (aceitável).
- Números de balanceamento são chute calibrado; ajustáveis no teste.
- Participante que renasceu em outra dimensão não recebe o Núcleo (o Diário aponta outro Observatório).
