# Crítica — [0012] Cânion das Dunas · 2026-11-20

**Veredito: GO com ajustes** · Confiança: **alta** nas APIs, **média** no custo da busca da bússola (medir no teste).

Um subagente verificou as 10 premissas de API nas fontes do 26.1.2. Todas existem. Os ajustes abaixo **já foram
aplicados** em `plan.md` e `spec.md`.

## Ajustes aplicados
1. **Raio da busca é em setores, não em chunks** (`ChunkGenerator.java:169-189`). 100 setores × 32 chunks ≈ 51 mil
   blocos; cada setor novo monta o jigsaw e pode gerar o chunk até `STRUCTURE_STARTS` (`ChunkGenerator.java:292`). O
   raio caiu para **24 setores** (≈ 12 mil blocos), com tempo no log `debug`. Era um travamento escondido (performance).
2. **`use_expansion_hack` é obrigatório** no codec do jigsaw (`JigsawStructure.java:43`); sem ele o datapack falha ao
   carregar. Adicionado, junto com `liquid_settings`, à lista do `dune_canyon.json`.
3. **O `verify` da 0007 ignora jigsaws horizontais** (`buried_observatory_0007.py:426-429`): passaria em silêncio. O
   script novo confere as faces horizontais e a altura dos pares ligados.
4. **Caixa do sopro**: não depender do `BlockEntity.setBlockState` (`@Deprecated`); guardar o `FACING` usado e recalcular
   se mudou.
5. **Teto do corredor sem frestas**: areia do deserto em cima cairia para dentro numa atualização de bloco.
6. **Bússolas antigas** (miravam o deserto): o texto de `dunes_reached` manda recalibrar. Antes, o jogador podia ficar
   seguindo uma agulha velha sem pista.
7. `max_distance_from_center` 80 → 96 (portal + corredor + câmara ≈ 74 blocos a partir do centro do portal; margem).

## Dimensões
- **Experiência:** OK. Bússola → deserto → obeliscos → entrada → armadilhas com 1 s de aviso ciano→branco + som, ritmo
  fixo em onda, tutorial com pausa → câmara com fim dito no mundo. O dash não tem invencibilidade: "esquivar" aqui é
  cruzar no intervalo; o texto da dica diz isso, não promete atravessar o sopro.
- **Servidor autoridade:** OK. Tudo em ticker de servidor/serviço; nenhum pacote novo.
- **Classes:** OK. Números do Respiradouro em `CanyonTuning` (ambiente, não jogador).
- **Performance:** OK depois do ajuste 1. Ticker: um módulo por tick, trabalho em 5 de 60 ticks e só com jogador perto;
  sem `getEntities`; caixa e partículas constantes; 1 `DamageSource` por sopro que acerta.
- **Dados/i18n:** OK. Worldgen, tags, dano, loot e advancements em JSON; textos em lang.
- **Escopo / tasks↔plano:** coerentes. As tarefas T1–T17 cobrem todos os arquivos do plano.

## Riscos que ficam
- Custo real da busca longe de deserto (medir; baixar para 16 se engasgar).
- Primeira ligação **horizontal** de jigsaw no projeto: validar com `/place structure` antes do teste longo.
- Areia/dunas cobrindo a rampa do portal com `terrain_adaptation: none`.
