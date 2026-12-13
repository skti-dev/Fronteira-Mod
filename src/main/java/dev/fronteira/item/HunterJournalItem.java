package dev.fronteira.item;

import dev.fronteira.journal.JournalClientBridge;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Diário do Caçador. O conteúdo não fica no item: fica no jogador (PlayerData).
 * Por isso qualquer cópia do diário mostra o mesmo progresso.
 */
public class HunterJournalItem extends Item {
	public HunterJournalItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			JournalClientBridge.openJournal();
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		TooltipText.addWrapped("item.fronteira.hunter_journal.tooltip", ChatFormatting.GRAY, builder);
	}
}
