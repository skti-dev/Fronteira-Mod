package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import dev.fronteira.entity.StoneSentinel;
import dev.fronteira.entity.astrolabe.Astrolabe;
import dev.fronteira.entity.sandtide.SandTide;
import dev.fronteira.entity.astrolabe.AstralOrb;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Entidades do mod (mesmo padrão de registro do vanilla 26.1).
 * A loot table padrão sai da chave: fronteira:entities/<nome> (data/fronteira/loot_table/entities/<nome>.json).
 */
public final class ModEntities {
	/** 0,9 × 2,2 blocos; não nasce no pacífico. Por enquanto só por ovo/comando (no Observatório a partir da 0007). */
	public static final EntityType<StoneSentinel> STONE_SENTINEL = register("stone_sentinel",
		EntityType.Builder.of(StoneSentinel::new, MobCategory.MONSTER)
			.sized(0.9F, 2.2F)
			.eyeHeight(1.9F)
			.clientTrackingRange(8)
			.notInPeaceful());

	/**
	 * Astrolábio, o chefe do Observatório (spec 0008). Sem notInPeaceful de propósito: no Pacífico o vanilla apagaria o
	 * único chefe da estrutura para sempre; lá ele só fica dormindo.
	 */
	public static final EntityType<Astrolabe> ASTROLABE = register("astrolabe",
		EntityType.Builder.of(Astrolabe::new, MobCategory.MONSTER)
			.sized(2.0F, 2.0F)
			.eyeHeight(1.0F)
			.fireImmune()
			.clientTrackingRange(6));

	/** Esfera Astral, o projétil do Astrolábio. */
	public static final EntityType<AstralOrb> ASTRAL_ORB = register("astral_orb",
		EntityType.Builder.<AstralOrb>of(AstralOrb::new, MobCategory.MISC)
			.sized(0.5F, 0.5F)
			.clientTrackingRange(4)
			.updateInterval(2));

	/**
	 * Maré de Areia, o chefe do Cânion das Dunas (spec 0013). Chamada pelo Coração de Areia; sem notInPeaceful pelo mesmo
	 * motivo do Astrolábio (no Pacífico o Coração só não a chama).
	 */
	public static final EntityType<SandTide> SAND_TIDE = register("sand_tide",
		EntityType.Builder.of(SandTide::new, MobCategory.MONSTER)
			.sized(2.5F, 4.0F)
			.eyeHeight(3.2F)
			.fireImmune()
			.clientTrackingRange(6));

	private ModEntities() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Fronteira.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	/** Atributos padrão (vida, armadura, dano...) de cada mob: sem isso o jogo crasha ao criar a entidade. */
	public static void init() {
		FabricDefaultAttributeRegistry.register(STONE_SENTINEL, StoneSentinel.createAttributes());
		FabricDefaultAttributeRegistry.register(ASTROLABE, Astrolabe.createAttributes());
		FabricDefaultAttributeRegistry.register(SAND_TIDE, SandTide.createAttributes());
	}
}
