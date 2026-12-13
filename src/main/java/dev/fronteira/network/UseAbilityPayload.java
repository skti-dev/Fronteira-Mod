package dev.fronteira.network;

import dev.fronteira.Fronteira;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Cliente → servidor: "quero usar a habilidade X". Só a intenção, sem nenhum valor de jogo
 * (invariante: servidor é a autoridade). Analogia web: um POST /abilities/{id}/use sem corpo.
 */
public record UseAbilityPayload(Identifier ability) implements CustomPacketPayload {
	public static final Type<UseAbilityPayload> TYPE = new Type<>(Fronteira.id("use_ability"));
	public static final StreamCodec<ByteBuf, UseAbilityPayload> CODEC =
		Identifier.STREAM_CODEC.map(UseAbilityPayload::new, UseAbilityPayload::ability);

	@Override
	public Type<UseAbilityPayload> type() {
		return TYPE;
	}
}
