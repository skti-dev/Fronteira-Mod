package dev.fronteira.ability;

import dev.fronteira.combat.CombatTuning;
import dev.fronteira.hint.HintService;
import dev.fronteira.player.DashMark;
import dev.fronteira.player.ModAttachments;
import dev.fronteira.registry.ModAttributes;
import dev.fronteira.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Esquiva: impulso rápido no chão, na direção em que o jogador está andando (para trás se parado).
 * A direção vem do input de WASD que o vanilla já envia ao servidor (só booleanos), nunca de um vetor do cliente.
 */
public final class DashAbility implements Ability {
	@Override
	public float staminaCost(ServerPlayer player) {
		return (float) player.getAttributeValue(ModAttributes.DASH_COST);
	}

	@Override
	public int cooldownTicks(ServerPlayer player) {
		return (int) Math.round(player.getAttributeValue(ModAttributes.DASH_COOLDOWN));
	}

	@Override
	public boolean canUse(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isFallFlying() || player.isInWater()
				|| player.isSwimming() || player.isSleeping()) {
			return false;
		}
		if (player.onGround()) {
			player.removeAttached(ModAttachments.AIR_DASHES_USED); // pousou: recarrega (o StaminaService também limpa)
			return true;
		}
		return airDashesLeft(player) > 0; // no ar: só com esquivas no ar (atributo; as Botas do Deslize dão 1)
	}

	/** Esquivas no ar que ainda restam neste salto. */
	private static int airDashesLeft(ServerPlayer player) {
		int max = (int) player.getAttributeValue(ModAttributes.AIR_DASHES);
		return max - player.getAttachedOrElse(ModAttachments.AIR_DASHES_USED, 0);
	}

	@Override
	public void execute(ServerPlayer player) {
		// Já normalizado e girado pelo olhar; ZERO quando nenhuma tecla de movimento está apertada.
		Vec3 intent = player.getLastClientMoveIntent();
		double dirX;
		double dirZ;
		if (intent.lengthSqr() < 1.0E-4) {
			// Parado: passo para trás (oposto ao olhar, só no plano horizontal).
			float yaw = player.getYRot() * Mth.DEG_TO_RAD;
			dirX = Mth.sin(yaw);
			dirZ = -Mth.cos(yaw);
		} else {
			dirX = intent.x;
			dirZ = intent.z;
		}

		// Marca de onde e quando saiu (antes do impulso): a Maré de Areia reconhece a esquiva perfeita por ela (0013).
		player.setAttached(ModAttachments.LAST_DASH, new DashMark(player.level().getServer().getTickCount(), player.getX(), player.getZ()));

		boolean inAir = !player.onGround();
		if (inAir) {
			player.setAttached(ModAttachments.AIR_DASHES_USED, player.getAttachedOrElse(ModAttachments.AIR_DASHES_USED, 0) + 1);
		}
		double speed = player.getAttributeValue(ModAttributes.DASH_DISTANCE)
			* (inAir ? CombatTuning.AIR_DASH_DISTANCE_TO_SPEED : CombatTuning.DASH_DISTANCE_TO_SPEED);
		// Sem impulso vertical: no ar o atrito é bem menor e a distância deixaria de bater com o atributo.
		player.setDeltaMovement(dirX * speed, 0.0, dirZ * speed);
		player.hurtMarked = true; // faz o servidor mandar o novo movimento ao próprio jogador (mesmo caminho do knockback)

		ServerLevel level = player.level();
		level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PLAYER_DASH, SoundSource.PLAYERS, 0.5f, 1.0f);
		level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.1, player.getZ(), 6, 0.25, 0.05, 0.25, 0.02);

		HintService.show(player, HintService.FIRST_DASH);
	}
}
