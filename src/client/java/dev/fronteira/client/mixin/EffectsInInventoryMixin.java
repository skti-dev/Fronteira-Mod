package dev.fronteira.client.mixin;

import dev.fronteira.client.hud.EffectTooltips;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * O vanilla não mostra descrição de efeito ao passar o mouse (só nome e tempo, e só se o nome for cortado).
 * Para os efeitos do mod, mostra também a descrição do lang (pedido do teste da 0008). Toda a lógica fica em
 * {@link EffectTooltips}; o mixin só encaixa a chamada no fim do desenho do texto de cada efeito.
 */
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
	@Inject(method = "extractText", at = @At("TAIL"))
	private void fronteira$effectDescription(GuiGraphicsExtractor graphics, Component effectText, Component duration, Font font,
			int x0, int y0, int textureWidth, int yStep, int mouseX, int mouseY, CallbackInfo ci) {
		EffectTooltips.onEffectText(graphics, effectText, duration, font, x0, y0, textureWidth, yStep, mouseX, mouseY);
	}
}
