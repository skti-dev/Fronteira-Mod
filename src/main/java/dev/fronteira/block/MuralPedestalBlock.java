package dev.fronteira.block;

import com.mojang.serialization.MapCodec;
import dev.fronteira.block.entity.LunarSealBlockEntity;
import dev.fronteira.registry.ModSounds;
import dev.fronteira.registry.ModTags;
import dev.fronteira.world.LunarSecret;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Pedestal do Mural (spec 0009): um em cada nicho da arena, com o entalhe de um sol. O fragmento certo encaixa (e não
 * sai mais); o selo do Observatório é avisado. Sem entidade de bloco: o estado inteiro mora no blockstate.
 * Tudo que é jogo roda no servidor; o cliente só balança o braço e desenha as partículas da lua cheia.
 */
public class MuralPedestalBlock extends Block {
	public static final MapCodec<MuralPedestalBlock> CODEC = simpleCodec(MuralPedestalBlock::new);
	public static final EnumProperty<PedestalSun> SUN = EnumProperty.create("sun", PedestalSun.class);
	public static final BooleanProperty FILLED = BooleanProperty.create("filled");

	public MuralPedestalBlock(Properties properties) {
		super(properties);
		registerDefaultState(this.stateDefinition.any().setValue(SUN, PedestalSun.DAWN).setValue(FILLED, false));
	}

	@Override
	protected MapCodec<? extends MuralPedestalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SUN, FILLED);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hitResult) {
		if (!stack.is(ModTags.MURAL_FRAGMENTS)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND; // outro item: vira o clique de mão vazia (descrição)
		}
		if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		LunarSealBlockEntity.discover(serverPlayer);
		PedestalSun sun = state.getValue(SUN);
		if (state.getValue(FILLED)) {
			LunarSecret.actionBar(serverPlayer, "message.fronteira.pedestal.in_place");
			notifySeal(serverLevel, pos, sun, serverPlayer);
			return InteractionResult.SUCCESS;
		}
		if (!stack.is(sun.fragment())) {
			LunarSecret.actionBar(serverPlayer, "message.fronteira.pedestal.wrong", Component.translatable(sun.carvingKey()));
			return InteractionResult.SUCCESS;
		}
		stack.consume(1, player); // no criativo não consome
		level.setBlock(pos, state.setValue(FILLED, true), Block.UPDATE_ALL);
		level.playSound(null, pos, ModSounds.MURAL_PEDESTAL_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
		serverLevel.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.25, 0.1, 0.25, 0.02);
		LunarSecret.actionBar(serverPlayer, "message.fronteira.pedestal.placed");
		notifySeal(serverLevel, pos, sun, serverPlayer);
		return InteractionResult.SUCCESS;
	}

	/**
	 * Avisa o selo deste Observatório. Idempotente: clicar de novo num pedestal cheio reavisa (conserta um selo que não
	 * recebeu o aviso, ex.: pedestal fora do raio numa versão antiga).
	 */
	private static void notifySeal(ServerLevel level, BlockPos pos, PedestalSun sun, ServerPlayer player) {
		LunarSealBlockEntity seal = LunarSealBlockEntity.findNear(level, pos);
		if (seal != null) {
			seal.onPedestalFilled(sun, player);
		}
	}

	/** Mão vazia ou outro item: descreve o entalhe. Sempre SUCCESS (com PASS o servidor colocaria o bloco da mão). */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
			LunarSealBlockEntity.discover(serverPlayer);
			if (state.getValue(FILLED)) {
				LunarSecret.actionBar(serverPlayer, "message.fronteira.pedestal.in_place");
				notifySeal(serverLevel, pos, state.getValue(SUN), serverPlayer);
			} else {
				LunarSecret.actionBar(serverPlayer, "message.fronteira.pedestal.inspect", Component.translatable(state.getValue(SUN).carvingKey()));
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Só no cliente, para blocos sorteados perto do jogador: a pista visual da lua cheia. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!LunarSecret.isFullMoonNight(level)) {
			return;
		}
		int count = state.getValue(FILLED) ? 3 : 2;
		for (int i = 0; i < count; i++) {
			level.addParticle(ParticleTypes.END_ROD,
				pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1.05, pos.getZ() + 0.2 + random.nextDouble() * 0.6,
				0.0, 0.02 + random.nextDouble() * 0.03, 0.0);
		}
	}
}
