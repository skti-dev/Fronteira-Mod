# Crítica — [0009] Segredo da lua cheia

- Data: 2026-11-19 · Confiança: **alta** · Veredito: **GO com ajustes** (ajustes já aplicados no `plan.md`)

## Premissas de API (subagente leitor, fontes do 26.1.2 + javap da Fabric)
Todas confirmadas, com estas correções:
1. `lightLevel(3)` não existe → `lightLevel(s -> 3)`. **Aplicado.**
2. `MOON_PHASE` é atributo **posicional**: `getDimensionValue` quebra o contrato (lança exceção com
   `IS_RUNNING_IN_IDE`). Usar `getValue(MOON_PHASE, pos)` como todo o vanilla (`ServerLevel:684`). **Aplicado.**
3. `useWithoutItem` do pedestal precisa devolver `SUCCESS` no servidor (com `PASS` o servidor coloca o bloco da mão e o
   cliente não). `LunarSealBlock` precisa sobrescrever `rotate`/`mirror` (o `BaseEntityBlock` não tem). **Aplicado.**
4. Relógio e fase da lua chegam ao cliente (`ClientLevel.clockManager`, `handleSetTime`): sem fallback. Janela da noite
   bate com o vanilla (`nightStart 12600`, `nightEnd 23401`, `Timelines:40`); a fase muda só à meia-noite do relógio
   (hora 0), então a noite inteira é uma fase só. `/time set 13000` = noite de lua cheia. **Aplicado no roteiro.**

## Dimensões
- **Experiência:** cadeia de pistas completa (tooltip → entalhes → anotação com contagem → partículas → aviso no chat →
  "falta a luz certa"). Ponto fraco: partículas por `animateTick` são esparsas (cada bloco é sorteado poucas vezes por
  segundo); ajustar a quantidade no teste.
- **Servidor autoridade:** sem payload novo; tudo no servidor. Cliente só desenha e conta noites.
- **Classes:** Pingente por `AttributeModifier` em `stamina_regen`. OK.
- **Performance:** ticker do selo O(jogadores) a cada 20 ticks e só com o chunk carregado; serviço O(1) a cada 20 ticks;
  busca do selo e BFS das barreiras só em clique/abertura (uma vez). Pedestal sem entidade de bloco. OK.
- **Dados/i18n:** todas as mensagens em lang; tags em JSON com `replace: false`. OK.
- **Segurança do segredo (pedido no kickoff):** a casca inquebrável sozinha não bastava: a fruta do coro teleporta
  ±8 blocos para qualquer espaço livre com chão, e o corredor fica a menos que isso da arena. Corrigido com
  **barreiras no interior até a abertura** + Mural que só funciona com o selo aberto. **Aplicado.**
- **Escopo / tasks↔plano:** tarefas cobrem o plano; a DoD inclui teste do Augusto.

## Riscos que ficam
- Observatórios já gerados não ganham o segredo (só chunks novos ou `/place`).
- Dormir na noite de lua cheia longe do Observatório perde aquela noite (a contagem do Diário deixa claro).
- Aviso no chat dispara uma vez ao carregar o mundo já em noite de lua cheia (aceitável).
