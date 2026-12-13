# Plano — [0014] Botas do Deslize

## Design técnico

### 1. Atributo e esquiva no ar
- `ModAttributes.AIR_DASHES` = `RangedAttribute("attribute.name.fronteira.air_dashes", 0, 0, 3)`, sem sync (só o
  servidor lê), adicionado ao jogador no `init` (mesma lista dos `dash_*`).
- `ModAttachments.AIR_DASHES_USED` (`AttachmentType<Integer>`, não persistente, como `TUTORIAL_UNTIL`).
- `DashAbility.canUse`: a condição comum (vivo, não espectador, não montado, não élitro, não água/nado, não dormindo)
  continua; troca `player.onGround()` por `player.onGround() || airDashesLeft(player) > 0`, onde
  `airDashesLeft = (int) getAttributeValue(AIR_DASHES) − getAttachedOrElse(AIR_DASHES_USED, 0)`.
- `DashAbility.execute`: se `!onGround()`, usa `CombatTuning.AIR_DASH_DISTANCE_TO_SPEED` (atrito no ar ≈ 0,91 →
  `v ≈ distância × 0,09`; começar em 0,12 e ajustar no teste) e grava `AIR_DASHES_USED + 1`. No chão, igual a hoje. A
  marca de esquiva da 0013 (`LAST_DASH`) continua gravada nos dois casos.
- Recarga: no laço por jogador do `StaminaService.tick` (já roda por tick), `if (player.onGround() &&
  player.hasAttached(AIR_DASHES_USED)) player.removeAttached(AIR_DASHES_USED)`. O(1); escreve só ao pousar depois de
  uma esquiva no ar.

### 2. Item e material
- `ModItems.SLIDE_BOOTS_MATERIAL = new ArmorMaterial(15, Map.of(ArmorType.BOOTS, 2), 9, SoundEvents.ARMOR_EQUIP_IRON,
  0F, 0F, ModTags.BUILDERS_REPAIR_MATERIALS, ResourceKey.create(EquipmentAssets.ROOT_ID, id("slide_boots")))`
  (mesmos números da bota de ferro, `ArmorMaterials.java:21-22`; reparo com Fragmento de Núcleo pela tag existente).
- `SLIDE_BOOTS = register("slide_boots", SlideBootsItem::new, new Item.Properties().humanoidArmor(MATERIAL,
  ArmorType.BOOTS).attributes(<armadura 2 + toughness 0 + air_dashes +1 + safe_fall_distance +3, slot FEET>)
  .fireResistant().rarity(Rarity.RARE))`. O `.attributes` depois do `humanoidArmor` substitui o componente
  (`Item.java:547-553`), então o builder repete a armadura com o id vanilla `armor.boots` (como o `createAttributes`).
- `SlideBootsItem extends LoreItem` (tooltip pelo lang, quebra de linha como os outros):
  `inventoryTick(stack, level, owner, slot)`: só `slot == EquipmentSlot.FEET` e `level.getGameTime() % 20 == 0`:
  dica `first_slide_boots` (uma vez) e objetivo `act2/tide_defeated` → `act2/slide_boots`.
- Aba Combate do criativo.

### 3. Diário, dica, receita, advancements
- `CanyonService.SLIDE_BOOTS_OBJECTIVE = act2/slide_boots`; `JournalPath.MAIN` ganha depois de `TIDE_DEFEATED`.
- `HintService.FIRST_SLIDE_BOOTS` + `onSlideBoots(player)` (keybind do dash). Só chat.
- `recipe/slide_boots.json` (shaped ` N ` / `FBF`, categoria `equipment`); `advancement/recipes/combat/slide_boots.json`
  (padrão de `recipes/tools/star_compass.json`, gatilho `inventory_changed` com `fronteira:tide_core`).
- `advancement/fronteira/act2/slide_boots.json` (pai `act2/sand_tide`, `journal_progress` → `act2/slide_boots`,
  `frame: goal`).
- Lang: item + tooltip, atributo `attribute.name.fronteira.air_dashes`, objetivo novo, textos revistos de
  `tide_defeated` e do tooltip do Núcleo, dica, advancement. `pt_br` + `en_us` por script `.py`.

### 4. Assets
- `tools/textures/slide_boots_0014.py`: ícone 16×16 (bota de bronze com sola de arenito e veio ciano) e
  `textures/entity/equipment/humanoid/slide_boots.png` (64×32, só a região das pernas/pés, UV padrão do humanoide).
- `equipment/slide_boots.json` (`layers.humanoid: [{texture: "fronteira:slide_boots"}]`, padrão do `iron.json`
  vanilla), `items/slide_boots.json`, `models/item/slide_boots.json`.

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência |
|---|---|---|
| Jogador guiado | Diário + tooltip do núcleo com a receita; receita liberada; tooltip das botas; dica ao calçar; Diário fecha a v0.2 | lang, `SlideBootsItem`, advancement de receita |
| Servidor autoridade | Validação no `AbilityService`/`DashAbility.canUse`; contagem em attachment do servidor; nenhum pacote | `DashAbility`, `ModAttachments` |
| Preparado para classes | `air_dashes` é atributo; queda pelo atributo vanilla; botas só com `AttributeModifier` | `ModAttributes`, `ModItems` |
| Performance | Recarga O(1) no laço que já existe; botas conferem 1× por segundo só no slot dos pés | `StaminaService`, `SlideBootsItem` |
| Data-driven/i18n | Receita, advancements, modelos e equipamento em JSON; textos em lang; números no `CombatTuning` | `data/`, `assets/` |

## Verificação de premissas
| API (26.1.2) | Onde foi confirmada |
|---|---|
| `Item.Properties.humanoidArmor(ArmorMaterial, ArmorType)` | `world/item/Item.java:547` |
| `record ArmorMaterial(durability, defense, enchantmentValue, equipSound, toughness, knockbackResistance, repairIngredient, assetId)` | `world/item/equipment/ArmorMaterial.java:15-24` |
| `EquipmentAssets.ROOT_ID` | `world/item/equipment/EquipmentAssets.java:11` |
| `Attributes.SAFE_FALL_DISTANCE` | `entity/ai/attributes/Attributes.java:73` |
| Armadura vestida recebe `inventoryTick` com o slot | `world/entity/EntityEquipment.java:48-53` |
| `equipment/<id>.json` + `textures/entity/equipment/humanoid/<id>.png` | jar do cliente 26.1.2: `assets/minecraft/equipment/iron.json`, `textures/entity/equipment/humanoid/iron.png` |
| `ItemAttributeModifiers.builder().add(attr, modifier, EquipmentSlotGroup)` | `ModItems.BREATH_AMULET` |
| `AttachmentTarget.hasAttached` / `removeAttached` / `getAttachedOrElse` | `javap` do `fabric-data-attachment-api-v1-2.2.10` |
| `EquipmentSlotGroup.FEET` | `world/entity/EquipmentSlotGroup.java:19` |

## Arquivos (criar/alterar)
### comum
- Novo: `item/SlideBootsItem.java`.
- Alterados: `registry/ModAttributes.java`, `ModItems.java`; `player/ModAttachments.java`, `StaminaService.java`;
  `ability/DashAbility.java`; `combat/CombatTuning.java`; `world/CanyonService.java`; `journal/JournalPath.java`;
  `hint/HintService.java`.
### cliente
- Nada (o modelo no corpo vem do equipamento vanilla).
### recursos
- `assets`: `equipment/slide_boots.json`, `items/slide_boots.json`, `models/item/slide_boots.json`, texturas, lang.
- `data`: `recipe/slide_boots.json`, `advancement/recipes/combat/slide_boots.json`, `advancement/fronteira/act2/slide_boots.json`.
- `specs/system/roadmap.md`.

## Ordem de execução
Branch → atributo/attachment/tuning → `DashAbility` + recarga → item/material/`SlideBootsItem` → Diário/dica →
receita/advancements → texturas/JSON/lang → build → teste automático (datapack: dar as botas, checar no log que o
atributo vale 1 com `attribute @s fronteira:air_dashes get`) → teste do Augusto.

## Como testar no jogo
1. `/give @s fronteira:tide_core` → receita no livro; craftar as botas. Tooltip com os bônus.
2. Calçar: dica no chat; com `/fronteira journal objective fronteira:act2/tide_defeated` antes, o Diário vira "Pés de areia".
3. Pular e apertar esquiva no ar: impulso curto; segunda esquiva no mesmo salto não sai; ao pousar, recarrega.
4. Sem as botas: esquiva no ar não sai (como hoje).
5. Queda de ~6 blocos com as botas: sem dano (3 de base + 3).
6. Modelo das botas no corpo em 3ª pessoa.

## Riscos / rollback
- Distância no ar: ajustar `AIR_DASH_DISTANCE_TO_SPEED`.
- Rollback: aditivo; a única mudança fora do item é a `DashAbility` aceitar o ar quando `air_dashes > 0` (base 0 =
  comportamento antigo).
