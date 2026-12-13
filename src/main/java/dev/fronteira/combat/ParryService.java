package dev.fronteira.combat;

import dev.fronteira.ability.AbilityService;
import dev.fronteira.ability.ModAbilities;
import dev.fronteira.hint.HintService;
import dev.fronteira.item.CleftBladeItem;
import dev.fronteira.player.ModAttachments;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.registry.ModTags;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Decide no servidor se um golpe foi aparado (invariante: servidor é a autoridade).
 * Corpo a corpo: anula, empurra e deixa o atacante lento. Projétil: anula e rebate em quem atirou.
 * Performance: roda em todo dano de toda entidade, mas o caminho comum sai no primeiro instanceof.
 */
public final class ParryService {
	/** Velocidade do projétil rebatido (blocos/tick): a original, dentro destes limites. 1,6 = flecha de esqueleto. */
	private static final float REBOUND_MIN_SPEED = 1.0f;
	private static final float REBOUND_MAX_SPEED = 3.0f;

	/** Projéteis aparados neste tick, redirecionados no fim do tick. Quase sempre vazia. */
	private static final List<Rebound> PENDING_REBOUNDS = new ArrayList<>();

	private ParryService() {
	}

	public static void init() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(ParryService::allowDamage);
		ServerTickEvents.END_SERVER_TICK.register(ParryService::reboundPending);
	}

	/** @return false quando o golpe foi aparado (o dano é cancelado). */
	private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
		if (!(entity instanceof ServerPlayer player)) {
			return true;
		}
		Integer until = player.getAttached(ModAttachments.PARRY_UNTIL);
		if (until == null) {
			return true;
		}
		ServerLevel level = player.level();
		if (level.getServer().getTickCount() >= until) {
			player.removeAttached(ModAttachments.PARRY_UNTIL); // janela vencida: limpa
			return true;
		}
		// Só o que está em data/fronteira/tags/damage_type/parryable.json (golpes corpo a corpo e projéteis).
		Entity direct = source.getDirectEntity();
		Entity cause = source.getEntity();
		if (!source.is(ModTags.PARRYABLE) || direct == null || direct == player || cause == player) {
			return true;
		}
		// "À frente" é medido por quem encosta: o atacante no corpo a corpo, o projétil num tiro.
		if (!isInFront(player, direct)) {
			return true;
		}
		if (direct instanceof Projectile projectile) {
			onProjectileParry(player, projectile, cause, level);
		} else if (direct instanceof LivingEntity attacker) {
			onMeleeParry(player, attacker, level);
		} else {
			return true;
		}
		return false;
	}

	/** A entidade está no arco à frente do olhar (plano horizontal)? */
	private static boolean isInFront(ServerPlayer player, Entity other) {
		double toX = other.getX() - player.getX();
		double toZ = other.getZ() - player.getZ();
		double length = Math.sqrt(toX * toX + toZ * toZ);
		if (length < 1.0E-4) {
			return true; // colado no jogador (ou caindo de cima): conta como à frente
		}
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		double lookX = -Mth.sin(yaw);
		double lookZ = Mth.cos(yaw);
		return (lookX * toX + lookZ * toZ) / length >= CombatTuning.PARRY_MIN_DOT;
	}

	private static void onMeleeParry(ServerPlayer player, LivingEntity attacker, ServerLevel level) {
		// O knockback do vanilla empurra para longe do vetor informado: (jogador − atacante) afasta o atacante.
		attacker.knockback(CombatTuning.PARRY_KNOCKBACK, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
		attacker.hurtMarked = true; // sem isso um atacante jogador não recebe o empurrão
		attacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CombatTuning.PARRY_STUN_TICKS, CombatTuning.PARRY_STUN_AMPLIFIER));
		// Conta como um "hit" do jogador: se o atacante morrer logo depois (queda, lava...), o kill/XP/loot é dele.
		attacker.setLastHurtByPlayer(player, CombatTuning.PARRY_KILL_CREDIT_TICKS);
		if (attacker instanceof Parryable parryable) {
			parryable.onParried(player); // reação própria (Vigia: atordoa na investida; Astrolábio: expõe o núcleo)
		}

		double midY = player.getY() + player.getBbHeight() * 0.6;
		parryFeedback(player, level, (player.getX() + attacker.getX()) * 0.5, midY, (player.getZ() + attacker.getZ()) * 0.5);
	}

	private static void onProjectileParry(ServerPlayer player, Projectile projectile, @Nullable Entity shooter, ServerLevel level) {
		// Guarda a velocidade de chegada AGORA: logo depois o vanilla faz o projétil quicar fraco e devolve o dono antigo.
		Vec3 incoming = projectile.getDeltaMovement();
		float speed = Mth.clamp((float) incoming.length(), REBOUND_MIN_SPEED, REBOUND_MAX_SPEED);
		PENDING_REBOUNDS.add(new Rebound(projectile, player, shooter, incoming, speed));
		parryFeedback(player, level, projectile.getX(), projectile.getY(), projectile.getZ());
	}

	/** Comum aos dois tipos: libera o próximo parry, carrega a Lâmina Fendida, som + faíscas, dica de primeira vez. */
	private static void parryFeedback(ServerPlayer player, ServerLevel level, double x, double y, double z) {
		AbilityService.resetCooldown(player, ModAbilities.PARRY_ID); // acertar o tempo é recompensado
		CleftBladeItem.charge(player);
		level.playSound(null, x, y, z, ModSounds.PLAYER_PARRY_SUCCESS, SoundSource.PLAYERS, 1.0f, 1.0f);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 8, 0.2, 0.2, 0.2, 0.1);
		HintService.show(player, HintService.FIRST_PARRY);
	}

	private static void reboundPending(MinecraftServer server) {
		if (PENDING_REBOUNDS.isEmpty()) {
			return; // caminho comum: custo de uma checagem por tick
		}
		for (int i = 0, size = PENDING_REBOUNDS.size(); i < size; i++) {
			rebound(PENDING_REBOUNDS.get(i));
		}
		PENDING_REBOUNDS.clear();
	}

	/** Manda o projétil de volta para quem atirou. Projéteis que somem ao bater (lhama, shulker) já não existem aqui. */
	private static void rebound(Rebound rebound) {
		Projectile projectile = rebound.projectile();
		ServerPlayer player = rebound.player();
		if (projectile.isRemoved() || player.isRemoved() || projectile.level() != player.level()) {
			return;
		}
		Entity shooter = rebound.shooter();
		double dx;
		double dy;
		double dz;
		if (shooter != null && shooter.isAlive() && shooter.level() == projectile.level()) {
			dx = shooter.getX() - projectile.getX();
			dz = shooter.getZ() - projectile.getZ();
			dy = shooter.getY(0.5) - projectile.getY();
			if (projectile.getGravity() != 0.0) {
				// Mesma compensação de queda que o esqueleto usa ao mirar (projétil sem gravidade iria por cima).
				dy += Math.sqrt(dx * dx + dz * dz) * 0.2;
			}
		} else {
			// Sem atirador (ex.: dispensador): volta pelo caminho de onde veio.
			Vec3 incoming = rebound.incoming();
			dx = -incoming.x;
			dy = -incoming.y;
			dz = -incoming.z;
		}

		// Tira o projétil de dentro da caixa do jogador para ele não acertar quem rebateu.
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		if (horizontal > 1.0E-4) {
			double offset = player.getBbWidth() * 0.5 + 0.6;
			projectile.setPos(player.getX() + dx / horizontal * offset, projectile.getY(), player.getZ() + dz / horizontal * offset);
		}
		projectile.setOwner(player); // o kill e o XP passam a ser do jogador
		projectile.shoot(dx, dy, dz, rebound.speed(), 0f);
		projectile.needsSync = true;
	}

	private record Rebound(Projectile projectile, ServerPlayer player, @Nullable Entity shooter, Vec3 incoming, float speed) {
	}
}
