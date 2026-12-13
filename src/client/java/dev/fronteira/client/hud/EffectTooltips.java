package dev.fronteira.client.hud;

import dev.fronteira.Fronteira;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;

/**
 * Tooltip dos efeitos do mod no inventário: nome, descrição (lang "effect.fronteira.<id>.description", "\n" quebra linha)
 * e duração. Custo: a cada frame com o inventário aberto, um instanceof e um startsWith por efeito; só aloca com o
 * mouse em cima de um efeito do mod.
 */
public final class EffectTooltips {
	private static final String PREFIX = "effect." + Fronteira.MOD_ID + ".";
	private static final int MAX_WIDTH = 200;

	private EffectTooltips() {
	}

	public static void onEffectText(GuiGraphicsExtractor graphics, Component effectText, Component duration, Font font,
			int x0, int y0, int textureWidth, int yStep, int mouseX, int mouseY) {
		if (mouseX < x0 || mouseX > x0 + textureWidth || mouseY < y0 || mouseY > y0 + yStep) {
			return;
		}
		if (!(effectText.getContents() instanceof TranslatableContents contents) || !contents.getKey().startsWith(PREFIX)) {
			return;
		}
		String descriptionKey = contents.getKey() + ".description";
		Language language = Language.getInstance();
		if (!language.has(descriptionKey)) {
			return;
		}
		List<FormattedCharSequence> lines = new ArrayList<>();
		lines.add(effectText.getVisualOrderText());
		for (String paragraph : language.getOrDefault(descriptionKey).split("\n")) {
			lines.addAll(font.split(Component.literal(paragraph).withStyle(ChatFormatting.GRAY), MAX_WIDTH));
		}
		lines.add(duration.copy().withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText());
		// replaceExisting = true: troca o tooltip curto (nome + tempo) que o vanilla pode ter posto neste frame.
		graphics.setTooltipForNextFrame(font, lines, Optional.empty(), DefaultTooltipPositioner.INSTANCE, mouseX, mouseY, true, null);
	}
}
