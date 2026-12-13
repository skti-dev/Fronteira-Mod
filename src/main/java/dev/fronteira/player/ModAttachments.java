package dev.fronteira.player;

import com.mojang.serialization.Codec;
import dev.fronteira.Fronteira;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;

/**
 * Estado guardado em cada jogador (Fabric Data Attachment API).
 * Analogia web: colunas de uma tabela "jogador"; algumas salvas em disco, algumas sincronizadas com o cliente.
 */
public final class ModAttachments {
	/**
	 * Estamina atual. AUSENTE = cheia (quem nunca gastou não custa disco nem rede).
	 * Sem initializer de propósito: leia com getAttached e trate null como o máximo.
	 * Sincronizada só com o próprio jogador; a Fabric só envia quando o valor muda.
	 */
	public static final AttachmentType<Float> STAMINA = AttachmentRegistry.create(Fronteira.id("stamina"), b -> b
		.persistent(Codec.FLOAT)
		.syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly()));

	/** Tick do servidor a partir do qual a estamina volta a recuperar. Só no servidor, não salvo. */
	public static final AttachmentType<Integer> REGEN_RESUME_TICK = AttachmentRegistry.create(Fronteira.id("regen_resume_tick"));

	/** Fim do cooldown de cada habilidade (id → tick). Não salvo: zera ao reconectar (decisão da spec 0002). */
	public static final AttachmentType<Map<Identifier, Integer>> ABILITY_COOLDOWNS = AttachmentRegistry.create(
		Fronteira.id("ability_cooldowns"), b -> b.initializer(HashMap::new));

	/** Tick do servidor até o qual o parry está ativo. Só no servidor, não salvo. Ausente = sem parry. */
	public static final AttachmentType<Integer> PARRY_UNTIL = AttachmentRegistry.create(Fronteira.id("parry_until"));

	/** Tick do servidor até o qual o jogador está lendo um tutorial (sem dano). Só no servidor, não salvo. */
	public static final AttachmentType<Integer> TUTORIAL_UNTIL = AttachmentRegistry.create(Fronteira.id("tutorial_until"));

	/** Última esquiva (tick do servidor + posição de saída), para a esquiva perfeita da Maré de Areia (0013). Não salva. */
	public static final AttachmentType<DashMark> LAST_DASH = AttachmentRegistry.create(Fronteira.id("last_dash"));

	/** Esquivas no ar já usadas neste salto (0014). Some ao tocar o chão. Só no servidor, não salvo. */
	public static final AttachmentType<Integer> AIR_DASHES_USED = AttachmentRegistry.create(Fronteira.id("air_dashes_used"));

	/** Dados frios (vocação, diário, dicas vistas). Salvos, mantidos após a morte e sincronizados só com o dono quando mudam. */
	public static final AttachmentType<PlayerData> PLAYER_DATA = AttachmentRegistry.create(Fronteira.id("player_data"), b -> b
		.persistent(PlayerData.CODEC)
		.syncWith(PlayerData.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.initializer(() -> PlayerData.DEFAULT));

	private ModAttachments() {
	}

	/** Força o carregamento da classe (e o registro dos attachments) na inicialização. */
	public static void init() {
	}
}
