package dev.fronteira.player;

/**
 * Última esquiva do jogador (spec 0013): tick do servidor e posição de onde ela saiu (antes do impulso). Gravada pela
 * {@link dev.fronteira.ability.DashAbility} no servidor; a Maré de Areia usa para reconhecer a esquiva perfeita.
 * Não é salva nem sincronizada.
 */
public record DashMark(int tick, double x, double z) {
}
