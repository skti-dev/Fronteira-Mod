package dev.fronteira.block;

import com.mojang.serialization.MapCodec;
import dev.fronteira.block.entity.LunarSealBlockEntity;
import dev.fronteira.registry.ModBlockEntities;
import dev.fronteira.world.LunarSecret;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Selo Lunar (spec 0009): o núcleo da porta do Cofre. A frente (FACING) aponta para a arena; a porta é o plano 3×3 de
 * Pedra Selada em volta dele. A lógica fica na entidade de bloco, com ticker só no servidor.
 */
public class LunarSealBlock extends BaseEntityBlock {
	public static final MapCodec<LunarSealBlock> CODEC = simpleCodec(LunarSealBlock::new);
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

	public LunarSealBlock(Properties properties) {
		super(properties);
		registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH));
	}

	@Override
	protected MapCodec<? extends LunarSealBlock> codec() {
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

	// O BaseEntityBlock não gira o FACING: sem isto, a estrutura girada deixaria a porta no plano errado.
	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LunarSealBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.LUNAR_SEAL, LunarSealBlockEntity::serverTick);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
				&& level.getBlockEntity(pos) instanceof LunarSealBlockEntity seal) {
			LunarSealBlockEntity.discover(serverPlayer);
			if (!seal.isComplete()) {
				LunarSecret.actionBar(serverPlayer, "message.fronteira.seal.inspect");
			} else if (!seal.tryOpen(serverLevel)) {
				LunarSecret.actionBar(serverPlayer, "message.fronteira.seal.missing_light");
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Só no cliente: partículas na frente do selo em noite de lua cheia. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!LunarSecret.isFullMoonNight(level)) {
			return;
		}
		Direction facing = state.getValue(FACING);
		double x = pos.getX() + 0.5 + facing.getStepX() * 0.55;
		double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.55;
		for (int i = 0; i < 3; i++) {
			level.addParticle(ParticleTypes.END_ROD,
				x + (random.nextDouble() - 0.5) * 1.6 * Math.abs(facing.getStepZ()), pos.getY() + 0.2 + random.nextDouble() * 0.6,
				z + (random.nextDouble() - 0.5) * 1.6 * Math.abs(facing.getStepX()),
				facing.getStepX() * 0.01, 0.01, facing.getStepZ() * 0.01);
		}
	}
}
