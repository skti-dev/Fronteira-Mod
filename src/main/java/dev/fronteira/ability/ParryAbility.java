package dev.fronteira.ability;

import dev.fronteira.combat.CombatTuning;
import dev.fronteira.player.ModAttachments;
import dev.fronteira.registry.ModAttributes;
import dev.fronteira.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

/**
 * Aparar: abre uma janela curta (atributo parry_window). O efeito de verdade acontece no
 * {@link dev.fronteira.combat.ParryService}, quando um golpe chega durante a janela.
 */
public final class ParryAbility implements Ability {
	@Override
	public float staminaCost(ServerPlayer player) {
		return CombatTuning.PARRY_COST;
	}

	@Override
	public int cooldownTicks(ServerPlayer player) {
		// Cooldown de quem ERROU. Se o golpe for aparado, o ParryService zera o cooldown.
		return (int) Math.round(player.getAttributeValue(ModAttributes.PARRY_COOLDOWN));
	}

	@Override
	public boolean canUse(ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && !player.isSleeping();
	}

	@Override
	public void execute(ServerPlayer player) {
		int window = (int) Math.round(player.getAttributeValue(ModAttributes.PARRY_WINDOW));
		player.setAttached(ModAttachments.PARRY_UNTIL, player.level().getServer().getTickCount() + window);
		// Feedback de "levantei a guarda": braço balança (visível para todos) + som curto.
		player.swing(InteractionHand.MAIN_HAND, true);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
			ModSounds.PLAYER_PARRY, SoundSource.PLAYERS, 0.4f, 1.0f);
	}
}
