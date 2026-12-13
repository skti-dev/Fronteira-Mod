# Critique — [0010] Bússola Estelar

- Veredito: **GO com ajustes** (ajustes já aplicados no plan/tasks)
- Confiança: **alta** (todas as premissas de API conferidas nas fontes do 26.1.2 por um subagente leitor)

## Premissas de API
| Premissa | Resultado | Evidência |
|---|---|---|
| Só o `CompassItem` lê/limpa/renomeia o `LODESTONE_TRACKER`; o componente não gera tooltip nem brilho | Confirmada | `CompassItem:30-73`; `LodestoneTracker:26-35` (só limpa com `tracked`); `ItemStack:712-719`, `:868-894` |
| Propriedade `minecraft:compass` + `target: lodestone` lê o componente; sem alvo/outra dimensão → giro | Confirmada | `CompassAngleState:43-46, 73-77, 109` |
| Componente persistente e sincronizado pelo inventário | Confirmada | `DataComponents:290-291`; `ServerPlayer:574` (`broadcastChanges`) |
| `findClosestBiome3d` com passo vertical 4096 a partir de y=63 → 1 amostra por coluna; não carrega chunk | Confirmada | `Mth:703-728` (traçado à mão); `BiomeSource:91-107` |
| `inventoryTick` só no servidor; cobre inventário (36), mão secundária e armadura | Confirmada | `ItemStack:717`; `Inventory:241-247`; `EntityEquipment:45-52` |
| `use` / `ItemCooldowns.addCooldown(ItemStack,int)` sincroniza e bloqueia o uso nos dois lados | Confirmada | `Item:187`; `ItemCooldowns:54`; `ServerPlayerGameMode:309`; `MultiPlayerGameMode:366/393` |
| `LevelReader.getBiome`; pasta `tags/worldgen/biome` | Confirmada | `LevelReader:42`; `has_structure/buried_observatory.json` do projeto |
| Tabela de quadros do `compass.json` e convenção dos PNGs | Confirmada | 33 entradas, 0 → `compass_16`; `16` cima, `24` direita, `00` baixo, `08` esquerda |
| Formato da receita `crafting_shaped` (2 linhas, `category: equipment`) | Confirmada | igual a `breath_amulet.json` e ao `compass.json` vanilla |
| `sendSystemMessage(Component, true)` = barra de ação | Confirmada | `ServerPlayer:1776` |

## Dimensões
- **Experiência:** caminho completo: Diário pós-chefe → receita no livro → mensagem com direção → Ato 2 com "deserto"
  escrito → chegada. Quem perde a bússola ainda sabe para onde ir. OK.
- **Servidor autoridade:** nada vem do cliente; `use` deve checar `isClientSide()` antes de qualquer cast para
  `ServerLevel`/`ServerPlayer`. OK.
- **Classes:** não toca em números do jogador. OK.
- **Performance:** caminho por tick sem alocação (`has` do componente, `gameTime % 20`, `objective()`); chegada a cada 20
  ticks só para quem tem o objetivo. Busca: pior caso 16.641 amostras de clima na thread do servidor (~100–300 ms no PC
  modesto), só ao calibrar. Aceitável e documentada; log `debug` do tempo para medir.
- **Dados/i18n:** tudo em lang/JSON; tag de bioma troca o alvo sem código. OK.

## Ajustes aplicados
1. Distância arredondada a **100** (o passo de 64 tornava "a 10" uma falsa precisão).
2. `"hand_animation_on_swap": false` no `items/star_compass.json` (trocar o alvo faria a bússola "abaixar e subir").
3. Teste com `/locate biome` compara **aproximadamente** (passo e altura diferentes).
4. Convenção dos quadros fixada no plano (não precisa mais conferir na implementação).

## Riscos que ficam
- Multiplayer: um Núcleo por luta (registrado para a 0011).
- Amostra em y=63 sob montanha alta pode cair num bioma de caverna: irrelevante para deserto (terreno baixo).
- Engasgo da busca num mundo sem deserto: medir no teste; reduzir `SEARCH_RADIUS` se incomodar.
