# Critique — [0005] Itens do MVP

- Data: 2026-11-19 · Confiança: **alta** (premissas checadas nas fontes 26.1.2 por um subagente e reconferidas)
- Veredito: **GO com ajustes** → ajustes **já aplicados** no `plan.md`/`tasks.md` ⇒ **GO**

## Premissas de API
| # | Premissa | Resultado | Evidência |
|---|---|---|---|
| 1 | Componente `Unit` próprio, persistente + sincronizado, troca o modelo via `has_component` | Confirmada | `DataComponents.java:118`, `AbstractContainerMenu.broadcastChanges` compara componentes, `HasComponent.java` |
| 2 | Bônus em `getAttackDamageBonus`; `hurtEnemy` só no servidor e só se houve dano | Confirmada | `Player.java:965,980-988,1087`; escudo ⇒ `hurtServer` falso (`LivingEntity.java:1252`) |
| 3 | `Item.Properties.sword(...)` num `Item` comum = espada completa | **Falsa** | Golpe em área exige `is(ItemTags.SWORDS)` (`Player.java:1040`); encantamentos de espada/durabilidade usam `#swords` |
| 4 | Modificador de atributo na mão secundária aplicado/removido pelo vanilla + linha no tooltip | Confirmada | `LivingEntity.collectEquipmentChanges:2868-2900`, `ItemStack.java:944-956` |
| 5 | Receita `crafting_shaped` com `key` em string; advancement de receita | Confirmada; **categoria errada** | `recipe/iron_sword.json`; `CraftingBookCategory` = `building|redstone|equipment|misc` |
| 6 | Modelo `minecraft:condition` (`on_true`/`on_false`); pai `item/handheld` | Confirmada | `ConditionalItemModel.java:51-52` |
| 7 | `parryFeedback` cobre corpo a corpo e projétil; mão não muda entre parry e carga | Confirmada | `ParryService` (síncrono dentro de `ALLOW_DAMAGE`) |
| 8 | Som só para o jogador com `ClientboundSoundPacket(SoundEvent...)` | **Falsa como escrita** | Construtor pede `Holder<SoundEvent>` + seed (`ClientboundSoundPacket.java:25-34`) |

## Ajustes aplicados
1. Lâmina na tag `minecraft:swords` (`data/minecraft/tags/item/swords.json`, `replace: false`).
2. Receitas com `category: equipment`.
3. Som da carga: `BuiltInRegistries.SOUND_EVENT.wrapAsHolder(...)` + seed.
4. Componente com `.ignoreSwapAnimation()` (sem o "abaixa e sobe" da espada ao carregar/gastar).
5. Risco registrado: com Varredura, o golpe em área herda parte do +5 (carga gasta uma vez só). Aceito.

## Dimensões
- **Experiência:** todo item tem tooltip com uso e origem; receita aparece no livro ao pegar o material; textura
  acesa + "Carregada" + dica na 1ª carga; bônus do amuleto escrito pelo próprio jogo. OK.
  Observação: itens só obtidos no criativo até 0006–0008 (fora de escopo, declarado).
- **Servidor autoridade:** carga escrita só no servidor (parry e `hurtEnemy`); sem pacote novo. OK.
- **Classes:** amuleto via `AttributeModifier`. O +5 é da arma (como dano de espada), em `CombatTuning`. OK.
- **Performance:** nada por tick; custo O(1) só no parry e no golpe da lâmina. OK.
- **Dados/i18n:** receitas, tags, modelos, advancements em JSON; texto via lang. OK.
- **Escopo / tasks↔plano:** coerentes após os ajustes. Mob segurando lâmina carregada gastaria a carga (`Mob.doHurtTarget`): inofensivo.

## Resíduo (baixo risco)
- Sincronização de IDs de rede do `DATA_COMPONENT_TYPE` pela Fabric não verificada: seguro com o mesmo conjunto de mods
  no cliente e no servidor (o `runServer` + cliente da DoD cobre).
