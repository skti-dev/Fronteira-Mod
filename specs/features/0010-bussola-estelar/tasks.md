# Tarefas — [0010] Bússola Estelar

> Primeira tarefa: criar a branch `feat/0010-bussola-estelar` a partir de `staging`.

## Comum / servidor
- [x] Branch `feat/0010-bussola-estelar` a partir de `staging` — `git branch --show-current` confere
- [x] `roadmap.md`: 0010 = Bússola Estelar, 0011 = Polimento (→ v0.1) — tabela atualizada — invariante: dados
- [x] `CompassTuning` + `ModTags.STAR_COMPASS_TARGET` + JSON da tag (`minecraft:desert`) — compila; tag carrega sem erro
      no log — invariante: dados, performance
- [x] `StarCompassItem` + `ModItems.STAR_COMPASS` (1 por pilha, não queima, raro, aba Ferramentas) — `/give` funciona,
      tooltip aparece — invariante: guiado
- [x] `StarCompassService.calibrate`: busca numa altura só, grava `LODESTONE_TRACKER` com `tracked = false`, som só para o
      jogador, mensagem com distância (arredondada a 100) e uma de 8 direções; sem alvo → componente vazio + "sem rumo";
      log `debug` do tempo — distância/direção batem com `/locate biome minecraft:desert` — invariante: servidor,
      performance, guiado
- [x] `inventoryTick`: calibra sozinha só se não tem componente e está no overworld; a cada 20 ticks avança
      `act1/astrolabe_defeated` → `act2/follow_compass` se a bússola tem alvo — não recalibra a cada tick; outro
      objetivo não pula — invariante: performance, servidor
- [x] `use`: cliente só `SUCCESS`; servidor recalibra + cooldown de 60 ticks; fora do overworld só a mensagem — ícone
      fica com cooldown; Nether não busca — invariante: servidor
- [x] Chegada: `END_SERVER_TICK` a cada 20 ticks, só para quem tem `act2/follow_compass`, lê o bioma da posição →
      `act2/dunes_reached` — `/tp` para o deserto atualiza o Diário — invariante: performance, guiado
- [x] `Fronteira.java` chama `StarCompassService.init()` — serviço registrado
- [x] Receita `star_compass.json` (`FNF` / ` B `) + advancement `recipes/tools/star_compass.json` (ao pegar o núcleo) —
      receita aparece no livro ao pegar o núcleo e crafta — invariante: dados, guiado

## Cliente
- [x] `items/star_compass.json` com `range_dispatch` + `minecraft:compass` (`target: lodestone`, mesma tabela de quadros
      do vanilla, `hand_animation_on_swap: false`) e 32 modelos de quadro — agulha aponta para o alvo; sem alvo gira;
      nenhuma textura roxo-e-preto

## Recursos
- [x] `tools/textures/star_compass_0010.py` + 32 PNGs, na convenção vanilla (`16` = cima, `24` = direita, `00` = baixo,
      `08` = esquerda; horário) — rodar o script gera os arquivos; de frente para o alvo, a agulha aponta para cima
- [x] Lang `pt_br` + `en_us`: bússola (nome + tooltip), 3 mensagens, 8 direções, 2 objetivos do Ato 2, corpo novo de
      `act1/astrolabe_defeated`, tooltip novo do Núcleo — nenhum texto cru no jogo

## Desvios do plano (implementação)
- Mensagem extra "as dunas estão aqui" quando o alvo fica a menos de 64 blocos (calibrar já dentro do deserto daria
  "~100 blocos" com a agulha girando).
- O script de texturas também gera os 32 modelos e o `items/star_compass.json`, para a tabela de quadros nunca
  desalinhar das imagens.
- Os dados (receita, advancement, tag) só são validados ao carregar um mundo: o `runServer` para na EULA antes disso.
  Fica para o teste no `runClient`.

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: fluxo da spec validado no jogo (roteiro "Como testar" do plano) pelo Augusto
- [x] `./gradlew runServer` sobe sem crash (para na EULA)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada; sem engasgo percebido no teste de 2026-11-19 — o tempo exato
      da busca só sai com log `debug`, não medido)
