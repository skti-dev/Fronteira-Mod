package dev.fronteira.block;

import com.mojang.serialization.MapCodec;
import dev.fronteira.block.entity.SandVentBlockEntity;
import dev.fronteira.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/**
 * Respiradouro de Areia (spec 0012): armadilha dos Construtores. A frente (FACING) é a boca, de onde sai o sopro.
 * DELAY (0..3) atrasa o ciclo em degraus, para Respiradouros seguidos dispararem em onda. A lógica fica na entidade de
 * bloco, com ticker só no servidor.
 */
public class SandVentBlock extends BaseEntityBlock {
	public static final MapCodec<SandVentBlock> CODEC = simpleCodec(SandVentBlock::new);
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final IntegerProperty DELAY = IntegerProperty.create("delay", 0, 3);

	public SandVentBlock(Properties properties) {
		super(properties);
		registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(DELAY, 0));
	}

	@Override
	protected MapCodec<? extends SandVentBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, DELAY);
	}

	/** Colocado à mão, a boca aponta para quem colocou. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	// O BaseEntityBlock não gira o FACING: sem isto, a estrutura girada sopraria para dentro da parede.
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
		return new SandVentBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SAND_VENT, SandVentBlockEntity::serverTick);
	}
}
