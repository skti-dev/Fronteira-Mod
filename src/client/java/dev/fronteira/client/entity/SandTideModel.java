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
 * Modelo da Maré de Areia (textura 128×128): coluna de 4 anéis de arenito (do maior, embaixo, ao menor) e uma máscara
 * de bronze com queixo no topo. Pés em y = 24 (cada 16 px = 1 bloco). Os texOffs são os mesmos do script
 * tools/textures/sand_tide_0013.py: mudou um, mude o outro.
 */
public class SandTideModel extends EntityModel<SandTideRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Fronteira.id("sand_tide"), "main");
	public static final ModelLayerLocation GLOW_LAYER = new ModelLayerLocation(Fronteira.id("sand_tide"), "glow");

	/** Altura (y do modelo) do centro de cada anel e da máscara. */
	private static final float[] RING_Y = {16.0F, 4.0F, -8.0F, -20.0F};
	private static final float MASK_Y = -30.0F;
	/** Quanto a máscara desce ao ficar exposta (px) e quanto o corpo afunda (px). */
	private static final float MASK_DROP = 34.0F;
	private static final float SINK_DEPTH = 66.0F;

	private final ModelPart[] rings = new ModelPart[4];
	private final ModelPart mask;

	public SandTideModel(ModelPart root) {
		super(root);
		for (int i = 0; i < 4; i++) {
			this.rings[i] = root.getChild("ring_" + i);
		}
		this.mask = root.getChild("mask");
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		ring(root, 0, 28, 0, 0);
		ring(root, 1, 24, 0, 34);
		ring(root, 2, 20, 0, 64);
		ring(root, 3, 16, 0, 90);
		root.addOrReplaceChild("mask", CubeListBuilder.create()
				.texOffs(80, 64).addBox(-8.0F, -8.0F, -2.0F, 16.0F, 16.0F, 4.0F)
				.texOffs(80, 90).addBox(-6.0F, 8.0F, -3.0F, 12.0F, 4.0F, 4.0F),
			PartPose.offset(0.0F, MASK_Y, -6.0F));
		return LayerDefinition.create(mesh, 128, 128);
	}

	/** Anel: caixa achatada w × 6 × w. */
	private static void ring(PartDefinition root, int i, int w, int u, int v) {
		float h = w / 2.0F;
		root.addOrReplaceChild("ring_" + i, CubeListBuilder.create().texOffs(u, v).addBox(-h, -3.0F, -h, w, 6.0F, w),
			PartPose.offset(0.0F, RING_Y[i], 0.0F));
	}

	/** Roda por frame: só escreve floats nos ModelPart (sem alocação). */
	@Override
	public void setupAnim(SandTideRenderState state) {
		super.setupAnim(state); // volta todas as partes à pose inicial
		float sink = state.sink * SINK_DEPTH;
		float bob = 1.2F * Mth.sin(state.ageInTicks * 0.12F);
		for (int i = 0; i < 4; i++) {
			ModelPart ring = this.rings[i];
			float dir = (i & 1) == 0 ? 1.0F : -1.0F;
			ring.yRot = state.ringSpin * dir * (1.0F + 0.3F * i);
			ring.y = RING_Y[i] + sink + bob * (i / 3.0F);
		}
		this.mask.y = MASK_Y + sink + bob + state.maskDrop * MASK_DROP;
		this.mask.xRot = 0.6F * state.maskDrop;
	}
}
