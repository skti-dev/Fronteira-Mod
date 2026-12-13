package dev.fronteira.item;

import dev.fronteira.hint.HintService;
import dev.fronteira.journal.JournalService;
import dev.fronteira.world.CanyonService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Botas do Deslize (spec 0014). Os efeitos são só AttributeModifier (no ModItems); aqui fica o que precisa de código:
 * calçadas pela primeira vez, ensinam a esquiva no ar e avançam o Diário.
 * Performance: o vanilla chama isto por tick (armadura vestida recebe o slot FEET); sai na hora fora dos pés e só
 * trabalha 1× por segundo.
 */
public class SlideBootsItem extends LoreItem {
	private static final int CHECK_INTERVAL_TICKS = 20;

	public SlideBootsItem(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (slot != EquipmentSlot.FEET || level.getGameTime() % CHECK_INTERVAL_TICKS != 0
				|| !(owner instanceof ServerPlayer player) || player.isSpectator()) {
			return;
		}
		HintService.onSlideBoots(player);
		// Só avança: nunca pula a vitória sobre a Maré nem volta etapa.
		if (CanyonService.TIDE_DEFEATED_OBJECTIVE.equals(JournalService.data(player).objective())) {
			JournalService.setObjective(player, CanyonService.SLIDE_BOOTS_OBJECTIVE);
		}
	}
}
