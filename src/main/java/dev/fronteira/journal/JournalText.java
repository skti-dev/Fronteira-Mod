package dev.fronteira.journal;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/**
 * Textos do Diário: monta as chaves de tradução a partir dos ids e gera um fallback legível.
 * Ex.: fronteira:act1/find_ruins → chave "journal.objective.fronteira.act1.find_ruins.title",
 * fallback "Act 1: Find ruins".
 */
public final class JournalText {
	private JournalText() {
	}

	/** Base da chave, com "/" do path virando "." (padrão das chaves de tradução). */
	public static String key(String prefix, Identifier id) {
		return prefix + "." + id.getNamespace() + "." + id.getPath().replace('/', '.');
	}

	public static MutableComponent title(String prefix, Identifier id) {
		return Component.translatableWithFallback(key(prefix, id) + ".title", humanize(id));
	}

	public static MutableComponent body(String prefix, Identifier id) {
		return Component.translatableWithFallback(key(prefix, id) + ".body", "");
	}

	/** "act1/find_ruins" → "Act 1: Find ruins". Usado só quando falta tradução (ids de teste). */
	public static String humanize(Identifier id) {
		String[] parts = id.getPath().split("/");
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < parts.length; i++) {
			if (i > 0) {
				out.append(": ");
			}
			String part = parts[i].replace('_', ' ').replaceAll("(?<=\\p{L})(?=\\d)", " ");
			if (!part.isEmpty()) {
				out.append(part.substring(0, 1).toUpperCase(Locale.ROOT)).append(part.substring(1));
			}
		}
		return out.toString();
	}
}
