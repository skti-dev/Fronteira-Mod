package dev.fronteira.block;

import dev.fronteira.registry.ModItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

/**
 * Entalhe de um Pedestal do Mural (spec 0009): o sol nascendo (leste, Aurora), no alto (sul, Zênite) ou se pondo
 * (oeste, Ocaso). Cada um aceita só o seu fragmento.
 */
public enum PedestalSun implements StringRepresentable {
	DAWN("dawn", 1),
	ZENITH("zenith", 2),
	DUSK("dusk", 4);

	/** Máscara com os 3 sóis (selo completo). */
	public static final int ALL = 7;

	private final String name;
	private final int bit;

	PedestalSun(String name, int bit) {
		this.name = name;
		this.bit = bit;
	}

	public int bit() {
		return this.bit;
	}

	/** Fragmento que encaixa neste entalhe (por método: os itens são registrados depois dos blocos). */
	public Item fragment() {
		return switch (this) {
			case DAWN -> ModItems.MURAL_FRAGMENT_DAWN;
			case ZENITH -> ModItems.MURAL_FRAGMENT_ZENITH;
			case DUSK -> ModItems.MURAL_FRAGMENT_DUSK;
		};
	}

	/** Chave de tradução da descrição do entalhe ("o sol nascendo"...). */
	public String carvingKey() {
		return "block.fronteira.mural_pedestal.carving." + this.name;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}
}
