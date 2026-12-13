package dev.fronteira.world;

/** Números do segredo da lua cheia (spec 0009). Tempos em ticks (20 = 1 s), distâncias em blocos. */
public final class SecretTuning {
	/** Janela da noite na hora do dia (mesma do vanilla: Creaking acorda em 12600, noite acaba em 23401). */
	public static final int NIGHT_START = 12600;
	public static final int NIGHT_END = 23400;
	public static final int DAY_LENGTH = 24000;

	/** O selo e o aviso da lua trabalham a cada segundo. */
	public static final int CHECK_INTERVAL_TICKS = 20;

	/** Distância horizontal do selo em que o jogador "percebe" o segredo (cobre a arena, raio 12 a partir do centro). */
	public static final double DISCOVER_RADIUS = 20.0;
	/** Diferença de altura máxima para isso (não pega o andar 1, que fica uns 14 blocos acima). */
	public static final double DISCOVER_HEIGHT = 8.0;

	/**
	 * Até onde um pedestal (ou o mural) procura o selo do seu Observatório. No greybox o pedestal mais longe (Zênite, no
	 * nicho oposto à porta) fica a ~24 blocos: 32 dá folga (o script da estrutura confere). Ainda ≤ 5×5 chunks.
	 */
	public static final int SEAL_SEARCH_RADIUS = 32;
	/** Quem está a esta distância do selo lê a mensagem da abertura. */
	public static final double ANNOUNCE_RADIUS = 32.0;
	/** Máximo de barreiras apagadas na abertura (o Cofre do greybox tem bem menos). */
	public static final int MAX_BARRIERS = 512;

	private SecretTuning() {
	}
}
