package org.javaquestline.guildboard.quest.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;

public interface GuildQuestStore {
  void add(GuildQuest guildQuest);

  List<GuildQuest> findAvailable(GuildQuestFilter filter, Instant now);

  Optional<GuildQuest> findById(UUID id);

  Optional<GuildQuest> lockForClaim(UUID id);

  void addAttempt(GuildQuestAttempt attempt);

  Optional<GuildQuestAttempt> findAttempt(UUID questId, UUID attemptId);

  GuildQuestAttempt endAttempt(UUID questId, UUID attemptId, Instant endedAt);

  List<GuildQuestAttempt> findAttemptsForParty(UUID partyId);
}
