package dev.fronteira.journal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.fronteira.player.PlayerData;
import java.util.Optional;
import net.minecraft.advancements.criterion.ContextAwarePredicate;
import net.minecraft.advancements.criterion.EntityPredicate;
import net.minecraft.advancements.criterion.SimpleCriterionTrigger;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Gatilho de advancement {@code fronteira:journal_progress} (spec 0011): liga a aba de advancements ao Diário.
 * Condições opcionais no JSON: {@code objective} (o jogador está nessa etapa ou depois, ver {@link JournalPath}) e
 * {@code entry} (anotação liberada). Sem condição: vale sempre (raiz da aba).
 * Performance: disparado só em eventos (objetivo/anotação mudou, login), percorre só os ouvintes do jogador.
 */
public class JournalProgressTrigger extends SimpleCriterionTrigger<JournalProgressTrigger.TriggerInstance> {
	@Override
	public Codec<TriggerInstance> codec() {
		return TriggerInstance.CODEC;
	}

	public void trigger(ServerPlayer player, PlayerData data) {
		this.trigger(player, instance -> instance.matches(data));
	}

	public record TriggerInstance(Optional<ContextAwarePredicate> player, Optional<Identifier> objective, Optional<Identifier> entry)
		implements SimpleCriterionTrigger.SimpleInstance {
		public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(i -> i.group(
			EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
			Identifier.CODEC.optionalFieldOf("objective").forGetter(TriggerInstance::objective),
			Identifier.CODEC.optionalFieldOf("entry").forGetter(TriggerInstance::entry)
		).apply(i, TriggerInstance::new));

		boolean matches(PlayerData data) {
			if (this.objective.isPresent() && !JournalPath.reached(data.objective(), this.objective.get())) {
				return false;
			}
			return this.entry.isEmpty() || data.entries().contains(this.entry.get());
		}
	}
}
