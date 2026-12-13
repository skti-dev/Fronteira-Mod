package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

/** Tipos de dano do mod. O tipo em si é JSON (data/fronteira/damage_type/); aqui só a chave para o código. */
public final class ModDamageTypes {
	/** Sopro do Respiradouro de Areia (spec 0012). Não está na tag de parry: o tema do cânion é esquivar. */
	public static final ResourceKey<DamageType> SAND_BLAST = ResourceKey.create(Registries.DAMAGE_TYPE, Fronteira.id("sand_blast"));

	private ModDamageTypes() {
	}
}
