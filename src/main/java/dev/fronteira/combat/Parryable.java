package dev.fronteira.combat;

import net.minecraft.server.level.ServerPlayer;

/**
 * Mob com reação própria ao ter um golpe corpo a corpo aparado (Vigia atordoa, Astrolábio expõe o núcleo).
 * Chamado pelo {@link ParryService} no servidor, depois do efeito padrão do parry.
 */
public interface Parryable {
	void onParried(ServerPlayer player);
}
