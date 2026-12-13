package dev.fronteira.entity.astrolabe;

/** Ataque em andamento do Astrolábio. Viaja para o cliente como 1 byte (o renderer desenha a partir dele). */
public enum AstrolabeAttack {
	NONE,
	/** Aviso das esferas: um anel brilha. */
	ORBS_WINDUP,
	/** Aviso do feixe: linha fina marcando o caminho. */
	BEAM_WINDUP,
	/** Feixe disparando. */
	BEAM_FIRE,
	/** Aviso do golpe: anéis se fecham, núcleo pisca. */
	SLAM_WINDUP,
	/** Instante do golpe (1 tick). */
	SLAM,
	/** Golpe aparado: anéis abertos, núcleo exposto. */
	EXPOSED,
	/** Parado depois de um golpe não aparado. */
	RECOVER;

	private static final AstrolabeAttack[] BY_ID = values();

	public byte id() {
		return (byte) ordinal();
	}

	public static AstrolabeAttack byId(byte id) {
		return id >= 0 && id < BY_ID.length ? BY_ID[id] : NONE;
	}

	public boolean isBeam() {
		return this == BEAM_WINDUP || this == BEAM_FIRE;
	}

	/** Durante estes ataques ele fica parado no ar. */
	public boolean holdsPosition() {
		return this != NONE;
	}
}
