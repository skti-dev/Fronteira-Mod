package dev.fronteira.client.journal;

import dev.fronteira.journal.JournalText;
import dev.fronteira.player.ModAttachments;
import dev.fronteira.player.PlayerData;
import dev.fronteira.world.LunarSecret;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

/**
 * Monta as páginas do Diário a partir do PlayerData sincronizado e abre a tela de livro vanilla.
 * As páginas só são montadas ao abrir (nada por frame/tick). Texto longo continua na página seguinte: a tela de livro
 * vanilla mostra só 14 linhas e corta o resto sem aviso.
 */
public final class JournalScreens {
	private static final String OBJECTIVE = "journal.objective";
	private static final String ENTRY = "journal.entry";
	/** Área de texto da página do BookViewScreen (TEXT_WIDTH = 114 px, TEXT_HEIGHT 128 / lineHeight 9 = 14 linhas). */
	private static final int PAGE_WIDTH = 114;
	private static final int PAGE_LINES = 14;

	private JournalScreens() {
	}

	public static void open() {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null) {
			return;
		}
		PlayerData data = player.getAttachedOrElse(ModAttachments.PLAYER_DATA, PlayerData.DEFAULT);

		List<Component> pages = new ArrayList<>(data.entries().size() + 1);

		// Página 1: "Objetivo atual" + título do objetivo + descrição.
		MutableComponent objectivePage = Component.empty();
		objectivePage.append(Component.translatable("journal.fronteira.current_objective").withStyle(ChatFormatting.DARK_GRAY));
		objectivePage.append("\n");
		objectivePage.append(JournalText.title(OBJECTIVE, data.objective()).withStyle(ChatFormatting.DARK_BLUE, ChatFormatting.BOLD));
		objectivePage.append("\n\n");
		objectivePage.append(JournalText.body(OBJECTIVE, data.objective()));
		// Segredo da lua cheia em aberto (0009): uma linha curta aqui para a pista não ficar escondida nas anotações.
		if (data.entries().contains(LunarSecret.VAULT_ENTRY) && !LunarSecret.solved(data) && minecraft.level != null) {
			objectivePage.append("\n\n").append(secretLine(minecraft.level));
		}
		addPaged(pages, objectivePage, minecraft);

		// Anotações: mais recente primeiro.
		List<Identifier> entries = data.entries();
		for (int i = entries.size() - 1; i >= 0; i--) {
			Identifier entry = entries.get(i);
			MutableComponent page = Component.empty();
			page.append(JournalText.title(ENTRY, entry).withStyle(ChatFormatting.DARK_BLUE, ChatFormatting.BOLD));
			page.append("\n\n");
			page.append(JournalText.body(ENTRY, entry));
			if (LunarSecret.VAULT_ENTRY.equals(entry) && !LunarSecret.solved(data) && minecraft.level != null) {
				page.append("\n\n").append(moonLine(minecraft.level));
			}
			addPaged(pages, page, minecraft);
		}

		minecraft.setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages)));
	}

	/**
	 * Quebra o texto em linhas com a mesma fonte e largura da tela de livro e distribui em páginas de 14 linhas.
	 * Cada página é remontada com o estilo de cada trecho (título em negrito, cores) e quebra de linha entre elas; como cada
	 * linha já cabe na largura, a tela não quebra de novo. Linhas em branco no topo de uma continuação são puladas.
	 */
	private static void addPaged(List<Component> pages, Component content, Minecraft minecraft) {
		StringSplitter splitter = minecraft.font.getSplitter();
		List<FormattedText> lines = splitter.splitLines(content, PAGE_WIDTH, Style.EMPTY);
		if (lines.isEmpty()) {
			pages.add(content);
			return;
		}
		int index = 0;
		while (index < lines.size()) {
			if (index > 0) {
				while (index < lines.size() && lines.get(index).getString().isBlank()) {
					index++;
				}
				if (index >= lines.size()) {
					break;
				}
			}
			MutableComponent page = Component.empty();
			int end = Math.min(index + PAGE_LINES, lines.size());
			for (int i = index; i < end; i++) {
				if (i > index) {
					page.append("\n");
				}
				lines.get(i).visit((style, text) -> {
					page.append(Component.literal(text).withStyle(style));
					return Optional.empty();
				}, Style.EMPTY);
			}
			pages.add(page);
			index = end;
		}
	}

	/** Linha curta da página 1: o segredo existe e quando vem a lua cheia (detalhes na anotação). */
	private static Component secretLine(Level level) {
		int nights = LunarSecret.nightsUntilFullMoon(level);
		if (nights == 0) {
			return Component.translatable("journal.fronteira.secret.tonight").withStyle(ChatFormatting.DARK_AQUA);
		}
		String key = nights == 1 ? "journal.fronteira.secret.nights.one" : "journal.fronteira.secret.nights";
		return Component.translatable(key, nights).withStyle(ChatFormatting.DARK_AQUA);
	}

	/** Lua de hoje e noites até a cheia (segredo da lua cheia, 0009). Calculado só ao abrir o Diário. */
	private static Component moonLine(Level level) {
		int nights = LunarSecret.nightsUntilFullMoon(level);
		if (nights == 0) {
			return Component.translatable("journal.fronteira.moon.tonight").withStyle(ChatFormatting.DARK_AQUA);
		}
		Component phase = Component.translatable("moon_phase.fronteira." + LunarSecret.moonPhase(level).getSerializedName());
		String key = nights == 1 ? "journal.fronteira.moon.nights.one" : "journal.fronteira.moon.nights";
		return Component.translatable(key, phase, nights).withStyle(ChatFormatting.DARK_AQUA);
	}
}
