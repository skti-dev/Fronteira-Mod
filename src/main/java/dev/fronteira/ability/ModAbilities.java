package dev.fronteira.ability;

import dev.fronteira.Fronteira;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * Registro de habilidades (`fronteira:ability`). Vocações futuras vão "conceder" entradas deste registro.
 * A tecla do cliente envia só o id; o servidor procura aqui e valida tudo.
 */
public final class ModAbilities {
	public static final ResourceKey<Registry<Ability>> REGISTRY_KEY = ResourceKey.createRegistryKey(Fronteira.id("ability"));
	public static final MappedRegistry<Ability> REGISTRY = FabricRegistryBuilder.create(REGISTRY_KEY).buildAndRegister();

	public static final Identifier DASH_ID = Fronteira.id("dash");
	public static final Identifier PARRY_ID = Fronteira.id("parry");

	public static final Ability DASH = Registry.register(REGISTRY, DASH_ID, new DashAbility());
	public static final Ability PARRY = Registry.register(REGISTRY, PARRY_ID, new ParryAbility());

	private ModAbilities() {
	}

	public static void init() {
	}
}
