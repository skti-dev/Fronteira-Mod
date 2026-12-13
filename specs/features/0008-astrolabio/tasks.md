# Tarefas — [0008] Astrolábio

> Primeira tarefa: criar a branch `feat/0008-astrolabio` a partir de `staging`.

## Comum / servidor
- [x] Branch `feat/0008-astrolabio` a partir de `staging`; status da spec → `em implementação`.
- [x] `combat/Parryable` + `StoneSentinel implements Parryable` + `ParryService` usa a interface — Vigia segue
      atordoando ao aparar a investida — invariante: servidor
- [x] `AstrolabeTuning`, `AstrolabePhase`, `AstrolabeAttack` — todos os números num lugar só; enums de 1 byte com
      `BY_ID` em cache — invariante: performance
- [x] Registro `ASTROLABE` (sem `notInPeaceful`, `removeWhenFarAway` falso; dorme no Pacífico) e `ASTRAL_ORB`
      (entidades) + item interno `astral_orb` — `/summon` funciona; item fora do criativo — invariante: dados
- [x] `Astrolabe`: flutuar sem gravidade, casa salva/carregada, dados sincronizados, imunidades — sobrevive a
      relog com casa e fase corretas — invariante: servidor
- [x] `Astrolabe`: checagem lenta (20 ticks): objetivo ao entrar na arena, despertar, reset em 200 ticks, Escuridão
      na fase 3 — só itera `level.players()` — invariante: performance, guiado
- [x] `Astrolabe`: barra de chefe (azul, 10 marcas) com membros = jogadores na arena; progresso na vida — barra só
      acordado — invariante: guiado
- [x] `Astrolabe.hurtServer`/`actuallyHurt`: escudo dos anéis (som + dica), troca de fase por limiar, sem regressão —
      espada não fere na fase 1; esfera rebatida fere — invariante: guiado, servidor
- [x] `AstrolabeCombatGoal`: esferas, feixe (aviso → disparo, teste ponto-reta só nos membros da barra), golpe,
      exposto, recuperação; ritmos por fase — todo ataque com aviso ≥15 ticks; zero alocação por tick — invariante:
      guiado, performance
- [x] `AstralOrb`: sem gravidade, vida 100 ticks, dano 5 (14 se o dono for jogador), fonte `mob_projectile`;
      `discard` só se feriu; não acerta o chefe antes de ser rebatida — aparar devolve e fere o chefe — invariante: servidor
- [x] `ParryService.rebound`: sem compensação de queda para projétil sem gravidade — esfera rebatida acerta o chefe
      a 8+ blocos — invariante: servidor
- [x] `Astrolabe.die`: loot, objetivo de vitória e remoção da Cicatriz para os membros da barra — invariante: guiado
- [x] `PlayerData.scars` (codec opcional + stream codec limitado) — mundo antigo carrega sem erro — invariante: classes
- [x] `ScarService`: aplicar ao morrer para o Astrolábio; modificadores transitórios à noite/lua cheia (checagem a
      cada 20 ticks só para quem tem cicatriz); remover — invariante: classes, performance
- [x] `HintService`/`ObservatoryService`: dicas `core_shielded`, `first_beam`, `astrolabe_direct`; anotações
      `bestiary/astrolabe`, `scar/orbit`; objetivos `act1/awaken_astrolabe`, `act1/astrolabe_defeated` — invariante: guiado

## Cliente
- [x] `AstrolabeModel` + camadas registradas — núcleo + 3 anéis girando por fase; abertos quando exposto
- [x] `AstrolabeRenderState` + `AstrolabeRenderer` com camada emissiva — núcleo/anéis acesos quando acordado
- [x] Feixe no renderer (`submitCustomGeometry`): aviso fino, disparo largo emissivo; `shouldRender` testa a caixa do
      feixe só com feixe ativo (padrão `GuardianRenderer`) — visível com o chefe fora da tela e na Escuridão
- [x] `ThrownItemRenderer` fullbright para a esfera

## Recursos
- [x] Texturas do Astrolábio (base + brilho) e da esfera, por script — paleta bronze/cobre + ciano
- [x] `loot_table/entities/astrolabe.json` — 1 Núcleo do Astrolábio + 2–4 Fragmentos de Núcleo
- [x] Script da estrutura: Astrolábio no centro da arena; `verify` com 1 entidade; `.nbt` regenerados
- [x] `troca-de-nbt.md`: regra do Astrolábio na arena final
- [x] Traduções `pt_br` e `en_us`: nome, objetivos, dicas, bestiário, cicatriz (ganhou/perdeu), item interno

## Ajustes do teste (2026-11-19)
- [x] Barra limpa em `onRemoval`/`stopSeenByPlayer`; reset na morte do último lutador — sem barra presa — invariante: guiado
- [x] Tutorial: payloads + `TutorialService` + proteção de dano + chefe segura ataques — invariante: servidor, guiado
- [x] `TutorialScreen` (pausa) com fila; 7 textos com teclas reais em `pt_br`/`en_us` — invariante: guiado, dados
- [x] Efeito `orbit_scar` infinito com ícone, reaplicado após morte/leite/relog — invariante: guiado, classes
- [x] Lente Orbital (relíquia, `parry_window` +4) para quem vence sem a Cicatriz — invariante: classes

## Ajustes do 2º teste (2026-11-19)
- [x] Feixes em X desde a fase 2 (servidor + renderer + textos) — invariante: guiado
- [x] `TooltipText`: tooltips de item quebrados em linhas — invariante: guiado, dados
- [x] Mixin de cliente: descrição dos efeitos do mod no inventário — invariante: guiado, performance

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: roteiro do `plan.md` ("Como testar no jogo") validado pelo Augusto
- [x] `./gradlew runServer` sobe sem crash (para na EULA)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
- [x] Após aprovação: spec `concluída`, merge `--no-ff` em `staging`; handoff `proximo-0008` apagado
