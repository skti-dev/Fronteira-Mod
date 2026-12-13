package dev.fronteira.tutorial;

import dev.fronteira.hint.HintService;
import dev.fronteira.network.ShowTutorialPayload;
import dev.fronteira.player.ModAttachments;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;

/**
 * Tutoriais com pausa (pedido do teste da 0008): algumas dicas de primeira vez também abrem uma tela que explica a regra.
 * No singleplayer a tela pausa o jogo (Screen.isPauseScreen). No multiplayer não dá para pausar: enquanto lê (até 15 s),
 * o jogador não toma dano, e o Astrolábio segura os ataques se todos os lutadores estiverem lendo.
 * Servidor é a autoridade: ele decide quando abrir; o cliente só avisa que fechou (sem valores).
 */
public final class TutorialService {
	/** Dicas que também viram tela. Texto em "tutorial.fronteira.<id>.title/.body" (%1$s = esquiva, %2$s = aparar). */
	private static final Set<Identifier> TUTORIALS = Set.of(
		HintService.COMBAT_BASICS,
		HintService.FIRST_PARRY,
		HintService.FIRST_SENTINEL_CHARGE,
		HintService.ASTROLABE_SHIELDED,
		HintService.ASTROLABE_BEAM,
		HintService.ASTROLABE_DIRECT,
		HintService.ASTROLABE_ECLIPSE,
		HintService.FIRST_SAND_VENT,
		HintService.TIDE_WAKE,
		HintService.TIDE_BURROW,
		HintService.TIDE_STORM);

	/** Tempo máximo de proteção com a tela aberta (o cliente pode nunca avisar que fechou). */
	private static final int MAX_READING_TICKS = 300;

	private TutorialService() {
	}

	public static void init() {
		// Caminho comum: um instanceof + um getAttached (ausente para quase todos).
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
			!(entity instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !isReading(player));
	}

	public static boolean isTutorial(Identifier hint) {
		return TUTORIALS.contains(hint);
	}

	/** Manda abrir a tela e liga a proteção de leitura. */
	public static void open(ServerPlayer player, Identifier tutorial) {
		player.setAttached(ModAttachments.TUTORIAL_UNTIL, player.level().getServer().getTickCount() + MAX_READING_TICKS);
		ServerPlayNetworking.send(player, new ShowTutorialPayload(tutorial));
	}

	/** O cliente avisou que fechou. Só desliga a proteção (nunca liga): um cliente modificado não ganha nada. */
	public static void onClosed(ServerPlayer player) {
		player.removeAttached(ModAttachments.TUTORIAL_UNTIL);
	}

	public static boolean isReading(ServerPlayer player) {
		Integer until = player.getAttached(ModAttachments.TUTORIAL_UNTIL);
		if (until == null) {
			return false;
		}
		if (player.level().getServer().getTickCount() >= until) {
			player.removeAttached(ModAttachments.TUTORIAL_UNTIL); // venceu: limpa
			return false;
		}
		return true;
	}
}
