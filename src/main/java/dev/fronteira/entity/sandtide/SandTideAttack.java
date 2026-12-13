package dev.fronteira.entity.sandtide;

/** Ataque em andamento da Maré de Areia. Viaja para o cliente como 1 byte (o renderer anima a partir dele). */
public enum SandTideAttack {
	NONE,
	/** Aviso do leque: linhas ciano no chão. */
	FAN_WINDUP,
	/** Sopro do leque (contínuo). */
	FAN_BLAST,
	/** Aviso da onda: anel ciano em volta dela. */
	WAVE_WINDUP,
	/** Onda se espalhando. */
	WAVE,
	/** Afundando para o bote (invulnerável). */
	DIVE,
	/** Submersa, círculo ciano sob o alvo. */
	BURROW_WINDUP,
	/** Irrompeu (instante do bote). */
	BURST,
	/** Parada depois do bote, antes de voltar para casa. */
	LINGER,
	/** Afundando para voltar ao centro (invulnerável). */
	RETURN,
	/** Esquiva perfeita: máscara caída, toma dano. */
	EXPOSED,
	/** Cansada: exposta por menos tempo. */
	TIRED;

	private static final SandTideAttack[] BY_ID = values();

	public byte id() {
		return (byte) ordinal();
	}

	public static SandTideAttack byId(byte id) {
		return id >= 0 && id < BY_ID.length ? BY_ID[id] : NONE;
	}

	/** Só nestes ela toma dano de jogador. */
	public boolean isVulnerable() {
		return this == EXPOSED || this == TIRED;
	}

	/** Debaixo da areia (o cliente desenha o corpo afundado). */
	public boolean isSubmerged() {
		return this == DIVE || this == BURROW_WINDUP || this == RETURN;
	}
}
