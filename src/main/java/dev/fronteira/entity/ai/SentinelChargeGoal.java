package dev.fronteira.entity.ai;

import dev.fronteira.entity.SentinelState;
import dev.fronteira.entity.SentinelTuning;
import dev.fronteira.entity.StoneSentinel;
import dev.fronteira.hint.HintService;
import dev.fronteira.registry.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Investida telegrafada do Vigia de Pedra: aviso → investida reta → recuperação / tonto / atordoado.
 * Uma máquina de estados num goal só, toda no servidor.
 * Performance: canUse avalia de 10 em 10 ticks; durante a investida só testa a caixa do próprio alvo
 * (nada de varrer entidades); o estado só é sincronizado quando muda.
 */
public final class SentinelChargeGoal extends Goal {
	private static final double MIN_DISTANCE_SQR = SentinelTuning.CHARGE_MIN_DISTANCE * SentinelTuning.CHARGE_MIN_DISTANCE;
	private static final double MAX_DISTANCE_SQR = SentinelTuning.CHARGE_MAX_DISTANCE * SentinelTuning.CHARGE_MAX_DISTANCE;

	private final StoneSentinel sentinel;
	/** Alvo capturado no start(): o targetSelector roda à parte e pode trocar/zerar o alvo do mob. */
	private @Nullable LivingEntity target;
	/** Tempo de jogo da próxima checagem de canUse (o seletor chama canUse a cada 2 ticks; contador local falharia). */
	private long nextCheckTick;
	/** Tempo de jogo a partir do qual pode investir de novo. */
	private long nextChargeTick;
	/** Direção horizontal (normalizada) para onde ele encara no aviso e que trava na investida. */
	private double dirX;
	private double dirZ;

	public SentinelChargeGoal(StoneSentinel sentinel) {
		this.sentinel = sentinel;
		// Sem JUMP: o FloatGoal continua rodando na água.
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		long now = this.sentinel.level().getGameTime();
		if (now < this.nextCheckTick) {
			return false;
		}
		this.nextCheckTick = now + SentinelTuning.CHARGE_CHECK_INTERVAL;
		if (now < this.nextChargeTick || !this.sentinel.onGround()) {
			return false;
		}
		LivingEntity candidate = this.sentinel.getTarget();
		if (!isValidTarget(candidate)) {
			return false;
		}
		double distanceSqr = this.sentinel.distanceToSqr(candidate);
		if (distanceSqr < MIN_DISTANCE_SQR || distanceSqr > MAX_DISTANCE_SQR
			|| Math.abs(candidate.getY() - this.sentinel.getY()) > SentinelTuning.CHARGE_MAX_HEIGHT_DIFF) {
			return false;
		}
		if (!this.sentinel.getSensing().hasLineOfSight(candidate)) {
			return false;
		}
		this.target = candidate;
		return true;
	}

	private static boolean isValidTarget(@Nullable LivingEntity entity) {
		return entity != null && entity.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity);
	}

	@Override
	public boolean canContinueToUse() {
		return this.sentinel.isAlive() && this.sentinel.sentinelState() != SentinelState.IDLE;
	}

	/** A investida e o atordoamento não são cortados no meio: é o que dá o ritmo justo. */
	@Override
	public boolean isInterruptable() {
		return false;
	}

	/** Sem isso o goal rodaria a cada 2 ticks. */
	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.sentinel.getNavigation().stop();
		this.sentinel.setSentinelState(SentinelState.WINDUP);
		this.sentinel.playSound(ModSounds.SENTINEL_WINDUP, 1.0F, 1.0F);
		if (this.target instanceof ServerPlayer player) {
			HintService.onSentinelCharge(player);
		}
	}

	@Override
	public void stop() {
		this.sentinel.setSentinelState(SentinelState.IDLE);
		this.target = null;
		// Nunca zero: senão ele investiria de novo logo em seguida.
		this.nextChargeTick = this.sentinel.level().getGameTime() + SentinelTuning.RECHARGE_TICKS;
	}

	@Override
	public void tick() {
		SentinelState state = this.sentinel.sentinelState();
		int ticks = this.sentinel.advanceStateTicks();
		switch (state) {
			case WINDUP -> tickWindup(ticks);
			case CHARGE -> tickCharge(ticks);
			case RECOVER -> tickRest(ticks, SentinelTuning.RECOVER_TICKS, false);
			case DAZED -> tickRest(ticks, SentinelTuning.DAZED_TICKS, true);
			case STUNNED -> tickRest(ticks, SentinelTuning.STUNNED_TICKS, true);
			case IDLE -> {
				// canContinueToUse encerra o goal.
			}
		}
	}

	private void tickWindup(int ticks) {
		LivingEntity current = this.target;
		if (!isValidTarget(current)) {
			this.sentinel.setSentinelState(SentinelState.RECOVER);
			return;
		}
		aimAt(current.getX() - this.sentinel.getX(), current.getZ() - this.sentinel.getZ());
		if (ticks <= SentinelTuning.RECOIL_TICKS) {
			// Recua um passo (parte da telegrafia). Depois disso o atrito para ele.
			Vec3 motion = this.sentinel.getDeltaMovement();
			this.sentinel.setDeltaMovement(-this.dirX * SentinelTuning.RECOIL_SPEED, motion.y, -this.dirZ * SentinelTuning.RECOIL_SPEED);
		}
		ServerLevel level = serverLevel();
		if (ticks % 5 == 1) {
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
				this.sentinel.getX() + this.dirX * 0.4, this.sentinel.getEyeY(), this.sentinel.getZ() + this.dirZ * 0.4,
				2, 0.15, 0.05, 0.15, 0.02);
		}
		if (ticks >= SentinelTuning.WINDUP_TICKS) {
			// A direção trava aqui: daqui em diante a investida é reta e dá para esquivar para o lado.
			this.sentinel.setSentinelState(SentinelState.CHARGE);
			this.sentinel.playSound(ModSounds.SENTINEL_CHARGE, 1.0F, 1.0F);
		}
	}

	private void tickCharge(int ticks) {
		LivingEntity current = this.target;
		if (!isValidTarget(current)) {
			this.sentinel.setSentinelState(SentinelState.RECOVER);
			return;
		}
		faceLockedDirection();
		Vec3 motion = this.sentinel.getDeltaMovement();
		this.sentinel.setDeltaMovement(this.dirX * SentinelTuning.CHARGE_SPEED, motion.y, this.dirZ * SentinelTuning.CHARGE_SPEED);

		// Só a caixa do alvo; sobrecarga com doubles para não alocar AABB.
		AABB box = this.sentinel.getBoundingBox();
		double m = SentinelTuning.CHARGE_HIT_MARGIN;
		if (current.getBoundingBox().intersects(box.minX - m, box.minY, box.minZ - m, box.maxX + m, box.maxY, box.maxZ + m)) {
			hit(current);
			return; // contato encerra a investida sempre
		}
		// No 1º tick o horizontalCollision ainda é do movimento do recuo (parede atrás não conta).
		if (ticks > 1 && this.sentinel.horizontalCollision) {
			hitWall();
			return;
		}
		if (ticks >= SentinelTuning.CHARGE_MAX_TICKS) {
			this.sentinel.setSentinelState(SentinelState.RECOVER);
		}
	}

	private void hit(LivingEntity current) {
		ServerLevel level = serverLevel();
		// Se o jogador aparar, o ParryService chama sentinel.onParried() aqui dentro e o estado vira STUNNED.
		boolean hurt = current.hurtServer(level, this.sentinel.damageSources().mobAttack(this.sentinel), SentinelTuning.CHARGE_DAMAGE);
		if (hurt) {
			// O vanilla empurra para longe do vetor informado: (Vigia − alvo) afasta o alvo do Vigia.
			current.knockback(SentinelTuning.CHARGE_KNOCKBACK, this.sentinel.getX() - current.getX(), this.sentinel.getZ() - current.getZ());
			current.hurtMarked = true; // sem isso um jogador não recebe o empurrão
			this.sentinel.setLastHurtMob(current);
			this.sentinel.playSound(ModSounds.SENTINEL_HIT, 1.0F, 1.0F);
		}
		// Escudo, i-frames ou totem também devolvem false: a investida acaba do mesmo jeito.
		if (this.sentinel.sentinelState() == SentinelState.CHARGE) {
			this.sentinel.setSentinelState(SentinelState.RECOVER);
		}
	}

	private void hitWall() {
		this.sentinel.setSentinelState(SentinelState.DAZED);
		this.sentinel.playSound(ModSounds.SENTINEL_WALL, 0.5F, 1.0F);
		// Evento raro (fim de uma investida): alocar a opção de partícula aqui não pesa.
		serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
			this.sentinel.getX() + this.dirX * 0.6, this.sentinel.getY() + 1.0, this.sentinel.getZ() + this.dirZ * 0.6,
			12, 0.3, 0.4, 0.3, 0.1);
	}

	/** Parado contando o tempo; tonto/atordoado soltam "estrelinhas" sobre a cabeça. */
	private void tickRest(int ticks, int duration, boolean dizzy) {
		this.sentinel.getNavigation().stop();
		if (dizzy && ticks % 10 == 1) {
			serverLevel().sendParticles(ParticleTypes.CRIT,
				this.sentinel.getX(), this.sentinel.getY() + this.sentinel.getBbHeight() + 0.2, this.sentinel.getZ(),
				3, 0.25, 0.05, 0.25, 0.02);
		}
		if (ticks >= duration) {
			this.sentinel.setSentinelState(SentinelState.IDLE); // canContinueToUse → false → stop()
		}
	}

	/** Encara a direção (dx, dz) com corpo, cabeça e rotação: o LookControl sozinho só gira a cabeça. */
	private void aimAt(double dx, double dz) {
		double length = Math.sqrt(dx * dx + dz * dz);
		if (length > 1.0E-4) {
			this.dirX = dx / length;
			this.dirZ = dz / length;
		}
		faceLockedDirection();
	}

	private void faceLockedDirection() {
		float yaw = (float) (Mth.atan2(this.dirZ, this.dirX) * Mth.RAD_TO_DEG) - 90.0F;
		this.sentinel.setYRot(yaw);
		this.sentinel.yBodyRot = yaw;
		this.sentinel.yHeadRot = yaw;
	}

	private ServerLevel serverLevel() {
		return getServerLevel(this.sentinel);
	}
}
