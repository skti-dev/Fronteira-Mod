package dev.fronteira.block.entity;

import dev.fronteira.block.SandVentBlock;
import dev.fronteira.hint.HintService;
import dev.fronteira.registry.ModBlockEntities;
import dev.fronteira.registry.ModDamageTypes;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.world.CanyonTuning;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Respiradouro de Areia (spec 0012). Ciclo fixo de {@link CanyonTuning#CYCLE_TICKS}: aviso ciano (1 s, com som), sopro
 * branco contínuo (0,5 s) que fere e empurra quem está na linha, calma. Só trabalha com um jogador perto.
 * <p>
 * Performance: o ticker roda todo tick, mas a primeira coisa é um módulo; fora do aviso e do sopro (15 de 50 ticks) sai
 * ali, e nada roda sem alguém perto (conferido no começo do ciclo, loop por índice na lista de jogadores do mundo). No
 * sopro, um teste de caixa por jogador do mundo por tick, sem alocação para quem está fora da linha. Partículas e caixa do
 * sopro são constantes/guardadas: nada de {@code new} por tick. Sem estado salvo (o ciclo vem do tempo do mundo).
 */
public class SandVentBlockEntity extends BlockEntity {
	/** Telegrafia (arte.md): ciano no aviso, branco no golpe. */
	private static final DustParticleOptions WARN_DUST = new DustParticleOptions(0x5FE6E0, 1.0F);
	private static final DustParticleOptions BLAST_DUST = new DustParticleOptions(0xFFFFFF, 1.5F);
	private static final BlockParticleOption SAND = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());

	/** Alguém perto neste ciclo (recalculado no começo de cada ciclo; não salvo). */
	private boolean active;
	/** Linha do sopro, calculada uma vez para o FACING guardado ao lado. */
	private @Nullable AABB blastBox;
	private @Nullable Direction blastFacing;

	public SandVentBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SAND_VENT, pos, state);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, SandVentBlockEntity vent) {
		// Menos o atraso: DELAY 1 dispara WAVE_STEP_TICKS depois do DELAY 0, e assim por diante (a onda segue 0→1→2→3).
		int t = Math.floorMod(level.getGameTime() - (long) state.getValue(SandVentBlock.DELAY) * CanyonTuning.WAVE_STEP_TICKS,
			CanyonTuning.CYCLE_TICKS);
		if (t == 0 && level instanceof ServerLevel serverLevel) {
			vent.active = vent.checkPlayers(serverLevel, pos);
		}
		if (!vent.active || !(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (t < CanyonTuning.WARN_TICKS) {
			if (t % CanyonTuning.WARN_PARTICLE_INTERVAL == 0) {
				vent.warn(serverLevel, pos, state, t);
			}
		} else if (t < CanyonTuning.WARN_TICKS + CanyonTuning.BLAST_TICKS) {
			vent.blast(serverLevel, pos, state, t - CanyonTuning.WARN_TICKS);
		}
	}

	/** Começo do ciclo: tem alguém perto? Quem está bem perto recebe a dica (o show sai cedo para quem já viu). */
	private boolean checkPlayers(ServerLevel level, BlockPos pos) {
		double activeSq = CanyonTuning.ACTIVE_RADIUS * CanyonTuning.ACTIVE_RADIUS;
		double hintSq = CanyonTuning.HINT_RADIUS * CanyonTuning.HINT_RADIUS;
		boolean any = false;
		List<ServerPlayer> players = level.players();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.isSpectator() || !player.isAlive()) {
				continue;
			}
			double distSq = player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (distSq <= activeSq) {
				any = true;
				if (distSq <= hintSq) {
					HintService.onSandVentWarning(player);
				}
			}
		}
		return any;
	}

	/** Aviso: a boca brilha ciano; no começo, o som de ar sendo puxado; no fim, a linha inteira acende. */
	private void warn(ServerLevel level, BlockPos pos, BlockState state, int t) {
		Direction facing = state.getValue(SandVentBlock.FACING);
		double mouthX = pos.getX() + 0.5 + facing.getStepX() * 0.6;
		double mouthY = pos.getY() + 0.5;
		double mouthZ = pos.getZ() + 0.5 + facing.getStepZ() * 0.6;
		if (t == 0) {
			level.playSound(null, mouthX, mouthY, mouthZ, ModSounds.SAND_VENT_CHARGE, SoundSource.BLOCKS, 1.0f, 1.0f);
		}
		level.sendParticles(WARN_DUST, mouthX, mouthY, mouthZ, 4, 0.2, 0.25, 0.2, 0.0);
		if (t == CanyonTuning.WARN_TICKS - CanyonTuning.WARN_PARTICLE_INTERVAL) {
			AABB box = box(pos, facing);
			level.sendParticles(WARN_DUST, (box.minX + box.maxX) / 2, box.minY + 0.6, (box.minZ + box.maxZ) / 2,
				10, (box.maxX - box.minX) / 4, 0.3, (box.maxZ - box.minZ) / 4, 0.0);
		}
	}

	/**
	 * Sopro contínuo (tick {@code b} de BLAST_TICKS): clarão branco e areia na linha; fere e empurra só jogadores em
	 * sobrevivência/aventura dentro dela, enquanto durar. A invencibilidade vanilla (10 ticks) limita o dano repetido.
	 */
	private void blast(ServerLevel level, BlockPos pos, BlockState state, int b) {
		Direction facing = state.getValue(SandVentBlock.FACING);
		AABB box = box(pos, facing);
		if (b % CanyonTuning.WARN_PARTICLE_INTERVAL == 0) {
			double cx = (box.minX + box.maxX) / 2;
			double cz = (box.minZ + box.maxZ) / 2;
			double sx = (box.maxX - box.minX) / 4;
			double sz = (box.maxZ - box.minZ) / 4;
			if (b == 0) {
				level.playSound(null, cx, pos.getY() + 0.5, cz, ModSounds.SAND_VENT_BLAST, SoundSource.BLOCKS, 1.0f, 1.0f);
			}
			level.sendParticles(BLAST_DUST, cx, box.minY + 0.8, cz, 10, sx, 0.4, sz, 0.0);
			level.sendParticles(SAND, cx, box.minY + 1.2, cz, 12, sx, 0.5, sz, 0.0);
		}

		List<ServerPlayer> players = level.players();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.isSpectator() || player.isCreative() || !player.isAlive() || !player.getBoundingBox().intersects(box)) {
				continue;
			}
			// DamageSource só para quem está na linha (raro, nunca no caminho comum): fora de caminho quente.
			boolean hurt = player.hurtServer(level, level.damageSources().source(ModDamageTypes.SAND_BLAST), CanyonTuning.BLAST_DAMAGE);
			player.push(facing.getStepX() * CanyonTuning.BLAST_KNOCKBACK, hurt ? CanyonTuning.BLAST_KNOCKBACK_UP : 0.0,
				facing.getStepZ() * CanyonTuning.BLAST_KNOCKBACK);
			player.hurtMarked = true; // manda o empurrão ao próprio jogador (mesmo caminho do dash)
		}
	}

	/** Linha de BLAST_LENGTH blocos a partir da face da boca, 1 de largura e BLAST_HEIGHT de altura. Guardada por FACING. */
	private AABB box(BlockPos pos, Direction facing) {
		if (this.blastBox == null || this.blastFacing != facing) {
			double half = CanyonTuning.BLAST_HALF_WIDTH;
			double ax = pos.getX() + 0.5 + facing.getStepX() * 0.5;
			double az = pos.getZ() + 0.5 + facing.getStepZ() * 0.5;
			double bx = ax + facing.getStepX() * CanyonTuning.BLAST_LENGTH;
			double bz = az + facing.getStepZ() * CanyonTuning.BLAST_LENGTH;
			double padX = facing.getStepX() == 0 ? half : 0.0;
			double padZ = facing.getStepZ() == 0 ? half : 0.0;
			this.blastBox = new AABB(Math.min(ax, bx) - padX, pos.getY(), Math.min(az, bz) - padZ,
				Math.max(ax, bx) + padX, pos.getY() + CanyonTuning.BLAST_HEIGHT, Math.max(az, bz) + padZ);
			this.blastFacing = facing;
		}
		return this.blastBox;
	}
}
