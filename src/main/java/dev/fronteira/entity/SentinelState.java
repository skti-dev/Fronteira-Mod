package dev.fronteira.entity;

/**
 * Estado do Vigia de Pedra. Viaja para o cliente como 1 byte (o cliente só desenha a partir dele).
 */
public enum SentinelState {
	IDLE,
	/** Aviso: olhos acesos, recua, encara o alvo. */
	WINDUP,
	/** Investida em linha reta, direção travada. */
	CHARGE,
	/** Parado depois da investida. */
	RECOVER,
	/** Tonto: bateu numa parede. */
	DAZED,
	/** Atordoado: a investida foi aparada. */
	STUNNED;

	/** Cópia única: values() aloca um array novo a cada chamada. */
	private static final SentinelState[] BY_ID = values();

	public byte id() {
		return (byte) ordinal();
	}

	public static SentinelState byId(byte id) {
		return id >= 0 && id < BY_ID.length ? BY_ID[id] : IDLE;
	}

	/** Olhos acesos (camada emissiva) só no aviso e na investida. */
	public boolean eyesGlowing() {
		return this == WINDUP || this == CHARGE;
	}
}
