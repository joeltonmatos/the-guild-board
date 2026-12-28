package org.javaquestline.guildboard.party.adapter.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.javaquestline.guildboard.party.domain.PartyMember;

@Entity
@Table(name = "party_members")
class PartyMemberEntity {
  @Id
  @Column(name = "adventurer_id", nullable = false)
  private UUID adventurerId;

  @Column(name = "party_id", nullable = false)
  private UUID partyId;

  @Column(name = "name", nullable = false, length = 80)
  private String name;

  @Column(name = "character_class", nullable = false, length = 20)
  private String characterClass;

  @Column(name = "joined_order", nullable = false)
  private int joinedOrder;

  protected PartyMemberEntity() {}

  static PartyMemberEntity from(UUID partyId, PartyMember member, int joinedOrder) {
    var entity = new PartyMemberEntity();
    entity.adventurerId = member.adventurerId();
    entity.partyId = partyId;
    entity.name = member.name();
    entity.characterClass = member.characterClass();
    entity.joinedOrder = joinedOrder;
    return entity;
  }

  PartyMember toDomain(UUID guildId) {
    return new PartyMember(adventurerId, guildId, name, characterClass);
  }

  UUID partyId() {
    return partyId;
  }

  int joinedOrder() {
    return joinedOrder;
  }
}
