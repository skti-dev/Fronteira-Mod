package dev.fronteira.client.entity;

import dev.fronteira.entity.SentinelState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Retrato do Vigia de Pedra para um frame (preenchido em extractRenderState, lido pelo modelo e pela camada dos olhos). */
public class StoneSentinelRenderState extends LivingEntityRenderState {
	public SentinelState sentinelState = SentinelState.IDLE;
	/** Ticks (fracionados) desde que entrou no estado atual: suaviza a troca de pose. */
	public float stateAge;
	public boolean eyesGlowing;
	/** Progresso do balanço do soco (0..1). Só existe no ArmedEntityRenderState do vanilla, então é nosso. */
	public float attackTime;
}
