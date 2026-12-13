package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Eventos de som do mod (spec 0011). O áudio de cada um está em assets/fronteira/sounds.json: hoje apontam para sons
 * vanilla com tom próprio (o tom mora no JSON, não aqui). Trocar o áudio = trocar o JSON. Legendas em
 * "subtitles.fronteira.<id>".
 */
public final class ModSounds {
	// Astrolábio
	public static final SoundEvent ASTROLABE_WAKE = register("entity.astrolabe.wake");
	public static final SoundEvent ASTROLABE_SLEEP = register("entity.astrolabe.sleep");
	public static final SoundEvent ASTROLABE_PHASE_DIRECT = register("entity.astrolabe.phase_direct");
	public static final SoundEvent ASTROLABE_PHASE_ECLIPSE = register("entity.astrolabe.phase_eclipse");
	public static final SoundEvent ASTROLABE_SHIELD = register("entity.astrolabe.shield");
	public static final SoundEvent ASTROLABE_EXPOSED = register("entity.astrolabe.exposed");
	public static final SoundEvent ASTROLABE_DEFEATED = register("entity.astrolabe.defeated");
	public static final SoundEvent ASTROLABE_SHATTER = register("entity.astrolabe.shatter");
	public static final SoundEvent ASTROLABE_HURT = register("entity.astrolabe.hurt");
	public static final SoundEvent ASTROLABE_DEATH = register("entity.astrolabe.death");
	public static final SoundEvent ASTROLABE_AMBIENT = register("entity.astrolabe.ambient");
	public static final SoundEvent ASTROLABE_ORBS_WINDUP = register("entity.astrolabe.orbs_windup");
	public static final SoundEvent ASTROLABE_ORBS_FIRE = register("entity.astrolabe.orbs_fire");
	public static final SoundEvent ASTROLABE_BEAM_WINDUP = register("entity.astrolabe.beam_windup");
	public static final SoundEvent ASTROLABE_BEAM_FIRE = register("entity.astrolabe.beam_fire");
	public static final SoundEvent ASTROLABE_SLAM_WINDUP = register("entity.astrolabe.slam_windup");
	public static final SoundEvent ASTROLABE_SLAM = register("entity.astrolabe.slam");

	// Vigia de Pedra
	public static final SoundEvent SENTINEL_WINDUP = register("entity.stone_sentinel.windup");
	public static final SoundEvent SENTINEL_CHARGE = register("entity.stone_sentinel.charge");
	public static final SoundEvent SENTINEL_HIT = register("entity.stone_sentinel.hit");
	public static final SoundEvent SENTINEL_WALL = register("entity.stone_sentinel.wall");
	public static final SoundEvent SENTINEL_STUNNED = register("entity.stone_sentinel.stunned");
	public static final SoundEvent SENTINEL_PUNCH = register("entity.stone_sentinel.punch");
	public static final SoundEvent SENTINEL_HURT = register("entity.stone_sentinel.hurt");
	public static final SoundEvent SENTINEL_DEATH = register("entity.stone_sentinel.death");
	public static final SoundEvent SENTINEL_STEP = register("entity.stone_sentinel.step");

	// Jogador
	public static final SoundEvent PLAYER_DASH = register("player.dash");
	public static final SoundEvent PLAYER_PARRY = register("player.parry");
	public static final SoundEvent PLAYER_PARRY_SUCCESS = register("player.parry_success");

	// Itens e blocos
	public static final SoundEvent CLEFT_BLADE_CHARGED = register("item.cleft_blade.charged");
	public static final SoundEvent CLEFT_BLADE_RELEASE = register("item.cleft_blade.release");
	public static final SoundEvent STAR_COMPASS_CALIBRATE = register("item.star_compass.calibrate");
	public static final SoundEvent MURAL_PEDESTAL_PLACE = register("block.mural_pedestal.place");
	public static final SoundEvent LUNAR_SEAL_OPEN = register("block.lunar_seal.open");
	public static final SoundEvent LUNAR_SEAL_GRIND = register("block.lunar_seal.grind");
	public static final SoundEvent TRUE_MURAL_READ = register("block.true_mural.read");
	public static final SoundEvent SAND_VENT_CHARGE = register("block.sand_vent.charge");
	public static final SoundEvent SAND_VENT_BLAST = register("block.sand_vent.blast");

	// Maré de Areia (0013)
	public static final SoundEvent SAND_TIDE_EMERGE = register("entity.sand_tide.emerge");
	public static final SoundEvent SAND_TIDE_SINK = register("entity.sand_tide.sink");
	public static final SoundEvent SAND_TIDE_AMBIENT = register("entity.sand_tide.ambient");
	public static final SoundEvent SAND_TIDE_HURT = register("entity.sand_tide.hurt");
	public static final SoundEvent SAND_TIDE_DEATH = register("entity.sand_tide.death");
	public static final SoundEvent SAND_TIDE_DEFEATED = register("entity.sand_tide.defeated");
	public static final SoundEvent SAND_TIDE_SHIELD = register("entity.sand_tide.shield");
	public static final SoundEvent SAND_TIDE_BURROW = register("entity.sand_tide.burrow");
	public static final SoundEvent SAND_TIDE_STORM = register("entity.sand_tide.storm");
	public static final SoundEvent SAND_TIDE_FAN_WINDUP = register("entity.sand_tide.fan_windup");
	public static final SoundEvent SAND_TIDE_FAN_BLAST = register("entity.sand_tide.fan_blast");
	public static final SoundEvent SAND_TIDE_WAVE_WINDUP = register("entity.sand_tide.wave_windup");
	public static final SoundEvent SAND_TIDE_WAVE = register("entity.sand_tide.wave");
	public static final SoundEvent SAND_TIDE_DIVE = register("entity.sand_tide.dive");
	public static final SoundEvent SAND_TIDE_BURST = register("entity.sand_tide.burst");
	public static final SoundEvent SAND_TIDE_EXPOSED = register("entity.sand_tide.exposed");
	public static final SoundEvent SAND_TIDE_TIRED = register("entity.sand_tide.tired");
	public static final SoundEvent SAND_TIDE_PERFECT_DODGE = register("entity.sand_tide.perfect_dodge");

	/** Música do Astrolábio. Holder porque {@code Music} exige um. */
	public static final Holder.Reference<SoundEvent> MUSIC_ASTROLABE = registerHolder("music.astrolabe");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		Identifier id = Fronteira.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	private static Holder.Reference<SoundEvent> registerHolder(String name) {
		Identifier id = Fronteira.id(name);
		return Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Força o carregamento da classe (e o registro) na inicialização. */
	public static void init() {
	}
}
