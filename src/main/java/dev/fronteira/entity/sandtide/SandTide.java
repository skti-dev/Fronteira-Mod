package dev.fronteira.entity.sandtide;

import dev.fronteira.Fronteira;
import dev.fronteira.block.entity.SandHeartBlockEntity;
import dev.fronteira.entity.boss.VestigeArena;
import dev.fronteira.hint.HintService;
import dev.fronteira.journal.JournalPath;
import dev.fronteira.journal.JournalService;
import dev.fronteira.player.ScarService;
import dev.fronteira.registry.ModItems;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.world.CanyonService;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Maré de Areia, o segundo Vestígio (spec 0013). Chamada pelo Coração de Areia, só existe durante a luta: some quando
 * a luta acaba sem vencedor e, se vier de um save, se descarta no primeiro tick (a luta não continua pela metade).
 * Só toma dano exposta: depois de uma esquiva perfeita de alguém ou cansada. Ataques em {@link SandTideCombat}.
 * Performance: por tick só o ataque atual; presença/barra/fase a cada 20 ticks (listas pequenas, loops por índice).
 */
public class SandTide extends Monster {
	private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(SandTide.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(SandTide.class, EntityDataSerializers.BYTE);
	static final BlockParticleOption SAND = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());

	private final VestigeArena arena = new VestigeArena(this.random, Component.translatable("entity.fronteira.sand_tide"),
		BossEvent.BossBarColor.YELLOW, Fronteira.id("sand_tide_party_scale"), SandTideTuning.ARENA_RADIUS + SandTideTuning.ARENA_MARGIN,
		SandTideTuning.ARENA_HEIGHT);
	private final SandTideCombat combat = new SandTideCombat(this);

	private @Nullable BlockPos home;
	/** O Coração que a chamou (null se veio por /summon). */
	private @Nullable BlockPos heartPos;
	/** Veio de um save: some no primeiro tick (o Coração chama outra). */
	private boolean loadedFromSave;
	private int attackTicks;
	private int phaseTicks;
	private long nextSlowCheck;
	private int ticksWithoutTarget;
	/** Cliente: tickCount em que o ataque mudou e giro acumulado dos anéis. */
	private int clientAttackStartAge;
	private float ringSpin;
	private float ringSpinOld;
	private float ringSpinSpeed;

	public SandTide(EntityType<? extends SandTide> type, Level level) {
		super(type, level);
		this.xpReward = SandTideTuning.XP;
		this.setNoGravity(true);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, SandTideTuning.MAX_HEALTH)
			.add(Attributes.ARMOR, SandTideTuning.ARMOR)
			.add(Attributes.ATTACK_DAMAGE, SandTideTuning.ATTACK_DAMAGE)
			.add(Attributes.FOLLOW_RANGE, SandTideTuning.FOLLOW_RANGE)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.MOVEMENT_SPEED, 0.0);
	}

	// ------------------------------------------------------------------ dados sincronizados

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PHASE, SandTidePhase.EMERGING.id());
		builder.define(DATA_ATTACK, SandTideAttack.NONE.id());
	}

	public SandTidePhase phase() {
		return SandTidePhase.byId(this.entityData.get(DATA_PHASE));
	}

	public SandTideAttack attack() {
		return SandTideAttack.byId(this.entityData.get(DATA_ATTACK));
	}

	private void setPhase(SandTidePhase phase) {
		this.entityData.set(DATA_PHASE, phase.id());
		this.phaseTicks = 0;
	}

	/** Servidor: troca o ataque e zera o contador. O vanilla só sincroniza o byte se ele mudou. */
	void setAttack(SandTideAttack attack) {
		this.entityData.set(DATA_ATTACK, attack.id());
		this.attackTicks = 0;
	}

	/** Servidor: avança e devolve os ticks no ataque atual (1 no primeiro tick). */
	int advanceAttackTicks() {
		return ++this.attackTicks;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_ATTACK.equals(accessor) || DATA_PHASE.equals(accessor)) {
			this.clientAttackStartAge = this.tickCount;
		}
	}

	/** Cliente: há quanto tempo (em ticks, fracionado) está no ataque/fase atual. */
	public float attackAge(float partialTick) {
		return this.tickCount - this.clientAttackStartAge + partialTick;
	}

	/** Cliente: giro dos anéis interpolado para o frame. */
	public float ringSpin(float partialTick) {
		return Mth.lerp(partialTick, this.ringSpinOld, this.ringSpin);
	}

	@Override
	public void tick() {
		if (this.loadedFromSave && !this.level().isClientSide()) {
			discard(); // luta salva no meio: o Coração chama outra, do zero
			return;
		}
		super.tick();
		if (this.level().isClientSide()) {
			SandTideAttack attack = attack();
			float target = attack.isVulnerable() ? 0.0F : switch (phase()) {
				case EMERGING, SINKING -> 0.25F;
				case TIDE -> 0.10F;
				case BURROW -> 0.14F;
				case STORM -> 0.22F;
			};
			this.ringSpinSpeed += (target - this.ringSpinSpeed) * 0.08F;
			this.ringSpinOld = this.ringSpin;
			this.ringSpin += this.ringSpinSpeed;
		}
	}

	// ------------------------------------------------------------------ casa, Coração e save

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason,
			@Nullable SpawnGroupData groupData) {
		this.home = this.blockPosition();
		this.arena.setHome(this.home);
		this.setPersistenceRequired();
		playSound(ModSounds.SAND_TIDE_EMERGE, 2.0F, 1.0F);
		return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
	}

	public BlockPos home() {
		if (this.home == null) {
			this.home = this.blockPosition();
			this.arena.setHome(this.home);
		}
		return this.home;
	}

	public void setHeart(BlockPos heartPos) {
		this.heartPos = heartPos;
	}

	VestigeArena arena() {
		return this.arena;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.loadedFromSave = true;
	}

	// ------------------------------------------------------------------ física e imunidades

	@Override
	public boolean removeWhenFarAway(double distanceSqr) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
		return false;
	}

	// ------------------------------------------------------------------ tick do servidor

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		home();
		long now = level.getGameTime();
		if (now >= this.nextSlowCheck) {
			this.nextSlowCheck = now + SandTideTuning.SLOW_CHECK_INTERVAL;
			slowCheck(level);
		}
		SandTidePhase phase = phase();
		this.phaseTicks++;
		switch (phase) {
			case EMERGING -> {
				if (this.phaseTicks % 5 == 1) {
					level.sendParticles(SAND, getX(), getY() + 1.0, getZ(), 12, 1.2, 1.0, 1.2, 0.0);
				}
				if (this.phaseTicks >= SandTideTuning.EMERGE_TICKS) {
					startFight();
				}
			}
			case SINKING -> {
				if (this.phaseTicks % 5 == 1) {
					level.sendParticles(SAND, getX(), getY() + 1.0, getZ(), 12, 1.2, 1.0, 1.2, 0.0);
				}
				if (this.phaseTicks >= SandTideTuning.SINK_TICKS) {
					discard();
					return;
				}
			}
			default -> {
				if (phase == SandTidePhase.STORM && this.phaseTicks % SandTideTuning.STORM_PARTICLE_INTERVAL == 0) {
					BlockPos h = home();
					level.sendParticles(SAND, h.getX() + 0.5, h.getY() + 3.0, h.getZ() + 0.5, 24, 8.0, 3.0, 8.0, 0.0);
				}
				if (!this.arena.allReading()) {
					this.combat.tick(level, phase);
				}
			}
		}
		setDeltaMovement(Vec3.ZERO); // não anda: só muda de lugar mergulhada (SandTideCombat)
		LivingEntity target = getTarget();
		if (target != null && !attack().isVulnerable()) {
			// A máscara olha para o alvo (exposta, fica caída para onde estava).
			float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
			setYRot(yaw);
			this.yBodyRot = yaw;
			this.yHeadRot = yaw;
		}
		this.arena.setProgress(getHealth() / getMaxHealth());
	}

	private void slowCheck(ServerLevel level) {
		SandTidePhase phase = phase();
		if (phase == SandTidePhase.SINKING) {
			return;
		}
		boolean fighterDied = this.arena.refresh(level, true, this::onJoin);
		ServerPlayer target = this.arena.nearestTarget(SandTideTuning.ARENA_RADIUS + SandTideTuning.ARENA_MARGIN);
		if (target == null && fighterDied) {
			sink(); // o último lutador morreu: a luta recomeça do zero quando alguém voltar
			return;
		}
		if (target == null) {
			this.ticksWithoutTarget += SandTideTuning.SLOW_CHECK_INTERVAL;
			if (this.ticksWithoutTarget >= SandTideTuning.RESET_TICKS) {
				sink();
			}
			return;
		}
		this.ticksWithoutTarget = 0;
		this.arena.updateHealthScale(this, SandTideTuning.HEALTH_PER_EXTRA_FIGHTER, SandTideTuning.MAX_SCALED_FIGHTERS);
		LivingEntity current = getTarget();
		if (!(current instanceof ServerPlayer player) || !VestigeArena.isValidTarget(player)) {
			setTarget(target);
		}
		updatePhaseFromHealth();
	}

	/** Entrou na câmara com ela ativa: barra (pela arena), bestiário. */
	private void onJoin(ServerPlayer player) {
		JournalService.unlockEntry(player, HintService.BESTIARY_SAND_TIDE);
		if (CanyonService.EXPLORE_OBJECTIVE.equals(JournalService.data(player).objective())) {
			JournalService.setObjective(player, CanyonService.DEPTHS_OBJECTIVE);
		}
	}

	private void startFight() {
		setPhase(SandTidePhase.TIDE);
		setAttack(SandTideAttack.NONE);
		this.combat.reset();
		var fighters = this.arena.fighters();
		for (int i = 0, size = fighters.size(); i < size; i++) {
			ServerPlayer player = fighters.get(i);
			if (VestigeArena.isValidTarget(player)) {
				HintService.onTideWake(player); // a regra antes do primeiro ataque (tela com pausa)
			}
		}
	}

	/** Ninguém na câmara: afunda e some (o Coração chama de novo quando alguém voltar). */
	private void sink() {
		setPhase(SandTidePhase.SINKING);
		setAttack(SandTideAttack.NONE);
		setTarget(null);
		this.combat.reset();
		this.arena.clear();
		playSound(ModSounds.SAND_TIDE_SINK, 2.0F, 1.0F);
	}

	private void updatePhaseFromHealth() {
		SandTidePhase phase = phase();
		if (!phase.isFighting()) {
			return;
		}
		float ratio = getHealth() / getMaxHealth();
		if (phase != SandTidePhase.STORM && ratio <= SandTideTuning.STORM_THRESHOLD) {
			enterPhase(SandTidePhase.STORM);
		} else if (phase == SandTidePhase.TIDE && ratio <= SandTideTuning.BURROW_THRESHOLD) {
			enterPhase(SandTidePhase.BURROW);
		}
	}

	/** Troca de fase sem interromper o ataque atual (uma exposição em andamento continua). */
	private void enterPhase(SandTidePhase phase) {
		setPhase(phase);
		playSound(phase == SandTidePhase.STORM ? ModSounds.SAND_TIDE_STORM : ModSounds.SAND_TIDE_BURROW, 2.0F, 1.0F);
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(SAND, getX(), getY() + 2.0, getZ(), 40, 2.0, 1.5, 2.0, 0.0);
		}
		var fighters = this.arena.fighters();
		for (int i = 0, size = fighters.size(); i < size; i++) {
			ServerPlayer player = fighters.get(i);
			if (phase == SandTidePhase.BURROW) {
				HintService.onTideBurrow(player);
			} else {
				HintService.onTideStorm(player);
			}
		}
	}

	// ------------------------------------------------------------------ esquiva perfeita e dano

	/** Alguém esquivou no último instante de dentro da área: ela fica exposta. */
	void onPerfectDodge(ServerLevel level, ServerPlayer player) {
		this.combat.expose();
		playSound(ModSounds.SAND_TIDE_EXPOSED, 2.0F, 1.0F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SAND_TIDE_PERFECT_DODGE, getSoundSource(), 1.0F, 1.0F);
		level.sendParticles(SandTideCombat.CYAN, player.getX(), player.getY() + 1.0, player.getZ(), 16, 0.4, 0.6, 0.4, 0.0);
		HintService.onTideDodge(player);
	}

	/** Protegida pela areia: só passa dano exposta/cansada e /kill. O resto chia e repete a regra. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, amount);
		}
		if (!phase().isFighting() || !attack().isVulnerable()) {
			if (source.getEntity() instanceof ServerPlayer player) {
				level.playSound(null, getX(), getY() + 1.0, getZ(), ModSounds.SAND_TIDE_SHIELD, getSoundSource(), 0.5F, 1.0F);
				level.sendParticles(SAND, getX(), getY() + 1.5, getZ(), 8, 0.6, 0.6, 0.6, 0.0);
				HintService.onTideShielded(player);
			}
			return false;
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt) {
			updatePhaseFromHealth();
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		boolean already = this.dead || isRemoved(); // die() pode vir duas vezes: sem núcleos repetidos
		super.die(source);
		if (already || !(this.level() instanceof ServerLevel level)) {
			return;
		}
		playSound(ModSounds.SAND_TIDE_DEFEATED, 2.0F, 1.0F);
		level.sendParticles(SAND, getX(), getY() + 2.0, getZ(), 60, 1.5, 2.0, 1.5, 0.0);
		int given = 0;
		for (UUID uuid : this.arena.participants()) {
			if (!(level.getPlayerByUUID(uuid) instanceof ServerPlayer player) || player.level() != level || player.isSpectator()) {
				continue;
			}
			giveCore(player);
			given++;
			if (!JournalPath.reached(JournalService.data(player).objective(), CanyonService.TIDE_DEFEATED_OBJECTIVE)) {
				JournalService.setObjective(player, CanyonService.TIDE_DEFEATED_OBJECTIVE);
			}
			ScarService.remove(player, ScarService.TIDE);
		}
		if (given == 0) {
			spawnAtLocation(level, new ItemStack(ModItems.TIDE_CORE)); // ninguém para receber (ex.: /kill)
		}
		if (this.heartPos != null && level.isLoaded(this.heartPos)
				&& level.getBlockEntity(this.heartPos) instanceof SandHeartBlockEntity heart) {
			heart.markSpent();
		}
		this.combat.reset();
		this.arena.clear();
	}

	private static void giveCore(ServerPlayer player) {
		ItemStack core = new ItemStack(ModItems.TIDE_CORE);
		if (!player.getInventory().add(core)) {
			player.drop(core, false, false);
		}
		player.sendSystemMessage(Component.translatable("entity.fronteira.sand_tide.core_received").withStyle(ChatFormatting.GOLD), false);
	}

	/** Toda saída do mundo (inclusive o chunk descarregando) passa aqui: a barra não fica presa na tela. */
	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		super.onRemoval(reason);
		this.arena.clear();
		this.combat.reset();
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.arena.onStopSeen(player);
	}

	@Override
	public void setCustomName(@Nullable Component name) {
		super.setCustomName(name);
		this.arena.setName(this.getDisplayName());
	}

	// ------------------------------------------------------------------ sons

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.SAND_TIDE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.SAND_TIDE_DEATH;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return phase().isFighting() ? ModSounds.SAND_TIDE_AMBIENT : null;
	}
}
