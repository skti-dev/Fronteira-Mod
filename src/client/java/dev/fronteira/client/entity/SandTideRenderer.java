package dev.fronteira.client.entity;

import dev.fronteira.Fronteira;
import dev.fronteira.entity.sandtide.SandTide;
import dev.fronteira.entity.sandtide.SandTideAttack;
import dev.fronteira.entity.sandtide.SandTidePhase;
import dev.fronteira.entity.sandtide.SandTideTuning;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Desenha a Maré de Areia: anéis girando, máscara que cai quando exposta, corpo que afunda no mergulho e ao
 * emergir/sumir, olhos e veios acesos (camada emissiva) que piscam nos avisos. Tudo a partir de fase e ataque
 * sincronizados; os avisos no chão são partículas do servidor.
 */
public class SandTideRenderer extends MobRenderer<SandTide, SandTideRenderState, SandTideModel> {
	private static final Identifier TEXTURE = Fronteira.id("textures/entity/sand_tide/sand_tide.png");
	private static final Identifier GLOW_TEXTURE = Fronteira.id("textures/entity/sand_tide/sand_tide_glow.png");

	public SandTideRenderer(EntityRendererProvider.Context context) {
		super(context, new SandTideModel(context.bakeLayer(SandTideModel.LAYER)), 1.3F);
		// Lambdas sem captura: criadas uma vez só.
		this.addLayer(new LivingEntityEmissiveLayer<>(
			this,
			state -> GLOW_TEXTURE,
			(state, ageInTicks) -> state.glow,
			new SandTideModel(context.bakeLayer(SandTideModel.GLOW_LAYER)),
			RenderTypes::eyes,
			false));
	}

	@Override
	public Identifier getTextureLocation(SandTideRenderState state) {
		return TEXTURE;
	}

	@Override
	public SandTideRenderState createRenderState() {
		return new SandTideRenderState();
	}

	@Override
	public void extractRenderState(SandTide entity, SandTideRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		SandTidePhase phase = entity.phase();
		SandTideAttack attack = entity.attack();
		float age = entity.attackAge(partialTicks);
		state.phase = phase;
		state.attack = attack;
		state.attackAge = age;
		state.ringSpin = entity.ringSpin(partialTicks);
		state.sink = sink(phase, attack, age);
		state.maskDrop = attack.isVulnerable() ? Mth.clamp(age / 6.0F, 0.0F, 1.0F) : 0.0F;
		state.glow = glow(attack, age, state.ageInTicks);
	}

	private static float sink(SandTidePhase phase, SandTideAttack attack, float age) {
		if (phase == SandTidePhase.EMERGING) {
			return 1.0F - Mth.clamp(age / SandTideTuning.EMERGE_TICKS, 0.0F, 1.0F);
		}
		if (phase == SandTidePhase.SINKING) {
			return Mth.clamp(age / SandTideTuning.SINK_TICKS, 0.0F, 1.0F);
		}
		return switch (attack) {
			case DIVE -> Mth.clamp(age / SandTideTuning.DIVE_TICKS, 0.0F, 1.0F);
			case RETURN -> Mth.clamp(age / SandTideTuning.RETURN_TICKS, 0.0F, 1.0F);
			case BURROW_WINDUP -> 1.0F;
			case BURST -> 1.0F - Mth.clamp(age / 3.0F, 0.0F, 1.0F);
			default -> 0.0F;
		};
	}

	private static float glow(SandTideAttack attack, float age, float ageInTicks) {
		return switch (attack) {
			case FAN_WINDUP, WAVE_WINDUP, BURROW_WINDUP -> 0.55F + 0.45F * Mth.sin(age * 0.9F); // pisca: aviso
			case EXPOSED, TIRED -> 0.25F + 0.1F * Mth.sin(ageInTicks * 0.5F); // olhos fracos: aberta
			default -> 0.85F + 0.15F * Mth.sin(ageInTicks * 0.2F);
		};
	}
}
