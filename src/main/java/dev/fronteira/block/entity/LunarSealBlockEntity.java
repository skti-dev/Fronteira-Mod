package dev.fronteira.block.entity;

import dev.fronteira.block.LunarSealBlock;
import dev.fronteira.block.PedestalSun;
import dev.fronteira.journal.JournalService;
import dev.fronteira.player.PlayerData;
import dev.fronteira.registry.ModBlockEntities;
import dev.fronteira.registry.ModBlocks;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.world.LunarSecret;
import dev.fronteira.world.LunarSecretService;
import dev.fronteira.world.SecretTuning;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Estado do Selo Lunar (spec 0009): quais sóis já têm fragmento (máscara salva no mundo). Abre a porta do Cofre quando
 * os 3 estão no lugar numa noite de lua cheia, e depois some junto com a porta.
 * Performance: o ticker só trabalha a cada 20 ticks (O(jogadores do mundo)); só existe um por Observatório e só roda
 * com o chunk carregado. Busca do selo e abertura rodam no clique/uma vez.
 */
public class LunarSealBlockEntity extends BlockEntity {
	private int filled;

	public LunarSealBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.LUNAR_SEAL, pos, state);
	}

	public boolean isComplete() {
		return this.filled == PedestalSun.ALL;
	}

	/** Um pedestal deste Observatório recebeu o fragmento. */
	public void onPedestalFilled(PedestalSun sun, ServerPlayer player) {
		int next = this.filled | sun.bit();
		if (next != this.filled) {
			this.filled = next;
			setChanged();
		}
		if (isComplete() && this.level instanceof ServerLevel level && !tryOpen(level)) {
			LunarSecret.actionBar(player, "message.fronteira.seal.missing_light");
		}
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, LunarSealBlockEntity seal) {
		if ((level.getGameTime() + pos.hashCode()) % SecretTuning.CHECK_INTERVAL_TICKS != 0 || !(level instanceof ServerLevel serverLevel)) {
			return;
		}
		double radiusSq = SecretTuning.DISCOVER_RADIUS * SecretTuning.DISCOVER_RADIUS;
		List<ServerPlayer> players = serverLevel.players();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.isSpectator() || !player.isAlive()) {
				continue;
			}
			double dx = player.getX() - (pos.getX() + 0.5);
			double dz = player.getZ() - (pos.getZ() + 0.5);
			if (dx * dx + dz * dz <= radiusSq && Math.abs(player.getY() - pos.getY()) <= SecretTuning.DISCOVER_HEIGHT) {
				discover(player);
			}
		}
		if (seal.isComplete()) {
			seal.tryOpen(serverLevel); // fragmentos encaixados de dia: abre quando a lua cheia chegar
		}
	}

	/** Abre se for noite de lua cheia. Retorna se abriu. */
	public boolean tryOpen(ServerLevel level) {
		if (!isComplete() || isRemoved() || !LunarSecret.isFullMoonNight(level)) {
			return false;
		}
		open(level);
		return true;
	}

	/**
	 * Some com a porta 3×3 (só Pedra Selada no plano do selo), apaga as barreiras que enchem o corredor e o Cofre
	 * (busca em largura a partir de trás da porta, só por barreira, com limite) e por último o próprio selo.
	 */
	private void open(ServerLevel level) {
		BlockPos pos = getBlockPos();
		Direction facing = getBlockState().getValue(LunarSealBlock.FACING);
		Direction side = facing.getClockWise();
		Direction behind = facing.getOpposite();

		level.playSound(null, pos, ModSounds.LUNAR_SEAL_OPEN, SoundSource.BLOCKS, 2.0F, 1.0F);
		level.playSound(null, pos, ModSounds.LUNAR_SEAL_GRIND, SoundSource.BLOCKS, 1.5F, 1.0F);
		level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5 + facing.getStepX(), pos.getY() + 0.5, pos.getZ() + 0.5 + facing.getStepZ(),
			40, 1.0, 1.0, 1.0, 0.05);

		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		for (int a = -1; a <= 1; a++) {
			for (int b = -1; b <= 1; b++) {
				BlockPos cell = pos.offset(side.getStepX() * a, b, side.getStepZ() * a);
				if ((a != 0 || b != 0) && level.getBlockState(cell).is(ModBlocks.SEALED_STONE)) {
					level.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
				BlockPos back = cell.relative(behind);
				if (seen.add(back) && level.getBlockState(back).is(Blocks.BARRIER)) {
					queue.add(back);
				}
			}
		}
		int removed = 0;
		while (!queue.isEmpty() && removed < SecretTuning.MAX_BARRIERS) {
			BlockPos current = queue.poll();
			level.setBlock(current, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			removed++;
			for (Direction direction : Direction.values()) {
				BlockPos next = current.relative(direction);
				if (seen.add(next) && level.getBlockState(next).is(Blocks.BARRIER)) {
					queue.add(next);
				}
			}
		}

		Component message = Component.translatable("message.fronteira.seal.opened").withStyle(ChatFormatting.AQUA);
		double announceSq = SecretTuning.ANNOUNCE_RADIUS * SecretTuning.ANNOUNCE_RADIUS;
		List<ServerPlayer> players = level.players();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= announceSq) {
				player.sendSystemMessage(message, false);
			}
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); // some com esta entidade de bloco
	}

	/** O jogador percebe o segredo: libera a anotação "Algo parece incompleto" (uma vez; nada depois de resolvido). */
	public static void discover(ServerPlayer player) {
		PlayerData data = JournalService.data(player);
		if (LunarSecret.solved(data) || data.entries().contains(LunarSecret.VAULT_ENTRY)) {
			return;
		}
		if (JournalService.unlockEntry(player, LunarSecret.VAULT_ENTRY)) {
			LunarSecretService.onDiscovered(player);
		}
	}

	/**
	 * Selo mais próximo (dentro do raio) nas entidades de bloco dos chunks vizinhos já carregados. Não carrega chunk nem
	 * olha blocos. Só para cliques (pedestal, mural).
	 */
	public static @Nullable LunarSealBlockEntity findNear(ServerLevel level, BlockPos pos) {
		int radius = SecretTuning.SEAL_SEARCH_RADIUS;
		double bestSq = (double) radius * radius;
		LunarSealBlockEntity best = null;
		for (int cx = (pos.getX() - radius) >> 4; cx <= (pos.getX() + radius) >> 4; cx++) {
			for (int cz = (pos.getZ() - radius) >> 4; cz <= (pos.getZ() + radius) >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
					if (blockEntity instanceof LunarSealBlockEntity seal && !seal.isRemoved()) {
						double distSq = seal.getBlockPos().distSqr(pos);
						if (distSq <= bestSq) {
							bestSq = distSq;
							best = seal;
						}
					}
				}
			}
		}
		return best;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("filled", this.filled);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.filled = input.getIntOr("filled", 0) & PedestalSun.ALL;
	}
}
