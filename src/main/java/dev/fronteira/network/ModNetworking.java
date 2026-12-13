package dev.fronteira.network;

import dev.fronteira.ability.Ability;
import dev.fronteira.ability.AbilityResult;
import dev.fronteira.ability.AbilityService;
import dev.fronteira.ability.ModAbilities;
import dev.fronteira.hint.HintService;
import dev.fronteira.tutorial.TutorialService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Registro dos payloads e receptores do servidor. */
public final class ModNetworking {
	private ModNetworking() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(UseAbilityPayload.TYPE, UseAbilityPayload.CODEC);
		// A Fabric entrega o pacote na thread principal do servidor: pode mexer no jogador direto.
		ServerPlayNetworking.registerGlobalReceiver(UseAbilityPayload.TYPE, (payload, context) -> onUseAbility(context.player(), payload));
		PayloadTypeRegistry.serverboundPlay().register(TutorialClosedPayload.TYPE, TutorialClosedPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TutorialClosedPayload.TYPE, (payload, context) -> TutorialService.onClosed(context.player()));
		PayloadTypeRegistry.clientboundPlay().register(ShowTutorialPayload.TYPE, ShowTutorialPayload.CODEC);
	}

	private static void onUseAbility(ServerPlayer player, UseAbilityPayload payload) {
		Ability ability = ModAbilities.REGISTRY.getValue(payload.ability());
		if (ability == null) {
			return; // id desconhecido (cliente modificado ou versão diferente): ignora
		}
		if (AbilityService.tryUse(player, ability) == AbilityResult.NO_STAMINA) {
			player.sendSystemMessage(Component.translatable("ability.fronteira.no_stamina").withStyle(ChatFormatting.RED), true);
			HintService.show(player, HintService.OUT_OF_STAMINA);
		}
		// COOLDOWN/UNAVAILABLE: silencioso por enquanto (cooldowns curtos). Revisar após o teste.
	}
}
