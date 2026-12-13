package dev.fronteira.journal;

import dev.fronteira.player.PlayerData;
import dev.fronteira.world.CanyonService;
import dev.fronteira.world.ObservatoryService;
import dev.fronteira.world.StarCompassService;
import java.util.List;
import net.minecraft.resources.Identifier;

/**
 * Ordem dos objetivos do caminho principal (spec 0011). Serve para saber se o jogador "já passou" de uma etapa:
 * advancements e o Astrolábio usam isso para não fazer ninguém voltar etapa.
 */
public final class JournalPath {
	public static final List<Identifier> MAIN = List.of(
		PlayerData.FIRST_OBJECTIVE,
		ObservatoryService.EXPLORE_OBJECTIVE,
		ObservatoryService.AWAKEN_OBJECTIVE,
		ObservatoryService.DEFEATED_OBJECTIVE,
		StarCompassService.FOLLOW_OBJECTIVE,
		StarCompassService.DUNES_OBJECTIVE,
		CanyonService.EXPLORE_OBJECTIVE,
		CanyonService.DEPTHS_OBJECTIVE,
		CanyonService.TIDE_DEFEATED_OBJECTIVE,
		CanyonService.SLIDE_BOOTS_OBJECTIVE);

	private JournalPath() {
	}

	/** O objetivo atual está na etapa pedida ou depois dela? Objetivo fora do caminho principal: false. */
	public static boolean reached(Identifier current, Identifier required) {
		int need = MAIN.indexOf(required);
		return need >= 0 && MAIN.indexOf(current) >= need;
	}
}
