package dev.fronteira.block;

import com.mojang.serialization.MapCodec;
import dev.fronteira.block.entity.LunarSealBlockEntity;
import dev.fronteira.journal.JournalService;
import dev.fronteira.registry.ModItems;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.world.LunarSecret;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Mural Verdadeiro (spec 0009), na parede do Cofre Lunar. Com o selo aberto, copia a página verdadeira para o Diário e
 * entrega o Pingente Lunar (uma vez por jogador). Com o selo ainda fechado (alguém entrou por comando ou no criativo),
 * fica apagado e não dá nada.
 */
public class TrueMuralBlock extends HorizontalDirectionalBlock {
	public static final MapCodec<TrueMuralBlock> CODEC = simpleCodec(TrueMuralBlock::new);

	public TrueMuralBlock(Properties properties) {
		super(properties);
		registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH));
	}

	@Override
	protected MapCodec<? extends TrueMuralBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		if (LunarSealBlockEntity.findNear(serverLevel, pos) != null) {
			LunarSecret.actionBar(serverPlayer, "message.fronteira.mural.dark");
			return InteractionResult.SUCCESS;
		}
		if (LunarSecret.solved(JournalService.data(serverPlayer))) {
			LunarSecret.actionBar(serverPlayer, "message.fronteira.mural.already");
			return InteractionResult.SUCCESS;
		}
		JournalService.unlockEntry(serverPlayer, LunarSecret.TRUE_PAGE_ENTRY);
		ItemStack pendant = new ItemStack(ModItems.LUNAR_PENDANT);
		if (!serverPlayer.getInventory().add(pendant)) {
			serverPlayer.drop(pendant, false, false); // inventário cheio: cai aos pés
		}
		serverPlayer.sendSystemMessage(Component.translatable("message.fronteira.mural.copied").withStyle(ChatFormatting.LIGHT_PURPLE), false);
		level.playSound(null, pos, ModSounds.TRUE_MURAL_READ, SoundSource.BLOCKS, 1.5F, 1.0F);
		return InteractionResult.SUCCESS;
	}
}
