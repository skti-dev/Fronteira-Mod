package dev.fronteira.player;

import dev.fronteira.registry.ModAttributes;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Única porta de escrita da estamina (invariante: servidor é a autoridade).
 * O cliente só lê o attachment sincronizado para desenhar o HUD.
 */
public final class StaminaService {
	/** Espera (em ticks) depois de gastar antes de começar a recuperar. 20 ticks = 1 s. */
	public static final int REGEN_DELAY_TICKS = 20;
	/** A recuperação roda a cada N ticks (4x por segundo): suave o bastante e barato. */
	private static final int REGEN_INTERVAL_TICKS = 5;
	private static final float REGEN_FRACTION_PER_STEP = REGEN_INTERVAL_TICKS / 20f;

	private StaminaService() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(StaminaService::tick);
	}

	public static float max(Player player) {
		return (float) player.getAttributeValue(ModAttributes.MAX_STAMINA);
	}

	/** Estamina atual, já limitada ao máximo. Ausente = cheia. */
	public static float get(Player player) {
		Float stored = player.getAttached(ModAttachments.STAMINA);
		float max = max(player);
		return stored == null ? max : Math.min(stored, max);
	}

	/**
	 * Tenta gastar estamina. Retorna false (sem gastar nada) se não houver o suficiente.
	 * Criativo e espectador não gastam, como acontece com a fome.
	 */
	public static boolean trySpend(ServerPlayer player, float amount) {
		if (amount <= 0f || player.isCreative() || player.isSpectator()) {
			return true;
		}
		float current = get(player);
		if (current < amount) {
			return false;
		}
		store(player, current - amount);
		player.setAttached(ModAttachments.REGEN_RESUME_TICK, player.level().getServer().getTickCount() + REGEN_DELAY_TICKS);
		return true;
	}

	/** Define a estamina diretamente (comandos/eventos). Limita entre 0 e o máximo. */
	public static void set(ServerPlayer player, float value) {
		store(player, Math.max(0f, value));
	}

	/** Grava o valor; ao atingir o máximo remove o attachment (volta ao "cheio implícito"). */
	private static void store(ServerPlayer player, float value) {
		if (value >= max(player)) {
			player.removeAttached(ModAttachments.STAMINA);
			player.removeAttached(ModAttachments.REGEN_RESUME_TICK);
		} else {
			player.setAttached(ModAttachments.STAMINA, value);
		}
	}

	private static void tick(MinecraftServer server) {
		int now = server.getTickCount();
		if (now % REGEN_INTERVAL_TICKS != 0) {
			return;
		}
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		// Loop por índice: evita criar um Iterator a cada execução.
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.onGround() && player.hasAttached(ModAttachments.AIR_DASHES_USED)) {
				player.removeAttached(ModAttachments.AIR_DASHES_USED); // pousou: esquivas no ar recarregam (0014)
			}
			Float stored = player.getAttached(ModAttachments.STAMINA);
			if (stored == null) {
				continue; // cheia: custo zero
			}
			float max = max(player);
			if (stored >= max) {
				store(player, max); // o máximo caiu (ex.: modificador removido)
				continue;
			}
			Integer resumeAt = player.getAttached(ModAttachments.REGEN_RESUME_TICK);
			if (resumeAt != null && now < resumeAt) {
				continue;
			}
			float regen = (float) player.getAttributeValue(ModAttributes.STAMINA_REGEN) * REGEN_FRACTION_PER_STEP;
			if (regen > 0f) {
				store(player, stored + regen);
			}
		}
	}
}
