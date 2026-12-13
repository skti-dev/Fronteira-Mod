package dev.fronteira.client.sound;

import dev.fronteira.registry.ModSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Música do chefe fora do End (spec 0011). O vanilla só toca música de chefe no End; aqui, com uma barra de chefe que
 * pede música (o Astrolábio liga a flag no servidor) e sem música de tela, toca {@code fronteira:music.astrolabe}.
 * O cliente só escolhe a faixa a partir da flag que já recebe: nenhuma lógica de jogo.
 */
public final class FronteiraMusic {
	/** Criado uma vez (sem alocação por tick). {@code replaceCurrentMusic}: corta a música do mundo ao despertar. */
	public static final Music ASTROLABE = new Music(ModSounds.MUSIC_ASTROLABE, 0, 0, true);

	private FronteiraMusic() {
	}

	/** Chamado pelo mixin em {@code Minecraft.getSituationalMusic}: null = deixa o vanilla decidir. O(1) fora de luta. */
	public static @Nullable Music situational(Minecraft minecraft) {
		if (minecraft.screen != null && minecraft.screen.getBackgroundMusic() != null) {
			return null; // música de tela (menus) tem prioridade
		}
		if (minecraft.player == null || minecraft.player.level().dimension() == Level.END) {
			return null; // no End o vanilla já toca a música de chefe dele
		}
		return minecraft.gui.getBossOverlay().shouldPlayMusic() ? ASTROLABE : null;
	}

	/** A música de jogo vanilla não substitui a atual sozinha: ao fim da luta (barra sumiu) paramos a nossa. */
	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			if (minecraft.getMusicManager().isPlayingMusic(ASTROLABE) && situational(minecraft) == null
				&& minecraft.player != null) {
				minecraft.getMusicManager().stopPlaying(ASTROLABE);
			}
		});
	}
}
