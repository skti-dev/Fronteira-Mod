package dev.fronteira.ability;

/** Resultado de {@link AbilityService#tryUse}: quem chamou decide o feedback (ex.: avisar falta de estamina). */
public enum AbilityResult {
	/** Validou tudo e executou. */
	USED,
	/** Ainda em cooldown. */
	COOLDOWN,
	/** Condição da habilidade não atendida (ex.: dash fora do chão). */
	UNAVAILABLE,
	/** Estamina insuficiente. */
	NO_STAMINA,
	/** Habilidade não registrada. */
	UNKNOWN
}
