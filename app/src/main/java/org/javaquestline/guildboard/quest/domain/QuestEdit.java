package org.javaquestline.guildboard.quest.domain;

import java.time.Instant;

public record QuestEdit(
    Field<String> title,
    Field<String> description,
    Field<String> region,
    Field<Quest.Difficulty> difficulty,
    Field<Instant> claimDeadline,
    Field<String> prize) {

  // A supplied null clears an optional field. An omitted field keeps its current value.
  public record Field<T>(boolean supplied, T value) {
    T applyTo(T current) {
      return supplied ? value : current;
    }
  }

  public Quest apply(Quest current, Instant now) {
    if (current.activeAttempt() != null) {
      throw new QuestAvailabilityException(QuestAvailabilityException.Reason.NOT_EDITABLE);
    }
    var updated =
        new Quest(
            current.id(),
            title.applyTo(current.title()),
            description.applyTo(current.description()),
            current.createdAt(),
            region.applyTo(current.region()),
            difficulty.applyTo(current.difficulty()),
            null,
            claimDeadline.applyTo(current.claimDeadline()),
            prize.applyTo(current.prize()));
    if (claimDeadline.supplied()) updated.requireFutureDeadline(now);
    return updated;
  }
}
