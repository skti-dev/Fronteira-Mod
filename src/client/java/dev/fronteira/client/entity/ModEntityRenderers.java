package dev.fronteira.client.entity;

import dev.fronteira.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/**
 * Liga cada entidade do mod ao seu renderer e registra as camadas de modelo (só cliente).
 * Renderer pelo registro do próprio vanilla: o EntityRendererRegistry da Fabric está obsoleto nesta versão.
 */
public final class ModEntityRenderers {
	private ModEntityRenderers() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(StoneSentinelModel.LAYER, StoneSentinelModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(StoneSentinelModel.EYES_LAYER, StoneSentinelModel::createEyesLayer);
		EntityRenderers.register(ModEntities.STONE_SENTINEL, StoneSentinelRenderer::new);
		// Astrolábio (0008): as duas camadas usam a mesma geometria; a textura de brilho decide o que acende.
		ModelLayerRegistry.registerModelLayer(AstrolabeModel.LAYER, AstrolabeModel::createLayer);
		ModelLayerRegistry.registerModelLayer(AstrolabeModel.GLOW_LAYER, AstrolabeModel::createLayer);
		EntityRenderers.register(ModEntities.ASTROLABE, AstrolabeRenderer::new);
		// Maré de Areia (0013): mesma ideia do Astrolábio (uma geometria, duas texturas).
		ModelLayerRegistry.registerModelLayer(SandTideModel.LAYER, SandTideModel::createLayer);
		ModelLayerRegistry.registerModelLayer(SandTideModel.GLOW_LAYER, SandTideModel::createLayer);
		EntityRenderers.register(ModEntities.SAND_TIDE, SandTideRenderer::new);
		// Esfera Astral: o item interno desenhado de frente para a câmera, sempre aceso.
		EntityRenderers.register(ModEntities.ASTRAL_ORB, context -> new ThrownItemRenderer<>(context, 1.25F, true));
	}
}
