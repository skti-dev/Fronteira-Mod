package dev.fronteira.block;

import com.mojang.serialization.MapCodec;
import dev.fronteira.block.entity.SandHeartBlockEntity;
import dev.fronteira.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jspecify.annotations.Nullable;

/**
 * Coração de Areia (spec 0012): o centro da câmara do Cânion das Dunas. Avisa o Diário quando o jogador chega perto;
 * desde a 0013 chama a Maré de Areia. SPENT: ela já foi vencida aqui (apagado, sem partículas, não chama mais). O estado
 * vive no blockstate, que o mundo já salva.
 */
public class SandHeartBlock extends BaseEntityBlock {
	public static final MapCodec<SandHeartBlock> CODEC = simpleCodec(SandHeartBlock::new);
	public static final BooleanProperty SPENT = BooleanProperty.create("spent");

	/** Só cliente: areia caindo em volta ("o poço se move sozinho"). Constante para não alocar por partícula. */
	private static final BlockParticleOption SAND_DUST = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());

	public SandHeartBlock(Properties properties) {
		super(properties);
		registerDefaultState(this.stateDefinition.any().setValue(SPENT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SPENT);
	}

	@Override
	protected MapCodec<? extends SandHeartBlock> codec() {
		return CODEC;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new SandHeartBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SAND_HEART, SandHeartBlockEntity::serverTick);
	}

	/** Só no cliente: ~1 partícula a cada 2 chamadas (o vanilla só chama isto para blocos perto do jogador). */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(SPENT) && random.nextBoolean()) {
			level.addParticle(SAND_DUST,
				pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 6.0, pos.getY() + 2.5 + random.nextDouble(),
				pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 6.0, 0.0, 0.0, 0.0);
		}
	}
}
