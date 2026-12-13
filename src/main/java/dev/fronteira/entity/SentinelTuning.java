package dev.fronteira.entity;

/**
 * Números do Vigia de Pedra num lugar só, para calibrar no teste (spec 0006).
 * Tempos em ticks (20 = 1 s), distâncias em blocos.
 */
public final class SentinelTuning {
	// Atributos (viram AttributeSupplier em StoneSentinel.createAttributes).
	public static final double MAX_HEALTH = 30.0;
	public static final double ARMOR = 6.0;
	/** Dano do soco comum (fraco, sem aviso especial). */
	public static final double ATTACK_DAMAGE = 4.0;
	public static final double MOVEMENT_SPEED = 0.22;
	/** 0,5: com 0,8 o empurrão do parry no soco cairia para 20%. */
	public static final double KNOCKBACK_RESISTANCE = 0.5;
	public static final double FOLLOW_RANGE = 20.0;
	public static final double STEP_HEIGHT = 1.0;
	public static final int XP = 10;

	// Investida.
	/** Intervalo entre checagens de "posso investir?" (performance). */
	public static final int CHARGE_CHECK_INTERVAL = 10;
	public static final double CHARGE_MIN_DISTANCE = 4.0;
	public static final double CHARGE_MAX_DISTANCE = 12.0;
	/** Diferença de altura máxima até o alvo (investir em quem está num barranco não faz sentido). */
	public static final double CHARGE_MAX_HEIGHT_DIFF = 2.5;
	/** Aviso (olhos acesos + recuo) antes de investir: o tempo de reação do jogador. */
	public static final int WINDUP_TICKS = 20;
	/** Ticks do recuo no começo do aviso e a velocidade dele (blocos/tick). */
	public static final int RECOIL_TICKS = 5;
	public static final double RECOIL_SPEED = 0.15;
	public static final int CHARGE_MAX_TICKS = 15;
	public static final double CHARGE_SPEED = 0.8;
	/** Folga da caixa na checagem de acerto da investida. */
	public static final double CHARGE_HIT_MARGIN = 0.2;
	public static final float CHARGE_DAMAGE = 9.0F;
	public static final double CHARGE_KNOCKBACK = 1.2;
	/** Parado depois de uma investida que acertou ou errou. */
	public static final int RECOVER_TICKS = 20;
	/** Tonto depois de bater numa parede. */
	public static final int DAZED_TICKS = 30;
	/** Atordoado depois de ter a investida aparada. */
	public static final int STUNNED_TICKS = 40;
	/** Espera entre o fim de uma investida e a próxima. */
	public static final int RECHARGE_TICKS = 100;

	private SentinelTuning() {
	}
}
