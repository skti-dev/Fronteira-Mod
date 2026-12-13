package dev.fronteira.client.entity;

import dev.fronteira.entity.astrolabe.AstrolabeAttack;
import dev.fronteira.entity.astrolabe.AstrolabePhase;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Retrato do Astrolábio para um frame (preenchido em extractRenderState, lido pelo modelo, pela camada emissiva e pelo feixe). */
public class AstrolabeRenderState extends LivingEntityRenderState {
	public AstrolabePhase phase = AstrolabePhase.SLEEPING;
	public AstrolabeAttack attack = AstrolabeAttack.NONE;
	/** Ticks (fracionados) desde que entrou no ataque atual. */
	public float attackAge;
	/** Giro dos anéis (radianos). */
	public float ringSpin;
	/** Brilho do núcleo/anéis (alfa da camada emissiva, 0 = apagado). */
	public float glow;
	/** Feixe: direção (radianos, plano horizontal), altura relativa aos pés da entidade, e se cruza em X. */
	public float beamYaw;
	public float beamYOffset;
	public boolean beamCross;
}
