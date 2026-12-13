package dev.fronteira.client.hud;

import dev.fronteira.Fronteira;
import dev.fronteira.player.ModAttachments;
import dev.fronteira.registry.ModAttributes;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

/**
 * Barra de estamina acima da barra de fome. Só lê o valor sincronizado pelo servidor.
 * Performance: só campos primitivos, nada é alocado por frame.
 */
public final class StaminaHud {
	public static final Identifier ID = Fronteira.id("stamina_bar");

	private static final int WIDTH = 81;          // mesma largura da barra de fome
	private static final int BAR_HEIGHT = 3;
	private static final int RESERVED_HEIGHT = 6; // espaço reservado na pilha de barras da direita
	private static final float HIDE_AFTER_FULL_TICKS = 40f;
	private static final float LERP_PER_TICK = 0.35f;

	private static final int COLOR_BACKGROUND = 0xC0101418;
	private static final int COLOR_FILL = 0xFF5FE6E0;      // energia ciano (arte.md)
	private static final int COLOR_HIGHLIGHT = 0xFFD8FFFD; // brilho

	private static float displayed = -1f;
	private static float visibleTicksLeft;
	private static boolean visible;

	private StaminaHud() {
	}

	/** Deve ser chamado no onInitializeClient: o registro de alturas congela quando o cliente termina de iniciar. */
	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, ID, StaminaHud::extractRenderState);
		// Altura 0 quando oculta: as bolhas de ar não ficam flutuando sobre uma barra invisível.
		HudStatusBarHeightRegistry.addRight(ID, player -> visible ? RESERVED_HEIGHT : 0);
	}

	private static void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || player.isCreative() || player.isSpectator()) {
			visible = false;
			displayed = -1f;
			return;
		}

		float max = (float) player.getAttributeValue(ModAttributes.MAX_STAMINA);
		Float stored = player.getAttached(ModAttachments.STAMINA);
		float actual = stored == null ? max : Math.min(stored, max); // ausente = cheia

		// Suaviza a barra (o servidor envia só ~4 atualizações/s). Independente de FPS.
		float delta = deltaTracker.getRealtimeDeltaTicks();
		if (displayed < 0f) {
			displayed = actual;
		} else {
			displayed += (actual - displayed) * Math.min(1f, LERP_PER_TICK * delta);
		}

		if (actual < max) {
			visibleTicksLeft = HIDE_AFTER_FULL_TICKS;
		} else if (visibleTicksLeft > 0f) {
			visibleTicksLeft -= delta;
		}
		visible = visibleTicksLeft > 0f;
		if (!visible) {
			return;
		}

		float fraction = max > 0f ? Math.clamp(displayed / max, 0f, 1f) : 0f;
		int x1 = graphics.guiWidth() / 2 + 91;
		int x0 = x1 - WIDTH;
		int y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(ID) + (RESERVED_HEIGHT - BAR_HEIGHT);
		int filledX = x0 + Math.round(WIDTH * fraction);

		graphics.fill(x0 - 1, y - 1, x1 + 1, y + BAR_HEIGHT + 1, COLOR_BACKGROUND);
		if (filledX > x0) {
			graphics.fill(x0, y, filledX, y + BAR_HEIGHT, COLOR_FILL);
			graphics.fill(x0, y, filledX, y + 1, COLOR_HIGHLIGHT);
		}
	}
}
