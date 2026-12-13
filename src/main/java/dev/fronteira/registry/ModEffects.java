package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import dev.fronteira.player.ScarEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Efeitos do mod. Ícone em assets/fronteira/textures/mob_effect/<nome>.png, nome em "effect.fronteira.<nome>". */
public final class ModEffects {
	/** Cicatriz da Órbita (0008): marca visível enquanto o jogador tiver a cicatriz. Cor de "Corrupção/Cicatriz" (arte.md). */
	public static final Holder<MobEffect> ORBIT_SCAR = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
		Fronteira.id("orbit_scar"), new ScarEffect(MobEffectCategory.NEUTRAL, 0x6B3FA0));

	/** Cicatriz da Maré (0013): cor de areia. */
	public static final Holder<MobEffect> TIDE_SCAR = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
		Fronteira.id("tide_scar"), new ScarEffect(MobEffectCategory.NEUTRAL, 0xD1BC82));

	private ModEffects() {
	}

	/** Força o carregamento da classe (e o registro) na inicialização. */
	public static void init() {
	}
}
