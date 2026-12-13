package dev.fronteira.entity.boss;

import dev.fronteira.tutorial.TutorialService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jspecify.annotations.Nullable;

/**
 * A parte "chefe de arena" de um Vestígio, sem os ataques (spec 0013): quem está na arena, quem participou, a barra de
 * chefe e a escala de vida no multiplayer. Mesmo comportamento do Astrolábio (0008/0011), que ainda tem a cópia dele;
 * a Maré de Areia usa esta classe por composição.
 * Performance: tudo em listas pequenas, loops por índice; chamada só na checagem lenta (20 ticks) e em eventos.
 */
public final class VestigeArena {
	private final ServerBossEvent bossEvent;
	/** Jogadores na arena (não espectadores). Espelha a barra enquanto a luta está ativa. Só servidor. */
	private final List<ServerPlayer> fighters = new ArrayList<>();
	/** Quem esteve na arena com a luta ativa (UUID: o objeto do jogador muda no respawn). Não salvo. */
	private final Set<UUID> participants = new HashSet<>();
	private final Identifier scaleId;
	private final double radius;
	private final double height;
	private BlockPos home = BlockPos.ZERO;
	private int scaledFighters = 1;

	public VestigeArena(RandomSource random, Component name, BossEvent.BossBarColor color, Identifier scaleId, double radius, double height) {
		this.bossEvent = new ServerBossEvent(Mth.createInsecureUUID(random), name, color, BossEvent.BossBarOverlay.NOTCHED_10);
		this.bossEvent.setPlayBossMusic(true); // o cliente troca a música pela de chefe (FronteiraMusic)
		this.scaleId = scaleId;
		this.radius = radius;
		this.height = height;
	}

	public void setHome(BlockPos home) {
		this.home = home;
	}

	public BlockPos home() {
		return this.home;
	}

	public List<ServerPlayer> fighters() {
		return this.fighters;
	}

	public Set<UUID> participants() {
		return this.participants;
	}

	public void setName(Component name) {
		this.bossEvent.setName(name);
	}

	/** Só envia pacote se mudou (o vanilla compara). */
	public void setProgress(float progress) {
		this.bossEvent.setProgress(progress);
	}

	public boolean isInArena(Entity entity) {
		double dx = entity.getX() - (this.home.getX() + 0.5);
		double dz = entity.getZ() - (this.home.getZ() + 0.5);
		double dy = entity.getY() - this.home.getY();
		return dx * dx + dz * dz <= this.radius * this.radius && dy >= -2.0 && dy <= this.height + 1.0;
	}

	public static boolean isValidTarget(@Nullable LivingEntity entity) {
		return entity instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() && !player.isCreative();
	}

	/**
	 * Atualiza quem está na arena. Quem entra com a luta ativa vai para a barra e para os participantes, e passa pelo
	 * {@code onJoin} (bestiário, objetivo). @return true se alguém saiu da lista por ter morrido.
	 */
	public boolean refresh(ServerLevel level, boolean active, Consumer<ServerPlayer> onJoin) {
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
			if (player.isSpectator() || !isInArena(player) || this.fighters.contains(player)) {
				continue;
			}
			this.fighters.add(player);
			if (active) {
				join(player, onJoin);
			}
		}
		return died;
	}

	/** Começo da luta: todo mundo que já está na arena entra na barra. */
	public void start(Consumer<ServerPlayer> onJoin) {
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			join(this.fighters.get(i), onJoin);
		}
	}

	private void join(ServerPlayer player, Consumer<ServerPlayer> onJoin) {
		this.participants.add(player.getUUID());
		this.bossEvent.addPlayer(player);
		onJoin.accept(player);
	}

	/** O lutador válido mais perto da casa, dentro do raio horizontal. */
	public @Nullable ServerPlayer nearestTarget(double maxRadius) {
		ServerPlayer best = null;
		double bestSqr = maxRadius * maxRadius;
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			ServerPlayer player = this.fighters.get(i);
			if (!isValidTarget(player)) {
				continue;
			}
			double dx = player.getX() - (this.home.getX() + 0.5);
			double dz = player.getZ() - (this.home.getZ() + 0.5);
			double sqr = dx * dx + dz * dz;
			if (sqr <= bestSqr) {
				bestSqr = sqr;
				best = player;
			}
		}
		return best;
	}

	/** Multiplayer: todos os lutadores válidos estão com um tutorial aberto? Então o combate espera. */
	public boolean allReading() {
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

	/**
	 * Multiplayer: +{@code perFighter} de vida máxima por lutador além do primeiro (até {@code max}). Só cresce e mantém a
	 * porcentagem de vida; só mexe no atributo quando a contagem sobe.
	 */
	public void updateHealthScale(LivingEntity mob, double perFighter, int max) {
		int count = 0;
		for (int i = 0, size = this.fighters.size(); i < size; i++) {
			if (isValidTarget(this.fighters.get(i))) {
				count++;
			}
		}
		int n = Mth.clamp(count, 1, max);
		if (n <= this.scaledFighters) {
			return;
		}
		AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth == null) {
			return;
		}
		float ratio = mob.getHealth() / mob.getMaxHealth();
		this.scaledFighters = n;
		maxHealth.removeModifier(this.scaleId); // id repetido lança erro: sempre remover antes
		maxHealth.addTransientModifier(new AttributeModifier(this.scaleId, (n - 1) * perFighter,
			AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		mob.setHealth(ratio * mob.getMaxHealth());
	}

	/** Fim da luta (vitória, reset ou o chunk descarregou): a barra sai de todas as telas. */
	public void clear() {
		this.bossEvent.removeAllPlayers();
		this.fighters.clear();
		this.participants.clear();
	}

	/** O jogador deixou de acompanhar a entidade (longe, outro mundo, desconectou). */
	public void onStopSeen(ServerPlayer player) {
		this.fighters.remove(player);
		this.bossEvent.removePlayer(player);
	}
}
