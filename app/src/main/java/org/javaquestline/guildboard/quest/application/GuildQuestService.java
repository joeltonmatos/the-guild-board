package org.javaquestline.guildboard.quest.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.javaquestline.guildboard.guild.domain.Guild;
import org.javaquestline.guildboard.party.application.PartyClaimProfile;
import org.javaquestline.guildboard.party.application.PartyService;
import org.javaquestline.guildboard.party.domain.PartyRank;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.javaquestline.guildboard.quest.domain.GuildQuest.Difficulty;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttemptException;
import org.javaquestline.guildboard.quest.domain.GuildQuestClaimEligibility;
import org.springframework.transaction.annotation.Transactional;

public class GuildQuestService {
  private final GuildQuestStore guildQuestStore;
  private final PartyService parties;
  private final Clock clock;
  private final Supplier<UUID> supplier;

  public GuildQuestService(
      GuildQuestStore guildQuestStore, PartyService parties, Clock clock, Supplier<UUID> supplier) {
    this.guildQuestStore = guildQuestStore;
    this.parties = parties;
    this.clock = clock;
    this.supplier = supplier;
  }

  public GuildQuest post(
      String title,
      String description,
      Difficulty difficulty,
      int rewardGold,
      String region,
      Instant claimDeadline,
      String prize) {
    var now = clock.instant();
    var guildQuest =
        new GuildQuest(
            supplier.get(),
            Guild.CONFIGURED_ID,
            title,
            description,
            difficulty,
            rewardGold,
            now,
            region,
            claimDeadline,
            prize);
    guildQuest.requireFutureDeadline(now);
    guildQuestStore.add(guildQuest);
    return guildQuest;
  }

  public List<GuildQuest> browse(String region, Difficulty difficulty) {
    return guildQuestStore.findAvailable(new GuildQuestFilter(region, difficulty), clock.instant());
  }

  public GuildQuest read(UUID id) {
    return guildQuestStore.findById(id).orElseThrow(QuestNotFound::new);
  }

  @Transactional
  public GuildQuest claim(UUID questId, UUID partyId) {
    var quest = guildQuestStore.lockForClaim(questId).orElseThrow(QuestNotFound::new);
    var party = parties.lockForQuestClaim(partyId);
    var now = clock.instant();
    var activeAttempts = parties.activeQuestAttemptCount(party.partyId());
    requireClaimEligibility(quest, party, activeAttempts, now);
    var attempt =
        new GuildQuestAttempt(
            supplier.get(),
            quest.id(),
            party.partyId(),
            party.name(),
            quest.rewardGold(),
            now,
            null);
    var claimedQuest = quest.claim(attempt);
    guildQuestStore.addAttempt(attempt);
    parties.reserveQuestAttempt(party.partyId(), attempt.id());
    return claimedQuest;
  }

  @Transactional
  public GuildQuest release(UUID questId, UUID attemptId) {
    var quest = guildQuestStore.lockForClaim(questId).orElseThrow(QuestNotFound::new);
    var attempt =
        guildQuestStore
            .findAttempt(questId, attemptId)
            .orElseThrow(
                () ->
                    new GuildQuestAttemptException(
                        GuildQuestAttemptException.Reason.ATTEMPT_NOT_FOUND));
    if (attempt.endedAt() != null) {
      throw new GuildQuestAttemptException(GuildQuestAttemptException.Reason.ATTEMPT_ENDED);
    }
    if (quest.activeAttempt() == null || !quest.activeAttempt().id().equals(attemptId)) {
      throw new GuildQuestAttemptException(GuildQuestAttemptException.Reason.ATTEMPT_NOT_FOUND);
    }
    var party = parties.lockForQuestClaim(attempt.partyId());
    var endedAttempt = guildQuestStore.endAttempt(questId, attemptId, clock.instant());
    parties.releaseQuestAttempt(party.partyId(), attemptId);
    return quest.release(endedAttempt);
  }

  public List<GuildQuestAttempt> attemptsForParty(UUID partyId) {
    parties.read(partyId);
    return guildQuestStore.findAttemptsForParty(partyId);
  }

  static boolean hasSufficientRank(PartyRank partyRank, Difficulty difficulty) {
    return switch (difficulty) {
      case EASY -> true;
      case MODERATE -> partyRank != PartyRank.BRONZE;
      case HARD -> partyRank == PartyRank.GOLD;
    };
  }

  static void requireClaimEligibility(
      GuildQuest quest, PartyClaimProfile party, int activeAttempts, Instant now) {
    quest.requireEligibleForClaim(
        new GuildQuestClaimEligibility(
            party.guildId(),
            party.rosterSize(),
            hasSufficientRank(party.rank(), quest.difficulty()),
            activeAttempts),
        now);
  }
}
