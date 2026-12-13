package dev.fronteira.client.tutorial;

import dev.fronteira.journal.JournalText;
import dev.fronteira.network.ShowTutorialPayload;
import dev.fronteira.network.TutorialClosedPayload;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Tela de tutorial (pedido do teste da 0008): título, explicação e botão "Entendi". Reaproveita o AlertScreen do vanilla
 * (texto quebrado + botão). Como toda Screen, isPauseScreen() = true: no singleplayer o jogo pausa enquanto está aberta.
 * Teclas reais do jogador entram no texto: %1$s = esquiva, %2$s = aparar. Várias seguidas entram numa fila.
 */
public final class TutorialScreen extends AlertScreen {
	private static final Deque<Identifier> QUEUE = new ArrayDeque<>();

	private TutorialScreen(Identifier tutorial) {
		super(TutorialScreen::close,
			Component.translatable(JournalText.key("tutorial", tutorial) + ".title").withStyle(ChatFormatting.GOLD),
			Component.translatable(JournalText.key("tutorial", tutorial) + ".body",
				Component.keybind("key.fronteira.dash").withStyle(ChatFormatting.YELLOW),
				Component.keybind("key.fronteira.parry").withStyle(ChatFormatting.YELLOW)),
			Component.translatable("tutorial.fronteira.ok"),
			true);
	}

	public static void register() {
		// A Fabric entrega o pacote na thread principal do cliente: pode abrir a tela direto.
		ClientPlayNetworking.registerGlobalReceiver(ShowTutorialPayload.TYPE, (payload, context) -> show(payload.tutorial()));
	}

	private static void show(Identifier tutorial) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.screen instanceof TutorialScreen) {
			QUEUE.addLast(tutorial); // já tem uma aberta: mostra depois
			return;
		}
		minecraft.setScreen(new TutorialScreen(tutorial));
	}

	/** Botão "Entendi" ou ESC: abre a próxima da fila, ou volta ao jogo e avisa o servidor (fim da proteção). */
	private static void close() {
		Minecraft minecraft = Minecraft.getInstance();
		Identifier next = QUEUE.pollFirst();
		if (next != null) {
			minecraft.setScreen(new TutorialScreen(next));
			return;
		}
		minecraft.setScreen(null);
		if (ClientPlayNetworking.canSend(TutorialClosedPayload.TYPE)) {
			ClientPlayNetworking.send(TutorialClosedPayload.INSTANCE);
		}
	}

	@Override
	public void onClose() {
		close();
	}
}
