package dev.fronteira.client.entity;

import dev.fronteira.Fronteira;
import dev.fronteira.entity.SentinelState;
import dev.fronteira.entity.StoneSentinel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Desenha o Vigia de Pedra. Olhos emissivos (brilham no escuro) só no aviso e na investida, padrão do CreakingRenderer. */
public class StoneSentinelRenderer extends MobRenderer<StoneSentinel, StoneSentinelRenderState, StoneSentinelModel> {
	private static final Identifier TEXTURE = Fronteira.id("textures/entity/stone_sentinel/stone_sentinel.png");
	private static final Identifier EYES_TEXTURE = Fronteira.id("textures/entity/stone_sentinel/stone_sentinel_eyes.png");

	public StoneSentinelRenderer(EntityRendererProvider.Context context) {
		super(context, new StoneSentinelModel(context.bakeLayer(StoneSentinelModel.LAYER)), 0.6F);
		// Lambdas sem captura: criadas uma vez só (nada alocado por frame). Alfa 0 = a camada nem é desenhada.
		this.addLayer(new LivingEntityEmissiveLayer<>(
			this,
			state -> EYES_TEXTURE,
			(state, ageInTicks) -> state.eyesGlowing ? 1.0F : 0.0F,
			new StoneSentinelModel(context.bakeLayer(StoneSentinelModel.EYES_LAYER)),
			RenderTypes::eyes,
			false));
	}

	@Override
	public Identifier getTextureLocation(StoneSentinelRenderState state) {
		return TEXTURE;
	}

	@Override
	public StoneSentinelRenderState createRenderState() {
		return new StoneSentinelRenderState();
	}

	@Override
	public void extractRenderState(StoneSentinel entity, StoneSentinelRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		SentinelState sentinelState = entity.sentinelState();
		state.sentinelState = sentinelState;
		state.stateAge = entity.stateAge(partialTicks);
		state.eyesGlowing = sentinelState.eyesGlowing();
		state.attackTime = entity.getAttackAnim(partialTicks);
	}
}
