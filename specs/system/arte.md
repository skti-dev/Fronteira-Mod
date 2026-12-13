# Direção de arte

## Estilo
- **Vanilla+**: resolução 16×16 para itens e blocos, paleta próxima à do Minecraft. O mod deve parecer
  que "poderia ser do jogo", com um toque próprio.
- **Assinatura visual dos Construtores**: pedra clara envelhecida + **bronze/latão** + detalhes
  **ciano luminoso** (energia estelar). Tudo que é dos Construtores segue essa tríade.
- **Telegrafia legível**: ataques fortes sempre com cor de alerta consistente (ciano → branco antes do golpe).

## Paleta base (Construtores)
| Uso | Hex |
|---|---|
| Pedra clara | `#C9C2B0` · sombra `#8E8676` |
| Bronze | `#B07A3B` · sombra `#6E4A22` |
| Energia (ciano) | `#5FE6E0` · brilho `#D8FFFD` |
| Corrupção/Cicatriz | `#6B3FA0` |

## Quem faz o quê
| Asset | Ferramenta | Quem |
|---|---|---|
| Texturas 16×16 (itens, blocos) | Script (Python/PIL) para 1ª versão; Aseprite/LibreSprite/Pixelorama para refino | Claude gera a 1ª versão; você refina se quiser |
| Modelos de bloco/item (JSON) | Escrito à mão | Claude |
| Modelos de mob/chefe | Código Java (`EntityModel`) ou Blockbench | Claude gera; Blockbench para ajuste visual |
| Estruturas (NBT) | Construir no jogo + Structure Block | **Você** constrói no jogo (é mais rápido e bonito); Claude configura worldgen |
| Sons | Bancos livres (CC0) ou sons vanilla re-tunados | Claude configura; escolha juntos |
