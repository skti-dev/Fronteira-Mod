package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import dev.fronteira.block.entity.LunarSealBlockEntity;
import dev.fronteira.block.entity.SandHeartBlockEntity;
import dev.fronteira.block.entity.SandVentBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Tipos de entidade de bloco (o construtor do BlockEntityType é privado no 26.1: a Fabric cria por nós). */
public final class ModBlockEntities {
	public static final BlockEntityType<LunarSealBlockEntity> LUNAR_SEAL = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Fronteira.id("lunar_seal"), FabricBlockEntityTypeBuilder.create(LunarSealBlockEntity::new, ModBlocks.LUNAR_SEAL).build());

	public static final BlockEntityType<SandVentBlockEntity> SAND_VENT = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Fronteira.id("sand_vent"), FabricBlockEntityTypeBuilder.create(SandVentBlockEntity::new, ModBlocks.SAND_VENT).build());
	public static final BlockEntityType<SandHeartBlockEntity> SAND_HEART = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Fronteira.id("sand_heart"), FabricBlockEntityTypeBuilder.create(SandHeartBlockEntity::new, ModBlocks.SAND_HEART).build());

	private ModBlockEntities() {
	}

	/** Força o carregamento da classe (registro no boot). */
	public static void init() {
	}
}
