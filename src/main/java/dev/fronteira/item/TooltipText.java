package dev.fronteira.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/**
 * Tooltips longos quebrados em várias linhas (achado no teste da 0008: o vanilla não quebra linha e o texto passava da
 * tela). O texto continua no lang; aqui só é cortado em linhas de até {@link #MAX_CHARS} caracteres, por palavra.
 * "\n" no lang força uma quebra. Só roda com o tooltip aberto (no cliente), não por tick.
 */
public final class TooltipText {
	/** ~ largura de um tooltip confortável na fonte padrão. */
	public static final int MAX_CHARS = 40;

	private TooltipText() {
	}

	public static void addWrapped(String key, ChatFormatting style, Consumer<Component> builder) {
		String text = Language.getInstance().getOrDefault(key);
		for (String paragraph : text.split("\n")) {
			wrap(paragraph, style, builder);
		}
	}

	private static void wrap(String paragraph, ChatFormatting style, Consumer<Component> builder) {
		StringBuilder line = new StringBuilder(MAX_CHARS + 8);
		for (String word : paragraph.split(" ")) {
			if (word.isEmpty()) {
				continue;
			}
			if (line.length() > 0 && line.length() + 1 + word.length() > MAX_CHARS) {
				builder.accept(Component.literal(line.toString()).withStyle(style));
				line.setLength(0);
			}
			if (line.length() > 0) {
				line.append(' ');
			}
			line.append(word);
		}
		if (line.length() > 0) {
			builder.accept(Component.literal(line.toString()).withStyle(style));
		}
	}
}
