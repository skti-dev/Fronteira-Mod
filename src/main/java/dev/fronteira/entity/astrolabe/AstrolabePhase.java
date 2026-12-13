package dev.fronteira.entity.astrolabe;

/** Fase do Astrolábio. Viaja para o cliente como 1 byte. Só avança (volta a SLEEPING só no reset). */
public enum AstrolabePhase {
	SLEEPING,
	/** Despertando: anéis acelerando, invulnerável. */
	AWAKENING,
	/** Fase 1: núcleo protegido pelos anéis; esferas e feixes. */
	RINGS,
	/** Fase 2 (≤50%): golpe direto; aparar expõe o núcleo; feixes em X. */
	DIRECT,
	/** Fase 3 (≤20%): arena escura, ritmo mais rápido. */
	ECLIPSE;

	/** Cópia única: values() aloca um array novo a cada chamada. */
	private static final AstrolabePhase[] BY_ID = values();

	public byte id() {
		return (byte) ordinal();
	}

	public static AstrolabePhase byId(byte id) {
		return id >= 0 && id < BY_ID.length ? BY_ID[id] : SLEEPING;
	}

	public boolean isFighting() {
		return this == RINGS || this == DIRECT || this == ECLIPSE;
	}
}
