package dev.fronteira.entity.astrolabe;

import dev.fronteira.hint.HintService;
import dev.fronteira.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Máquina de estados dos ataques do Astrolábio (spec 0008), no padrão do SentinelChargeGoal, mas tocada direto pelo
 * {@link Astrolabe#customServerAiStep}: movimento e alvo já são próprios, um Goal não acrescentaria nada.
 * Todo ataque começa com um aviso (estado *_WINDUP) que o cliente desenha. Por tick: só o estado atual;
 * o feixe testa só os jogadores da arena com conta de reta (sem varrer entidades, sem alocar).
 */
final class AstrolabeCombat {
	private final Astrolabe boss;
	/** Esferas vivas disparadas por ele (máx. ORBS_MAX_ALIVE). */
	private final List<AstralOrb> orbs = new ArrayList<>(AstrolabeTuning.ORBS_MAX_ALIVE);
	private int pauseLeft;
	private int ticksSinceAttack;
	private int attackCount;
	/** Feixe travado no início do aviso: origem, direção (normalizada) e altura. */
	private double beamOriginX;
	private double beamOriginZ;
	private double beamDirX;
	private double beamDirZ;
	private double beamY;

	AstrolabeCombat(Astrolabe boss) {
		this.boss = boss;
	}

	void tick(ServerLevel level, AstrolabePhase phase) {
		int index = AstrolabeTuning.index(phase);
		switch (this.boss.attack()) {
			case NONE -> tickIdle(phase);
			case ORBS_WINDUP -> {
				int ticks = this.boss.advanceAttackTicks();
				lookAtTarget();
				if (ticks % 5 == 1) {
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.boss.getX(), this.boss.getY() + 1.0, this.boss.getZ(),
						4, 0.6, 0.6, 0.6, 0.05);
				}
				if (ticks >= AstrolabeTuning.ORBS_WINDUP_TICKS) {
					fireOrbs(level);
					finish(index);
				}
			}
			case BEAM_WINDUP -> {
				if (this.boss.advanceAttackTicks() >= AstrolabeTuning.BEAM_WINDUP_TICKS[index]) {
					this.boss.setAttack(AstrolabeAttack.BEAM_FIRE);
					this.boss.playSound(ModSounds.ASTROLABE_BEAM_FIRE, 2.0F, 1.0F);
				}
			}
			case BEAM_FIRE -> {
				int ticks = this.boss.advanceAttackTicks();
				hitBeam(level, phase != AstrolabePhase.RINGS); // em X desde a fase 2 (pedido do teste)
				if (ticks >= AstrolabeTuning.BEAM_FIRE_TICKS) {
					finish(index);
				}
			}
			case SLAM_WINDUP -> {
				int ticks = this.boss.advanceAttackTicks();
				lookAtTarget();
				if (ticks % 4 == 1) {
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.boss.getX(), this.boss.getY() + 1.0, this.boss.getZ(),
						3, 0.3, 0.3, 0.3, 0.02);
				}
				if (ticks >= AstrolabeTuning.SLAM_WINDUP_TICKS[index]) {
					this.boss.setAttack(AstrolabeAttack.SLAM);
					strike(level);
				}
			}
			// O golpe dura 1 tick: se nada o trocou (aparado → EXPOSED), recupera.
			case SLAM -> this.boss.setAttack(AstrolabeAttack.RECOVER);
			case EXPOSED -> {
				int ticks = this.boss.advanceAttackTicks();
				if (ticks % 10 == 1) {
					level.sendParticles(ParticleTypes.END_ROD, this.boss.getX(), this.boss.getY() + 1.0, this.boss.getZ(),
						3, 0.2, 0.2, 0.2, 0.01);
				}
				if (ticks >= AstrolabeTuning.EXPOSED_TICKS[index]) {
					finish(index);
				}
			}
			case RECOVER -> {
				if (this.boss.advanceAttackTicks() >= AstrolabeTuning.RECOVER_TICKS) {
					finish(index);
				}
			}
		}
	}

	/** Entre ataques: espera a pausa e escolhe o próximo conforme a fase. */
	private void tickIdle(AstrolabePhase phase) {
		this.ticksSinceAttack++;
		if (this.pauseLeft > 0) {
			this.pauseLeft--;
			return;
		}
		LivingEntity target = this.boss.getTarget();
		if (!Astrolabe.isValidTarget(target)) {
			return;
		}
		if (phase == AstrolabePhase.RINGS) {
			pruneOrbs();
			if (this.attackCount++ % 2 == 0 && this.orbs.size() < AstrolabeTuning.ORBS_MAX_ALIVE) {
				this.boss.setAttack(AstrolabeAttack.ORBS_WINDUP);
				this.boss.playSound(ModSounds.ASTROLABE_ORBS_WINDUP, 1.5F, 1.0F);
			} else {
				startBeam(target);
			}
			return;
		}
		double dx = target.getX() - this.boss.getX();
		double dz = target.getZ() - this.boss.getZ();
		if (dx * dx + dz * dz <= AstrolabeTuning.SLAM_RANGE * AstrolabeTuning.SLAM_RANGE
			&& Math.abs(target.getY() - this.boss.getY()) <= 3.0) {
			this.boss.setAttack(AstrolabeAttack.SLAM_WINDUP);
			this.boss.playSound(ModSounds.ASTROLABE_SLAM_WINDUP, 1.5F, 1.0F);
		} else if (this.ticksSinceAttack >= AstrolabeTuning.CHASE_BEAM_TICKS) {
			startBeam(target);
		}
	}

	private void finish(int index) {
		this.boss.setAttack(AstrolabeAttack.NONE);
		this.pauseLeft = AstrolabeTuning.PAUSE_TICKS[index];
		this.ticksSinceAttack = 0;
	}

	void onPhaseChanged() {
		this.pauseLeft = AstrolabeTuning.PAUSE_TICKS[0];
		this.ticksSinceAttack = 0;
	}

	/** Volta ao estado inicial e some com as esferas dele (reset, morte, remoção). */
	void reset() {
		for (int i = 0, size = this.orbs.size(); i < size; i++) {
			this.orbs.get(i).discard();
		}
		this.orbs.clear();
		this.pauseLeft = 0;
		this.ticksSinceAttack = 0;
		this.attackCount = 0;
	}

	private void lookAtTarget() {
		LivingEntity target = this.boss.getTarget();
		if (target != null) {
			this.boss.getLookControl().setLookAt(target, 30.0F, 30.0F);
		}
	}

	// ------------------------------------------------------------------ esferas

	private void pruneOrbs() {
		for (int i = this.orbs.size() - 1; i >= 0; i--) {
			if (this.orbs.get(i).isRemoved()) {
				this.orbs.remove(i);
			}
		}
	}

	private void fireOrbs(ServerLevel level) {
		LivingEntity target = this.boss.getTarget();
		if (!Astrolabe.isValidTarget(target)) {
			return;
		}
		pruneOrbs();
		int count = Math.min(1 + this.boss.getRandom().nextInt(3), AstrolabeTuning.ORBS_MAX_ALIVE - this.orbs.size());
		for (int i = 0; i < count; i++) {
			// Evento raro (uma salva a cada poucos segundos): alocar as entidades aqui não pesa.
			AstralOrb orb = new AstralOrb(level, this.boss);
			double dx = target.getX() - orb.getX();
			double dy = target.getY(0.5) - orb.getY();
			double dz = target.getZ() - orb.getZ();
			orb.shoot(dx, dy, dz, AstrolabeTuning.ORB_SPEED, i == 0 ? 0.0F : AstrolabeTuning.ORB_SPREAD);
			level.addFreshEntity(orb);
			this.orbs.add(orb);
		}
		this.boss.playSound(ModSounds.ASTROLABE_ORBS_FIRE, 1.5F, 1.0F);
	}

	// ------------------------------------------------------------------ feixe

	private void startBeam(LivingEntity target) {
		this.beamOriginX = this.boss.getX();
		this.beamOriginZ = this.boss.getZ();
		double dx = target.getX() - this.beamOriginX;
		double dz = target.getZ() - this.beamOriginZ;
		double length = Math.sqrt(dx * dx + dz * dz);
		if (length < 1.0E-3) {
			dx = 1.0;
			dz = 0.0;
			length = 1.0;
		}
		this.beamDirX = dx / length;
		this.beamDirZ = dz / length;
		this.beamY = this.boss.home().getY() + AstrolabeTuning.BEAM_HEIGHT;
		this.boss.setBeam((float) Mth.atan2(this.beamDirZ, this.beamDirX), (float) this.beamY);
		this.boss.setAttack(AstrolabeAttack.BEAM_WINDUP);
		this.boss.playSound(ModSounds.ASTROLABE_BEAM_WINDUP, 2.0F, 1.0F);
		if (target instanceof ServerPlayer player) {
			HintService.onAstrolabeBeam(player);
		}
	}

	/** Reta(s) do feixe contra os jogadores da arena. Nas fases 2 e 3, a perpendicular também (feixes em X). */
	private void hitBeam(ServerLevel level, boolean cross) {
		List<ServerPlayer> fighters = this.boss.fighters();
		for (int i = 0, size = fighters.size(); i < size; i++) {
			ServerPlayer player = fighters.get(i);
			if (!Astrolabe.isValidTarget(player) || player.getY() > this.beamY || player.getY() + player.getBbHeight() < this.beamY) {
				continue;
			}
			double dx = player.getX() - this.beamOriginX;
			double dz = player.getZ() - this.beamOriginZ;
			double along = dx * this.beamDirX + dz * this.beamDirZ;
			double across = dx * this.beamDirZ - dz * this.beamDirX;
			double halfWidth = AstrolabeTuning.BEAM_HALF_WIDTH + player.getBbWidth() * 0.5;
			boolean hit = Math.abs(along) <= AstrolabeTuning.BEAM_LENGTH && Math.abs(across) <= halfWidth;
			if (!hit && cross) {
				hit = Math.abs(across) <= AstrolabeTuning.BEAM_LENGTH && Math.abs(along) <= halfWidth;
			}
			if (hit) {
				// Magia indireta: fora da tag parryable (feixe se esquiva, não se apara). Os i-frames evitam dano por tick.
				player.hurtServer(level, this.boss.damageSources().indirectMagic(this.boss, this.boss), AstrolabeTuning.BEAM_DAMAGE);
			}
		}
	}

	// ------------------------------------------------------------------ golpe

	private void strike(ServerLevel level) {
		LivingEntity target = this.boss.getTarget();
		this.boss.playSound(ModSounds.ASTROLABE_SLAM, 1.5F, 1.0F);
		if (Astrolabe.isValidTarget(target)) {
			double dx = target.getX() - this.boss.getX();
			double dz = target.getZ() - this.boss.getZ();
			double reach = AstrolabeTuning.SLAM_RANGE + 0.5;
			if (dx * dx + dz * dz <= reach * reach && Math.abs(target.getY() - this.boss.getY()) <= 3.0) {
				// Se o jogador aparar, o ParryService chama boss.onParried() aqui dentro e o ataque vira EXPOSED.
				boolean hurt = target.hurtServer(level, this.boss.damageSources().mobAttack(this.boss), AstrolabeTuning.SLAM_DAMAGE);
				if (hurt) {
					target.knockback(AstrolabeTuning.SLAM_KNOCKBACK, this.boss.getX() - target.getX(), this.boss.getZ() - target.getZ());
					target.hurtMarked = true;
				}
			}
		}
		level.sendParticles(ParticleTypes.EXPLOSION, this.boss.getX(), this.boss.getY() + 0.5, this.boss.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
	}
}
