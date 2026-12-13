package dev.fronteira.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.fronteira.Fronteira;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * Dados "frios" do jogador: mudam raramente e sobrevivem à morte.
 * Imutável: toda alteração cria uma cópia (with*). A Fabric só salva/sincroniza quando o valor muda (equals).
 *
 * @param vocation     vocação (classe) atual. Por enquanto sempre {@link #ADVENTURER}.
 * @param journalGiven se o Diário do Caçador já foi entregue.
 * @param objective    objetivo atual do caminho principal (mostrado na página 1 do Diário).
 * @param entries      anotações desbloqueadas, na ordem em que foram liberadas.
 * @param hints        dicas de primeiro uso já mostradas (cada uma aparece uma vez só).
 * @param scars        cicatrizes ativas (ver ScarService). Some ao derrotar o Vestígio que a deixou.
 */
public record PlayerData(Identifier vocation, boolean journalGiven, Identifier objective, List<Identifier> entries,
		List<Identifier> hints, List<Identifier> scars) {
	/** Limite de anotações (protege o pacote de sync). */
	public static final int MAX_ENTRIES = 1024;
	/** Limite de dicas registradas (protege o pacote de sync). */
	public static final int MAX_HINTS = 64;
	/** Limite de cicatrizes (uma por Vestígio; folga para o futuro). */
	public static final int MAX_SCARS = 16;

	public static final Identifier ADVENTURER = Fronteira.id("adventurer");
	public static final Identifier FIRST_OBJECTIVE = Fronteira.id("act1/find_ruins");
	public static final Identifier INTRO_ENTRY = Fronteira.id("intro");
	public static final PlayerData DEFAULT = new PlayerData(ADVENTURER, false, FIRST_OBJECTIVE, List.of(INTRO_ENTRY), List.of(), List.of());

	public static final Codec<PlayerData> CODEC = RecordCodecBuilder.create(i -> i.group(
		Identifier.CODEC.optionalFieldOf("vocation", ADVENTURER).forGetter(PlayerData::vocation),
		Codec.BOOL.optionalFieldOf("journal_given", false).forGetter(PlayerData::journalGiven),
		Identifier.CODEC.optionalFieldOf("objective", FIRST_OBJECTIVE).forGetter(PlayerData::objective),
		Identifier.CODEC.listOf().optionalFieldOf("entries", List.of(INTRO_ENTRY)).forGetter(PlayerData::entries),
		// Opcional: mundos salvos antes da 0004 carregam sem este campo.
		Identifier.CODEC.listOf().optionalFieldOf("hints", List.of()).forGetter(PlayerData::hints),
		// Opcional: mundos salvos antes da 0008 carregam sem este campo.
		Identifier.CODEC.listOf().optionalFieldOf("scars", List.of()).forGetter(PlayerData::scars)
	).apply(i, PlayerData::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, PlayerData> STREAM_CODEC = StreamCodec.composite(
		Identifier.STREAM_CODEC, PlayerData::vocation,
		ByteBufCodecs.BOOL, PlayerData::journalGiven,
		Identifier.STREAM_CODEC, PlayerData::objective,
		Identifier.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ENTRIES)), PlayerData::entries,
		Identifier.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_HINTS)), PlayerData::hints,
		Identifier.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_SCARS)), PlayerData::scars,
		PlayerData::new);

	public PlayerData {
		// Garante imutabilidade (mudança in-place não seria salva nem sincronizada).
		entries = List.copyOf(entries);
		hints = List.copyOf(hints);
		scars = List.copyOf(scars);
	}

	public PlayerData withJournalGiven() {
		return new PlayerData(vocation, true, objective, entries, hints, scars);
	}

	public PlayerData withObjective(Identifier newObjective) {
		return new PlayerData(vocation, journalGiven, newObjective, entries, hints, scars);
	}

	public PlayerData withEntry(Identifier entry) {
		return new PlayerData(vocation, journalGiven, objective, appended(entries, entry), hints, scars);
	}

	public PlayerData withHint(Identifier hint) {
		return new PlayerData(vocation, journalGiven, objective, entries, appended(hints, hint), scars);
	}

	public PlayerData withoutHints() {
		return new PlayerData(vocation, journalGiven, objective, entries, List.of(), scars);
	}

	public PlayerData withScar(Identifier scar) {
		return new PlayerData(vocation, journalGiven, objective, entries, hints, appended(scars, scar));
	}

	public PlayerData withoutScar(Identifier scar) {
		List<Identifier> next = new ArrayList<>(scars);
		next.remove(scar);
		return new PlayerData(vocation, journalGiven, objective, entries, hints, next);
	}

	private static List<Identifier> appended(List<Identifier> list, Identifier value) {
		List<Identifier> next = new ArrayList<>(list.size() + 1);
		next.addAll(list);
		next.add(value);
		return next;
	}
}
