package dev.fronteira.network;

import dev.fronteira.Fronteira;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente → servidor: "fechei o tutorial". Só a intenção, sem dados: o servidor só desliga a proteção de leitura. */
public record TutorialClosedPayload() implements CustomPacketPayload {
	public static final TutorialClosedPayload INSTANCE = new TutorialClosedPayload();
	public static final Type<TutorialClosedPayload> TYPE = new Type<>(Fronteira.id("tutorial_closed"));
	public static final StreamCodec<ByteBuf, TutorialClosedPayload> CODEC = StreamCodec.unit(INSTANCE);

	@Override
	public Type<TutorialClosedPayload> type() {
		return TYPE;
	}
}
