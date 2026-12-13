# Crítica — [0004] Dash e parry

- Confiança: **alta**
- Veredito: **GO com ajustes** (ajustes já aplicados em spec/plan/tasks)

## Ajustes (aplicados)
1. **Filtro de golpe corpo a corpo vazava.** `getEntity()==getDirectEntity()` + `!BYPASSES_SHIELD` aceitava explosão
   de creeper (`Explosion.java:17-23`, `DamageSources.java:270`) e thorns (`DamageSources.java:262`).
   → tag data-driven `fronteira:parryable` (`mob_attack`, `mob_attack_no_aggro`, `player_attack`, `mace_smash`).
2. **Sentido do knockback e PvP.** `LivingEntity.knockback` subtrai o vetor (`LivingEntity.java:1613-1617`):
   usar `(player − attacker)`. `knockback` não sincroniza o próprio jogador atacante → `attacker.hurtMarked = true`.
3. **`DASH_LIFT` quebrava a fórmula** (atrito no ar 0,91 vs chão 0,546, ~50–60% a mais). → `DASH_LIFT = 0`.

## Notas (confirmadas)
- `ALLOW_DAMAGE` injeta em `hurtServer` no `isSleeping()`: depois de criativo/invulnerável/Pacífico e antes do
  escudo e do `invulnerableTime`. Parry nunca dispara em criativo; pode "aparar" golpe que o vanilla ignoraria. Aceito.
- Retornar `false`: `Mob.doHurtTarget` pula knockback/pós-efeitos. Sem efeito colateral relevante.
- `AFTER_DAMAGE` é `TAIL`, só com o alvo vivo; `blocked` = escudo. Dica `combat_basics` funciona.
- Impulso aplicado no cliente (`ClientPacketListener:632-637`); checagem de velocidade desconta `deltaMovement`
  (`ServerGamePacketListenerImpl:1090`). Teto de `dash_distance` baixado para 16.
- `getLastClientMoveIntent()` já existe (`ServerPlayer.java:2182`): usar em vez de reimplementar.
- Receptor da Fabric roda na thread principal, mesma fila do pacote de input: ordem preservada.
- Tecla do dash trocada para V pelo Augusto no gate (Alt+Tab; Ctrl esq. = correr). Nenhum bind vanilla em V/R.
- Remover `fronteira:none` é seguro (cooldowns não são salvos).
- Tasks: faltavam init no entrypoint e chaves da anotação → adicionados.
- `COOLDOWN`/`UNAVAILABLE` sem feedback: decisão registrada no plano, revisar após o teste.

## Dimensões
| Dimensão | Resultado |
|---|---|
| Experiência | ok: dica no 1º golpe com tecla real, 1º uso, Diário, som/partícula |
| Servidor autoridade | ok: payload só com id; direção pelo input vanilla; parry no evento de dano |
| Classes | ok: `dash_distance`/`parry_window` atributos; custo/cooldown via métodos com jogador |
| Performance | ok: sem tick novo; evento de dano sai no `instanceof`; payload estático |
| Dados/i18n | ok: tag de dano em JSON; todo texto em lang |
