# [0002] Fundação do jogador

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
Dash, parry, relíquias, cicatrizes e classes dependem de uma base comum: **onde mora o estado do
jogador**, **como os números dele são modificados** e **como ações especiais são registradas**.
Se isso não nascer certo agora, cada feature vai inventar seu próprio jeito e as classes viram retrabalho.

## Experiência do jogador
1. O jogador joga normalmente; nada muda até ele gastar estamina.
2. Quando a estamina é gasta (nesta feature: só pelo comando de teste), uma **barra ciano fina** aparece
   acima da barra de fome, desce na hora e se recupera de forma suave depois de um instante.
3. Cheia de novo, a barra some depois de ~2 s, para não poluir a tela.
4. Ao morrer, a estamina volta cheia. Ao sair e entrar no mundo, o valor é mantido.

## Resultado esperado (critérios de aceite)
- [x] Atributos `fronteira:max_stamina` (padrão 100) e `fronteira:stamina_regen` (padrão 20/s) existem no jogador
      e funcionam com `/attribute` (ex.: `/attribute @s fronteira:max_stamina base set 150`).
- [x] Estamina persistente por jogador, sincronizada **só para o próprio jogador** e **só quando muda**.
- [x] Gastar estamina inicia um atraso de recuperação (1 s); depois recupera pela taxa do atributo.
- [x] Se o máximo diminuir (ex.: modificador removido), a estamina atual é limitada ao novo máximo.
- [x] HUD: barra de estamina acima da fome, interpolada suavemente, oculta quando cheia há ~2 s.
- [x] Registro `fronteira:ability` + interface `Ability` + serviço `AbilityService.tryUse` (custo + cooldown,
      tudo no servidor). Nenhuma habilidade concreta ainda.
- [x] `PlayerData` (dados frios) com a vocação atual, padrão `fronteira:adventurer`, persistente e mantida após a morte.
- [x] Comando de teste `/fronteira stamina spend <n>` (só operadores) para validar barra e recuperação.
- [x] Nomes dos atributos traduzidos (`pt_br`/`en_us`).

## Escopo
- Dentro: atributos, estado (estamina + PlayerData), serviço de estamina, registro e serviço de habilidades, HUD, comando de teste.
- Fora: dash/parry e keybinds (0004), dicas de primeiro uso (0004), vocações data-driven (v0.5), cicatrizes (0008).

## Invariantes
- **Jogador guiado:** a barra aparece só quando a estamina importa, no lugar que o jogador já olha (barras de status).
  A explicação do que gasta estamina vem com a primeira habilidade (0004), via dica de primeiro uso.
- **Servidor autoridade:** estamina só é alterada no servidor (`StaminaService`). O cliente apenas lê o valor
  sincronizado. Habilidades passam por `AbilityService.tryUse` no servidor. Não há pacote cliente→servidor nesta feature.
- **Preparado para classes:** máximo e recuperação são **atributos** (modificáveis por relíquia, cicatriz ou vocação).
  Ações especiais entram como `Ability` registrada. A vocação já existe no `PlayerData`.
- **Performance:** recuperação roda a cada **5 ticks** (4×/s), O(jogadores), sem alocação.
  Sync só quando o valor muda (≈4 pacotes/s **apenas enquanto recupera**; zero quando cheia).
  HUD sem alocação por frame; interpolação no cliente deixa a barra suave mesmo com poucos pacotes.
  Dado quente (estamina) separado do dado frio (`PlayerData`) para que o sync frequente seja minúsculo.
- **Data-driven/i18n:** nomes de atributos e mensagens do comando via lang. Valores padrão nos atributos.

## Assets necessários
Nenhuma textura: a barra é desenhada com retângulos (cores da paleta em `arte.md`).

## Riscos / questões em aberto
- Posição da barra pode conflitar com mods de HUD; usamos o registro de altura de barras da Fabric para empilhar corretamente.
- Comando de teste fica no jar final; aceitável por exigir operador. Reavaliar na v0.1.

## Notas da implementação
- Habilidade neutra `fronteira:none` registrada porque o Minecraft exige registros não vazios. Remover na 0004.
- Testado no jogo pelo Augusto: barra, recuperação, atributos, persistência, morte e bolhas de ar ok.
