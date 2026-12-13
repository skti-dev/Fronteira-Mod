package dev.fronteira.network;

import dev.fronteira.Fronteira;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Servidor → cliente: "abra a tela de tutorial X" (o texto vem do lang do cliente, com as teclas reais dele). */
public record ShowTutorialPayload(Identifier tutorial) implements CustomPacketPayload {
	public static final Type<ShowTutorialPayload> TYPE = new Type<>(Fronteira.id("show_tutorial"));
	public static final StreamCodec<ByteBuf, ShowTutorialPayload> CODEC =
		Identifier.STREAM_CODEC.map(ShowTutorialPayload::new, ShowTutorialPayload::tutorial);

	@Override
	public Type<ShowTutorialPayload> type() {
		return TYPE;
	}
}
