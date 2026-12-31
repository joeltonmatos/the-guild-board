package org.javaquestline.guildboard.party.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.party.adapter.storage.InMemoryPartyStore;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyMember;
import org.javaquestline.guildboard.party.domain.PartyRank;
import org.junit.jupiter.api.Test;

class PartyServiceTest {
  private static final UUID PARTY_ID = UUID.fromString("abf1a199-0be2-4bbc-a4ee-058789ccafcb");
  private static final UUID GUILD_ID = UUID.fromString("9b40f553-a7e6-4bde-b254-1b767e25d941");

  @Test
  void exposesNarrowClaimProfileWithoutLeakingPartyStorage() {
    var store = new InMemoryPartyStore();
    store.create(
        new Party(
            PARTY_ID,
            GUILD_ID,
            "Lantern Company",
            PartyRank.SILVER,
            List.of(member(1), member(2))));
    var service = new PartyService(store, ignored -> Optional.empty());

    assertThat(service.claimProfile(PARTY_ID))
        .isEqualTo(
            new PartyClaimProfile(PARTY_ID, GUILD_ID, "Lantern Company", PartyRank.SILVER, 2));
  }

  @Test
  void reportsUnknownPartyWhenBuildingClaimProfile() {
    var service = new PartyService(new InMemoryPartyStore(), ignored -> Optional.empty());

    assertThatThrownBy(() -> service.claimProfile(PARTY_ID)).isInstanceOf(PartyNotFound.class);
  }

  private static PartyMember member(long id) {
    return new PartyMember(new UUID(0, id), GUILD_ID, "Adventurer " + id, "SCOUT");
  }
}
