package dev.fronteira.entity.sandtide;

import dev.fronteira.entity.boss.VestigeArena;
import dev.fronteira.player.DashMark;
import dev.fronteira.player.ModAttachments;
import dev.fronteira.registry.ModSounds;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Máquina de ataques da Maré de Areia (spec 0013), só no servidor. Todo golpe tem aviso (luz ciano no chão + som) e
 * resolve a esquiva perfeita: quem esquivou nos últimos {@link SandTideTuning#PERFECT_WINDOW} ticks, de DENTRO da área,
 * e não foi atingido (conta geométrica, não o retorno do hurtServer), deixa a Maré exposta.
 * Performance: acertos por geometria contra a lista de lutadores (poucos, loop por índice); senos/cossenos e conjuntos
 * de "já atingidos" pré-alocados; partículas com contagem fixa e intervalo.
 */
final class SandTideCombat {
	/** Telegrafia (arte.md): ciano no aviso, branco no golpe. */
	static final DustParticleOptions CYAN = new DustParticleOptions(0x5FE6E0, 1.2F);
	private static final DustParticleOptions WHITE = new DustParticleOptions(0xFFFFFF, 1.5F);
	private static final int MAX_LINES = 5;
	private static final int RING_POINTS = 16;
	/** Ticks que a frente da onda leva para atravessar a própria faixa (2 × meia faixa ÷ velocidade). */
	private static final int WAVE_CROSS_TICKS = (int) Math.ceil(2 * SandTideTuning.WAVE_HALF_BAND / SandTideTuning.WAVE_SPEED);

	private final SandTide tide;
	private final double[] lineCos = new double[MAX_LINES];
	private final double[] lineSin = new double[MAX_LINES];
	private final IntOpenHashSet hit = new IntOpenHashSet();
	private final IntOpenHashSet resolved = new IntOpenHashSet();
	private int lines;
	/** Tick do servidor em que o golpe atual começa/começou (sopro, onda, irrupção). */
	private int strikeTick;
	private double burstX;
	private double burstZ;
	private int burstsLeft;
	private int attacksSinceExposed;
	private boolean nextIsFan = true;
	private boolean dodged;

	SandTideCombat(SandTide tide) {
		this.tide = tide;
	}

	void reset() {
		this.hit.clear();
		this.resolved.clear();
		this.burstsLeft = 0;
		this.attacksSinceExposed = 0;
		this.nextIsFan = true;
		this.dodged = false;
	}

	/** Esquiva perfeita: cancela o resto do golpe (inclusive o 2º bote e a volta) e expõe. */
	void expose() {
		this.burstsLeft = 0;
		this.attacksSinceExposed = 0;
		this.tide.setAttack(SandTideAttack.EXPOSED);
	}

	void tick(ServerLevel level, SandTidePhase phase) {
		int idx = SandTideTuning.index(phase);
		int ticks = this.tide.advanceAttackTicks();
		switch (this.tide.attack()) {
			case NONE -> {
				if (ticks >= SandTideTuning.PAUSE_TICKS[idx]) {
					startNext(level, phase);
				}
			}
			case FAN_WINDUP -> {
				if (ticks % SandTideTuning.TELEGRAPH_INTERVAL == 1) {
					fanParticles(level, CYAN, 1);
				}
				if (ticks >= SandTideTuning.FAN_WINDUP_TICKS[idx]) {
					this.hit.clear();
					this.dodged = false;
					this.strikeTick = serverTick(level);
					play(ModSounds.SAND_TIDE_FAN_BLAST);
					this.tide.setAttack(SandTideAttack.FAN_BLAST);
				}
			}
			case FAN_BLAST -> {
				if (ticks % 3 == 1) {
					fanParticles(level, WHITE, 2);
				}
				fanHits(level);
				if (ticks >= SandTideTuning.FAN_BLAST_TICKS) {
					resolveFanDodges(level);
					finishAttack();
				}
			}
			case WAVE_WINDUP -> {
				if (ticks % SandTideTuning.TELEGRAPH_INTERVAL == 1) {
					ring(level, CYAN, SandTideTuning.WAVE_START_RADIUS);
				}
				if (ticks >= SandTideTuning.WAVE_WINDUP_TICKS) {
					this.hit.clear();
					this.resolved.clear();
					this.dodged = false;
					this.strikeTick = serverTick(level);
					play(ModSounds.SAND_TIDE_WAVE);
					this.tide.setAttack(SandTideAttack.WAVE);
				}
			}
			case WAVE -> {
				double radius = SandTideTuning.WAVE_START_RADIUS + SandTideTuning.WAVE_SPEED * ticks;
				if (ticks % 2 == 0) {
					ring(level, SandTide.SAND, radius);
				}
				waveHits(level, radius);
				if (radius > SandTideTuning.ARENA_RADIUS + SandTideTuning.ARENA_MARGIN) {
					finishAttack();
				}
			}
			case DIVE -> {
				if (ticks >= SandTideTuning.DIVE_TICKS) {
					// Mergulhada: vai para baixo do alvo sem ninguém ver. O círculo de aviso não persegue.
					this.tide.snapTo(this.burstX, this.tide.home().getY(), this.burstZ);
					this.tide.setAttack(SandTideAttack.BURROW_WINDUP);
				}
			}
			case BURROW_WINDUP -> {
				if (ticks % SandTideTuning.TELEGRAPH_INTERVAL == 1) {
					circle(level);
				}
				if (ticks >= SandTideTuning.BURROW_WINDUP_TICKS[idx]) {
					burst(level);
				}
			}
			case BURST -> {
				if (ticks >= 5) {
					if (this.burstsLeft > 0) {
						this.burstsLeft--;
						beginDive(level);
					} else {
						this.tide.setAttack(SandTideAttack.LINGER);
					}
				}
			}
			case LINGER -> {
				if (ticks >= SandTideTuning.LINGER_TICKS) {
					beginReturn();
				}
			}
			case RETURN -> {
				if (ticks >= SandTideTuning.RETURN_TICKS) {
					BlockPos home = this.tide.home();
					this.tide.snapTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
					finishAttack();
				}
			}
			case EXPOSED, TIRED -> {
				int duration = this.tide.attack() == SandTideAttack.EXPOSED ? SandTideTuning.EXPOSED_TICKS[idx] : SandTideTuning.TIRED_TICKS;
				if (ticks % 10 == 1) {
					level.sendParticles(CYAN, this.tide.getX(), this.tide.getY() + 2.5, this.tide.getZ(), 3, 0.5, 0.3, 0.5, 0.0);
				}
				if (ticks >= duration) {
					this.attacksSinceExposed = 0;
					if (awayFromHome()) {
						beginReturn();
					} else {
						this.tide.setAttack(SandTideAttack.NONE);
					}
				}
			}
		}
	}

	// ------------------------------------------------------------------ escolha

	private void startNext(ServerLevel level, SandTidePhase phase) {
		ServerPlayer target = this.tide.arena().nearestTarget(SandTideTuning.ARENA_RADIUS + SandTideTuning.ARENA_MARGIN);
		if (target == null) {
			return; // espera alguém (a checagem lenta cuida do reset)
		}
		this.tide.setTarget(target);
		boolean fan = this.nextIsFan;
		this.nextIsFan = !fan;
		if (fan) {
			int idx = SandTideTuning.index(phase);
			this.lines = SandTideTuning.FAN_LINES[idx];
			double base = Math.atan2(target.getZ() - this.tide.getZ(), target.getX() - this.tide.getX());
			for (int i = 0; i < this.lines; i++) {
				double angle = base + (i - (this.lines - 1) / 2.0) * SandTideTuning.FAN_SPREAD;
				this.lineCos[i] = Math.cos(angle);
				this.lineSin[i] = Math.sin(angle);
			}
			play(ModSounds.SAND_TIDE_FAN_WINDUP);
			this.tide.setAttack(SandTideAttack.FAN_WINDUP);
		} else if (phase == SandTidePhase.TIDE) {
			play(ModSounds.SAND_TIDE_WAVE_WINDUP);
			this.tide.setAttack(SandTideAttack.WAVE_WINDUP);
		} else {
			this.burstsLeft = phase == SandTidePhase.STORM ? SandTideTuning.STORM_BURSTS - 1 : 0;
			beginDive(level);
		}
	}

	private void finishAttack() {
		this.attacksSinceExposed++;
		if (this.attacksSinceExposed >= SandTideTuning.TIRE_AFTER) {
			this.attacksSinceExposed = 0;
			play(ModSounds.SAND_TIDE_TIRED);
			this.tide.setAttack(SandTideAttack.TIRED);
		} else {
			this.tide.setAttack(SandTideAttack.NONE);
		}
	}

	// ------------------------------------------------------------------ leque

	private void fanHits(ServerLevel level) {
		List<ServerPlayer> fighters = this.tide.arena().fighters();
		for (int i = 0, size = fighters.size(); i < size; i++) {
			ServerPlayer player = fighters.get(i);
			if (!VestigeArena.isValidTarget(player) || this.hit.contains(player.getId()) || !inHeight(player)) {
				continue;
			}
			int line = fanLineAt(player.getX(), player.getZ(), SandTideTuning.FAN_HALF_WIDTH);
			if (line < 0) {
				continue;
			}
			this.hit.add(player.getId());
			strike(level, player, SandTideTuning.FAN_DAMAGE,
				this.lineCos[line] * SandTideTuning.FAN_PUSH, 0.1, this.lineSin[line] * SandTideTuning.FAN_PUSH);
		}
	}

	/** Fim do sopro: quem não foi atingido e esquivou de dentro de uma linha. */
	private void resolveFanDodges(ServerLevel level) {
		List<ServerPlayer> fighters = this.tide.arena().fighters();
		for (int i = 0, size = fighters.size(); i < size && !this.dodged; i++) {
			ServerPlayer player = fighters.get(i);
			if (!VestigeArena.isValidTarget(player) || this.hit.contains(player.getId())) {
				continue;
			}
			DashMark mark = recentDash(player, this.strikeTick, SandTideTuning.PERFECT_WINDOW);
			if (mark != null && fanLineAt(mark.x(), mark.z(), SandTideTuning.FAN_HALF_WIDTH + SandTideTuning.PERFECT_SLACK) >= 0) {
				perfect(level, player);
			}
		}
	}

	/** Índice da linha do leque que passa por (x, z) com essa meia largura, ou -1. */
	private int fanLineAt(double x, double z, double halfWidth) {
		double dx = x - this.tide.getX();
		double dz = z - this.tide.getZ();
		for (int i = 0; i < this.lines; i++) {
			double along = dx * this.lineCos[i] + dz * this.lineSin[i];
			if (along < 0.0 || along > SandTideTuning.FAN_LENGTH) {
				continue;
			}
			double across = Math.abs(-dx * this.lineSin[i] + dz * this.lineCos[i]);
			if (across <= halfWidth) {
				return i;
			}
		}
		return -1;
	}

	private void fanParticles(ServerLevel level, DustParticleOptions dust, int count) {
		double y = this.tide.home().getY() + 0.2;
		for (int i = 0; i < this.lines; i++) {
			for (double d = 2.0; d <= SandTideTuning.FAN_LENGTH; d += 3.0) {
				level.sendParticles(dust, this.tide.getX() + this.lineCos[i] * d, y, this.tide.getZ() + this.lineSin[i] * d,
					count, 0.2, 0.05, 0.2, 0.0);
			}
		}
	}

	// ------------------------------------------------------------------ onda

	private void waveHits(ServerLevel level, double radius) {
		List<ServerPlayer> fighters = this.tide.arena().fighters();
		for (int i = 0, size = fighters.size(); i < size; i++) {
			ServerPlayer player = fighters.get(i);
			int id = player.getId();
			if (!VestigeArena.isValidTarget(player) || this.resolved.contains(id)) {
				continue;
			}
			double dx = player.getX() - this.tide.getX();
			double dz = player.getZ() - this.tide.getZ();
			double dist = Math.sqrt(dx * dx + dz * dz);
			// onGround vem do cliente (limite aceito, como no DashAbility.canUse): pular por cima é a saída segura.
			if (Math.abs(dist - radius) <= SandTideTuning.WAVE_HALF_BAND && player.onGround() && inHeight(player)) {
				this.hit.add(id);
				this.resolved.add(id);
				double nx = dist > 0.01 ? dx / dist : 1.0;
				double nz = dist > 0.01 ? dz / dist : 0.0;
				strike(level, player, SandTideTuning.WAVE_DAMAGE, nx * SandTideTuning.WAVE_PUSH, SandTideTuning.WAVE_LAUNCH,
					nz * SandTideTuning.WAVE_PUSH);
			} else if (radius - dist > SandTideTuning.WAVE_HALF_BAND) {
				// A frente passou sem acertar: esquivou de dentro da faixa?
				this.resolved.add(id);
				if (!this.dodged && waveDodge(player, serverTick(level))) {
					perfect(level, player);
				}
			}
		}
	}

	/** A posição do dash estava na faixa da onda (projetada para o tick do dash) ou logo à frente dela. */
	private boolean waveDodge(ServerPlayer player, int now) {
		// A frente leva alguns ticks para atravessar a faixa: a janela conta a partir de agora, com essa folga.
		DashMark mark = recentDash(player, now, SandTideTuning.PERFECT_WINDOW + WAVE_CROSS_TICKS);
		if (mark == null) {
			return false;
		}
		double radiusAtDash = SandTideTuning.WAVE_START_RADIUS + SandTideTuning.WAVE_SPEED * (mark.tick() - this.strikeTick);
		double dx = mark.x() - this.tide.getX();
		double dz = mark.z() - this.tide.getZ();
		double ahead = Math.sqrt(dx * dx + dz * dz) - radiusAtDash;
		double band = SandTideTuning.WAVE_HALF_BAND + SandTideTuning.PERFECT_SLACK;
		return ahead >= -band && ahead <= band + SandTideTuning.WAVE_SPEED * SandTideTuning.PERFECT_WINDOW;
	}

	private void ring(ServerLevel level, ParticleOptions particle, double radius) {
		double y = this.tide.home().getY() + 0.2;
		for (int i = 0; i < RING_POINTS; i++) {
			double angle = i * (Mth.TWO_PI / RING_POINTS);
			level.sendParticles(particle, this.tide.getX() + Math.cos(angle) * radius, y, this.tide.getZ() + Math.sin(angle) * radius,
				2, 0.15, 0.05, 0.15, 0.0);
		}
	}

	// ------------------------------------------------------------------ bote

	private void beginDive(ServerLevel level) {
		LivingEntity target = this.tide.getTarget();
		BlockPos home = this.tide.home();
		double cx = home.getX() + 0.5;
		double cz = home.getZ() + 0.5;
		double tx = target != null ? target.getX() : cx;
		double tz = target != null ? target.getZ() : cz;
		// Longe da parede: o círculo cabe na câmara.
		double ox = tx - cx;
		double oz = tz - cz;
		double max = SandTideTuning.ARENA_RADIUS - SandTideTuning.BURST_RADIUS;
		double len = Math.sqrt(ox * ox + oz * oz);
		if (len > max) {
			ox = ox / len * max;
			oz = oz / len * max;
		}
		this.burstX = cx + ox;
		this.burstZ = cz + oz;
		play(ModSounds.SAND_TIDE_DIVE);
		this.tide.setAttack(SandTideAttack.DIVE);
	}

	private void circle(ServerLevel level) {
		double y = this.tide.home().getY() + 0.2;
		for (int i = 0; i < RING_POINTS; i++) {
			double angle = i * (Mth.TWO_PI / RING_POINTS);
			level.sendParticles(CYAN, this.burstX + Math.cos(angle) * SandTideTuning.BURST_RADIUS, y,
				this.burstZ + Math.sin(angle) * SandTideTuning.BURST_RADIUS, 1, 0.05, 0.05, 0.05, 0.0);
		}
		level.sendParticles(SandTide.SAND, this.burstX, y + 0.3, this.burstZ, 6, 0.8, 0.1, 0.8, 0.0);
	}

	private void burst(ServerLevel level) {
		this.hit.clear();
		this.dodged = false;
		this.strikeTick = serverTick(level);
		play(ModSounds.SAND_TIDE_BURST);
		level.sendParticles(WHITE, this.burstX, this.tide.home().getY() + 1.0, this.burstZ, 20, 1.2, 1.0, 1.2, 0.0);
		level.sendParticles(SandTide.SAND, this.burstX, this.tide.home().getY() + 1.5, this.burstZ, 30, 1.2, 1.5, 1.2, 0.0);
		double radiusSq = SandTideTuning.BURST_RADIUS * SandTideTuning.BURST_RADIUS;
		List<ServerPlayer> fighters = this.tide.arena().fighters();
		for (int i = 0, size = fighters.size(); i < size; i++) {
			ServerPlayer player = fighters.get(i);
			if (!VestigeArena.isValidTarget(player)) {
				continue;
			}
			double dx = player.getX() - this.burstX;
			double dz = player.getZ() - this.burstZ;
			if (dx * dx + dz * dz <= radiusSq && inHeight(player)) {
				this.hit.add(player.getId());
				strike(level, player, SandTideTuning.BURST_DAMAGE, 0.0, SandTideTuning.BURST_LAUNCH, 0.0);
			}
		}
		this.tide.setAttack(SandTideAttack.BURST);
		double inside = SandTideTuning.BURST_RADIUS + SandTideTuning.PERFECT_SLACK;
		for (int i = 0, size = fighters.size(); i < size && !this.dodged; i++) {
			ServerPlayer player = fighters.get(i);
			if (!VestigeArena.isValidTarget(player) || this.hit.contains(player.getId())) {
				continue;
			}
			DashMark mark = recentDash(player, this.strikeTick, SandTideTuning.PERFECT_WINDOW);
			if (mark == null) {
				continue;
			}
			double dx = mark.x() - this.burstX;
			double dz = mark.z() - this.burstZ;
			if (dx * dx + dz * dz <= inside * inside) {
				perfect(level, player); // presa exposta ali mesmo: expose() zera o 2º bote e a volta
			}
		}
	}

	private void beginReturn() {
		play(ModSounds.SAND_TIDE_DIVE);
		this.tide.setAttack(SandTideAttack.RETURN);
	}

	private boolean awayFromHome() {
		BlockPos home = this.tide.home();
		double dx = this.tide.getX() - (home.getX() + 0.5);
		double dz = this.tide.getZ() - (home.getZ() + 0.5);
		return dx * dx + dz * dz > 1.0;
	}

	// ------------------------------------------------------------------ comum

	/** Esquiva feita nos últimos {@code window} ticks antes de {@code refTick} (inclusive). Null se não houver. */
	private static @Nullable DashMark recentDash(ServerPlayer player, int refTick, int window) {
		DashMark mark = player.getAttached(ModAttachments.LAST_DASH);
		if (mark == null) {
			return null;
		}
		int before = refTick - mark.tick();
		return before >= 0 && before <= window ? mark : null;
	}

	private void perfect(ServerLevel level, ServerPlayer player) {
		this.dodged = true;
		this.tide.onPerfectDodge(level, player);
	}

	private void strike(ServerLevel level, ServerPlayer player, float damage, double px, double py, double pz) {
		player.hurtServer(level, this.tide.damageSources().mobAttack(this.tide), damage);
		player.push(px, py, pz);
		player.hurtMarked = true; // manda o empurrão ao próprio jogador
	}

	/** Pés do jogador perto da altura do piso da câmara (não acerta quem está bem acima ou abaixo). */
	private boolean inHeight(ServerPlayer player) {
		double dy = player.getY() - this.tide.home().getY();
		return dy >= SandTideTuning.HIT_MIN_DY && dy <= SandTideTuning.HIT_MAX_DY;
	}

	private void play(SoundEvent sound) {
		this.tide.playSound(sound, 2.0F, 1.0F);
	}

	private static int serverTick(ServerLevel level) {
		return level.getServer().getTickCount();
	}
}
