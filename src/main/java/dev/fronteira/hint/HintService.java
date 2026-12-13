package dev.fronteira.hint;

import dev.fronteira.Fronteira;
import dev.fronteira.journal.JournalService;
import dev.fronteira.journal.JournalText;
import dev.fronteira.player.ModAttachments;
import dev.fronteira.player.PlayerData;
import dev.fronteira.tutorial.TutorialService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Dicas de primeiro uso (invariante: jogador nunca perdido). Cada dica aparece uma vez por jogador,
 * no chat (fica legível; a action bar some rápido). Texto em lang: "hint.fronteira.<id>".
 */
public final class HintService {
	public static final Identifier COMBAT_BASICS = Fronteira.id("combat_basics");
	public static final Identifier FIRST_DASH = Fronteira.id("first_dash");
	public static final Identifier FIRST_PARRY = Fronteira.id("first_parry");
	public static final Identifier OUT_OF_STAMINA = Fronteira.id("out_of_stamina");
	public static final Identifier FIRST_BLADE_CHARGE = Fronteira.id("first_blade_charge");
	public static final Identifier FIRST_SENTINEL_CHARGE = Fronteira.id("first_sentinel_charge");
	/** Astrolábio (0008): núcleo protegido na fase 1, primeiro feixe, início da fase 2. */
	public static final Identifier ASTROLABE_SHIELDED = Fronteira.id("astrolabe_shielded");
	public static final Identifier ASTROLABE_BEAM = Fronteira.id("astrolabe_beam");
	public static final Identifier ASTROLABE_DIRECT = Fronteira.id("astrolabe_direct");
	public static final Identifier ASTROLABE_ECLIPSE = Fronteira.id("astrolabe_eclipse");
	/** Cânion das Dunas (0012): primeiro aviso de um Respiradouro de Areia perto do jogador. */
	public static final Identifier FIRST_SAND_VENT = Fronteira.id("first_sand_vent");
	/** Maré de Areia (0013): a regra ao emergir, a primeira esquiva perfeita, golpe na areia, fases 2 e 3. */
	public static final Identifier TIDE_WAKE = Fronteira.id("tide_wake");
	public static final Identifier TIDE_DODGE = Fronteira.id("tide_dodge");
	public static final Identifier TIDE_SHIELDED = Fronteira.id("tide_shielded");
	public static final Identifier TIDE_BURROW = Fronteira.id("tide_burrow");
	public static final Identifier TIDE_STORM = Fronteira.id("tide_storm");
	/** Botas do Deslize (0014): primeira vez calçadas. */
	public static final Identifier FIRST_SLIDE_BOOTS = Fronteira.id("first_slide_boots");

	/** Anotação do Diário liberada junto com a primeira dica de combate (para reler depois). */
	public static final Identifier COMBAT_ENTRY = Fronteira.id("combat/basics");
	/** Bestiário: liberado na primeira investida de um Vigia de Pedra contra o jogador. */
	public static final Identifier BESTIARY_STONE_SENTINEL = Fronteira.id("bestiary/stone_sentinel");
	/** Bestiário: liberado quando o Astrolábio desperta com o jogador na arena. */
	public static final Identifier BESTIARY_ASTROLABE = Fronteira.id("bestiary/astrolabe");
	/** Anotação do Diário sobre os Respiradouros, liberada com a dica deles. */
	public static final Identifier CANYON_VENT_ENTRY = Fronteira.id("canyon/sand_vent");
	/** Bestiário: liberado quando a Maré de Areia emerge com o jogador na câmara. */
	public static final Identifier BESTIARY_SAND_TIDE = Fronteira.id("bestiary/sand_tide");

	private HintService() {
	}

	public static void init() {
		// Primeiro golpe de um monstro: ensina as teclas. Roda em todo dano, mas sai cedo nos instanceof.
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (entity instanceof ServerPlayer player && source.getEntity() instanceof Enemy && !hasSeen(player, COMBAT_BASICS)) {
				show(player, COMBAT_BASICS,
					Component.keybind("key.fronteira.dash").withStyle(ChatFormatting.YELLOW),
					Component.keybind("key.fronteira.parry").withStyle(ChatFormatting.YELLOW));
				JournalService.unlockEntry(player, COMBAT_ENTRY);
			}
		});
	}

	/** Um Vigia de Pedra começou a preparar a investida contra o jogador: ensina a reagir (uma vez) e abre o bestiário. */
	public static void onSentinelCharge(ServerPlayer player) {
		show(player, FIRST_SENTINEL_CHARGE,
			Component.keybind("key.fronteira.dash").withStyle(ChatFormatting.YELLOW),
			Component.keybind("key.fronteira.parry").withStyle(ChatFormatting.YELLOW));
		JournalService.unlockEntry(player, BESTIARY_STONE_SENTINEL); // já liberada: só um contains, sem custo
	}

	/** Bateu no Astrolábio com o núcleo protegido (fase 1): ensina a aparar as esferas. */
	public static void onAstrolabeShielded(ServerPlayer player) {
		show(player, ASTROLABE_SHIELDED, Component.keybind("key.fronteira.parry").withStyle(ChatFormatting.YELLOW));
	}

	/** Primeiro aviso de feixe contra o jogador: ensina a sair da linha. */
	public static void onAstrolabeBeam(ServerPlayer player) {
		show(player, ASTROLABE_BEAM, Component.keybind("key.fronteira.dash").withStyle(ChatFormatting.YELLOW));
	}

	/** Começo da fase 2 (ou golpe no núcleo fechado nela): o núcleo só abre aparando o golpe. */
	public static void onAstrolabeDirect(ServerPlayer player) {
		show(player, ASTROLABE_DIRECT, Component.keybind("key.fronteira.parry").withStyle(ChatFormatting.YELLOW));
	}

	/** Começo da fase 3: arena escura, ritmo mais rápido. */
	public static void onAstrolabeEclipse(ServerPlayer player) {
		show(player, ASTROLABE_ECLIPSE, Component.keybind("key.fronteira.dash").withStyle(ChatFormatting.YELLOW));
	}

	/** Um Respiradouro de Areia começou o aviso perto do jogador: ensina a passar no intervalo (uma vez). */
	public static void onSandVentWarning(ServerPlayer player) {
		if (hasSeen(player, FIRST_SAND_VENT)) {
			return; // caminho comum: um contains, sem criar o Component
		}
		show(player, FIRST_SAND_VENT, Component.keybind("key.fronteira.dash").withStyle(ChatFormatting.YELLOW));
		JournalService.unlockEntry(player, CANYON_VENT_ENTRY);
	}

	/** A Maré emergiu: a regra da esquiva perfeita (tela com pausa). */
	public static void onTideWake(ServerPlayer player) {
		show(player, TIDE_WAKE, dashKey());
	}

	/** Primeira esquiva perfeita: só chat (acontece no meio do golpe, não pausar). */
	public static void onTideDodge(ServerPlayer player) {
		show(player, TIDE_DODGE);
	}

	/** Bateu na areia protegida: repete a regra (uma vez). */
	public static void onTideShielded(ServerPlayer player) {
		if (!hasSeen(player, TIDE_SHIELDED)) {
			show(player, TIDE_SHIELDED, dashKey());
		}
	}

	public static void onTideBurrow(ServerPlayer player) {
		show(player, TIDE_BURROW, dashKey());
	}

	public static void onTideStorm(ServerPlayer player) {
		show(player, TIDE_STORM, dashKey());
	}

	/** Calçou as Botas do Deslize: ensina a esquiva no ar (uma vez, só chat). */
	public static void onSlideBoots(ServerPlayer player) {
		if (!hasSeen(player, FIRST_SLIDE_BOOTS)) {
			show(player, FIRST_SLIDE_BOOTS, dashKey());
		}
	}

	private static Component dashKey() {
		return Component.keybind("key.fronteira.dash").withStyle(ChatFormatting.YELLOW);
	}

	public static boolean hasSeen(ServerPlayer player, Identifier hint) {
		return JournalService.data(player).hints().contains(hint);
	}

	/** Mostra a dica se o jogador ainda não a viu. Os argumentos preenchem os %s da tradução. */
	public static void show(ServerPlayer player, Identifier hint, Object... args) {
		PlayerData data = JournalService.data(player);
		if (data.hints().contains(hint) || data.hints().size() >= PlayerData.MAX_HINTS) {
			return;
		}
		player.setAttached(ModAttachments.PLAYER_DATA, data.withHint(hint));
		player.sendSystemMessage(Component.translatable("hint.fronteira.prefix").withStyle(ChatFormatting.GOLD)
			.append(" ")
			.append(Component.translatable(JournalText.key("hint", hint), args).withStyle(ChatFormatting.GRAY)), false);
		if (TutorialService.isTutorial(hint)) {
			TutorialService.open(player, hint); // tela com pausa; o chat fica como reforço
		}
	}

	/** Esquece as dicas vistas (comando de teste). */
	public static void reset(ServerPlayer player) {
		player.setAttached(ModAttachments.PLAYER_DATA, JournalService.data(player).withoutHints());
	}
}
