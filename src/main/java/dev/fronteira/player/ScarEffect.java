package dev.fronteira.player;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Efeito que só MOSTRA uma cicatriz (ícone + nome no inventário/HUD). Não faz nada sozinho: os números da cicatriz são
 * modificadores condicionais no {@link ScarService}. O construtor do MobEffect é protegido no vanilla, daí a subclasse.
 */
public class ScarEffect extends MobEffect {
	public ScarEffect(MobEffectCategory category, int color) {
		super(category, color);
	}
}
