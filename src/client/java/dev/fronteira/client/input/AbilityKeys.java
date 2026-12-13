package dev.fronteira.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import dev.fronteira.Fronteira;
import dev.fronteira.ability.ModAbilities;
import dev.fronteira.network.UseAbilityPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Teclas das habilidades. O cliente só envia a intenção; o servidor decide se a ação acontece.
 * Performance: os payloads são fixos e criados uma vez (nada alocado por tecla ou por tick).
 */
public final class AbilityKeys {
	private static final UseAbilityPayload DASH_PAYLOAD = new UseAbilityPayload(ModAbilities.DASH_ID);
	private static final UseAbilityPayload PARRY_PAYLOAD = new UseAbilityPayload(ModAbilities.PARRY_ID);

	private static KeyMapping dash;
	private static KeyMapping parry;

	private AbilityKeys() {
	}

	/** Chamado no onInitializeClient. Categoria "Fronteira" em Opções > Controles. */
	public static void register() {
		KeyMapping.Category category = KeyMapping.Category.register(Fronteira.id("main"));
		dash = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.fronteira.dash", InputConstants.KEY_V, category));
		parry = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.fronteira.parry", InputConstants.KEY_R, category));
		ClientTickEvents.END_CLIENT_TICK.register(AbilityKeys::tick);
	}

	private static void tick(Minecraft client) {
		// consumeClick esvazia os cliques acumulados; com tela aberta o jogo nem registra o clique.
		while (dash.consumeClick()) {
			send(client, DASH_PAYLOAD);
		}
		while (parry.consumeClick()) {
			send(client, PARRY_PAYLOAD);
		}
	}

	private static void send(Minecraft client, UseAbilityPayload payload) {
		// canSend: servidor sem o mod (ex.: vanilla) não conhece o canal; não envia nada.
		if (client.player != null && ClientPlayNetworking.canSend(UseAbilityPayload.TYPE)) {
			ClientPlayNetworking.send(payload);
		}
	}
}
