# Roadmap

Cada etapa vira uma ou mais features em `specs/features/NNNN-slug/`.

## v0.1: O Primeiro Vestígio (MVP)

| # | Feature | Entrega | Aprende |
|---|---|---|---|
| 0001 | Projeto base | Mod carrega no jogo, build ok | Gradle, Loom, fabric.mod.json |
| 0002 | Fundação do jogador | `PlayerData`, atributos, registro de habilidades (vazio), estamina + HUD | Attachments, atributos, HUD, rede |
| 0003 | Diário do Caçador (v1) | Item + tela com Objetivo atual; recebido ao entrar no mundo | Itens, telas, progresso |
| 0004 | Dash e parry | Habilidades + keybinds + dicas de primeiro uso | Keybinds, payloads, validação |
| 0005 | Itens do MVP | Itens, receitas, tooltips | JSON de dados, texturas |
| 0006 | Vigia de Pedra | Mob com ataque telegrafado | Entidades, IA, modelo, renderer |
| 0007 | Observatório Soterrado | Estrutura gerada no mundo | NBT, jigsaw, worldgen |
| 0008 | Astrolábio | Chefe com 3 fases, boss bar, Cicatriz | Chefes, projéteis, efeitos |
| 0009 | Segredo da lua cheia | Pedestais + sala secreta | Lógica de mundo |
| 0010 | Bússola Estelar | Craft com o Núcleo; aponta o próximo Vestígio; objetivo do Ato 2 | Componentes, modelo de bússola, busca de bioma |
| 0011 | Polimento | Sons próprios + música do chefe, balanceamento, aba de advancements, núcleo por lutador | **→ v0.1** |

## v0.2: Maré de Areia (Ato 2, Vestígio 2)

| # | Feature | Entrega | Aprende |
|---|---|---|---|
| 0012 | Cânion das Dunas | Estrutura no deserto, Respiradouros de Areia (armadilhas telegrafadas), bússola mira a estrutura | Jigsaw horizontal, entidade de bloco com ciclo, tipo de dano |
| 0013 | Maré de Areia | Chefe de Esquiva na câmara do cânion + Cicatriz | Chefe 2, padrões de esquiva |
| 0014 | Botas do Deslize | Recompensa do Vestígio 2: esquiva no ar (atributo `air_dashes`) + queda segura | Armadura com atributos, equipamento no corpo **→ v0.2** |

## Backlog v0.2 (ficou fora da 0011)
- Áudio próprio (.ogg) e música original do Astrolábio (hoje: sons vanilla re-tunados e faixa do dragão provisória).
- Loot extra no Cofre Lunar.
- Raridade do Observatório (espaçamento do `structure_set`).
- Partículas na lua cheia.
- Config para desligar dicas/tutoriais.
- Evolução de habilidades; parry de bolas de fogo. (Dash no ar: feito nas Botas do Deslize, 0014.)
- Bússola apontando para Observatórios (para quem perdeu o Núcleo).

## Depois
- v0.2–0.4: Ato 2 (Vestígios 2–4, Cartógrafa Errante, Bigorna Antiga).
- v0.5: Ato 3 + **Vocações (classes)**.
- v1.0: Ato 4, dimensão Horizonte Partido, final.
