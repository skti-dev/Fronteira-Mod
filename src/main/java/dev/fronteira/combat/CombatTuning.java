package dev.fronteira.combat;

/**
 * Valores-base de combate que (ainda) não são atributos. Ficam num lugar só para calibrar no teste.
 * Os números que a evolução/classes vão mexer (distância, custo e cooldowns) são atributos em ModAttributes.
 */
public final class CombatTuning {
	/**
	 * Converte "blocos" em velocidade inicial. No chão a velocidade é multiplicada por ~0,546 a cada tick
	 * (atrito 0,6 × 0,91), então a distância total ≈ v / (1 − 0,546). Logo v ≈ distância × 0,454.
	 */
	public static final double DASH_DISTANCE_TO_SPEED = 0.454;

	/**
	 * O mesmo para a esquiva no ar (Botas do Deslize, 0014). No ar só o arrasto de 0,91 freia, então pela conta seria
	 * ~0,09; a gravidade puxa para o chão antes disso, por isso um pouco mais. Ajustar no teste.
	 */
	public static final double AIR_DASH_DISTANCE_TO_SPEED = 0.12;

	/** Botas do Deslize (0014): esquivas no ar a mais e blocos de queda segura a mais. */
	public static final double SLIDE_BOOTS_AIR_DASHES = 1.0;
	public static final double SLIDE_BOOTS_SAFE_FALL = 3.0;

	/** Estamina gasta por um parry (acertando ou não). */
	public static final float PARRY_COST = 15f;
	/** Produto escalar mínimo entre o olhar e a direção do atacante. 0 = qualquer coisa à frente (180°). */
	public static final double PARRY_MIN_DOT = 0.0;
	/** Força do empurrão no atacante aparado (o knockback de uma espada sem encantamento é ~0,4). */
	public static final double PARRY_KNOCKBACK = 0.8;
	/** "Atordoamento" em mobs vanilla: lentidão por 1,5 s. */
	public static final int PARRY_STUN_TICKS = 30;
	public static final int PARRY_STUN_AMPLIFIER = 1;
	/** Por quanto tempo o atacante aparado "lembra" do jogador para dar o kill a ele (100 = mesmo valor de um golpe vanilla). */
	public static final int PARRY_KILL_CREDIT_TICKS = 100;

	/** Dano extra do golpe da Lâmina Fendida carregada (propriedade da arma, como o dano de uma espada). */
	public static final float CLEFT_BLADE_CHARGED_BONUS = 5f;
	/** Estamina máxima a mais com o Amuleto de Fôlego na mão secundária (vira AttributeModifier no item). */
	public static final double BREATH_AMULET_STAMINA = 25.0;
	/** Ticks a mais na janela do parry com a Lente Orbital na mão secundária (base 8; vira AttributeModifier no item). */
	public static final double ORBITAL_LENS_PARRY_WINDOW = 4.0;
	/** Estamina por segundo a mais com o Pingente Lunar na mão secundária (base 20; vira AttributeModifier no item). */
	public static final double LUNAR_PENDANT_STAMINA_REGEN = 5.0;

	private CombatTuning() {
	}
}
