package dev.fronteira.client.entity;

import dev.fronteira.Fronteira;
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
 * Modelo do Vigia de Pedra (textura 64×64). Coordenadas em pixels; y cresce para baixo e os pés ficam em y = 24.
 * Os texOffs abaixo são os mesmos do script tools/textures/stone_sentinel_0006.py: mudou um, mude o outro.
 *
 * Hierarquia: o tronco gira na cintura e leva cabeça e braços junto (inclina para trás no aviso, para frente na investida).
 */
public class StoneSentinelModel extends EntityModel<StoneSentinelRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Fronteira.id("stone_sentinel"), "main");
	public static final ModelLayerLocation EYES_LAYER = new ModelLayerLocation(Fronteira.id("stone_sentinel"), "eyes");

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public StoneSentinelModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.rightArm = this.body.getChild("right_arm");
		this.leftArm = this.body.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
	}

	/**
	 * @param eyesOnly true = mesma hierarquia, mas só a cabeça tem cubos (camada emissiva dos olhos, padrão do Creaking).
	 */
	private static MeshDefinition createMesh(boolean eyesOnly) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body",
			eyesOnly ? CubeListBuilder.create() : CubeListBuilder.create().texOffs(0, 16).addBox(-6.0F, -14.0F, -3.0F, 12.0F, 14.0F, 6.0F),
			PartPose.offset(0.0F, 12.0F, 0.0F));
		body.addOrReplaceChild("head",
			CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
			PartPose.offset(0.0F, -14.0F, 0.0F));
		body.addOrReplaceChild("right_arm",
			eyesOnly ? CubeListBuilder.create() : CubeListBuilder.create().texOffs(32, 36).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 16.0F, 4.0F),
			PartPose.offset(-8.0F, -12.0F, 0.0F));
		body.addOrReplaceChild("left_arm",
			eyesOnly ? CubeListBuilder.create() : CubeListBuilder.create().texOffs(48, 36).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 16.0F, 4.0F),
			PartPose.offset(8.0F, -12.0F, 0.0F));
		root.addOrReplaceChild("right_leg",
			eyesOnly ? CubeListBuilder.create() : CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
			PartPose.offset(-3.0F, 12.0F, 0.0F));
		root.addOrReplaceChild("left_leg",
			eyesOnly ? CubeListBuilder.create() : CubeListBuilder.create().texOffs(16, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
			PartPose.offset(3.0F, 12.0F, 0.0F));
		return mesh;
	}

	public static LayerDefinition createBodyLayer() {
		return LayerDefinition.create(createMesh(false), 64, 64);
	}

	public static LayerDefinition createEyesLayer() {
		return LayerDefinition.create(createMesh(true), 64, 64);
	}

	/** Roda por frame: só escreve floats nos ModelPart (sem alocação). */
	@Override
	public void setupAnim(StoneSentinelRenderState state) {
		super.setupAnim(state); // volta todas as partes à pose inicial

		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

		// Andar: pernas e braços alternados, passos curtos e pesados.
		float swing = Mth.triangleWave(state.walkAnimationPos, 13.0F) * state.walkAnimationSpeed;
		this.rightLeg.xRot = -1.2F * swing;
		this.leftLeg.xRot = 1.2F * swing;
		this.rightArm.xRot = 0.9F * swing;
		this.leftArm.xRot = -0.9F * swing;

		// Soco comum: os dois braços sobem e descem (xRot negativo = para frente).
		if (state.attackTime > 0.0F) {
			float punch = Mth.sin(state.attackTime * Mth.PI) * 1.8F;
			this.rightArm.xRot -= punch;
			this.leftArm.xRot -= punch;
		}

		// Pose do estado, entrando em ~4 ticks. xRot do tronco: negativo = inclina para trás, positivo = para frente.
		float blend = Math.min(state.stateAge / 4.0F, 1.0F);
		switch (state.sentinelState) {
			case WINDUP -> {
				this.body.xRot = -0.3F * blend;
				this.rightArm.xRot += 0.7F * blend; // braços para trás, "carregando"
				this.leftArm.xRot += 0.7F * blend;
			}
			case CHARGE -> {
				this.body.xRot = 0.45F * blend;
				this.rightArm.xRot -= 1.3F * blend; // braços à frente, como um aríete
				this.leftArm.xRot -= 1.3F * blend;
			}
			case RECOVER -> this.body.xRot = 0.15F * blend;
			case DAZED, STUNNED -> {
				this.body.xRot = 0.15F * blend;
				this.head.xRot += 0.5F * blend; // cabeça baixa, balançando
				this.head.zRot = Mth.sin(state.ageInTicks * 0.35F) * 0.25F * blend;
				this.rightArm.xRot = 0.1F;
				this.leftArm.xRot = 0.1F;
			}
			case IDLE -> {
			}
		}
	}
}
