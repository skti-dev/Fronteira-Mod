package dev.fronteira.entity.sandtide;

/**
 * Números da Maré de Areia num lugar só (spec 0013). Tempos em ticks (20 = 1 s), distâncias em blocos.
 * Arrays por fase: [maré, bote, tempestade].
 */
public final class SandTideTuning {
	// Atributos.
	public static final double MAX_HEALTH = 300.0;
	public static final double ARMOR = 6.0;
	public static final double ATTACK_DAMAGE = 8.0;
	public static final double FOLLOW_RANGE = 32.0;
	public static final int XP = 120;
	/** Multiplayer: +50% de vida máxima por lutador além do primeiro (como o Astrolábio). */
	public static final double HEALTH_PER_EXTRA_FIGHTER = 0.5;
	public static final int MAX_SCALED_FIGHTERS = 4;

	// Fases (fração da vida máxima).
	public static final float BURROW_THRESHOLD = 0.5F;
	public static final float STORM_THRESHOLD = 0.2F;

	// Arena (a partir da casa: onde ela nasceu, 1 acima do piso).
	public static final double ARENA_RADIUS = 12.0;
	public static final double ARENA_MARGIN = 2.0;
	public static final double ARENA_HEIGHT = 12.0;
	public static final int EMERGE_TICKS = 50;
	public static final int SINK_TICKS = 30;
	/** Sem ninguém na câmara por este tempo: afunda e some. */
	public static final int RESET_TICKS = 200;
	public static final int SLOW_CHECK_INTERVAL = 20;

	// Ritmo.
	public static final int[] PAUSE_TICKS = {30, 25, 18};
	/** Ataques sem ser exposta até cansar. */
	public static final int TIRE_AFTER = 4;
	public static final int[] EXPOSED_TICKS = {60, 60, 40};
	public static final int TIRED_TICKS = 40;

	// Leque.
	public static final int[] FAN_WINDUP_TICKS = {20, 20, 15};
	public static final int FAN_BLAST_TICKS = 10;
	public static final int[] FAN_LINES = {3, 3, 5};
	/** Ângulo entre linhas vizinhas (radianos, ~22°). */
	public static final double FAN_SPREAD = 0.38;
	public static final double FAN_HALF_WIDTH = 0.8;
	public static final double FAN_LENGTH = ARENA_RADIUS + 1.0;
	public static final float FAN_DAMAGE = 6.0F;
	public static final double FAN_PUSH = 0.6;

	// Onda.
	public static final int WAVE_WINDUP_TICKS = 20;
	public static final double WAVE_START_RADIUS = 2.0;
	public static final double WAVE_SPEED = 0.4;
	public static final double WAVE_HALF_BAND = 0.75;
	public static final float WAVE_DAMAGE = 6.0F;
	public static final double WAVE_PUSH = 0.8;
	public static final double WAVE_LAUNCH = 0.35;

	// Bote.
	public static final int DIVE_TICKS = 10;
	public static final int[] BURROW_WINDUP_TICKS = {20, 20, 15};
	public static final double BURST_RADIUS = 2.5;
	public static final float BURST_DAMAGE = 10.0F;
	public static final double BURST_LAUNCH = 0.8;
	public static final int LINGER_TICKS = 20;
	public static final int RETURN_TICKS = 10;
	/** Fase 3: botes seguidos. */
	public static final int STORM_BURSTS = 2;

	// Esquiva perfeita.
	/** O dash precisa ter sido nestes últimos ticks antes do golpe. */
	public static final int PERFECT_WINDOW = 10;
	/** Folga ao conferir se a posição do dash estava dentro da área. */
	public static final double PERFECT_SLACK = 0.5;

	// Altura do acerto (pés do jogador em relação à casa).
	public static final double HIT_MIN_DY = -1.5;
	public static final double HIT_MAX_DY = 2.5;

	// Partículas.
	public static final int TELEGRAPH_INTERVAL = 5;
	public static final int STORM_PARTICLE_INTERVAL = 10;

	private SandTideTuning() {
	}

	/** Índice da fase nos arrays acima. */
	static int index(SandTidePhase phase) {
		return switch (phase) {
			case BURROW -> 1;
			case STORM -> 2;
			default -> 0;
		};
	}
}
