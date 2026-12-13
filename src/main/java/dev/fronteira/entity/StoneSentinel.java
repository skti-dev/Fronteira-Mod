package dev.fronteira.entity;

import dev.fronteira.combat.Parryable;
import dev.fronteira.entity.ai.SentinelChargeGoal;
import dev.fronteira.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Vigia de Pedra: constructo dos Construtores que patrulha o Observatório (spec 0006).
 * Soco fraco de perto; de longe, investida telegrafada (ver {@link SentinelChargeGoal}).
 * Toda a lógica roda no servidor; o cliente só recebe o estado (1 byte) para desenhar olhos e poses.
 */
public class StoneSentinel extends Monster implements Parryable {
	private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(StoneSentinel.class, EntityDataSerializers.BYTE);

	// Sem inicializador explícito: registerGoals() roda dentro do construtor de Mob, antes dos inicializadores daqui.
	/** Servidor: ticks no estado atual (zerado a cada troca). */
	private int stateTicks;
	/** Cliente: tickCount em que o estado mudou (para a animação saber há quanto tempo está nele). */
	private int clientStateStartAge;

	public StoneSentinel(EntityType<? extends StoneSentinel> type, Level level) {
		super(type, level);
		this.xpReward = SentinelTuning.XP;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, SentinelTuning.MAX_HEALTH)
			.add(Attributes.ARMOR, SentinelTuning.ARMOR)
			.add(Attributes.ATTACK_DAMAGE, SentinelTuning.ATTACK_DAMAGE)
			.add(Attributes.MOVEMENT_SPEED, SentinelTuning.MOVEMENT_SPEED)
			.add(Attributes.KNOCKBACK_RESISTANCE, SentinelTuning.KNOCKBACK_RESISTANCE)
			.add(Attributes.FOLLOW_RANGE, SentinelTuning.FOLLOW_RANGE)
			.add(Attributes.STEP_HEIGHT, SentinelTuning.STEP_HEIGHT);
	}

	/**
	 * Vigias gerados com o Observatório (spec 0007) ficam persistentes: não somem quando o jogador se afasta.
	 * Fica em código (e não só na tag do .nbt) para valer também na construção final, salva sem a tag.
	 */
	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason,
			@Nullable SpawnGroupData groupData) {
		if (spawnReason == EntitySpawnReason.STRUCTURE) {
			this.setPersistenceRequired();
		}
		return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_STATE, SentinelState.IDLE.id());
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new SentinelChargeGoal(this));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	public SentinelState sentinelState() {
		return SentinelState.byId(this.entityData.get(DATA_STATE));
	}

	/** Servidor: troca o estado e zera o contador. O vanilla só sincroniza o byte se ele mudou. */
	public void setSentinelState(SentinelState state) {
		this.entityData.set(DATA_STATE, state.id());
		this.stateTicks = 0;
	}

	/** Servidor: avança e devolve os ticks no estado atual (1 no primeiro tick). */
	public int advanceStateTicks() {
		return ++this.stateTicks;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_STATE.equals(accessor)) {
			this.clientStateStartAge = this.tickCount;
		}
	}

	/** Cliente: há quanto tempo (em ticks, fracionado) está no estado atual. */
	public float stateAge(float partialTick) {
		return this.tickCount - this.clientStateStartAge + partialTick;
	}

	/** Chamado pelo ParryService quando um jogador apara um golpe deste Vigia. Só a investida atordoa. */
	@Override
	public void onParried(ServerPlayer player) {
		if (sentinelState() != SentinelState.CHARGE) {
			return; // soco comum: fica o efeito padrão do parry (empurrão + lentidão)
		}
		setSentinelState(SentinelState.STUNNED);
		this.playSound(ModSounds.SENTINEL_STUNNED, 1.0F, 1.0F);
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + 0.2, getZ(), 6, 0.3, 0.1, 0.3, 0.05);
		}
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hurt = super.doHurtTarget(level, target);
		this.playSound(ModSounds.SENTINEL_PUNCH, 1.0F, 1.0F);
		return hurt;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.SENTINEL_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.SENTINEL_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 1.25F; // golem de ferro mais leve e "oco"
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState blockState) {
		this.playSound(ModSounds.SENTINEL_STEP, 0.6F, 1.0F);
	}
}
