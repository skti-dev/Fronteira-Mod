package dev.fronteira.world;

/** Números do Cânion das Dunas (spec 0012): Respiradouros e Coração de Areia. Ajuste aqui, não espalhado pelo código. */
public final class CanyonTuning {
	/** Ciclo do Respiradouro: aviso (1 s) + sopro (0,5 s) + calma (1 s). Teste do Augusto: 3 s com sopro de 1 tick era fácil. */
	public static final int CYCLE_TICKS = 50;
	/** Aviso antes do sopro (1 s): a boca brilha ciano e puxa o ar. Não encurtar: é a telegrafia. */
	public static final int WARN_TICKS = 20;
	/** Duração do sopro: a linha fere e empurra durante todo esse tempo (não é mais um golpe de 1 tick). */
	public static final int BLAST_TICKS = 10;
	/** Intervalo entre os envios de partícula do aviso e do sopro. */
	public static final int WARN_PARTICLE_INTERVAL = 5;
	/** Atraso por degrau de DELAY (0..3): monta a onda nos grupos de 4 (4 × 12 cabe no ciclo de 50). */
	public static final int WAVE_STEP_TICKS = 12;
	/** Só faz algo com um jogador a até esta distância (blocos). */
	public static final double ACTIVE_RADIUS = 12.0;
	/** A dica/tutorial abre para quem está a até esta distância no aviso. */
	public static final double HINT_RADIUS = 8.0;
	/** Alcance do sopro à frente da boca (blocos). */
	public static final double BLAST_LENGTH = 5.0;
	/** Meia largura da linha do sopro (1 bloco de largura). */
	public static final double BLAST_HALF_WIDTH = 0.5;
	/** Altura da linha do sopro, a partir da base do Respiradouro (o bloco fica na altura dos pés). */
	public static final double BLAST_HEIGHT = 2.0;
	/** Dano do sopro (4 = 2 corações; a invencibilidade de 10 ticks do vanilla evita somar vários no mesmo sopro). */
	public static final float BLAST_DAMAGE = 4.0f;
	/** Empurrão horizontal na direção do sopro (aplicado a cada tick em que o jogador está na linha). */
	public static final double BLAST_KNOCKBACK = 0.3;
	/** Empurrão vertical (tira o jogador do chão um pouco). */
	public static final double BLAST_KNOCKBACK_UP = 0.2;
	/** Coração de Areia: intervalo entre as checagens de jogador perto. */
	public static final int HEART_CHECK_TICKS = 20;
	/** Coração de Areia: distância horizontal para "chegar ao fundo". */
	public static final double HEART_RADIUS = 8.0;
	/** Coração de Areia: diferença de altura máxima. */
	public static final double HEART_HEIGHT = 6.0;
	/** Entrada no cânion: intervalo entre as checagens. */
	public static final int ENTRY_CHECK_TICKS = 20;

	private CanyonTuning() {
	}
}
