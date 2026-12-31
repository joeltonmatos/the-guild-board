package org.javaquestline.guildboard.party.application;

import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyMember;
import org.javaquestline.guildboard.party.domain.PartyRank;

public interface PartyStore {
  Party create(Party party);

  Optional<Party> findById(UUID id);

  PartyClaimProfile lockForQuestClaim(UUID id);

  int activeQuestAttemptCount(UUID partyId);

  void reserveQuestAttempt(UUID partyId, UUID attemptId);

  void releaseQuestAttempt(UUID partyId, UUID attemptId);

  Optional<Party> addMember(UUID partyId, PartyMember member);

  void removeMember(UUID partyId, UUID adventurerId);

  Optional<Party> updateRank(UUID partyId, PartyRank rank);
}
