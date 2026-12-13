package dev.fronteira.client.entity;

import dev.fronteira.Fronteira;
import dev.fronteira.entity.astrolabe.AstrolabeAttack;
import dev.fronteira.entity.astrolabe.AstrolabePhase;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Modelo do Astrolábio (textura 128×64): núcleo cúbico + 3 anéis quadrados (4 barras cada) girando em eixos diferentes.
 * Centro a 16 px acima dos pés (y = 8). Os texOffs abaixo são os mesmos do script tools/textures/astrolabe_0008.py:
 * mudou um, mude o outro.
 */
public class AstrolabeModel extends EntityModel<AstrolabeRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Fronteira.id("astrolabe"), "main");
	public static final ModelLayerLocation GLOW_LAYER = new ModelLayerLocation(Fronteira.id("astrolabe"), "glow");

	private static final float CENTER_Y = 8.0F;

	private final ModelPart core;
	private final ModelPart ringA;
	private final ModelPart ringB;
	private final ModelPart ringC;

	public AstrolabeModel(ModelPart root) {
		super(root);
		this.core = root.getChild("core");
		this.ringA = root.getChild("ring_a");
		this.ringB = root.getChild("ring_b");
		this.ringC = root.getChild("ring_c");
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("core",
			CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F),
			PartPose.offset(0.0F, CENTER_Y, 0.0F));
		ring(root, "ring_a", 10, 36, 40, 110, 0, 110, 20);
		ring(root, "ring_b", 13, 28, 32, 90, 0, 100, 0);
		ring(root, "ring_c", 16, 20, 24, 70, 0, 80, 0);
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** Anel quadrado de "raio" r (px) no plano XY: barras de cima/baixo e laterais, 2 px de espessura. */
	private static void ring(PartDefinition root, String name, int r, int topV, int bottomV, int leftU, int leftV, int rightU, int rightV) {
		float side = 2.0F * r;
		float inner = side - 4.0F;
		root.addOrReplaceChild(name, CubeListBuilder.create()
				.texOffs(0, topV).addBox(-r, -r, -1.0F, side, 2.0F, 2.0F)
				.texOffs(0, bottomV).addBox(-r, r - 2.0F, -1.0F, side, 2.0F, 2.0F)
				.texOffs(leftU, leftV).addBox(-r, -r + 2.0F, -1.0F, 2.0F, inner, 2.0F)
				.texOffs(rightU, rightV).addBox(r - 2.0F, -r + 2.0F, -1.0F, 2.0F, inner, 2.0F),
			PartPose.offset(0.0F, CENTER_Y, 0.0F));
	}

	/** Roda por frame: só escreve floats nos ModelPart (sem alocação). */
	@Override
	public void setupAnim(AstrolabeRenderState state) {
		super.setupAnim(state); // volta todas as partes à pose inicial
		float spin = state.ringSpin;
		this.ringA.yRot = spin;
		this.ringA.xRot = 0.3F;
		this.ringB.yRot = 1.2F;
		this.ringB.xRot = spin * 1.3F;
		this.ringC.yRot = -0.6F + spin * 0.2F;
		this.ringC.zRot = spin * 0.7F;

		// Anéis se fecham no aviso do golpe e se abrem com o núcleo exposto.
		float ringScale = 1.0F;
		if (state.attack == AstrolabeAttack.SLAM_WINDUP) {
			ringScale = 1.0F - 0.25F * Mth.clamp(state.attackAge / 15.0F, 0.0F, 1.0F);
		} else if (state.attack == AstrolabeAttack.EXPOSED) {
			ringScale = 1.0F + 0.35F * Mth.clamp(state.attackAge / 6.0F, 0.0F, 1.0F);
		}
		scale(this.ringA, ringScale);
		scale(this.ringB, ringScale);
		scale(this.ringC, ringScale);

		float pulse = state.phase == AstrolabePhase.SLEEPING ? 1.0F : 1.0F + 0.06F * Mth.sin(state.ageInTicks * 0.25F);
		scale(this.core, pulse);
	}

	private static void scale(ModelPart part, float value) {
		part.xScale = value;
		part.yScale = value;
		part.zScale = value;
	}
}
