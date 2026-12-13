package dev.fronteira.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Item simples com uma linha de tooltip (invariante: jogador nunca perdido).
 * O texto vem do lang pela chave "<chave do nome>.tooltip", ex.: item.fronteira.core_fragment.tooltip.
 */
public class LoreItem extends Item {
	public LoreItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		TooltipText.addWrapped(getDescriptionId() + ".tooltip", ChatFormatting.GRAY, builder);
	}
}
