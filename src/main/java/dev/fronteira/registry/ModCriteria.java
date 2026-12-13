package dev.fronteira.registry;

import dev.fronteira.Fronteira;
import dev.fronteira.journal.JournalProgressTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Gatilhos de advancement do mod (usados em data/fronteira/advancement/). */
public final class ModCriteria {
	/** {@code "trigger": "fronteira:journal_progress"}: progresso do Diário (spec 0011). */
	public static final JournalProgressTrigger JOURNAL_PROGRESS = Registry.register(BuiltInRegistries.TRIGGER_TYPES,
		Fronteira.id("journal_progress"), new JournalProgressTrigger());

	private ModCriteria() {
	}

	/** Força o carregamento da classe (e o registro) na inicialização. */
	public static void init() {
	}
}
