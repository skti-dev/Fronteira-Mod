package dev.fronteira.world;

import dev.fronteira.Fronteira;
import dev.fronteira.journal.JournalService;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.registry.ModTags;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;

/**
 * Bússola Estelar (spec 0010): busca do alvo, mensagens e o caminho do Ato 2 no Diário.
 * Tudo no servidor; o alvo chega ao cliente pelo componente do item (sync normal do inventário).
 */
public final class StarCompassService {
	/** Ato 2: depois de ter a bússola calibrada. */
	public static final Identifier FOLLOW_OBJECTIVE = Fronteira.id("act2/follow_compass");
	/** Ato 2: chegou ao deserto (desde a 0012, a ruína está perto). */
	public static final Identifier DUNES_OBJECTIVE = Fronteira.id("act2/dunes_reached");

	/** 8 direções a partir do norte, no sentido horário (chaves direction.fronteira.<id>). */
	private static final String[] DIRECTIONS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

	private StarCompassService() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(StarCompassService::tick);
	}

	/**
	 * Procura a estrutura-alvo mais próxima (a mesma busca do /locate e dos mapas de exploração) e grava no item. Cara:
	 * só roda ao calibrar, nunca por tick. Null também quando o mundo tem a geração de estruturas desligada.
	 */
	public static void calibrate(ServerPlayer player, ItemStack stack, ServerLevel level) {
		long start = System.nanoTime();
		BlockPos found = level.findNearestMapStructure(ModTags.STAR_COMPASS_STRUCTURE, player.blockPosition(),
			CompassTuning.STRUCTURE_SEARCH_SECTORS, false);
		Fronteira.LOGGER.debug("Bússola Estelar: busca em {} ms (achou: {})", (System.nanoTime() - start) / 1_000_000L, found != null);

		if (found == null) {
			// Componente com alvo vazio: a agulha gira e o inventoryTick não tenta de novo (o clique direito tenta).
			stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.empty(), false));
			player.sendSystemMessage(Component.translatable("item.fronteira.star_compass.no_target").withStyle(ChatFormatting.GRAY), true);
			return;
		}

		BlockPos target = found;
		// tracked = false: nada no vanilla limpa esse alvo (só o CompassItem procura magnetita, e só com tracked).
		stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), target)), false));
		player.sendSystemMessage(pointsMessage(player, target), true);
		// Pacote direto: player.playSound no servidor tocaria para todos MENOS o próprio jogador.
		player.connection.send(new ClientboundSoundPacket(
			BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.STAR_COMPASS_CALIBRATE), SoundSource.PLAYERS,
			player.getX(), player.getY(), player.getZ(), 1f, 1f, player.getRandom().nextLong()));
		advanceObjective(player, stack);
	}

	/** Bússola calibrada no inventário: depois do Astrolábio, abre o Ato 2. Nunca pula nem volta etapas. */
	public static void advanceObjective(ServerPlayer player, ItemStack stack) {
		LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
		if (tracker == null || tracker.target().isEmpty()) {
			return;
		}
		if (ObservatoryService.DEFEATED_OBJECTIVE.equals(JournalService.data(player).objective())) {
			JournalService.setObjective(player, FOLLOW_OBJECTIVE);
		}
	}

	/** Nether/End: não há estrelas para seguir. */
	public static void sendUnreachable(ServerPlayer player) {
		player.sendSystemMessage(Component.translatable("item.fronteira.star_compass.unreachable").withStyle(ChatFormatting.GRAY), true);
	}

	/** "A agulha aponta para uma ruína nas dunas: ~1200 blocos a sudoeste." (ou "a ruína está aqui"). */
	private static Component pointsMessage(ServerPlayer player, BlockPos target) {
		double dx = target.getX() + 0.5 - player.getX();
		double dz = target.getZ() + 0.5 - player.getZ();
		double distance = Math.sqrt(dx * dx + dz * dz);
		if (distance < CompassTuning.HERE_DISTANCE) {
			return Component.translatable("item.fronteira.star_compass.here").withStyle(ChatFormatting.DARK_AQUA);
		}
		int rounded = Math.max(CompassTuning.DISTANCE_ROUNDING,
			(int) Math.round(distance / CompassTuning.DISTANCE_ROUNDING) * CompassTuning.DISTANCE_ROUNDING);
		// atan2(dx, -dz): 0° = norte (-Z), 90° = leste (+X).
		double degrees = Math.toDegrees(Math.atan2(dx, -dz));
		String direction = DIRECTIONS[Mth.positiveModulo((int) Math.round(degrees / 45.0), DIRECTIONS.length)];
		return Component.translatable("item.fronteira.star_compass.points", rounded,
			Component.translatable("direction.fronteira." + direction)).withStyle(ChatFormatting.DARK_AQUA);
	}

	/** Chegada ao deserto: 1× por segundo, só para quem segue a bússola (leitura O(1) do bioma do chunk carregado). */
	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % CompassTuning.ARRIVAL_CHECK_TICKS != 0) {
			return;
		}
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		// Loop por índice: evita criar um Iterator a cada execução.
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.isSpectator() || !FOLLOW_OBJECTIVE.equals(JournalService.data(player).objective())) {
				continue;
			}
			ServerLevel level = player.level();
			if (level.dimension() == Level.OVERWORLD && level.getBiome(player.blockPosition()).is(ModTags.DUNES_BIOMES)) {
				JournalService.setObjective(player, DUNES_OBJECTIVE);
			}
		}
	}
}
