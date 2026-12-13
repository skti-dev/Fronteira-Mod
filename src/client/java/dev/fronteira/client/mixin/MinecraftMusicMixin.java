package dev.fronteira.client.mixin;

import dev.fronteira.client.sound.FronteiraMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Música de chefe fora do End (spec 0011). Toda a decisão fica em {@link FronteiraMusic#situational}; o mixin só
 * troca a resposta quando ela não é nula.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMusicMixin {
	@Inject(method = "getSituationalMusic", at = @At("HEAD"), cancellable = true)
	private void fronteira$bossMusic(CallbackInfoReturnable<Music> cir) {
		Music music = FronteiraMusic.situational((Minecraft) (Object) this);
		if (music != null) {
			cir.setReturnValue(music);
		}
	}
}
