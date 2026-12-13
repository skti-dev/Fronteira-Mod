package dev.fronteira.journal;

import dev.fronteira.player.ModAttachments;
import dev.fronteira.player.PlayerData;
import dev.fronteira.registry.ModCriteria;
import dev.fronteira.registry.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * Progresso do Diário do Caçador (invariante: servidor é a autoridade).
 * Outras features só chamam {@link #setObjective} e {@link #unlockEntry}; a notificação ao jogador é automática.
 */
public final class JournalService {
	private JournalService() {
	}

	public static void init() {
		ServerPlayerEvents.JOIN.register(player -> {
			giveJournalIfNeeded(player);
			// Recupera o progresso de mundos antigos na aba de advancements (no login sai sem toast, em silêncio).
			triggerProgress(player);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (!alive) {
				remindLostJournal(newPlayer);
			}
		});
	}

	/** Renasceu sem o diário (ele caiu na morte): lembra onde ele ficou e como fazer outro. */
	private static void remindLostJournal(ServerPlayer player) {
		if (!data(player).journalGiven() || player.getInventory().contains(stack -> stack.is(ModItems.HUNTER_JOURNAL))) {
			return;
		}
		// No chat: a action bar some rápido e pode passar despercebida durante o carregamento do respawn.
		player.sendSystemMessage(Component.translatable("journal.fronteira.left_behind").withStyle(ChatFormatting.GRAY), false);
	}

	public static PlayerData data(ServerPlayer player) {
		return player.getAttachedOrCreate(ModAttachments.PLAYER_DATA);
	}

	/** Troca o objetivo atual. Retorna false se já era esse. */
	public static boolean setObjective(ServerPlayer player, Identifier objective) {
		PlayerData current = data(player);
		if (current.objective().equals(objective)) {
			return false;
		}
		player.setAttached(ModAttachments.PLAYER_DATA, current.withObjective(objective));
		notifyUpdated(player);
		triggerProgress(player);
		return true;
	}

	/** Libera uma anotação. Retorna false se já existia ou se o limite foi atingido. */
	public static boolean unlockEntry(ServerPlayer player, Identifier entry) {
		PlayerData current = data(player);
		if (current.entries().contains(entry) || current.entries().size() >= PlayerData.MAX_ENTRIES) {
			return false;
		}
		player.setAttached(ModAttachments.PLAYER_DATA, current.withEntry(entry));
		notifyUpdated(player);
		triggerProgress(player);
		return true;
	}

	/** Entrega o diário uma única vez (primeiro login). */
	private static void giveJournalIfNeeded(ServerPlayer player) {
		PlayerData current = data(player);
		if (current.journalGiven()) {
			return;
		}
		ItemStack journal = new ItemStack(ModItems.HUNTER_JOURNAL);
		if (!player.getInventory().add(journal)) {
			player.drop(journal, false, false); // inventário cheio: cai aos pés do jogador
		}
		player.setAttached(ModAttachments.PLAYER_DATA, current.withJournalGiven());
		// No chat (não na action bar): a action bar some em ~3 s e pode expirar atrás da tela de carregamento.
		player.sendSystemMessage(Component.translatable("journal.fronteira.welcome"), false);
	}

	/** Avisa os advancements do mod (gatilho fronteira:journal_progress) do estado atual do Diário. */
	private static void triggerProgress(ServerPlayer player) {
		ModCriteria.JOURNAL_PROGRESS.trigger(player, data(player));
	}

	private static void notifyUpdated(ServerPlayer player) {
		player.sendSystemMessage(Component.translatable("journal.fronteira.updated"), true);
		// Pacote direto: player.playSound no servidor tocaria para todos MENOS o próprio jogador.
		player.connection.send(new ClientboundSoundPacket(
			BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BOOK_PAGE_TURN), SoundSource.PLAYERS,
			player.getX(), player.getY(), player.getZ(), 1f, 1f, player.getRandom().nextLong()));
	}
}
