package dev.fronteira.world;

/** Números da Bússola Estelar (spec 0010). Ajuste aqui, não espalhado pelo código. */
public final class CompassTuning {
	/**
	 * Raio da busca da estrutura-alvo, em SETORES do random_spread (não chunks): 24 × 32 chunks ≈ 12 mil blocos. Cada setor
	 * novo monta o jigsaw do candidato (pode gerar o chunk até STRUCTURE_STARTS); a busca para no primeiro anel com
	 * resultado. Spec 0012, critique ajuste 1.
	 */
	public static final int STRUCTURE_SEARCH_SECTORS = 24;
	/** Abaixo disto o jogador já "está lá" (mensagem de chegada em vez de distância). */
	public static final int HERE_DISTANCE = 48;
	/** Espera entre recalibrações pelo clique direito (3 s). */
	public static final int RECALIBRATE_COOLDOWN_TICKS = 60;
	/** Intervalo para conferir se a bússola calibrada deve avançar o objetivo do Diário. */
	public static final int OBJECTIVE_CHECK_TICKS = 20;
	/** Intervalo para conferir se o jogador chegou ao bioma-alvo. */
	public static final int ARRIVAL_CHECK_TICKS = 20;
	/** Arredondamento da distância mostrada (a amostra tem passo de 64 blocos). */
	public static final int DISTANCE_ROUNDING = 100;

	private CompassTuning() {
	}
}
