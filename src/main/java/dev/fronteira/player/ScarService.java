package dev.fronteira.player;

import dev.fronteira.Fronteira;
import dev.fronteira.entity.astrolabe.Astrolabe;
import dev.fronteira.entity.sandtide.SandTide;
import dev.fronteira.registry.ModAttributes;
import dev.fronteira.journal.JournalService;
import dev.fronteira.registry.ModEffects;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.MoonPhase;

/**
 * Cicatrizes: marcas que um Vestígio deixa em quem morre para ele (debuff com um lado bom). Guardadas no
 * {@link PlayerData} (salvas, sobrevivem à morte); o efeito é só {@link AttributeModifier} (invariante: classes).
 * Cicatriz da Órbita (Astrolábio, 0008): −10% de vida máxima à noite, +15% de dano sob lua cheia. Some ao vencê-lo.
 * Performance: a cada 20 ticks, e quem não tem cicatriz sai no primeiro if. Modificadores transitórios (não vão para
 * o save): a checagem os recria ao relogar. Só mexe no atributo quando o estado muda.
 */
public final class ScarService {
	public static final Identifier ORBIT = Fronteira.id("orbit");
	/** Anotação do Diário que explica a Cicatriz da Órbita. */
	public static final Identifier ORBIT_ENTRY = Fronteira.id("scar/orbit");

	private static final AttributeModifier ORBIT_NIGHT = new AttributeModifier(Fronteira.id("orbit_scar_night"), -0.10,
		AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	private static final AttributeModifier ORBIT_FULL_MOON = new AttributeModifier(Fronteira.id("orbit_scar_full_moon"), 0.15,
		AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

	/** Cicatriz da Maré (0013): −20% de estamina máxima, +20% de alcance da esquiva. Sempre ativa. Some ao vencê-la. */
	public static final Identifier TIDE = Fronteira.id("tide");
	public static final Identifier TIDE_ENTRY = Fronteira.id("scar/tide");
	private static final AttributeModifier TIDE_STAMINA = new AttributeModifier(Fronteira.id("tide_scar_stamina"), -0.20,
		AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	private static final AttributeModifier TIDE_DASH = new AttributeModifier(Fronteira.id("tide_scar_dash"), 0.20,
		AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

	private static final int CHECK_INTERVAL_TICKS = 20;

	private ScarService() {
	}

	public static void init() {
		// Roda dentro do ServerPlayer.die, antes do respawn: o PLAYER_DATA (copyOnDeath) leva a cicatriz junto.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player && source.getEntity() instanceof Astrolabe) {
				add(player, ORBIT);
			} else if (entity instanceof ServerPlayer player && source.getEntity() instanceof SandTide) {
				add(player, TIDE);
			}
		});
		// A morte limpa os efeitos: no respawn o ícone volta na hora (os dados já vieram pelo copyOnDeath).
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (has(newPlayer, ORBIT)) {
				showEffect(newPlayer);
			}
			if (has(newPlayer, TIDE)) {
				showTideEffect(newPlayer);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(ScarService::tick);
	}

	/** Ícone permanente da cicatriz. Reaplicado pela checagem de 20 ticks se sumir (leite, /effect clear, relog). */
	private static void showEffect(ServerPlayer player) {
		if (!player.hasEffect(ModEffects.ORBIT_SCAR)) {
			player.addEffect(new MobEffectInstance(ModEffects.ORBIT_SCAR, MobEffectInstance.INFINITE_DURATION, 0, true, false, true));
		}
	}

	private static void showTideEffect(ServerPlayer player) {
		if (!player.hasEffect(ModEffects.TIDE_SCAR)) {
			player.addEffect(new MobEffectInstance(ModEffects.TIDE_SCAR, MobEffectInstance.INFINITE_DURATION, 0, true, false, true));
		}
	}

	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % CHECK_INTERVAL_TICKS != 0) {
			return;
		}
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		for (int i = 0, size = players.size(); i < size; i++) {
			ServerPlayer player = players.get(i);
			List<Identifier> scars = JournalService.data(player).scars();
			if (scars.isEmpty() || !player.isAlive()) {
				continue;
			}
			if (scars.contains(ORBIT)) {
				showEffect(player);
				applyOrbit(player);
			}
			if (scars.contains(TIDE)) {
				showTideEffect(player);
				setModifier(player, ModAttributes.MAX_STAMINA, TIDE_STAMINA, true); // só mexe se ainda não tem
				setModifier(player, ModAttributes.DASH_DISTANCE, TIDE_DASH, true);
			}
		}
	}

	/** Noite = céu escuro (tempestade de dia também conta; sem efeito onde não há noite, como Nether e End). */
	private static void applyOrbit(ServerPlayer player) {
		ServerLevel level = player.level();
		boolean night = level.isDarkOutside();
		boolean fullMoon = night
			&& level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, player.position()) == MoonPhase.FULL_MOON;
		setModifier(player, Attributes.MAX_HEALTH, ORBIT_NIGHT, night); // o vanilla corta a vida atual ao novo máximo
		setModifier(player, Attributes.ATTACK_DAMAGE, ORBIT_FULL_MOON, fullMoon);
	}

	private static void setModifier(ServerPlayer player, Holder<Attribute> attribute, AttributeModifier modifier, boolean active) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		boolean has = instance.hasModifier(modifier.id());
		if (active && !has) {
			instance.addTransientModifier(modifier);
		} else if (!active && has) {
			instance.removeModifier(modifier.id());
		}
	}

	public static boolean has(ServerPlayer player, Identifier scar) {
		return JournalService.data(player).scars().contains(scar);
	}

	/** Deixa a cicatriz (uma vez) e explica no chat e no Diário. */
	public static void add(ServerPlayer player, Identifier scar) {
		PlayerData data = JournalService.data(player);
		if (data.scars().contains(scar) || data.scars().size() >= PlayerData.MAX_SCARS) {
			return;
		}
		player.setAttached(ModAttachments.PLAYER_DATA, data.withScar(scar));
		player.sendSystemMessage(Component.translatable("scar.fronteira." + scar.getPath() + ".gained").withStyle(ChatFormatting.DARK_AQUA), false);
		if (ORBIT.equals(scar)) {
			JournalService.unlockEntry(player, ORBIT_ENTRY);
		} else if (TIDE.equals(scar)) {
			JournalService.unlockEntry(player, TIDE_ENTRY);
		}
	}

	/** Tira a cicatriz e os modificadores dela, com aviso no chat. Sem cicatriz: não faz nada. */
	public static void remove(ServerPlayer player, Identifier scar) {
		PlayerData data = JournalService.data(player);
		if (!data.scars().contains(scar)) {
			return;
		}
		player.setAttached(ModAttachments.PLAYER_DATA, data.withoutScar(scar));
		if (ORBIT.equals(scar)) {
			setModifier(player, Attributes.MAX_HEALTH, ORBIT_NIGHT, false);
			setModifier(player, Attributes.ATTACK_DAMAGE, ORBIT_FULL_MOON, false);
			player.removeEffect(ModEffects.ORBIT_SCAR);
		} else if (TIDE.equals(scar)) {
			setModifier(player, ModAttributes.MAX_STAMINA, TIDE_STAMINA, false);
			setModifier(player, ModAttributes.DASH_DISTANCE, TIDE_DASH, false);
			player.removeEffect(ModEffects.TIDE_SCAR);
		}
		player.sendSystemMessage(Component.translatable("scar.fronteira." + scar.getPath() + ".lost").withStyle(ChatFormatting.AQUA), false);
	}
}
