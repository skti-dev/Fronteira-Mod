package dev.fronteira.client;

import dev.fronteira.client.entity.ModEntityRenderers;
import dev.fronteira.client.hud.StaminaHud;
import dev.fronteira.client.input.AbilityKeys;
import dev.fronteira.client.journal.JournalScreens;
import dev.fronteira.client.sound.FronteiraMusic;
import dev.fronteira.client.tutorial.TutorialScreen;
import dev.fronteira.journal.JournalClientBridge;
import net.fabricmc.api.ClientModInitializer;

/**
 * Entrypoint só do cliente: render, HUD, keybinds e telas.
 * Nada de lógica de jogo aqui (invariante: servidor é a autoridade).
 */
public final class FronteiraClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModEntityRenderers.register();
		StaminaHud.register();
		AbilityKeys.register();
		TutorialScreen.register();
		FronteiraMusic.register();
		JournalClientBridge.setOpenJournal(JournalScreens::open);
	}
}
