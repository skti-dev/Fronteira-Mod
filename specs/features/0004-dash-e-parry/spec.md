# [0004] Dash e parry

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
O pilar "combate com skill" precisa das duas ações básicas: **esquivar** (dash) e **aparar** (parry).
O Vigia de Pedra (0006) e o Astrolábio (0011) dependem delas. A 0002 deixou pronta a base
(`Ability`, `AbilityService`, estamina); falta a primeira habilidade real, a tecla e a rede.
A 0002 também adiou para cá a explicação do que gasta estamina.

## Experiência do jogador
1. Na primeira vez que um monstro o acerta, o chat mostra uma dica com as teclas **reais** dele:
   *"Dica: aperte [V] para esquivar e [R] para aparar um golpe."* + "Diário atualizado"
   (nova anotação **Esquiva e aparar**, para reler quando quiser).
2. **Dash:** aperta a tecla e dá um impulso rápido (~3 blocos) na direção em que está andando (WASD).
   Parado, recua (passo para trás). Só funciona no chão. Som de vento e uma nuvenzinha nos pés.
   Na primeira vez: *"A esquiva gasta estamina (barra ciano acima da fome). Ela volta sozinha."*
3. **Parry:** aperta a tecla e o braço balança. Durante ~0,4 s, um golpe corpo a corpo vindo **da frente**
   é anulado: som metálico, faíscas, o atacante é empurrado e fica lento por 1,5 s.
   Na primeira vez que dá certo: *"Aparou! Apare no instante do golpe para empurrar e atordoar."*
   Acertou? Pode aparar de novo na hora (sem cooldown). Errou o tempo? Leva o golpe e espera 1 s.
4. **Sem estamina:** a ação não sai e a action bar diz *"Estamina insuficiente"*. Na primeira vez, o chat
   explica: *"Sem estamina: espere a barra ciano encher um pouco."*
5. Teclas configuráveis em **Opções > Controles > Fronteira**.

## Resultado esperado (critérios de aceite)
- [x] Habilidades `fronteira:dash` e `fronteira:parry` registradas; `fronteira:none` removida.
- [x] Teclas "Esquivar" (padrão V) e "Aparar" (padrão R) na categoria "Fronteira".
- [x] Tecla envia só a intenção (`UseAbilityPayload(id)`); servidor valida id, cooldown, condição e estamina.
- [x] Dash: chão, direção pelo input de movimento que o servidor já conhece, recua sem input, distância
      pelo atributo `fronteira:dash_distance`. Não funciona nadando, montado, planando, dormindo ou espectador.
- [x] Parry: janela pelo atributo `fronteira:parry_window` (ticks); anula dano corpo a corpo (tag
      `fronteira:parryable`, sem explosão nem thorns) vindo da frente,
      empurra e deixa o atacante lento; feedback de som + partícula visível para todos por perto.
- [x] Custo/cooldown: dash 30 estamina / 0,6 s; parry 15 estamina / 1 s ao errar, **zero ao acertar**.
      Distância, custo e cooldowns do dash e cooldown do parry são atributos (evolução futura).
- [x] Dicas de primeiro uso (uma vez por jogador, salvas): primeiro golpe de monstro, primeiro dash,
      primeiro parry, primeira falta de estamina. Anotação `combat/basics` no Diário.
- [x] Criativo: dash/parry sem gastar estamina (como já é no `StaminaService`).
- [x] Comando de teste `/fronteira hints reset` (operador) para rever as dicas.
- [x] Todo texto em `pt_br` + `en_us`.

## Escopo
- Dentro: 2 habilidades, 2 teclas, 1 payload, resultado detalhado do `AbilityService`, 2 atributos,
  serviço de dicas + campo `hints` no `PlayerData`, anotação no Diário, comando de reset.
- Fora: invulnerabilidade durante o dash (i-frames), aparar projéteis, "parry perfeito" que devolve
  estamina (Lâmina Fendida, 0005), atordoamento real de mobs próprios (Vigia, 0006), dash no ar,
  previsão no cliente (o dash sai com a latência do servidor), config para desligar dicas,
  concessão de habilidades por vocação (todos têm as duas).

## Invariantes
- **Jogador guiado:** dica contextual no primeiro golpe recebido de monstro, mostrando a tecla real
  (`Component.keybind`); dicas de primeiro dash/parry/falta de estamina; anotação permanente no Diário;
  feedback de som/partícula em dash e parry; action bar quando falta estamina.
- **Servidor autoridade:** o payload só carrega o id da habilidade. O servidor confere registro, cooldown,
  `canUse` (chão, vivo, não montado...) e estamina. A direção do dash vem do `Input` que o servidor já
  recebe do vanilla (só booleanos de WASD), nunca de um vetor do cliente. O parry é decidido no evento de
  dano do servidor.
- **Preparado para classes:** atributos `dash_distance`, `dash_cost`, `dash_cooldown`, `parry_window`,
  `parry_cooldown`, lidos por `Ability.staminaCost(player)/cooldownTicks(player)`. Só o custo do parry fica em `CombatTuning`.
- **Performance:** nada novo por tick no servidor. Cliente: 2 `consumeClick()` por tick. Evento de dano:
  `instanceof ServerPlayer` + leitura de attachment (O(1), sem alocação) no caminho comum. Dicas: lista
  pequena, consultada só em eventos raros. Sync do `PlayerData` só quando uma dica é marcada (4 vezes na vida).
- **Data-driven/i18n:** teclas, categoria, atributos, dicas, action bar, anotação e comando via lang.

## Assets necessários
Nenhum novo: sons e partículas vanilla (vento do breeze, bloqueio de escudo, faíscas, nuvem).

## Riscos / questões em aberto
- Distância do dash depende do atrito do chão (gelo vai mais longe); calibrar no teste.
- Latência: o dash aparece ~1 ping depois da tecla. Aceitável em single/LAN; previsão no cliente fica para depois.
- Atordoar = empurrão + lentidão (mobs vanilla). Mobs do mod podem ler um estado "atordoado" de verdade (0006).
- V/R podem conflitar com outros mods; o jogador pode trocar a tecla. (Alt descartado: Alt+Tab; Ctrl esq. = correr.)
- Dicas "desligáveis na config" (visão) ficam para quando existir config.

## Ajustes após o teste do Augusto
- Dash de 4 blocos estava forte: base **3 blocos**, teto do atributo **5** (evolução sobe para 4 e 5).
- Dash mais caro: **30** de estamina (era 20). Evolução reduz o custo (`dash_cost`, mín. 5) ou aumenta a estamina.
- Cooldowns viram atributos com piso de **0,5 s** (10 ticks): `dash_cooldown` (base 0,6 s) e `parry_cooldown` (base 1 s).
- Parry **acertado zera o cooldown** (pode aparar o próximo golpe na hora); errado mantém 1 s.
- Futuro (fora desta spec): **evolução das habilidades** e **dash no ar** como upgrade do dash.
- **Parry de projéteis (bloquear e rebater):** flecha, tridente e projétil de mob (tag `parryable`) vindos da frente
  são anulados. Flecha volta mirando em quem atirou (com o jogador como dono: kill/XP dele). Tridente e projéteis
  que somem ao bater (lhama, shulker) só são bloqueados. A direção "da frente" passa a usar a posição do projétil.
  Sem empurrão/lentidão no atirador (está longe). Cooldown zera do mesmo jeito. Bolas de fogo ficam de fora.
- **Parry conta como hit do jogador:** o atacante aparado guarda o jogador como "último a feri-lo" por 5 s
  (`setLastHurtByPlayer`, mesmo tempo de um golpe vanilla). Morreu nesse tempo (queda, lava...)? Kill, XP e loot são do jogador.
- Testado e aprovado pelo Augusto.
