# Como trocar o greybox pela construção final (0007)

O Observatório é montado de **3 peças** (`.nbt`) encaixadas por blocos de **jigsaw**, de cima para baixo:

```
dome  (cúpula, 23×20×23)  ← começa aqui, na superfície
  ↓ jigsaw no piso
halls (andar 1, 39×9×39)  corredores, 3 baús, 4 Vigias
  ↓ jigsaw no piso da sala sul
arena (andar 2, 27×14×36) arena circular + 3 pedestais + Astrolábio + Cofre Lunar ao norte (0009)
```

Arquivos: `src/main/resources/data/fronteira/structure/buried_observatory/{dome,halls,arena}.nbt`.
Trocar esses 3 arquivos muda o visual **sem mexer em código**. Mantenha o mesmo nome de arquivo.

## 1. Ver o greybox no jogo (molde de medidas)
1. Mundo criativo plano. `/give @s structure_block`.
2. Coloque o bloco, modo **Load**, nome `fronteira:buried_observatory/dome`, clique **Load** duas vezes.
3. Repita com `halls` e `arena` em outro lugar. Você vê o tamanho, onde ficam os jigsaws, baús e Vigias.

## 2. O que a construção final precisa manter
| Peça | Regra |
|---|---|
| Todas | Caber no tamanho da peça (ou até 48×48×48; maior que o greybox exige me avisar para revisar distâncias) |
| `dome` | Pé do jogador no chão de fora = **y=4** da peça (o piso interno pode ficar mais baixo, como no greybox). Algo bem visível de longe (luz no topo). |
| `dome` | Jigsaw **virado para baixo** na **camada y=0** (fundo da peça) |
| `halls` | Jigsaw **virado para cima** na **camada do topo** (y=8 no greybox) e jigsaw **para baixo** na **camada y=0** |
| `arena` | Jigsaw **virado para cima** na **camada do topo** (y=13 no greybox); 3 pedestais e o Cofre Lunar (seção 4b) |
| `arena` | **Exatamente um Astrolábio** (0008) no centro, em pé no piso: `/summon fronteira:astrolabe` antes de salvar (ele dorme até alguém chegar perto). Em volta dele, **raio ≥ 12 livre** e **≥ 8 blocos de altura** (ele voa a +4 e os feixes cruzam a arena a +1,2 do piso). A posição onde ele estiver vira o centro da luta. |
| `halls` | 3 baús com as loot tables abaixo; 3 a 4 Vigias de Pedra |

**Jigsaw fora da camada externa = o jogo rejeita a peça** (o andar some). Escadas de mão: deixe a abertura sempre
**1 bloco ao norte** do jigsaw (mesma posição relativa em todas as peças), assim os trechos se alinham.

## 3. Configuração de cada jigsaw (tela do bloco jigsaw)
Sempre: **Joint type: Aligned**. "Turns into": o bloco do piso/teto naquele ponto.

| Jigsaw | Name | Target name | Target pool |
|---|---|---|---|
| dome ↓ | `minecraft:empty` | `fronteira:halls` | `fronteira:buried_observatory/halls` |
| halls ↑ | `fronteira:halls` | `minecraft:empty` | `minecraft:empty` |
| halls ↓ | `minecraft:empty` | `fronteira:arena` | `fronteira:buried_observatory/arena` |
| arena ↑ | `fronteira:arena` | `minecraft:empty` | `minecraft:empty` |

Orientação: para baixo = jigsaw com a "frente" apontando para baixo e o "topo" para o **norte**; para cima = frente
para cima, topo para o **norte**. O mesmo "topo" nas duas pontas mantém as peças com a mesma rotação.

## 4. Baús e Vigias
- Baú: coloque o baú vazio e rode, olhando para ele:
  `/data merge block ~ ~ ~ {LootTable:"fronteira:chests/buried_observatory/dawn"}` (troque `~ ~ ~` pela posição).
  Um baú com `dawn`, outro com `zenith`, outro com `dusk` (cada um garante um Fragmento de Mural diferente).
- Vigia: `/summon fronteira:stone_sentinel ~ ~ ~ {NoAI:1b}` dentro da peça (o `NoAI` evita que ele ande enquanto
  você salva; **tire antes de salvar**: `/data merge entity @e[type=fronteira:stone_sentinel,limit=1,sort=nearest] {NoAI:0b}`).
  Não precisa de tag de persistência: o código já torna persistentes os Vigias gerados com a estrutura.

## 4b. Segredo da lua cheia (0009)
O código não depende das posições, só destes blocos (todos inquebráveis no sobrevivência, na aba Blocos funcionais):

| Bloco | Regra |
|---|---|
| `fronteira:mural_pedestal` | **3**, um de cada entalhe: `/setblock x y z fronteira:mural_pedestal[sun=dawn]` (e `zenith`, `dusk`). Até **28 blocos** do selo (o código procura até 32). |
| `fronteira:lunar_seal` | **1**, no centro da porta, com a frente para a arena: `[facing=south]` se a arena fica ao sul dele. |
| `fronteira:sealed_stone` | Porta = os **8 blocos em volta do selo** no mesmo plano (3×3). E a **casca inteira** do corredor e do Cofre (paredes, piso e teto): nenhum bloco quebrável na casca, senão dá para cavar por baixo. |
| `minecraft:barrier` | **Todo** o espaço livre do corredor e do Cofre (sem ar lá dentro), encostado na parte de trás da porta. A abertura apaga as barreiras ligadas à porta (até 512). Não use barreira em outro lugar encostado no Cofre. |
| `fronteira:true_mural` | **1**, dentro do Cofre. Luzes e decoração lá dentro podem ser blocos comuns. |

No greybox: pedestais no meio dos nichos leste/sul/oeste, selo em `(13, 2, 10)`, Cofre em `x 10..16, z 1..6`. Os entalhes
repetem o desenho dos fragmentos (sol nascendo, estrela, lua crescente); a estrutura pode nascer girada, então a direção
não importa, só o desenho. Dica: `/fill ... minecraft:barrier replace minecraft:air` enche o interior de uma vez.

## 5. Salvar
1. Structure Block modo **Save**, nome `fronteira:buried_observatory/dome` (ou `halls`, `arena`).
2. Ajuste origem e tamanho para cobrir exatamente a peça. Marque **Include entities** (por causa dos Vigias).
3. Use **Structure Void** onde o terreno deve ficar como está (fora das paredes). Ar comum escava o terreno.
   As barreiras do Cofre são salvas como qualquer bloco (não confundir com Structure Void).
4. **Save**. O arquivo vai para `<mundo>/generated/fronteira/structures/buried_observatory/<nome>.nbt`.
5. Copie para `src/main/resources/data/fronteira/structure/buried_observatory/` (substituindo o greybox) e me
   avise: eu confiro jigsaws/baús/Vigias com o leitor do script e ajusto o que precisar.

Depois da troca, **não rode mais** `tools/structures/buried_observatory_0007.py` (ele sobrescreveria os arquivos).

## 6. Observações
- Dificuldade **Pacífico** remove os Vigias para sempre (regra do vanilla para monstros).
- Schematic baixado de site: só com licença que permita redistribuição; créditos ao autor se pedidos.
