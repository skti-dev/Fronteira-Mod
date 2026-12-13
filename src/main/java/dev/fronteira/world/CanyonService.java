package dev.fronteira.world;

import dev.fronteira.Fronteira;
import dev.fronteira.journal.JournalService;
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
 * Cânion das Dunas (spec 0012): a estrutura é toda JSON + .nbt; aqui só o avanço do Diário ao entrar nela. A chegada ao
 * fundo fica no Coração de Areia ({@link dev.fronteira.block.entity.SandHeartBlockEntity}).
 */
public final class CanyonService {
	public static final ResourceKey<Structure> DUNE_CANYON = ResourceKey.create(Registries.STRUCTURE, Fronteira.id("dune_canyon"));
	/** Entrou no cânion. */
	public static final Identifier EXPLORE_OBJECTIVE = Fronteira.id("act2/explore_canyon");
	/** Chegou perto do Coração de Areia (fim do conteúdo da 0012). */
	public static final Identifier DEPTHS_OBJECTIVE = Fronteira.id("act2/canyon_depths");
	/** Venceu a Maré de Areia (0013). */
	public static final Identifier TIDE_DEFEATED_OBJECTIVE = Fronteira.id("act2/tide_defeated");
	/** Calçou as Botas do Deslize (0014; fim do conteúdo da v0.2). */
	public static final Identifier SLIDE_BOOTS_OBJECTIVE = Fronteira.id("act2/slide_boots");

	private CanyonService() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(CanyonService::tick);
	}

	/** 1× por segundo, só para quem segue a bússola ou já está nas dunas (os demais saem no primeiro if). */
	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % CanyonTuning.ENTRY_CHECK_TICKS != 0) {
			return;
		}
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.isSpectator()) {
				continue;
			}
			Identifier objective = JournalService.data(player).objective();
			if ((StarCompassService.DUNES_OBJECTIVE.equals(objective) || StarCompassService.FOLLOW_OBJECTIVE.equals(objective))
					&& isInside(player)) {
				JournalService.setObjective(player, EXPLORE_OBJECTIVE);
			}
		}
	}

	/** Lê só as referências de estrutura do chunk do jogador (já carregado), sem varrer blocos nem entidades. */
	public static boolean isInside(ServerPlayer player) {
		ServerLevel level = player.level();
		Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(DUNE_CANYON);
		if (structure == null) {
			return false; // datapack sem a estrutura
		}
		return level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure).isValid();
	}
}
