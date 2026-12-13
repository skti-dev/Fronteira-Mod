package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/**
 * Atributos do jogador. Todo número de gameplay do jogador mora aqui (invariante: preparado para classes):
 * relíquias, cicatrizes e vocações alteram estes valores com AttributeModifier.
 */
public final class ModAttributes {
	/** Estamina máxima. */
	public static final Holder<Attribute> MAX_STAMINA = register("max_stamina",
		new RangedAttribute("attribute.name.fronteira.max_stamina", 100.0, 1.0, 1024.0).setSyncable(true));

	/** Estamina recuperada por segundo. */
	public static final Holder<Attribute> STAMINA_REGEN = register("stamina_regen",
		new RangedAttribute("attribute.name.fronteira.stamina_regen", 20.0, 0.0, 1024.0).setSyncable(true));

	// Habilidades. Só o servidor lê (sem sync). A evolução do jogador mexe nestes valores com AttributeModifier;
	// o teto/piso de cada RangedAttribute é o limite de balanceamento (o Minecraft corta o valor final nele).

	/** Distância aproximada do dash, em blocos (no chão). Base 3; evolução até 5. */
	public static final Holder<Attribute> DASH_DISTANCE = register("dash_distance",
		new RangedAttribute("attribute.name.fronteira.dash_distance", 3.0, 0.0, 5.0));

	/** Estamina gasta por dash. Evolução reduz, até 5. */
	public static final Holder<Attribute> DASH_COST = register("dash_cost",
		new RangedAttribute("attribute.name.fronteira.dash_cost", 30.0, 5.0, 1024.0));

	/** Espera entre dashes, em ticks (20 = 1 s). Base 0,6 s; piso 0,5 s. */
	public static final Holder<Attribute> DASH_COOLDOWN = register("dash_cooldown",
		new RangedAttribute("attribute.name.fronteira.dash_cooldown", 12.0, 10.0, 200.0));

	/** Duração da janela do parry, em ticks. */
	public static final Holder<Attribute> PARRY_WINDOW = register("parry_window",
		new RangedAttribute("attribute.name.fronteira.parry_window", 8.0, 0.0, 40.0));

	/** Espera depois de um parry ERRADO, em ticks. Base 1 s; piso 0,5 s. Parry certo zera o cooldown. */
	public static final Holder<Attribute> PARRY_COOLDOWN = register("parry_cooldown",
		new RangedAttribute("attribute.name.fronteira.parry_cooldown", 20.0, 10.0, 200.0));

	/** Esquivas no ar por salto (recarrega ao tocar o chão). Base 0; as Botas do Deslize (0014) dão +1. */
	public static final Holder<Attribute> AIR_DASHES = register("air_dashes",
		new RangedAttribute("attribute.name.fronteira.air_dashes", 0.0, 0.0, 3.0));

	private ModAttributes() {
	}

	private static Holder<Attribute> register(String name, Attribute attribute) {
		return Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, Fronteira.id(name), attribute);
	}

	public static void init() {
		// Adiciona os atributos ao jogador sem mixin.
		FabricDefaultAttributeRegistry.MODIFY.register(ctx ->
			ctx.modify(EntityType.PLAYER, (type, builder) -> builder
				.add(MAX_STAMINA).add(STAMINA_REGEN)
				.add(DASH_DISTANCE).add(DASH_COST).add(DASH_COOLDOWN).add(AIR_DASHES)
				.add(PARRY_WINDOW).add(PARRY_COOLDOWN)));
	}
}
