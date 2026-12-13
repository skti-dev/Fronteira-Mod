package dev.fronteira.entity.astrolabe;

import dev.fronteira.registry.ModEntities;
import dev.fronteira.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Esfera Astral: projétil lento e sem gravidade do Astrolábio (spec 0008). Fonte de dano mob_projectile, que está na
 * tag parryable: aparada, o ParryService a rebate e ela passa a ser do jogador, ferindo o Astrolábio.
 */
public class AstralOrb extends ThrowableItemProjectile {
	public AstralOrb(EntityType<? extends AstralOrb> type, Level level) {
		super(type, level);
	}

	public AstralOrb(Level level, LivingEntity owner) {
		super(ModEntities.ASTRAL_ORB, owner, level, new ItemStack(ModItems.ASTRAL_ORB));
	}

	@Override
	protected Item getDefaultItem() {
		return ModItems.ASTRAL_ORB;
	}

	@Override
	protected double getDefaultGravity() {
		return 0.0;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			if (this.tickCount % 4 == 0) {
				this.level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
			}
		} else if (this.tickCount > AstrolabeTuning.ORB_LIFETIME) {
			discard();
		}
	}

	/** Não acerta o próprio Astrolábio enquanto é dele (o vanilla libera o dono depois que o projétil se afasta). */
	@Override
	protected boolean canHitEntity(Entity entity) {
		if (entity instanceof Astrolabe && !(getOwner() instanceof Player)) {
			return false;
		}
		return super.canHitEntity(entity);
	}

	@Override
	protected void onHitEntity(EntityHitResult hitResult) {
		super.onHitEntity(hitResult);
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		Entity owner = getOwner();
		float damage = owner instanceof Player ? AstrolabeTuning.ORB_REBOUND_DAMAGE : AstrolabeTuning.ORB_DAMAGE;
		LivingEntity mob = owner instanceof LivingEntity living ? living : null;
		// Só some se o dano entrou: aparada, ela precisa existir até o fim do tick para o ParryService rebatê-la.
		if (hitResult.getEntity().hurtServer(level, damageSources().mobProjectile(this, mob), damage)) {
			level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.08);
			discard();
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult hitResult) {
		super.onHitBlock(hitResult);
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 6, 0.15, 0.15, 0.15, 0.05);
			discard();
		}
	}
}
