package org.javaquestline.guildboard.party.adapter.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyMember;
import org.javaquestline.guildboard.party.domain.PartyRank;

@Entity
@Table(name = "parties")
class PartyEntity {
  @Id
  @Column(name = "id", nullable = false)
  private UUID id;

  @Column(name = "guild_id", nullable = false)
  private UUID guildId;

  @Column(name = "name", nullable = false, length = 80)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(name = "party_rank", nullable = false, length = 16)
  private PartyRank rank;

  protected PartyEntity() {}

  static PartyEntity from(Party party) {
    var entity = new PartyEntity();
    entity.id = party.id();
    entity.guildId = party.guildId();
    entity.name = party.name();
    entity.rank = party.rank();
    return entity;
  }

  Party toDomain(List<PartyMember> members) {
    return new Party(id, guildId, name, rank, members);
  }

  void changeRank(PartyRank updatedRank) {
    rank = updatedRank;
  }

  UUID id() {
    return id;
  }

  UUID guildId() {
    return guildId;
  }
}
