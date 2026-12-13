package dev.fronteira.item;

import dev.fronteira.combat.CombatTuning;
import dev.fronteira.hint.HintService;
import dev.fronteira.registry.ModDataComponents;
import dev.fronteira.registry.ModItems;
import dev.fronteira.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Lâmina Fendida: um parry certo com ela na mão a carrega; o próximo golpe que causa dano gasta a carga
 * e soma CombatTuning.CLEFT_BLADE_CHARGED_BONUS. A carga mora no próprio item (componente BLADE_CHARGE),
 * então sobrevive a trocar de item, salvar e sair. Só o servidor escreve (invariante: servidor é a autoridade);
 * o cliente só troca a textura pelo modelo condicional (assets/fronteira/items/cleft_blade.json).
 */
public class CleftBladeItem extends LoreItem {
	public CleftBladeItem(Properties properties) {
		super(properties);
	}

	public static boolean isCharged(ItemStack stack) {
		return stack.has(ModDataComponents.BLADE_CHARGE);
	}

	/**
	 * Chamado pelo ParryService a cada parry certo. Carrega a lâmina da mão principal (no máximo 1 carga).
	 */
	public static void charge(ServerPlayer player) {
		ItemStack stack = player.getMainHandItem();
		if (!stack.is(ModItems.CLEFT_BLADE) || isCharged(stack)) {
			return;
		}
		stack.set(ModDataComponents.BLADE_CHARGE, Unit.INSTANCE);
		// Pacote direto: level.playSound(null, ...) tocaria para todos, inclusive ele; aqui é um aviso só dele.
		player.connection.send(new ClientboundSoundPacket(
			BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.CLEFT_BLADE_CHARGED), SoundSource.PLAYERS,
			player.getX(), player.getY(), player.getZ(), 1.0f, 1.0f, player.getRandom().nextLong()));
		HintService.show(player, HintService.FIRST_BLADE_CHARGE);
	}

	/** Roda nos dois lados (o cliente simula o golpe); só lê a carga. Quem gasta é o hurtEnemy. */
	@Override
	public float getAttackDamageBonus(Entity victim, float damage, DamageSource damageSource) {
		ItemStack weapon = damageSource.getWeaponItem();
		return weapon != null && isCharged(weapon) ? CombatTuning.CLEFT_BLADE_CHARGED_BONUS : 0f;
	}

	/** O vanilla só chama isto no servidor e só quando o golpe causou dano (escudo/invulnerável não gastam a carga). */
	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity mob, LivingEntity attacker) {
		if (!isCharged(stack) || !(mob.level() instanceof ServerLevel level)) {
			return;
		}
		stack.remove(ModDataComponents.BLADE_CHARGE);
		double y = mob.getY() + mob.getBbHeight() * 0.5;
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mob.getX(), y, mob.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
		level.playSound(null, mob.getX(), y, mob.getZ(), ModSounds.CLEFT_BLADE_RELEASE, SoundSource.PLAYERS, 1.0f, 1.0f);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		if (isCharged(stack)) {
			builder.accept(Component.translatable("item.fronteira.cleft_blade.charged").withStyle(ChatFormatting.AQUA));
		}
	}
}
