package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import dev.fronteira.combat.CombatTuning;
import dev.fronteira.item.CleftBladeItem;
import dev.fronteira.item.HunterJournalItem;
import dev.fronteira.item.LoreItem;
import dev.fronteira.item.SlideBootsItem;
import dev.fronteira.item.StarCompassItem;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** Itens do mod (mesmo padrão de registro do vanilla 26.1). */
public final class ModItems {
	/**
	 * Material dos Construtores: nível ferro com mais durabilidade, reparo pela tag fronteira:builders_repair_materials.
	 * (Velocidade de mineração e blocos incorretos não importam para espada.)
	 */
	public static final ToolMaterial BUILDERS_MATERIAL = new ToolMaterial(
		BlockTags.INCORRECT_FOR_IRON_TOOL, 400, 6.0F, 2.0F, 14, ModTags.BUILDERS_REPAIR_MATERIALS);

	public static final Item HUNTER_JOURNAL = register("hunter_journal", HunterJournalItem::new, new Item.Properties().stacksTo(1).fireResistant());

	// Materiais e lore (as fontes no mundo chegam nas features 0006–0009).
	public static final Item CORE_FRAGMENT = register("core_fragment", LoreItem::new, new Item.Properties());
	public static final Item MURAL_FRAGMENT_DAWN = register("mural_fragment_dawn", LoreItem::new, muralProperties());
	public static final Item MURAL_FRAGMENT_ZENITH = register("mural_fragment_zenith", LoreItem::new, muralProperties());
	public static final Item MURAL_FRAGMENT_DUSK = register("mural_fragment_dusk", LoreItem::new, muralProperties());
	public static final Item ASTROLABE_CORE = register("astrolabe_core", LoreItem::new,
		new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE));
	/** Núcleo da Maré (0013): um por participante ao vencer a Maré de Areia; material das Botas do Deslize (0014). */
	public static final Item TIDE_CORE = register("tide_core", LoreItem::new,
		new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.RARE));

	// Equipamento. Lâmina: mesmos números da espada de ferro (3 + 2 do material = 6 de dano, -2,4 de velocidade).
	public static final Item CLEFT_BLADE = register("cleft_blade", CleftBladeItem::new,
		new Item.Properties().sword(BUILDERS_MATERIAL, 3.0F, -2.4F).rarity(Rarity.UNCOMMON));

	/** Relíquia: o vanilla aplica o modificador só na mão secundária e escreve o bônus no tooltip. */
	public static final Item BREATH_AMULET = register("breath_amulet", LoreItem::new, new Item.Properties()
		.stacksTo(1)
		.rarity(Rarity.UNCOMMON)
		.attributes(ItemAttributeModifiers.builder()
			.add(ModAttributes.MAX_STAMINA,
				new AttributeModifier(Fronteira.id("breath_amulet"), CombatTuning.BREATH_AMULET_STAMINA, AttributeModifier.Operation.ADD_VALUE),
				EquipmentSlotGroup.OFFHAND)
			.build()));

	/**
	 * Relíquia da vitória sem morrer para o Astrolábio (0008): janela de aparar maior na mão secundária.
	 * Mesmo padrão do Amuleto: o vanilla aplica o modificador e escreve o bônus no tooltip.
	 */
	public static final Item ORBITAL_LENS = register("orbital_lens", LoreItem::new, new Item.Properties()
		.stacksTo(1)
		.fireResistant()
		.rarity(Rarity.EPIC)
		.attributes(ItemAttributeModifiers.builder()
			.add(ModAttributes.PARRY_WINDOW,
				new AttributeModifier(Fronteira.id("orbital_lens"), CombatTuning.ORBITAL_LENS_PARRY_WINDOW, AttributeModifier.Operation.ADD_VALUE),
				EquipmentSlotGroup.OFFHAND)
			.build()));

	/** Relíquia do Cofre Lunar (segredo da lua cheia, 0009): estamina volta mais rápido na mão secundária. */
	public static final Item LUNAR_PENDANT = register("lunar_pendant", LoreItem::new, new Item.Properties()
		.stacksTo(1)
		.fireResistant()
		.rarity(Rarity.RARE)
		.attributes(ItemAttributeModifiers.builder()
			.add(ModAttributes.STAMINA_REGEN,
				new AttributeModifier(Fronteira.id("lunar_pendant"), CombatTuning.LUNAR_PENDANT_STAMINA_REGEN, AttributeModifier.Operation.ADD_VALUE),
				EquipmentSlotGroup.OFFHAND)
			.build()));

	/** Material das Botas do Deslize (0014): números da bota de ferro; reparo com Fragmento de Núcleo. */
	public static final ArmorMaterial SLIDE_BOOTS_MATERIAL = new ArmorMaterial(15, Map.of(ArmorType.BOOTS, 2), 9,
		SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F, ModTags.BUILDERS_REPAIR_MATERIALS,
		ResourceKey.create(EquipmentAssets.ROOT_ID, Fronteira.id("slide_boots")));

	/**
	 * Botas do Deslize (0014): recompensa da Maré de Areia. Esquiva no ar (+1 air_dashes) e queda mais segura (+3).
	 * O .attributes() substitui o componente que o humanoidArmor criou: por isso a armadura é repetida aqui.
	 */
	public static final Item SLIDE_BOOTS = register("slide_boots", SlideBootsItem::new, new Item.Properties()
		.humanoidArmor(SLIDE_BOOTS_MATERIAL, ArmorType.BOOTS)
		.attributes(ItemAttributeModifiers.builder()
			.add(Attributes.ARMOR, new AttributeModifier(Identifier.withDefaultNamespace("armor.boots"), 2.0,
				AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
			.add(ModAttributes.AIR_DASHES, new AttributeModifier(Fronteira.id("slide_boots_air_dash"),
				CombatTuning.SLIDE_BOOTS_AIR_DASHES, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
			.add(Attributes.SAFE_FALL_DISTANCE, new AttributeModifier(Fronteira.id("slide_boots_safe_fall"),
				CombatTuning.SLIDE_BOOTS_SAFE_FALL, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET)
			.build())
		.fireResistant()
		.rarity(Rarity.RARE));

	/** Bússola Estelar (0010): craftada com o Núcleo do Astrolábio, aponta para o próximo Vestígio. */
	public static final Item STAR_COMPASS = register("star_compass", StarCompassItem::new, new Item.Properties()
		.stacksTo(1)
		.fireResistant()
		.rarity(Rarity.RARE));

	/** Item interno: só dá a aparência da Esfera Astral (projétil do Astrolábio). Fora das abas do criativo. */
	public static final Item ASTRAL_ORB = register("astral_orb", Item::new, new Item.Properties());

	/** Ovo do Vigia de Pedra (aba de ovos do criativo). Textura própria: no 26.1 ovos não têm mais tinta. */
	public static final Item STONE_SENTINEL_SPAWN_EGG = register("stone_sentinel_spawn_egg", SpawnEggItem::new,
		new Item.Properties().spawnEgg(ModEntities.STONE_SENTINEL));

	private ModItems() {
	}

	private static Item.Properties muralProperties() {
		return new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON);
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Fronteira.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.accept(HUNTER_JOURNAL);
			output.accept(STAR_COMPASS);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			output.accept(CLEFT_BLADE);
			output.accept(BREATH_AMULET);
			output.accept(ORBITAL_LENS);
			output.accept(LUNAR_PENDANT);
			output.accept(SLIDE_BOOTS);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> {
			output.accept(CORE_FRAGMENT);
			output.accept(MURAL_FRAGMENT_DAWN);
			output.accept(MURAL_FRAGMENT_ZENITH);
			output.accept(MURAL_FRAGMENT_DUSK);
			output.accept(ASTROLABE_CORE);
			output.accept(TIDE_CORE);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> output.accept(STONE_SENTINEL_SPAWN_EGG));
	}
}
