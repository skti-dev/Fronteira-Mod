package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Unit;

/**
 * Componentes de item do mod. Um componente é um "campo" guardado no ItemStack (como um atributo de um objeto JSON):
 * salvo com o mundo e, se sincronizado, visível no cliente (ex.: para trocar a textura via modelo condicional).
 */
public final class ModDataComponents {
	/**
	 * Lâmina Fendida carregada por um parry certo. Unit = só presença/ausência (sem valor).
	 * ignoreSwapAnimation: carregar/gastar não faz a espada "abaixar e subir" na mão.
	 */
	public static final DataComponentType<Unit> BLADE_CHARGE = register("blade_charge",
		b -> b.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC).ignoreSwapAnimation());

	private ModDataComponents() {
	}

	private static <T> DataComponentType<T> register(String name, UnaryOperator<DataComponentType.Builder<T>> builder) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Fronteira.id(name), builder.apply(DataComponentType.builder()).build());
	}

	/** Força o carregamento da classe (os campos estáticos registram). Chamar antes de ModItems. */
	public static void init() {
	}
}
