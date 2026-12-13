# [0014] Botas do Deslize

- Status: em implementação
- Tipo: feature
- Ato/Marco: v0.2 (Ato 2, Vestígio 2: parte 3 de 3, fecha a v0.2)

## Problema / motivação
A Maré de Areia (0013) deixa o **Núcleo da Maré**, e o Diário diz que "os Construtores forjavam algo com isto", mas o
núcleo ainda não serve para nada. A visão (§3) dá ao Vestígio 2 a recompensa **Botas do Deslize**, e o tema dele é a
**Esquiva**. O backlog da v0.2 pede "dash no ar". As botas juntam as duas coisas: a recompensa ensina a usar a esquiva
de um jeito novo.

Decidido no kickoff (2026-11-23):
- **Efeito principal: esquiva no ar**, uma vez por salto (volta ao tocar o chão). Vem de um **atributo novo**
  (`fronteira:air_dashes`, base 0): as botas dão +1. Uma vocação futura pode dar mais sem mexer no núcleo.
- **Efeito secundário: queda mais segura**: +3 blocos no atributo vanilla `safe_fall_distance`.
- São **botas de armadura de verdade** (proteção de bota de ferro), com modelo no corpo do jogador.
- **Craft numa bancada**, com o Núcleo da Maré, um par de botas de ferro e 2 Fragmentos de Núcleo. A receita é liberada
  ao pegar o Núcleo (mesmo padrão da Bússola Estelar).
- A v0.2 fecha aqui. O Vestígio 3 ainda não existe: o Diário diz isso com todas as letras, sem pedir algo impossível.

## Experiência do jogador
1. Depois da vitória, o Diário (**"O Núcleo da Maré"**) e o tooltip do núcleo dizem: *"Junte-o a um par de botas de ferro
   e dois Fragmentos de Núcleo numa bancada."* A receita aparece no livro de receitas assim que o núcleo entra no
   inventário.
2. Ele crafta as **Botas do Deslize** (` N ` / `FBF`: Núcleo da Maré em cima; Fragmento, botas de ferro, Fragmento embaixo).
3. O tooltip diz: *"Esquiva no ar: uma vez por salto. Quedas machucam menos."* e mostra os bônus (o vanilla escreve os
   atributos).
4. Ao **calçar** pela primeira vez: dica no chat *"Com as Botas do Deslize você pode esquivar no ar (%s), uma vez por
   salto."* O Diário vira **"Ato 2: Pés de areia"**: *"As botas deslizam sobre o ar como a Maré deslizava sob a areia.
   A Bússola Estelar ainda gira sobre o cânion: o próximo Vestígio não despertou."* (Fim do conteúdo da v0.2, dito no
   mundo.)
5. No ar (pulando, caindo de um penhasco), apertar a esquiva dá o mesmo impulso horizontal, com a distância calibrada
   para o ar (não voa longe). Uma vez por salto; ao tocar o chão, recarrega. Gasta estamina e respeita a espera da
   esquiva normal.
6. Na luta contra a Maré (se voltar a lutar em outro cânion): a esquiva no ar também vale para fugir da Onda e do bote.

## Resultado esperado (critérios de aceite)
- [ ] Atributo `fronteira:air_dashes` (base 0, 0..3) no jogador.
- [ ] `DashAbility.canUse`: no chão como hoje; no ar só se o jogador ainda tem esquivas no ar (usadas < atributo). Nunca
      na água, nadando, planando de élitro, montado ou dormindo (como hoje).
- [ ] Esquiva no ar com velocidade calibrada para o atrito do ar (`CombatTuning.AIR_DASH_DISTANCE_TO_SPEED`), sem
      impulso vertical; conta 1 esquiva no ar usada; recarrega ao tocar o chão.
- [ ] Item `fronteira:slide_boots`: bota de armadura (proteção 2 como a de ferro, durabilidade de ferro, reparo com
      Fragmento de Núcleo), `+1 air_dashes` e `+3 safe_fall_distance` no slot dos pés, raro, resistente a fogo, tooltip.
      Modelo no corpo (camada `humanoid` do equipamento) e ícone.
- [ ] Receita ` N ` / `FBF` + advancement de receita liberado pelo Núcleo da Maré.
- [ ] Textos atualizados: `act2/tide_defeated` e tooltip do Núcleo da Maré com a pista do craft.
- [ ] Objetivo `act2/slide_boots` ao calçar as botas com o objetivo `act2/tide_defeated` (nunca pula nem volta etapa);
      `JournalPath` atualizado; dica `first_slide_boots` (uma vez).
- [ ] Advancement **"Pés de areia"** (calçar as botas) na aba do mod.
- [ ] `roadmap.md`: v0.2 fechada (0012–0014).

## Escopo
- Dentro: atributo, mudança na `DashAbility`, recarga ao tocar o chão, item + material + modelo no corpo + ícone, receita,
  objetivo, dica, advancement, textos, roadmap.
- Fora: deslizar na areia (velocidade em blocos de areia); evolução de habilidades; parry de bolas de fogo; Vestígio 3 e
  a bússola apontando para ele; som próprio da esquiva no ar (usa o da esquiva).

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** Diário e tooltip do núcleo ensinam o craft; receita liberada no livro; tooltip das botas explica o
  efeito; dica ao calçar com a tecla; o Diário fecha a v0.2 dizendo que o próximo Vestígio ainda não despertou.
- **Servidor autoridade:** a esquiva continua sendo uma intenção validada no servidor (`AbilityService`): ele confere
  chão/ar, esquivas no ar restantes, estamina e espera. A contagem mora num attachment só do servidor. `onGround` vem do
  cliente (mesmo limite já aceito pela esquiva no chão). Nenhum pacote novo.
- **Preparado para classes:** o número de esquivas no ar é **atributo** (`air_dashes`); a queda segura usa o atributo
  vanilla; as botas só aplicam `AttributeModifier`. A esquiva continua sendo a `DashAbility`.
- **Performance:** a recarga ao tocar o chão roda no laço por jogador que o `StaminaService` já faz por tick: um
  `getAttached` + `onGround()` (O(1)) e uma escrita só quando muda. O tick das botas (objetivo/dica) confere 1× por
  segundo e só no slot dos pés.
- **Data-driven/i18n:** receita, advancements, modelo do item e do equipamento em JSON; textos em lang; números em
  `CombatTuning`.

## Assets necessários
| Asset | Quem |
|---|---|
| Ícone 16×16 das botas | Claude, por script (`tools/textures/slide_boots_0014.py`, paleta dos Construtores + areia) |
| Textura do equipamento no corpo (`humanoid`, 64×32) | Claude, mesmo script |
| Modelo do item, `equipment/slide_boots.json` | Claude |
| Som | Vanilla (o da esquiva e o equipar de armadura de ferro) |

## Riscos / questões em aberto
- **Distância no ar:** o atrito do ar é bem menor (0,91 contra 0,546 no chão); o fator do ar é calculado e vai ser
  ajustado no teste. A gravidade continua agindo.
- **Combinação com a Cicatriz da Maré** (+20% de distância da esquiva): vale também no ar, de propósito.
- **Caminho do equipamento no corpo** (`textures/entity/equipment/humanoid/`): confirmar no plano.
