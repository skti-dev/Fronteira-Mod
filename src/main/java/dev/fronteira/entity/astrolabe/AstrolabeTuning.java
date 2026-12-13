package dev.fronteira.entity.astrolabe;

/**
 * Números do Astrolábio num lugar só, para calibrar no teste (spec 0008).
 * Tempos em ticks (20 = 1 s), distâncias em blocos. Arrays por fase: [anéis, direto, eclipse].
 */
public final class AstrolabeTuning {
	// Atributos.
	public static final double MAX_HEALTH = 260.0;
	public static final double ARMOR = 8.0;
	public static final double ATTACK_DAMAGE = 10.0;
	public static final double FOLLOW_RANGE = 32.0;
	public static final int XP = 100;
	/** Multiplayer (0011): +50% de vida máxima por lutador além do primeiro. */
	public static final double HEALTH_PER_EXTRA_FIGHTER = 0.5;
	/** Conta no máximo este número de lutadores na escala (×2,5 com 4). */
	public static final int MAX_SCALED_FIGHTERS = 4;

	// Fases (fração da vida máxima).
	public static final float DIRECT_THRESHOLD = 0.5F;
	public static final float ECLIPSE_THRESHOLD = 0.2F;

	// Arena (medida a partir da casa: o bloco onde ele nasceu, no nível do piso + 1).
	public static final double ARENA_RADIUS = 12.0;
	/** Folga além do raio para contar como "na arena" (barra, objetivo, alvo). */
	public static final double ARENA_MARGIN = 2.0;
	public static final double ARENA_HEIGHT = 13.0;
	/** Distância horizontal da casa que desperta o Astrolábio. */
	public static final double WAKE_DISTANCE = 7.0;
	public static final int AWAKENING_TICKS = 40;
	/** Sem nenhum alvo válido na arena por este tempo: cura e volta a dormir. */
	public static final int RESET_TICKS = 200;
	/** Intervalo da checagem lenta (presença, objetivo, barra, escuridão). */
	public static final int SLOW_CHECK_INTERVAL = 20;

	// Voo (altura acima da casa) e velocidade.
	public static final double SLEEP_HEIGHT = 0.6;
	public static final double RINGS_HEIGHT = 4.0;
	public static final double DIRECT_HEIGHT = 0.6;
	public static final double FLY_SPEED = 0.12;
	public static final double CHASE_SPEED = 0.09;
	/** Não sai deste raio a partir da casa (fica longe das paredes). */
	public static final double LEASH_RADIUS = 9.0;

	// Ritmo.
	public static final int[] PAUSE_TICKS = {40, 30, 20};
	/** Fases 2–3: se o alvo foge do golpe por este tempo, dispara um feixe. */
	public static final int CHASE_BEAM_TICKS = 60;

	// Esferas (fase 1).
	public static final int ORBS_WINDUP_TICKS = 15;
	public static final int ORBS_MAX_ALIVE = 3;
	public static final float ORB_SPEED = 0.5F;
	public static final float ORB_SPREAD = 6.0F;
	public static final float ORB_DAMAGE = 5.0F;
	/** Dano da esfera quando um jogador a rebate (aparou). */
	public static final float ORB_REBOUND_DAMAGE = 14.0F;
	public static final int ORB_LIFETIME = 100;

	// Feixe.
	public static final int[] BEAM_WINDUP_TICKS = {25, 25, 15};
	public static final int BEAM_FIRE_TICKS = 10;
	public static final double BEAM_HALF_WIDTH = 0.8;
	/** Altura do feixe acima da casa (peito do jogador em pé). */
	public static final double BEAM_HEIGHT = 1.2;
	/** Meio comprimento (do centro até a parede). */
	public static final double BEAM_LENGTH = ARENA_RADIUS + 1.0;
	public static final float BEAM_DAMAGE = 8.0F;

	// Golpe (fases 2–3).
	public static final int[] SLAM_WINDUP_TICKS = {20, 20, 15};
	public static final double SLAM_RANGE = 3.5;
	public static final float SLAM_DAMAGE = 10.0F;
	public static final double SLAM_KNOCKBACK = 1.0;
	public static final int[] EXPOSED_TICKS = {50, 50, 35};
	public static final int RECOVER_TICKS = 20;

	private AstrolabeTuning() {
	}

	/** Índice da fase nos arrays acima (dormindo/despertando usam o da fase 1). */
	static int index(AstrolabePhase phase) {
		return switch (phase) {
			case DIRECT -> 1;
			case ECLIPSE -> 2;
			default -> 0;
		};
	}
}
