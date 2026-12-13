# Como trocar o greybox pela construção final (0012)

O Cânion das Dunas é montado de **3 peças** (`.nbt`) ligadas por blocos de **jigsaw horizontais**, de norte para sul:

```
gate      (portal, 15×20×15)    ← começa aqui: praça, 2 obeliscos, trincheira descendo
  → jigsaw sul, no piso
corridor  (corredor, 7×6×40)    12 Respiradouros + 2 baús
  → jigsaw sul, no piso
chamber   (câmara, 27×14×27)    poço de areia + Coração de Areia
```

Arquivos: `src/main/resources/data/fronteira/structure/dune_canyon/{gate,corridor,chamber}.nbt`.
Trocar esses 3 arquivos muda o visual **sem mexer em código**. Mantenha os nomes. O greybox sai de
`tools/structures/dune_canyon_0012.py`; depois da troca, não rode mais o script.

## 1. Ver o greybox no jogo
1. Mundo criativo. `/give @s structure_block`.
2. Modo **Load**, nome `fronteira:dune_canyon/gate` (depois `corridor`, `chamber`), clique **Load** duas vezes.
3. Para ver tudo encaixado: `/place structure fronteira:dune_canyon` num deserto.

## 2. O que a construção final precisa manter
| Peça | Regra |
|---|---|
| Todas | Até 48×48×48. Ligação total (portal + corredor + câmara) até ~90 blocos do centro do portal (`max_distance_from_center` 96). |
| `gate` | Pé do jogador no chão do deserto = **y=10** da peça (o JSON usa `start_height -9`). Obeliscos (ou outra coisa alta) com **luz no topo**, visível de longe e à noite. |
| `gate` | Jigsaw **virado para o sul** (`south_up`) na **face sul** (z = último) e **no piso** (y=0), no centro da passagem. |
| `corridor` | Jigsaw `north_up` na face norte (z=0) e `south_up` na face sul (z = último), **os dois no piso (y=0)** e na mesma coluna x. |
| `corridor` | **Teto inteiro** (sem frestas): a areia do deserto em cima cairia para dentro. Luz no piso/teto (nenhum ponto do chão com luz < 6). 2 baús com a loot table `fronteira:chests/dune_canyon/niche`. |
| `corridor` | **Respiradouros** (`fronteira:sand_vent`): na altura do **pé** (y=1 sobre o piso), boca virada para o corredor, **5 blocos de ar à frente** e um corredor de **no máximo 5 de largura** (senão dá para passar pelo lado). Use `delay` 0, 1, 2, 3 na ordem do caminho para a onda andar no sentido de quem entra. |
| `chamber` | Jigsaw `north_up` na face norte (z=0), no piso (y=0). **Um Coração de Areia** (`fronteira:sand_heart`) no centro, sobre o piso. Em volta dele, **raio ≥ 12 livre** e **≥ 8 de altura** (a Maré de Areia, 0013, luta aqui). |

**Jigsaw fora da face externa = o jogo rejeita a peça** (o resto do cânion some). Jigsaw horizontal fora do piso
desalinha os pisos das peças.

## 3. Configuração de cada jigsaw (tela do bloco jigsaw)
"Turns into": o bloco do piso naquele ponto. O tipo de junta (joint) não importa em jigsaw horizontal.

| Jigsaw | Name | Target name | Target pool |
|---|---|---|---|
| gate → (sul) | `minecraft:empty` | `fronteira:corridor` | `fronteira:dune_canyon/corridor` |
| corridor ← (norte) | `fronteira:corridor` | `minecraft:empty` | `minecraft:empty` |
| corridor → (sul) | `minecraft:empty` | `fronteira:chamber` | `fronteira:dune_canyon/chamber` |
| chamber ← (norte) | `fronteira:chamber` | `minecraft:empty` | `minecraft:empty` |

## 4. Respiradouro: como colocar com o estado certo
```
/setblock ~ ~ ~ fronteira:sand_vent[facing=east,delay=0]
```
`facing` é para onde a boca sopra. O bloco é indestrutível no sobrevivência (como a bedrock): no criativo, quebre normalmente.

## 5. Salvar
Structure Block em modo **Save**, nome `fronteira:dune_canyon/<peça>`, "Include entities" desligado (não há entidades
nesta versão; a Maré de Areia da 0013 vai entrar na câmara). O arquivo sai em
`run/saves/<mundo>/generated/fronteira/structures/dune_canyon/`. Copie para a pasta da seção 1, por cima do greybox.
