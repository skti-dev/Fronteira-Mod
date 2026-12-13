package dev.fronteira.entity.sandtide;

/** Fase da Maré de Areia (spec 0013). Viaja para o cliente como 1 byte. Ela só existe durante a luta. */
public enum SandTidePhase {
	/** Saindo do poço: invulnerável, sem atacar. */
	EMERGING,
	/** Fase 1 (100–50%): leque e onda. */
	TIDE,
	/** Fase 2 (≤50%): leque e bote. */
	BURROW,
	/** Fase 3 (≤20%): tempestade, avisos curtos, leque de 5, bote duplo. */
	STORM,
	/** Afundando para sumir (ninguém na câmara): invulnerável. */
	SINKING;

	private static final SandTidePhase[] BY_ID = values();

	public byte id() {
		return (byte) ordinal();
	}

	public static SandTidePhase byId(byte id) {
		return id >= 0 && id < BY_ID.length ? BY_ID[id] : EMERGING;
	}

	public boolean isFighting() {
		return this == TIDE || this == BURROW || this == STORM;
	}
}
