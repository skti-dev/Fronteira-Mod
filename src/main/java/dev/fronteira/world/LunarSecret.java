package dev.fronteira.world;

import dev.fronteira.Fronteira;
import dev.fronteira.player.PlayerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.phys.Vec3;

/**
 * Regra do segredo da lua cheia (spec 0009). Código comum: o servidor decide (selo, aviso) e o cliente só usa para
 * partículas e para a contagem do Diário. Nada aqui aloca.
 */
public final class LunarSecret {
	/** "Algo parece incompleto": o jogador sabe que o segredo existe. */
	public static final Identifier VAULT_ENTRY = Fronteira.id("secret/lunar_vault");
	/** Página verdadeira do Mural: segredo resolvido para este jogador. */
	public static final Identifier TRUE_PAGE_ENTRY = Fronteira.id("secret/true_page_1");

	private LunarSecret() {
	}

	/**
	 * Noite (pelo relógio do mundo) com lua cheia, só onde existe noite (no Nether e no End a fase da lua devolve o
	 * padrão FULL_MOON, por isso o hasFixedTime). A fase é a mesma a noite inteira: ela só muda na hora 0 do dia.
	 * A posição não importa para a lua (Vec3.ZERO evita criar um vetor por chamada).
	 */
	public static boolean isFullMoonNight(Level level) {
		if (level.dimensionType().hasFixedTime()) {
			return false;
		}
		int time = timeOfDay(level);
		return time >= SecretTuning.NIGHT_START && time < SecretTuning.NIGHT_END && moonPhase(level) == MoonPhase.FULL_MOON;
	}

	public static MoonPhase moonPhase(Level level) {
		return level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, Vec3.ZERO);
	}

	/** Hora do dia, 0..23999 (0 = nascer do sol). */
	public static int timeOfDay(Level level) {
		return (int) Math.floorMod(level.getOverworldClockTime(), (long) SecretTuning.DAY_LENGTH);
	}

	/**
	 * Noites que faltam para a próxima lua cheia: 0 = esta noite (ou agora). Uma fase por dia, a cheia é a fase 0.
	 * Depois que a noite de lua cheia acaba (manhã do mesmo dia da fase), a próxima está a 8 noites.
	 */
	public static int nightsUntilFullMoon(Level level) {
		int index = moonPhase(level).index();
		if (index == 0) {
			return timeOfDay(level) < SecretTuning.NIGHT_END ? 0 : MoonPhase.COUNT;
		}
		return MoonPhase.COUNT - index;
	}

	public static boolean solved(PlayerData data) {
		return data.entries().contains(TRUE_PAGE_ENTRY);
	}

	/** Mensagem curta na barra de ação (respostas de clique: pedestal, selo, mural). */
	public static void actionBar(ServerPlayer player, String key, Object... args) {
		player.sendSystemMessage(Component.translatable(key, args), true);
	}
}
