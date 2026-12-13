package dev.fronteira.client.entity;

import dev.fronteira.entity.sandtide.SandTideAttack;
import dev.fronteira.entity.sandtide.SandTidePhase;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Retrato da Maré de Areia para um frame (preenchido em extractRenderState, lido pelo modelo e pela camada emissiva). */
public class SandTideRenderState extends LivingEntityRenderState {
	public SandTidePhase phase = SandTidePhase.EMERGING;
	public SandTideAttack attack = SandTideAttack.NONE;
	/** Ticks (fracionados) desde que entrou no ataque/fase atual. */
	public float attackAge;
	/** Giro dos anéis (radianos). */
	public float ringSpin;
	/** Quanto o corpo está afundado na areia (0 = fora, 1 = todo embaixo). */
	public float sink;
	/** Quanto a máscara caiu (0 = no alto, 1 = no chão: exposta). */
	public float maskDrop;
	/** Brilho dos olhos e veios (alfa da camada emissiva). */
	public float glow;
}
