package dev.fronteira.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.fronteira.Fronteira;
import dev.fronteira.entity.astrolabe.Astrolabe;
import dev.fronteira.entity.astrolabe.AstrolabeAttack;
import dev.fronteira.entity.astrolabe.AstrolabePhase;
import dev.fronteira.entity.astrolabe.AstrolabeTuning;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Desenha o Astrolábio: anéis girando, núcleo e anéis acesos (camada emissiva) quando acordado, e o feixe.
 * O feixe sai dos dados sincronizados (direção e altura); nenhum pacote de partícula. Aviso: linha fina translúcida;
 * disparo: faixa larga e brilhante. Emissivo: continua visível na Escuridão da fase 3.
 */
public class AstrolabeRenderer extends MobRenderer<Astrolabe, AstrolabeRenderState, AstrolabeModel> {
	private static final Identifier TEXTURE = Fronteira.id("textures/entity/astrolabe/astrolabe.png");
	private static final Identifier GLOW_TEXTURE = Fronteira.id("textures/entity/astrolabe/astrolabe_glow.png");
	private static final Identifier BEAM_TEXTURE = Fronteira.id("textures/entity/astrolabe/astrolabe_beam.png");
	private static final RenderType BEAM_RENDER_TYPE = RenderTypes.entityTranslucentEmissive(BEAM_TEXTURE);
	private static final int FULL_BRIGHT = 15728880;
	private static final float BEAM_LENGTH = (float) AstrolabeTuning.BEAM_LENGTH;

	public AstrolabeRenderer(EntityRendererProvider.Context context) {
		super(context, new AstrolabeModel(context.bakeLayer(AstrolabeModel.LAYER)), 1.0F);
		// Lambdas sem captura: criadas uma vez só. Alfa 0 = a camada nem é desenhada (dormindo).
		this.addLayer(new LivingEntityEmissiveLayer<>(
			this,
			state -> GLOW_TEXTURE,
			(state, ageInTicks) -> state.glow,
			new AstrolabeModel(context.bakeLayer(AstrolabeModel.GLOW_LAYER)),
			RenderTypes::eyes,
			false));
	}

	@Override
	public Identifier getTextureLocation(AstrolabeRenderState state) {
		return TEXTURE;
	}

	@Override
	public AstrolabeRenderState createRenderState() {
		return new AstrolabeRenderState();
	}

	@Override
	public void extractRenderState(Astrolabe entity, AstrolabeRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		AstrolabePhase phase = entity.phase();
		AstrolabeAttack attack = entity.attack();
		state.phase = phase;
		state.attack = attack;
		state.attackAge = entity.attackAge(partialTicks);
		state.ringSpin = entity.ringSpin(partialTicks);
		state.glow = glow(phase, attack, state.attackAge, state.ageInTicks);
		state.beamYaw = entity.beamYaw();
		state.beamYOffset = (float) (entity.beamY() - Mth.lerp(partialTicks, entity.yOld, entity.getY()));
		state.beamCross = phase == AstrolabePhase.DIRECT || phase == AstrolabePhase.ECLIPSE; // em X desde a fase 2
	}

	private static float glow(AstrolabePhase phase, AstrolabeAttack attack, float attackAge, float ageInTicks) {
		if (phase == AstrolabePhase.SLEEPING) {
			return 0.0F;
		}
		if (attack == AstrolabeAttack.SLAM_WINDUP || attack == AstrolabeAttack.ORBS_WINDUP) {
			return 0.55F + 0.45F * Mth.sin(attackAge * 0.9F); // pisca: aviso
		}
		return 0.85F + 0.15F * Mth.sin(ageInTicks * 0.2F);
	}

	/** Com feixe ativo, também desenha se só o feixe estiver na tela (padrão do GuardianRenderer). */
	@Override
	public boolean shouldRender(Astrolabe entity, Frustum culler, double camX, double camY, double camZ) {
		if (super.shouldRender(entity, culler, camX, camY, camZ)) {
			return true;
		}
		if (!entity.attack().isBeam()) {
			return false;
		}
		double y = entity.beamY();
		return culler.isVisible(new AABB(entity.getX() - BEAM_LENGTH, y - 1.0, entity.getZ() - BEAM_LENGTH,
			entity.getX() + BEAM_LENGTH, y + 1.0, entity.getZ() + BEAM_LENGTH));
	}

	@Override
	public void submit(AstrolabeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		if (!state.attack.isBeam()) {
			return;
		}
		boolean firing = state.attack == AstrolabeAttack.BEAM_FIRE;
		float halfWidth = firing ? 0.45F : 0.06F;
		int alpha = firing ? 230 : 120;
		int red = firing ? 210 : 80;
		int green = firing ? 250 : 220;
		poseStack.pushPose();
		poseStack.translate(0.0F, state.beamYOffset, 0.0F);
		// Gira o eixo X para a direção do feixe: (cos, sin) no plano XZ.
		poseStack.mulPose(Axis.YP.rotation(-state.beamYaw));
		submitBeam(poseStack, collector, halfWidth, red, green, alpha);
		if (state.beamCross) {
			poseStack.mulPose(Axis.YP.rotation((float) (Math.PI / 2)));
			submitBeam(poseStack, collector, halfWidth, red, green, alpha);
		}
		poseStack.popPose();
	}

	/** Duas faixas em cruz (horizontal e vertical) ao longo do eixo X, dos dois lados (sem culling de face). */
	private static void submitBeam(PoseStack poseStack, SubmitNodeCollector collector, float w, int red, int green, int alpha) {
		float l = BEAM_LENGTH;
		collector.submitCustomGeometry(poseStack, BEAM_RENDER_TYPE, (pose, buffer) -> {
			// horizontal
			quad(buffer, pose, -l, 0.0F, -w, l, 0.0F, -w, l, 0.0F, w, -l, 0.0F, w, red, green, alpha);
			quad(buffer, pose, -l, 0.0F, w, l, 0.0F, w, l, 0.0F, -w, -l, 0.0F, -w, red, green, alpha);
			// vertical
			quad(buffer, pose, -l, -w, 0.0F, l, -w, 0.0F, l, w, 0.0F, -l, w, 0.0F, red, green, alpha);
			quad(buffer, pose, -l, w, 0.0F, l, w, 0.0F, l, -w, 0.0F, -l, -w, 0.0F, red, green, alpha);
		});
	}

	private static void quad(VertexConsumer buffer, PoseStack.Pose pose,
			float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4,
			int red, int green, int alpha) {
		vertex(buffer, pose, x1, y1, z1, red, green, alpha, 0.0F, 0.0F);
		vertex(buffer, pose, x2, y2, z2, red, green, alpha, 1.0F, 0.0F);
		vertex(buffer, pose, x3, y3, z3, red, green, alpha, 1.0F, 1.0F);
		vertex(buffer, pose, x4, y4, z4, red, green, alpha, 0.0F, 1.0F);
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, int red, int green, int alpha,
			float u, float v) {
		buffer.addVertex(pose, x, y, z)
			.setColor(red, green, 255, alpha)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(FULL_BRIGHT)
			.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
