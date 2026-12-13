package dev.fronteira.world;

import dev.fronteira.Fronteira;
import dev.fronteira.journal.JournalService;
import dev.fronteira.player.PlayerData;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Observatório Soterrado (spec 0007): a estrutura em si é toda JSON + .nbt (data/fronteira/worldgen e structure).
 * Aqui fica só o que precisa de código: avançar o Diário quando o jogador entra nela.
 */
public final class ObservatoryService {
	public static final ResourceKey<Structure> BURIED_OBSERVATORY = ResourceKey.create(Registries.STRUCTURE, Fronteira.id("buried_observatory"));
	public static final Identifier EXPLORE_OBJECTIVE = Fronteira.id("act1/explore_observatory");
	/** Ao chegar na arena (o próprio Astrolábio confere, spec 0008). */
	public static final Identifier AWAKEN_OBJECTIVE = Fronteira.id("act1/awaken_astrolabe");
	/** Depois de vencer o Astrolábio. */
	public static final Identifier DEFEATED_OBJECTIVE = Fronteira.id("act1/astrolabe_defeated");

	/** Uma checagem por segundo basta: ninguém atravessa a cúpula inteira em menos que isso. */
	private static final int CHECK_INTERVAL_TICKS = 20;

	private ObservatoryService() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ObservatoryService::tick);
	}

	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % CHECK_INTERVAL_TICKS != 0) {
			return;
		}
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		// Loop por índice: evita criar um Iterator a cada execução.
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			// Só quem ainda procura as ruínas paga a consulta; os demais saem aqui (nunca regride o objetivo).
			if (player.isSpectator() || !PlayerData.FIRST_OBJECTIVE.equals(JournalService.data(player).objective())) {
				continue;
			}
			if (isInside(player)) {
				JournalService.setObjective(player, EXPLORE_OBJECTIVE);
			}
		}
	}

	/**
	 * Se o jogador está dentro de alguma peça do Observatório. Lê só as referências de estrutura do chunk dele
	 * (já carregado), sem varrer blocos nem entidades.
	 */
	public static boolean isInside(ServerPlayer player) {
		ServerLevel level = player.level();
		Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(BURIED_OBSERVATORY);
		if (structure == null) {
			return false; // datapack sem a estrutura (ex.: removida por outro datapack)
		}
		return level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure).isValid();
	}
}
