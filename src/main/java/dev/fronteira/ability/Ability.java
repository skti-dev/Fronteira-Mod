package dev.fronteira.ability;

import net.minecraft.server.level.ServerPlayer;

/**
 * Uma ação especial do jogador (dash, parry...). Tudo roda no servidor.
 * Custo e cooldown recebem o jogador para que atributos, relíquias e vocações possam alterá-los.
 * Para usar, sempre passe por {@link AbilityService#tryUse}: ele valida cooldown, condição e estamina.
 */
public interface Ability {
	/** Estamina gasta ao usar. */
	float staminaCost(ServerPlayer player);

	/** Ticks até poder usar de novo (20 ticks = 1 s). */
	int cooldownTicks(ServerPlayer player);

	/** Condições extras (ex.: estar no chão). Chamado antes de gastar estamina. */
	default boolean canUse(ServerPlayer player) {
		return true;
	}

	/** Efeito da habilidade. Só é chamado depois que todas as validações passaram. */
	void execute(ServerPlayer player);
}
