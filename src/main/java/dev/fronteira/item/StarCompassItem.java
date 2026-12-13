package dev.fronteira.item;

import dev.fronteira.world.CompassTuning;
import dev.fronteira.world.StarCompassService;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Bússola Estelar (spec 0010): aponta para o próximo Vestígio.
 * O alvo mora no componente vanilla LODESTONE_TRACKER do próprio item (o mesmo da bússola de magnetita), que já é
 * salvo e sincronizado; o modelo do item lê esse componente no cliente e gira a agulha. Não estende CompassItem de
 * propósito: é ele quem apagaria o alvo (procura uma magnetita no ponto) e trocaria o nome do item.
 */
public class StarCompassItem extends LoreItem {
	public StarCompassItem(Properties properties) {
		super(properties);
	}

	/** Só roda no servidor (recebe ServerLevel). Caminho barato: na maioria dos ticks só confere a presença do componente. */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (!(owner instanceof ServerPlayer player)) {
			return;
		}
		if (!stack.has(DataComponents.LODESTONE_TRACKER)) {
			// Nunca calibrada (acabou de ser craftada, veio por /give ou de um baú): calibra uma vez, no mundo normal.
			if (level.dimension() == Level.OVERWORLD) {
				StarCompassService.calibrate(player, stack, level);
			}
			return;
		}
		if (level.getGameTime() % CompassTuning.OBJECTIVE_CHECK_TICKS == 0) {
			StarCompassService.advanceObjective(player, stack);
		}
	}

	/** Clique direito: recalibra a partir de onde o jogador está. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (level.dimension() != Level.OVERWORLD) {
			StarCompassService.sendUnreachable(serverPlayer);
			return InteractionResult.SUCCESS;
		}
		StarCompassService.calibrate(serverPlayer, stack, (ServerLevel) level);
		player.getCooldowns().addCooldown(stack, CompassTuning.RECALIBRATE_COOLDOWN_TICKS);
		return InteractionResult.SUCCESS;
	}
}
