package dev.fronteira.ability;

import dev.fronteira.player.ModAttachments;
import dev.fronteira.player.StaminaService;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Porta única para usar uma habilidade (invariante: servidor é a autoridade). */
public final class AbilityService {
	private AbilityService() {
	}

	/** Valida e executa, nesta ordem: registro → cooldown → condição → estamina → efeito → novo cooldown. */
	public static AbilityResult tryUse(ServerPlayer player, Ability ability) {
		Identifier id = ModAbilities.REGISTRY.getKey(ability);
		if (id == null) {
			return AbilityResult.UNKNOWN;
		}
		int now = player.level().getServer().getTickCount();
		Map<Identifier, Integer> cooldowns = player.getAttached(ModAttachments.ABILITY_COOLDOWNS);
		if (cooldowns != null) {
			Integer readyAt = cooldowns.get(id);
			if (readyAt != null && now < readyAt) {
				return AbilityResult.COOLDOWN;
			}
		}
		if (!ability.canUse(player)) {
			return AbilityResult.UNAVAILABLE;
		}
		if (!StaminaService.trySpend(player, ability.staminaCost(player))) {
			return AbilityResult.NO_STAMINA;
		}
		ability.execute(player);
		int cooldown = ability.cooldownTicks(player);
		if (cooldown > 0) {
			player.getAttachedOrCreate(ModAttachments.ABILITY_COOLDOWNS).put(id, now + cooldown);
		}
		return AbilityResult.USED;
	}

	/** Libera a habilidade na hora (ex.: parry acertado). */
	public static void resetCooldown(ServerPlayer player, Identifier abilityId) {
		Map<Identifier, Integer> cooldowns = player.getAttached(ModAttachments.ABILITY_COOLDOWNS);
		if (cooldowns != null) {
			cooldowns.remove(abilityId);
		}
	}
}
