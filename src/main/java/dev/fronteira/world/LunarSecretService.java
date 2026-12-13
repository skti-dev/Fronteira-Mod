package dev.fronteira.world;

import dev.fronteira.journal.JournalService;
import dev.fronteira.player.PlayerData;
import dev.fronteira.registry.ModTags;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Aviso no chat quando a lua cheia nasce (spec 0009), para quem já sabe do segredo (anotação) ou carrega um Fragmento
 * de Mural, e ainda não o resolveu. Performance: a cada 20 ticks é só ler hora + fase (O(1)); os jogadores só são
 * percorridos na virada para a noite de lua cheia (uma vez a cada 8 dias de jogo).
 */
public final class LunarSecretService {
	private static boolean wasFullMoonNight;

	private LunarSecretService() {
	}

	public static void init() {
		// O estático sobrevive entre mundos no singleplayer: zera a cada servidor novo.
		ServerLifecycleEvents.SERVER_STARTED.register(server -> wasFullMoonNight = false);
		ServerTickEvents.END_SERVER_TICK.register(LunarSecretService::tick);
	}

	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % SecretTuning.CHECK_INTERVAL_TICKS != 0) {
			return;
		}
		ServerLevel overworld = server.overworld();
		boolean now = LunarSecret.isFullMoonNight(overworld);
		if (now && !wasFullMoonNight) {
			announce(overworld);
		}
		wasFullMoonNight = now;
	}

	/**
	 * O jogador acabou de descobrir o segredo. Se a lua cheia já está no céu, avisa na hora (o aviso normal só sai quando
	 * ela nasce). Quem carrega um fragmento já recebeu o aviso no começo da noite: não repete.
	 */
	public static void onDiscovered(ServerPlayer player) {
		if (LunarSecret.isFullMoonNight(player.level()) && !player.getInventory().contains(ModTags.MURAL_FRAGMENTS)) {
			player.sendSystemMessage(Component.translatable("message.fronteira.full_moon_now").withStyle(ChatFormatting.DARK_AQUA), false);
		}
	}

	private static void announce(ServerLevel level) {
		Component message = Component.translatable("message.fronteira.full_moon_rises").withStyle(ChatFormatting.DARK_AQUA);
		List<ServerPlayer> players = level.players();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			PlayerData data = JournalService.data(player);
			if (LunarSecret.solved(data)) {
				continue;
			}
			if (data.entries().contains(LunarSecret.VAULT_ENTRY) || player.getInventory().contains(ModTags.MURAL_FRAGMENTS)) {
				player.sendSystemMessage(message, false);
			}
		}
	}
}
