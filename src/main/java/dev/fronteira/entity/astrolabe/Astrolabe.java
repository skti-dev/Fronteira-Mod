package dev.fronteira.entity.astrolabe;

import dev.fronteira.Fronteira;
import dev.fronteira.combat.Parryable;
import dev.fronteira.hint.HintService;
import dev.fronteira.journal.JournalPath;
import dev.fronteira.journal.JournalService;
import dev.fronteira.player.ScarService;
import dev.fronteira.registry.ModItems;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.tutorial.TutorialService;
import dev.fronteira.world.ObservatoryService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Astrolábio, o primeiro Vestígio (spec 0008). Esfera de anéis que dorme no centro da arena do Observatório.
 * Fase 1: núcleo protegido, só esferas aparadas o ferem. Fase 2: aparar o golpe expõe o núcleo. Fase 3: escuridão.
 * Toda a lógica roda no servidor; o cliente recebe só fase, ataque e o feixe (dados sincronizados) para desenhar.
 * Performance: por tick só o ataque atual ({@link AstrolabeCombat}); presença/barra/objetivo a cada 20 ticks,
 * iterando só os jogadores do nível.
 */
public class Astrolabe extends Monster implements Parryable {
	private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(Astrolabe.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(Astrolabe.class, EntityDataSerializers.BYTE);
	/** Direção do feixe (radianos, plano horizontal) e altura absoluta. Escritos uma vez no início do aviso. */
	private static final EntityDataAccessor<Float> DATA_BEAM_YAW = SynchedEntityData.defineId(Astrolabe.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> DATA_BEAM_Y = SynchedEntityData.defineId(Astrolabe.class, EntityDataSerializers.FLOAT);

	private final ServerBossEvent bossEvent = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(),
		BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
	/** Jogadores na arena (não espectadores). Espelha os membros da barra enquanto acordado. Só servidor. */
	private final List<ServerPlayer> fighters = new ArrayList<>();
	/**
	 * Quem esteve na arena com ele acordado desde o despertar (inclui quem morreu e voltou). Cada um recebe o seu
	 * Núcleo na morte (spec 0011). UUID porque o objeto do jogador muda no respawn. Só servidor, não salvo.
	 */
	private final Set<UUID> participants = new HashSet<>();
	private final AstrolabeCombat combat = new AstrolabeCombat(this);
	/** Modificador transitório da escala de vida no multiplayer (não vai para o save). */
	private static final Identifier PARTY_SCALE_ID = Fronteira.id("astrolabe_party_scale");
	/** Quantos lutadores a escala de vida atual considera (1 = sem escala). Só cresce durante a luta. */
	private int scaledFighters = 1;

	private @Nullable BlockPos home;
	/** Servidor: ticks no ataque/fase atual (zerados a cada troca). */
	private int attackTicks;
	private int phaseTicks;
	private long nextSlowCheck;
	private int ticksWithoutTarget;
	/** Cliente: tickCount em que o ataque mudou (animação). */
	private int clientAttackStartAge;
	/** Cliente: giro acumulado dos anéis (radianos) e velocidade atual. Acumular evita "pulo" ao trocar de fase. */
	private float ringSpin;
	private float ringSpinOld;
	private float ringSpinSpeed;

	public Astrolabe(EntityType<? extends Astrolabe> type, Level level) {
		super(type, level);
		this.bossEvent.setPlayBossMusic(true); // o cliente troca a música pela do chefe (FronteiraMusic)
		this.xpReward = AstrolabeTuning.XP;
		this.setNoGravity(true);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, AstrolabeTuning.MAX_HEALTH)
			.add(Attributes.ARMOR, AstrolabeTuning.ARMOR)
			.add(Attributes.ATTACK_DAMAGE, AstrolabeTuning.ATTACK_DAMAGE)
			.add(Attributes.FOLLOW_RANGE, AstrolabeTuning.FOLLOW_RANGE)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
			.add(Attributes.MOVEMENT_SPEED, 0.0);
	}

	// ------------------------------------------------------------------ dados sincronizados

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PHASE, AstrolabePhase.SLEEPING.id());
		builder.define(DATA_ATTACK, AstrolabeAttack.NONE.id());
		builder.define(DATA_BEAM_YAW, 0.0F);
		builder.define(DATA_BEAM_Y, 0.0F);
	}

	public AstrolabePhase phase() {
		return AstrolabePhase.byId(this.entityData.get(DATA_PHASE));
	}

	public AstrolabeAttack attack() {
		return AstrolabeAttack.byId(this.entityData.get(DATA_ATTACK));
	}

	public float beamYaw() {
		return this.entityData.get(DATA_BEAM_YAW);
	}

	public float beamY() {
		return this.entityData.get(DATA_BEAM_Y);
	}

	private void setPhase(AstrolabePhase phase) {
		this.entityData.set(DATA_PHASE, phase.id());
		this.phaseTicks = 0;
	}

	/** Servidor: troca o ataque e zera o contador. O vanilla só sincroniza o byte se ele mudou. */
	void setAttack(AstrolabeAttack attack) {
		this.entityData.set(DATA_ATTACK, attack.id());
		this.attackTicks = 0;
	}

	/** Servidor: avança e devolve os ticks no ataque atual (1 no primeiro tick). */
	int advanceAttackTicks() {
		return ++this.attackTicks;
	}

	void setBeam(float yaw, float y) {
		this.entityData.set(DATA_BEAM_YAW, yaw);
		this.entityData.set(DATA_BEAM_Y, y);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_ATTACK.equals(accessor)) {
			this.clientAttackStartAge = this.tickCount;
		}
	}

	/** Cliente: há quanto tempo (em ticks, fracionado) está no ataque atual. */
	public float attackAge(float partialTick) {
		return this.tickCount - this.clientAttackStartAge + partialTick;
	}

	/** Cliente: giro dos anéis interpolado para o frame. */
	public float ringSpin(float partialTick) {
		return Mth.lerp(partialTick, this.ringSpinOld, this.ringSpin);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			float target = switch (phase()) {
				case SLEEPING -> 0.0F;
				case AWAKENING -> 0.18F;
				case RINGS -> 0.08F;
				case DIRECT -> 0.12F;
				case ECLIPSE -> 0.2F;
			};
			this.ringSpinSpeed += (target - this.ringSpinSpeed) * 0.05F;
			this.ringSpinOld = this.ringSpin;
			this.ringSpin += this.ringSpinSpeed;
		}
	}

	// ------------------------------------------------------------------ casa e save

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason,
			@Nullable SpawnGroupData groupData) {
		this.home = this.blockPosition();
		this.setPersistenceRequired();
		return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
	}

	public BlockPos home() {
		if (this.home == null) {
			this.home = this.blockPosition(); // carregado sem casa (ex.: entidade antiga): fica onde está
		}
		return this.home;
	}

	double homeX() {
		return home().getX() + 0.5;
	}

	double homeZ() {
		return home().getZ() + 0.5;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("home_pos", BlockPos.CODEC, home());
	}

	/** Ao carregar ele sempre volta dormindo e inteiro: a luta não continua pela metade depois de um relog. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.home = input.read("home_pos", BlockPos.CODEC).orElse(null);
		// O save guarda o valor-base da vida: reescrever faz Astrolábios de mundos antigos seguirem o AstrolabeTuning.
		AttributeInstance maxHealth = getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth != null) {
			maxHealth.setBaseValue(AstrolabeTuning.MAX_HEALTH);
		}
		this.setHealth(this.getMaxHealth());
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

	/** Escuridão (a dele) e lentidão (o parry vanilla) não pegam nele. */
	@Override
	public boolean canBeAffected(MobEffectInstance effect) {
		if (effect.is(MobEffects.DARKNESS) || effect.is(MobEffects.SLOWNESS)) {
			return false;
		}
		return super.canBeAffected(effect);
	}

	// ------------------------------------------------------------------ tick

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		long now = level.getGameTime();
		if (now >= this.nextSlowCheck) {
			this.nextSlowCheck = now + AstrolabeTuning.SLOW_CHECK_INTERVAL;
			slowCheck(level);
		}

		AstrolabePhase phase = phase();
		this.phaseTicks++;
		if (phase == AstrolabePhase.AWAKENING) {
			if (this.phaseTicks % 10 == 1) {
				level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 6, 0.6, 0.6, 0.6, 0.02);
			}
			if (this.phaseTicks >= AstrolabeTuning.AWAKENING_TICKS) {
				setPhase(AstrolabePhase.RINGS);
				setAttack(AstrolabeAttack.NONE);
			}
		} else if (phase.isFighting() && !allFightersReading()) {
			this.combat.tick(level, phase);
		}
		move(phase);
		this.bossEvent.setProgress(getHealth() / getMaxHealth()); // só envia pacote se mudou
	}

	/** Voa até a altura da fase; nas fases 2–3 persegue o alvo, preso a um raio da casa. Parado durante os ataques. */
	private void move(AstrolabePhase phase) {
		double baseY = home().getY();
		double targetX = homeX();
		double targetZ = homeZ();
		double targetY;
		double speed = AstrolabeTuning.FLY_SPEED;
		switch (phase) {
			case SLEEPING -> targetY = baseY + AstrolabeTuning.SLEEP_HEIGHT;
			case AWAKENING, RINGS -> targetY = baseY + AstrolabeTuning.RINGS_HEIGHT;
			default -> {
				targetY = baseY + AstrolabeTuning.DIRECT_HEIGHT;
				LivingEntity target = getTarget();
				if (attack().holdsPosition()) {
					targetX = getX();
					targetZ = getZ();
				} else if (target != null) {
					targetX = target.getX();
					targetZ = target.getZ();
					speed = AstrolabeTuning.CHASE_SPEED;
				}
				// Preso perto do centro: não encosta nas paredes da arena.
				double ox = targetX - homeX();
				double oz = targetZ - homeZ();
				double distance = Math.sqrt(ox * ox + oz * oz);
				if (distance > AstrolabeTuning.LEASH_RADIUS) {
					targetX = homeX() + ox / distance * AstrolabeTuning.LEASH_RADIUS;
					targetZ = homeZ() + oz / distance * AstrolabeTuning.LEASH_RADIUS;
				}
			}
		}
		double dx = targetX - getX();
		double dy = targetY - getY();
		double dz = targetZ - getZ();
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (length < 0.05) {
			setDeltaMovement(Vec3.ZERO);
			return;
		}
		// Desacelera perto do destino (sem ficar oscilando).
		double scale = Math.min(speed, length * 0.25) / length;
		setDeltaMovement(dx * scale, dy * scale, dz * scale);
	}

	// ------------------------------------------------------------------ checagem lenta (20 ticks)

	private void slowCheck(ServerLevel level) {
		boolean fighterDied = refreshFighters(level);
		AstrolabePhase phase = phase();
		if (phase == AstrolabePhase.SLEEPING) {
			if (level.getDifficulty() != Difficulty.PEACEFUL) {
				ServerPlayer waker = nearestTarget(AstrolabeTuning.WAKE_DISTANCE);
				if (waker != null) {
					wake(waker);
				}
			}
			return;
		}

		ServerPlayer target = nearestTarget(AstrolabeTuning.ARENA_RADIUS + AstrolabeTuning.ARENA_MARGIN);
		if (target == null && fighterDied) {
			resetToSleep(); // o último lutador morreu: a luta recomeça do zero (não espera os 10 s)
			return;
		}
		if (target == null) {
			this.ticksWithoutTarget += AstrolabeTuning.SLOW_CHECK_INTERVAL;
			if (this.ticksWithoutTarget >= AstrolabeTuning.RESET_TICKS) {
				resetToSleep();
			}
			return;
		}
		this.ticksWithoutTarget = 0;
		updateHealthScale();
		LivingEntity current = getTarget();
		if (!(current instanceof ServerPlayer player) || !isValidTarget(player)) {
			setTarget(target);
		}
		updatePhaseFromHealth(); // vida alterada por comando também troca a fase
		if (phase() == AstrolabePhase.ECLIPSE) {
			for (int i = 0, size = this.fighters.size(); i < size; i++) {
				this.fighters.get(i).addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false), this);
			}
		}
	}

	/**
	 * Atualiza a lista de jogadores na arena (e a barra, se acordado) e o objetivo do Diário de quem chegou.
	 * @return true se algum lutador saiu da lista por ter morrido (o objeto antigo some no respawn).
	 */
	private boolean refreshFighters(ServerLevel level) {
		boolean awake = phase() != AstrolabePhase.SLEEPING;
		boolean died = false;
		for (int i = this.fighters.size() - 1; i >= 0; i--) {
			ServerPlayer player = this.fighters.get(i);
			if (player.isRemoved() || player.level() != level || player.isSpectator() || !isInArena(player)) {
				died |= player.isDeadOrDying() || player.isRemoved();
				this.fighters.remove(i);
				this.bossEvent.removePlayer(player);
			}
		}
		List<ServerPlayer> players = level.players();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			if (player.isSpectator() || !isInArena(player)) {
				continue;
			}
			if (ObservatoryService.EXPLORE_OBJECTIVE.equals(JournalService.data(player).objective())) {
				JournalService.setObjective(player, ObservatoryService.AWAKEN_OBJECTIVE);
			}
			if (!this.fighters.contains(player)) {
				this.fighters.add(player);
				if (awake) {
					this.participants.add(player.getUUID());
					this.bossEvent.addPlayer(player);
					JournalService.unlockEntry(player, HintService.BESTIARY_ASTROLABE);
				}
			}
		}
		return died;
	}

	boolean isInArena(Entity entity) {
		double dx = entity.getX() - homeX();
		double dz = entity.getZ() - homeZ();
		double radius = AstrolabeTuning.ARENA_RADIUS + AstrolabeTuning.ARENA_MARGIN;
		double dy = entity.getY() - home().getY();
		return dx * dx + dz * dz <= radius * radius && dy >= -2.0 && dy <= AstrolabeTuning.ARENA_HEIGHT + 1.0;
	}

	static boolean isValidTarget(@Nullable LivingEntity entity) {
		return entity instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() && !player.isCreative();
	}

	/** O lutador válido mais perto da casa, dentro do raio horizontal. */
	private @Nullable ServerPlayer nearestTarget(double radius) {
		ServerPlayer best = null;
		double bestSqr = radius * radius;
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			ServerPlayer player = this.fighters.get(i);
			if (!isValidTarget(player)) {
				continue;
			}
			double dx = player.getX() - homeX();
			double dz = player.getZ() - homeZ();
			double sqr = dx * dx + dz * dz;
			if (sqr <= bestSqr) {
				bestSqr = sqr;
				best = player;
			}
		}
		return best;
	}

	/** Multiplayer: todos os lutadores válidos estão com um tutorial aberto? Então o combate espera. */
	private boolean allFightersReading() {
		boolean any = false;
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			ServerPlayer player = this.fighters.get(i);
			if (!isValidTarget(player)) {
				continue;
			}
			if (!TutorialService.isReading(player)) {
				return false;
			}
			any = true;
		}
		return any;
	}

	List<ServerPlayer> fighters() {
		return this.fighters;
	}

	// ------------------------------------------------------------------ fases

	private void wake(ServerPlayer waker) {
		setPhase(AstrolabePhase.AWAKENING);
		setAttack(AstrolabeAttack.NONE);
		setTarget(waker);
		this.ticksWithoutTarget = 0;
		updateHealthScale(); // começa com a barra cheia já escalada
		playSound(ModSounds.ASTROLABE_WAKE, 2.0F, 1.0F);
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			ServerPlayer player = this.fighters.get(i);
			this.participants.add(player.getUUID());
			this.bossEvent.addPlayer(player);
			JournalService.unlockEntry(player, HintService.BESTIARY_ASTROLABE);
			if (isValidTarget(player)) {
				HintService.onAstrolabeShielded(player); // a regra da fase 1 antes do primeiro ataque (tela com pausa)
			}
		}
	}

	private void resetToSleep() {
		clearHealthScale(); // antes de curar: volta à vida-base
		setHealth(getMaxHealth());
		setPhase(AstrolabePhase.SLEEPING);
		setAttack(AstrolabeAttack.NONE);
		setTarget(null);
		this.ticksWithoutTarget = 0;
		this.combat.reset();
		this.bossEvent.removeAllPlayers();
		this.participants.clear();
		playSound(ModSounds.ASTROLABE_SLEEP, 2.0F, 1.0F);
	}

	/**
	 * Multiplayer: +{@link AstrolabeTuning#HEALTH_PER_EXTRA_FIGHTER} de vida máxima por lutador além do primeiro.
	 * Só cresce (quem sai não deixa o chefe mais fraco) e mantém a porcentagem de vida atual.
	 * Chamado só no despertar e na checagem lenta; só mexe no atributo quando a contagem sobe.
	 */
	private void updateHealthScale() {
		int count = 0;
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			if (isValidTarget(this.fighters.get(i))) {
				count++;
			}
		}
		int n = Mth.clamp(count, 1, AstrolabeTuning.MAX_SCALED_FIGHTERS);
		if (n <= this.scaledFighters) {
			return;
		}
		AttributeInstance maxHealth = getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth == null) {
			return;
		}
		float ratio = getHealth() / getMaxHealth();
		this.scaledFighters = n;
		maxHealth.removeModifier(PARTY_SCALE_ID); // id repetido lança erro: sempre remover antes
		maxHealth.addTransientModifier(new AttributeModifier(PARTY_SCALE_ID, (n - 1) * AstrolabeTuning.HEALTH_PER_EXTRA_FIGHTER,
			AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		setHealth(ratio * getMaxHealth());
	}

	private void clearHealthScale() {
		this.scaledFighters = 1;
		AttributeInstance maxHealth = getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth != null) {
			maxHealth.removeModifier(PARTY_SCALE_ID);
		}
	}

	private void updatePhaseFromHealth() {
		AstrolabePhase phase = phase();
		if (!phase.isFighting()) {
			return;
		}
		float ratio = getHealth() / getMaxHealth();
		if (phase != AstrolabePhase.ECLIPSE && ratio <= AstrolabeTuning.ECLIPSE_THRESHOLD) {
			enterPhase(AstrolabePhase.ECLIPSE, ModSounds.ASTROLABE_PHASE_ECLIPSE);
		} else if (phase == AstrolabePhase.RINGS && ratio <= AstrolabeTuning.DIRECT_THRESHOLD) {
			enterPhase(AstrolabePhase.DIRECT, ModSounds.ASTROLABE_PHASE_DIRECT);
		}
	}

	private void enterPhase(AstrolabePhase phase, SoundEvent sound) {
		setPhase(phase);
		setAttack(AstrolabeAttack.NONE);
		this.combat.onPhaseChanged();
		playSound(sound, 2.0F, 1.0F);
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 30, 0.8, 0.8, 0.8, 0.15);
		}
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			ServerPlayer player = this.fighters.get(i);
			if (phase == AstrolabePhase.DIRECT) {
				HintService.onAstrolabeDirect(player);
			} else if (phase == AstrolabePhase.ECLIPSE) {
				HintService.onAstrolabeEclipse(player);
			}
		}
	}

	// ------------------------------------------------------------------ dano

	/**
	 * Os anéis protegem o núcleo: só passa dano de esfera rebatida por um jogador, dano com o núcleo exposto
	 * (golpe aparado) e /kill. O resto faz barulho de metal e ensina a regra (dica de primeira vez).
	 */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, amount);
		}
		AstrolabePhase phase = phase();
		if (phase == AstrolabePhase.SLEEPING) {
			if (source.getEntity() instanceof ServerPlayer player && isValidTarget(player) && level.getDifficulty() != Difficulty.PEACEFUL) {
				refreshFighters(level);
				wake(player);
			}
			shieldFeedback(level, source);
			return false;
		}
		boolean reboundOrb = source.getDirectEntity() instanceof AstralOrb && source.getEntity() instanceof Player;
		boolean exposed = attack() == AstrolabeAttack.EXPOSED;
		if (!phase.isFighting() || !(reboundOrb || exposed)) {
			shieldFeedback(level, source);
			return false;
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt) {
			updatePhaseFromHealth();
		}
		return hurt;
	}

	private void shieldFeedback(ServerLevel level, DamageSource source) {
		if (!(source.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		level.playSound(null, getX(), getY() + 1.0, getZ(), ModSounds.ASTROLABE_SHIELD, getSoundSource(), 0.4F, 1.0F);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0, getZ(), 6, 0.5, 0.5, 0.5, 0.1);
		AstrolabePhase phase = phase();
		if (phase == AstrolabePhase.RINGS) {
			HintService.onAstrolabeShielded(player);
		} else if (phase == AstrolabePhase.DIRECT || phase == AstrolabePhase.ECLIPSE) {
			HintService.onAstrolabeDirect(player);
		}
	}

	/** Golpe aparado: os anéis se abrem e o núcleo fica exposto. */
	@Override
	public void onParried(ServerPlayer player) {
		if (attack() != AstrolabeAttack.SLAM) {
			return;
		}
		setAttack(AstrolabeAttack.EXPOSED);
		playSound(ModSounds.ASTROLABE_EXPOSED, 1.5F, 1.0F);
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 16, 0.5, 0.5, 0.5, 0.1);
		}
	}

	@Override
	public void die(DamageSource source) {
		boolean already = this.dead || isRemoved(); // die() pode vir duas vezes: sem Núcleos repetidos
		super.die(source);
		if (already || !(this.level() instanceof ServerLevel level)) {
			return;
		}
		playSound(ModSounds.ASTROLABE_DEFEATED, 2.0F, 1.0F);
		level.playSound(null, getX(), getY(), getZ(), ModSounds.ASTROLABE_SHATTER, getSoundSource(), 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 40, 1.0, 1.0, 1.0, 0.2);
		// Venceu sem nunca ter morrido para ele (sem a cicatriz): recompensa extra. Checado antes de tirar a cicatriz.
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			ServerPlayer player = this.fighters.get(i);
			if (isValidTarget(player) && !ScarService.has(player, ScarService.ORBIT)) {
				giveFlawlessReward(player);
			}
		}
		// Cada participante no mesmo nível ganha o seu Núcleo (o Núcleo saiu da loot table).
		int given = 0;
		for (UUID uuid : this.participants) {
			if (!(level.getPlayerByUUID(uuid) instanceof ServerPlayer player) || player.level() != level || player.isSpectator()) {
				continue;
			}
			giveCore(player);
			given++;
			// Só avança: quem já está no Ato 2 e vence outro Astrolábio não volta etapa.
			if (!JournalPath.reached(JournalService.data(player).objective(), ObservatoryService.DEFEATED_OBJECTIVE)) {
				JournalService.setObjective(player, ObservatoryService.DEFEATED_OBJECTIVE);
			}
			ScarService.remove(player, ScarService.ORBIT);
		}
		if (given == 0) {
			// Ninguém para receber (ex.: /kill): o Núcleo cai no lugar. Item de progresso, ignora doMobLoot de propósito.
			spawnAtLocation(level, new ItemStack(ModItems.ASTROLABE_CORE));
		}
		this.participants.clear();
		this.combat.reset();
		this.bossEvent.removeAllPlayers();
	}

	/**
	 * Toda saída do mundo passa por aqui, inclusive o descarregamento do chunk (Entity.setRemoved → onRemoval;
	 * o remove() não é chamado nesse caso). Sem isso a barra ficava presa na tela (achado no teste da 0008).
	 */
	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		super.onRemoval(reason);
		this.bossEvent.removeAllPlayers();
		this.fighters.clear();
		this.participants.clear();
		this.combat.reset();
	}

	/** Lente Orbital direto para o jogador (não é drop: cada um que mereceu ganha a sua). */
	private static void giveFlawlessReward(ServerPlayer player) {
		ItemStack lens = new ItemStack(ModItems.ORBITAL_LENS);
		if (!player.getInventory().add(lens)) {
			player.drop(lens, false, false); // inventário cheio: cai aos pés
		}
		player.sendSystemMessage(Component.translatable("entity.fronteira.astrolabe.flawless").withStyle(ChatFormatting.LIGHT_PURPLE), false);
	}

	/** Núcleo do Astrolábio direto para o participante (inventário cheio: cai aos pés). */
	private static void giveCore(ServerPlayer player) {
		ItemStack core = new ItemStack(ModItems.ASTROLABE_CORE);
		if (!player.getInventory().add(core)) {
			player.drop(core, false, false);
		}
		player.sendSystemMessage(Component.translatable("entity.fronteira.astrolabe.core_received").withStyle(ChatFormatting.AQUA), false);
	}

	/** O jogador deixou de acompanhar a entidade (longe, outro mundo, desconectou): a barra sai da tela dele. */
	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.fighters.remove(player);
		this.bossEvent.removePlayer(player);
	}

	@Override
	public void setCustomName(@Nullable Component name) {
		super.setCustomName(name);
		this.bossEvent.setName(this.getDisplayName());
	}

	// ------------------------------------------------------------------ sons

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.ASTROLABE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.ASTROLABE_DEATH;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return phase() == AstrolabePhase.SLEEPING ? null : ModSounds.ASTROLABE_AMBIENT;
	}

	@Override
	public float getVoicePitch() {
		return 0.6F;
	}
}
