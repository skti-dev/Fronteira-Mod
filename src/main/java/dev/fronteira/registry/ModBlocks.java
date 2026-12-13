package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import dev.fronteira.block.LunarSealBlock;
import dev.fronteira.block.MuralPedestalBlock;
import dev.fronteira.block.SandHeartBlock;
import dev.fronteira.block.SandVentBlock;
import dev.fronteira.block.TrueMuralBlock;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Blocos do mod (mesmo padrão do Blocks.register do 26.1). Cada bloco ganha o seu item de bloco aqui.
 * Os blocos do segredo da lua cheia (spec 0009) são "selados": inquebráveis como a bedrock no sobrevivência, imunes a
 * explosão e pistão (Wither e dragão pelas tags minecraft:wither_immune e dragon_immune, em JSON).
 */
public final class ModBlocks {
	/** Casca do Cofre Lunar e a porta 3×3 em volta do selo. */
	public static final Block SEALED_STONE = register("sealed_stone", Block::new, sealed());

	/** Núcleo da porta do Cofre: guarda quais fragmentos já foram encaixados e abre na lua cheia. */
	public static final Block LUNAR_SEAL = register("lunar_seal", LunarSealBlock::new, sealed().lightLevel(state -> 3));

	/** Pedestal de um nicho da arena: aceita só o fragmento do sol entalhado. Cheio, brilha. */
	public static final Block MURAL_PEDESTAL = register("mural_pedestal", MuralPedestalBlock::new,
		sealed().lightLevel(state -> state.getValue(MuralPedestalBlock.FILLED) ? 7 : 0));

	/** Mural do Cofre: copia a página verdadeira para o Diário e entrega o Pingente Lunar. */
	public static final Block TRUE_MURAL = register("true_mural", TrueMuralBlock::new, sealed().lightLevel(state -> 5));

	/** Respiradouro de Areia (spec 0012): armadilha do Cânion das Dunas que avisa e sopra em ciclo. */
	public static final Block SAND_VENT = register("sand_vent", SandVentBlock::new, sealed().mapColor(MapColor.SAND).lightLevel(state -> 2));

	/** Coração de Areia (spec 0012): centro da câmara do Cânion (âncora da Maré de Areia na 0013). */
	public static final Block SAND_HEART = register("sand_heart", SandHeartBlock::new,
		sealed().mapColor(MapColor.SAND).lightLevel(state -> state.getValue(SandHeartBlock.SPENT) ? 2 : 6));

	private ModBlocks() {
	}

	/** Mesmas propriedades da bedrock (Blocks.BEDROCK) com som de pedra. */
	private static BlockBehaviour.Properties sealed() {
		return BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.sound(SoundType.STONE)
			.strength(-1.0F, 3600000.0F)
			.noLootTable()
			.isValidSpawn(Blocks::never)
			.pushReaction(PushReaction.BLOCK);
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Fronteira.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		// Item de bloco (o Items.registerBlock do vanilla é privado; este é o mesmo corpo).
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Fronteira.id(name));
		Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
		return block;
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			output.accept(SEALED_STONE);
			output.accept(LUNAR_SEAL);
			output.accept(MURAL_PEDESTAL);
			output.accept(TRUE_MURAL);
			output.accept(SAND_VENT);
			output.accept(SAND_HEART);
		});
	}
}
