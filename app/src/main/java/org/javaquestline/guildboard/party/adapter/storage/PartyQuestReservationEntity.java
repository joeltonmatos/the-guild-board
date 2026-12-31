package org.javaquestline.guildboard.party.adapter.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "party_quest_reservations")
class PartyQuestReservationEntity {
  @Id
  @Column(name = "attempt_id", nullable = false)
  private UUID attemptId;

  @Column(name = "party_id", nullable = false)
  private UUID partyId;

  protected PartyQuestReservationEntity() {}

  static PartyQuestReservationEntity from(UUID partyId, UUID attemptId) {
    var reservation = new PartyQuestReservationEntity();
    reservation.partyId = partyId;
    reservation.attemptId = attemptId;
    return reservation;
  }
}
