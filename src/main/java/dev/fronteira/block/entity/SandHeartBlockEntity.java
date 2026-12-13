package dev.fronteira.block.entity;

import dev.fronteira.block.SandHeartBlock;
import dev.fronteira.entity.boss.VestigeArena;
import dev.fronteira.entity.sandtide.SandTide;
import dev.fronteira.entity.sandtide.SandTideTuning;
import dev.fronteira.journal.JournalService;
import dev.fronteira.registry.ModBlockEntities;
import dev.fronteira.registry.ModEntities;
import dev.fronteira.world.CanyonService;
import dev.fronteira.world.CanyonTuning;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Coração de Areia (spec 0012/0013). Sem estado salvo próprio (o "vencido" mora no blockstate SPENT). 1× por segundo:
 * quem chegou perto avança o Diário e, se a Maré de Areia ainda não foi vencida aqui, ela é chamada.
 * Performance: O(jogadores do mundo) a cada 20 ticks, um por cânion, só com o chunk carregado. A busca por uma Maré
 * já presente (caixa da câmara) só roda quando há alguém perto e o Coração não está vencido.
 */
public class SandHeartBlockEntity extends BlockEntity {
	public SandHeartBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SAND_HEART, pos, state);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, SandHeartBlockEntity heart) {
		// Deslocamento pelo hash: vários corações não trabalham todos no mesmo tick.
		if (Math.floorMod(level.getGameTime() + pos.hashCode(), CanyonTuning.HEART_CHECK_TICKS) != 0
				|| !(level instanceof ServerLevel serverLevel)) {
			return;
		}
		double radiusSq = CanyonTuning.HEART_RADIUS * CanyonTuning.HEART_RADIUS;
		boolean summoner = false;
		List<ServerPlayer> players = serverLevel.players();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.isSpectator() || !player.isAlive()) {
				continue;
			}
			double dx = player.getX() - (pos.getX() + 0.5);
			double dz = player.getZ() - (pos.getZ() + 0.5);
			if (dx * dx + dz * dz > radiusSq || Math.abs(player.getY() - pos.getY()) > CanyonTuning.HEART_HEIGHT) {
				continue;
			}
			if (CanyonService.EXPLORE_OBJECTIVE.equals(JournalService.data(player).objective())) {
				JournalService.setObjective(player, CanyonService.DEPTHS_OBJECTIVE);
			}
			summoner |= VestigeArena.isValidTarget(player);
		}
		if (summoner && !state.getValue(SandHeartBlock.SPENT) && serverLevel.getDifficulty() != Difficulty.PEACEFUL) {
			heart.summonIfAbsent(serverLevel, pos);
		}
	}

	/** Chama a Maré se não houver nenhuma na câmara (inclusive uma vinda de save, que ainda vai se descartar). */
	private void summonIfAbsent(ServerLevel level, BlockPos pos) {
		double r = SandTideTuning.ARENA_RADIUS + SandTideTuning.ARENA_MARGIN;
		AABB chamber = new AABB(pos).inflate(r, SandTideTuning.ARENA_HEIGHT, r);
		if (!level.getEntitiesOfClass(SandTide.class, chamber).isEmpty()) {
			return;
		}
		SandTide tide = ModEntities.SAND_TIDE.create(level, EntitySpawnReason.TRIGGERED);
		if (tide == null) {
			return;
		}
		// Casa = 1 acima do piso, no centro do poço (o Coração fica em cima do piso, no centro).
		tide.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		tide.setHeart(pos);
		tide.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.TRIGGERED, null);
		level.addFreshEntity(tide);
	}

	/** A Maré foi vencida aqui: apaga e não chama mais. */
	public void markSpent() {
		if (this.level != null && !getBlockState().getValue(SandHeartBlock.SPENT)) {
			this.level.setBlock(this.worldPosition, getBlockState().setValue(SandHeartBlock.SPENT, true), Block.UPDATE_ALL);
		}
	}
}
