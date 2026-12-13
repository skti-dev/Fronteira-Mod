package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Tags do mod. O conteúdo de cada uma fica em JSON (data/fronteira/tags/...). */
public final class ModTags {
	/** Tipos de dano que o parry consegue anular (golpes corpo a corpo). */
	public static final TagKey<DamageType> PARRYABLE = TagKey.create(Registries.DAMAGE_TYPE, Fronteira.id("parryable"));

	/** Itens que reparam o equipamento dos Construtores na bigorna (Fragmento de Núcleo). */
	public static final TagKey<Item> BUILDERS_REPAIR_MATERIALS = TagKey.create(Registries.ITEM, Fronteira.id("builders_repair_materials"));

	/** Os 3 Fragmentos de Mural (aviso da lua cheia para quem carrega um, spec 0009). */
	public static final TagKey<Item> MURAL_FRAGMENTS = TagKey.create(Registries.ITEM, Fronteira.id("mural_fragments"));

	/**
	 * Biomas das dunas: entrar num deles com a bússola calibrada atualiza o Diário (spec 0010). O id do JSON continua
	 * "star_compass_target" para não quebrar mundos e datapacks; desde a 0012 a bússola mira a estrutura (abaixo).
	 */
	public static final TagKey<Biome> DUNES_BIOMES = TagKey.create(Registries.BIOME, Fronteira.id("star_compass_target"));

	/** Estruturas para onde a Bússola Estelar aponta (spec 0012). Hoje o Cânion das Dunas; trocar é só editar o JSON. */
	public static final TagKey<Structure> STAR_COMPASS_STRUCTURE = TagKey.create(Registries.STRUCTURE, Fronteira.id("star_compass_target"));

	private ModTags() {
	}
}
