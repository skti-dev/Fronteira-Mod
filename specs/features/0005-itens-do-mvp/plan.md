# Plano — [0005] Itens do MVP

## Design técnico

### Registro (`registry/`)
- **`ModDataComponents`** (novo): `BLADE_CHARGE = DataComponentType<Unit>` registrado em
  `BuiltInRegistries.DATA_COMPONENT_TYPE` como `fronteira:blade_charge`, com
  `.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC).ignoreSwapAnimation()` (padrão de `DataComponents.UNBREAKABLE`).
  Persistente = a carga sobrevive a salvar/sair; sincronizado = o cliente troca a textura;
  `ignoreSwapAnimation` = carregar/gastar não faz a espada "abaixar e subir" na mão (`ItemInHandRenderer:613`).
  `init()` chamado no entrypoint **antes** de `ModItems.init()`.
- **`ModTags`**: `BUILDERS_REPAIR_MATERIALS = TagKey<Item>` (`fronteira:builders_repair_materials`).
- **`ModItems`**:
  - `CORE_FRAGMENT`, `MURAL_FRAGMENT_DAWN/ZENITH/DUSK`, `ASTROLABE_CORE`: `LoreItem` (ver abaixo).
    Murais e núcleo com `rarity(UNCOMMON/RARE)`; núcleo `stacksTo(1).fireResistant()`.
  - `CLEFT_BLADE`: `CleftBladeItem` com `new Item.Properties().sword(BUILDERS_MATERIAL, 3.0F, -2.4F)`
    (mesmos números da espada de ferro vanilla). **Precisa estar na tag `minecraft:swords`**
    (`data/minecraft/tags/item/swords.json`, `replace: false`): sem ela não há golpe em área (`Player.java:1040`)
    nem encantamentos de espada/durabilidade (tags `enchantable/*` usam `#swords`). `BUILDERS_MATERIAL = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL,
    400, 6.0F, 2.0F, 14, ModTags.BUILDERS_REPAIR_MATERIALS)` (fica em `item/ModToolMaterials` ou no próprio `ModItems`).
  - `BREATH_AMULET`: `LoreItem` com `stacksTo(1)` e
    `.attributes(ItemAttributeModifiers.builder().add(ModAttributes.MAX_STAMINA,
    new AttributeModifier(Fronteira.id("breath_amulet"), CombatTuning.BREATH_AMULET_STAMINA, ADD_VALUE),
    EquipmentSlotGroup.OFFHAND).build())`. O vanilla aplica/remove o modificador ao trocar o item da mão e
    escreve a linha "Na mão secundária: +25 Estamina máxima" no tooltip (usa `attribute.name.fronteira.max_stamina`, já existe).
  - `init()`: Lâmina e Amuleto em `CreativeModeTabs.COMBAT`; fragmentos e núcleo em `CreativeModeTabs.INGREDIENTS`.

### Itens (`item/`)
- **`LoreItem`**: `Item` que acrescenta ao tooltip a chave `getDescriptionId() + ".tooltip"` em cinza.
  Um item por classe a menos; o texto fica todo no lang.
- **`CleftBladeItem extends Item`** (as propriedades `sword(...)` dão componentes de arma/ferramenta; não precisa de `SwordItem`):
  - `getAttackDamageBonus(victim, damage, source)`: se `source.getWeaponItem()` tem `BLADE_CHARGE` → `CombatTuning.CLEFT_BLADE_CHARGED_BONUS`; senão 0.
    Roda nos dois lados (o cliente simula o golpe); só **lê**.
  - `hurtEnemy(stack, mob, attacker)`: só é chamado no servidor e só se o golpe causou dano
    (`Player.itemAttackInteraction` dentro do `if (wasHurt)`). Se tem carga: `stack.remove(BLADE_CHARGE)`,
    `ELECTRIC_SPARK` no alvo e som `TRIDENT_HIT` para todos por perto.
  - `appendHoverText`: linha do tooltip + "Carregada" (ciano) se tem o componente.
  - Método estático `charge(ServerPlayer)`: se a mão principal é a lâmina **sem** carga → `set(BLADE_CHARGE, Unit.INSTANCE)`,
    som `AMETHYST_BLOCK_CHIME` só para o jogador (`ClientboundSoundPacket`, que pede `Holder<SoundEvent>`:
    `BuiltInRegistries.SOUND_EVENT.wrapAsHolder(...)`, + seed `level.getRandom().nextLong()`) e
    `HintService.show(player, FIRST_BLADE_CHARGE)`.
- **Gancho no parry:** `ParryService.parryFeedback` (comum a corpo a corpo e projétil) chama `CleftBladeItem.charge(player)`.

### Constantes (`combat/CombatTuning`)
`CLEFT_BLADE_CHARGED_BONUS = 5f`, `BREATH_AMULET_STAMINA = 25.0`.

### Estamina com o amuleto
`StaminaService.get()` já limita ao máximo atual e o `tick` já corta quando o máximo cai
("o máximo caiu (ex.: modificador removido)"). O HUD lê `MAX_STAMINA` (atributo `syncable`). Nada a mudar.

### Modelo condicional (cliente, só JSON)
`assets/fronteira/items/cleft_blade.json`:
```json
{ "model": { "type": "minecraft:condition", "property": "minecraft:has_component",
  "component": "fronteira:blade_charge",
  "on_true":  { "type": "minecraft:model", "model": "fronteira:item/cleft_blade_charged" },
  "on_false": { "type": "minecraft:model", "model": "fronteira:item/cleft_blade" } } }
```
Modelos da lâmina com `parent: minecraft:item/handheld`.

### Texturas
Script `tools/textures/items_0005.py` (Python/PIL, versionado) gera os 8 PNGs 16×16 com a paleta de `arte.md`.

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Tooltip em todo item; receita no livro ao pegar o material; textura acesa + dica na 1ª carga; bônus do amuleto no tooltip vanilla; pista do segredo nos murais | `LoreItem`, `CleftBladeItem.appendHoverText`, `advancement/recipes/combat/*.json`, `HintService.FIRST_BLADE_CHARGE` |
| Servidor autoridade | Carga posta no `ParryService` (servidor) e gasta em `hurtEnemy` (só servidor). Cliente só desenha. Sem pacote novo | `ParryService.parryFeedback`, `Player.itemAttackInteraction` (checa `ServerLevel`) |
| Preparado para classes | Amuleto = `AttributeModifier` em `max_stamina` por item. Bônus é da arma, em `CombatTuning` | `ModItems.BREATH_AMULET`, `CombatTuning` |
| Performance | Zero por tick. Custo só no parry (raro) e no golpe com a lâmina: 1 `has()` | `CleftBladeItem`, vanilla `collectEquipmentChanges` |
| Data-driven/i18n | Receitas, advancements, tag de reparo, modelos em JSON; texto em `pt_br`/`en_us` | `data/fronteira/**`, `assets/fronteira/**` |

## Verificação de premissas
Conferido em `.mc-sources/minecraft` (26.1.2):
- `Item.getAttackDamageBonus(Entity, float, DamageSource)`, `Item.hurtEnemy(ItemStack, LivingEntity, LivingEntity)`: `world/item/Item.java:241,250`.
- `Player.attack`: soma o bônus do item (`:965`); `hurtEnemy` só em `ServerLevel` e só se `wasHurt` (`:1083-1089`).
  `onAttack()` zera a força **antes** do bônus (`:952`, `:1806`): por isso a carga não exige golpe com força total.
- `DamageSource.getWeaponItem()` → `directEntity.getWeaponItem()` → mão principal do jogador (`Player.java:520`).
- `Item.Properties.sword(ToolMaterial, float, float)`, `.attributes(...)`, `.component(...)`, `.rarity(...)`, `.repairable(...)`: `Item.java:420-676`.
- `record ToolMaterial(TagKey<Block>, int, float, float, int, TagKey<Item>)`: `ToolMaterial.java:20`.
- `ItemAttributeModifiers.builder().add(Holder<Attribute>, AttributeModifier, EquipmentSlotGroup)`; `EquipmentSlotGroup.OFFHAND`.
- `record AttributeModifier(Identifier, double, Operation)`, `Operation.ADD_VALUE`.
- `DataComponentType.builder().persistent(...).networkSynchronized(...)`; `Unit.CODEC`/`Unit.STREAM_CODEC` (`DataComponents.UNBREAKABLE`).
- Modelo condicional: `ConditionalItemModel` (`on_true`/`on_false`), propriedade `minecraft:has_component` (`HasComponent`, campo `component`).
- `SoundEvents.AMETHYST_BLOCK_CHIME`, `SoundEvents.TRIDENT_HIT`, `ParticleTypes.ELECTRIC_SPARK`; `CreativeModeTabs.COMBAT/INGREDIENTS`.
- `Item.getDescriptionId()` (final) para a chave do tooltip.
- Receita `crafting_shaped`: `key` aceita string de item (`recipe/iron_sword.json`); `category` só aceita
  `building|redstone|equipment|misc` (`CraftingBookCategory`): usar **`equipment`**.
- Revisado pelo `/spec-critique` (ver `critique.md`).

## Arquivos (criar/alterar)
### comum (`src/main`)
- criar `registry/ModDataComponents.java`, `item/LoreItem.java`, `item/CleftBladeItem.java`
- alterar `registry/ModItems.java`, `registry/ModTags.java`, `combat/CombatTuning.java`, `combat/ParryService.java`,
  `hint/HintService.java` (`FIRST_BLADE_CHARGE`), `Fronteira.java` (`ModDataComponents.init()`)
### cliente (`src/client`)
- nada (modelo condicional é JSON)
### recursos (`assets/`, `data/`)
- `assets/fronteira/items/*.json` (7), `models/item/*.json` (8), `textures/item/*.png` (8)
- `lang/pt_br.json`, `lang/en_us.json`
- `data/fronteira/recipe/cleft_blade.json`, `breath_amulet.json`
- `data/fronteira/advancement/recipes/combat/cleft_blade.json`, `breath_amulet.json`
- `data/fronteira/tags/item/builders_repair_materials.json`
- `data/minecraft/tags/item/swords.json` (`replace: false`, só a lâmina)
- `tools/textures/items_0005.py`

### Receitas
- Lâmina Fendida (`crafting_shaped`, `equipment`): `F` / `F` / `S` (2 Fragmentos de Núcleo + graveto, formato de espada).
- Amuleto de Fôlego (`crafting_shaped`, `equipment`): ` S ` / `C C` / ` F ` (barbante, 2 lingotes de cobre, Fragmento de Núcleo).

## Ordem de execução
componente → tag/material → itens (`LoreItem`, `CleftBladeItem`) + registro → gancho no parry + dica →
JSON (modelos, receitas, advancements, tag) → texturas → lang → build → teste no jogo

## Como testar no jogo
Mundo **novo** em criativo, depois sobrevivência (`/gamemode survival`):
1. Abas Combate/Ingredientes: os 7 itens com nome, textura e tooltip (pt_br; trocar para en_us).
2. Sobrevivência sem nada: pegar um Fragmento de Núcleo → livro de receitas mostra Lâmina e Amuleto. Craftar ambos.
3. Amuleto na mão secundária: barra de estamina maior; tooltip mostra +25. Tirar: barra volta, estamina não passa do máximo.
4. Lâmina na mão, zumbi: aparar (R) → textura acende, "tlim", dica no chat (1ª vez); tooltip "Carregada".
5. Bater no zumbi: dano maior (comparar com golpe normal), faíscas; textura apaga. Bater de novo: dano normal.
6. Esqueleto: aparar a flecha com a lâmina → também carrega.
7. Carregar, sair e voltar ao mundo: continua carregada. Bater num jogador/mob com escudo erguido: não gasta.
8. Reparar a lâmina na bigorna com Fragmento de Núcleo.
9. `runServer` sobe sem crash.

## Riscos / rollback
- Balanceamento (+5 / +25 / 400) é palpite: tudo em `CombatTuning`/`ModItems`, fácil de ajustar.
- Com **Varredura** (Sweeping Edge), o golpe em área recebe parte do +5 (o vanilla passa o dano já somado
  para `doSweepAttack`). A carga só é gasta uma vez. Aceito: só com o encantamento, e o ganho é pequeno.
- Rollback: a feature só adiciona arquivos + 1 linha no `ParryService` e 1 no entrypoint.
