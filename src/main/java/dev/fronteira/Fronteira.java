package dev.fronteira;

import dev.fronteira.ability.ModAbilities;
import dev.fronteira.combat.ParryService;
import dev.fronteira.command.FronteiraCommands;
import dev.fronteira.hint.HintService;
import dev.fronteira.journal.JournalService;
import dev.fronteira.network.ModNetworking;
import dev.fronteira.player.ModAttachments;
import dev.fronteira.player.ScarService;
import dev.fronteira.player.StaminaService;
import dev.fronteira.registry.ModAttributes;
import dev.fronteira.registry.ModBlockEntities;
import dev.fronteira.registry.ModBlocks;
import dev.fronteira.registry.ModCriteria;
import dev.fronteira.registry.ModDataComponents;
import dev.fronteira.registry.ModEffects;
import dev.fronteira.registry.ModEntities;
import dev.fronteira.registry.ModItems;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.tutorial.TutorialService;
import dev.fronteira.world.CanyonService;
import dev.fronteira.world.LunarSecretService;
import dev.fronteira.world.ObservatoryService;
import dev.fronteira.world.StarCompassService;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entrypoint comum (servidor + cliente).
 * Regra: aqui só chamamos os registros, sem lógica de jogo.
 */
public final class Fronteira implements ModInitializer {
	public static final String MOD_ID = "fronteira";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModAttributes.init();
		ModAttachments.init();
		ModDataComponents.init();
		ModEffects.init();
		ModCriteria.init();
		ModSounds.init();
		ModEntities.init();
		ModBlocks.init();
		ModBlockEntities.init();
		ModItems.init();
		ModAbilities.init();
		StaminaService.init();
		JournalService.init();
		ParryService.init();
		HintService.init();
		ModNetworking.init();
		FronteiraCommands.init();
		ObservatoryService.init();
		ScarService.init();
		TutorialService.init();
		LunarSecretService.init();
		StarCompassService.init();
		CanyonService.init();
		LOGGER.info("Fronteira Partida carregado.");
	}

	/** Cria um identificador no namespace do mod, ex.: id("hunter_journal") → fronteira:hunter_journal. */
	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
