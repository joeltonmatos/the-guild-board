package org.javaquestline.guildboard.party.adapter.storage;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.party.application.PartyClaimProfile;
import org.javaquestline.guildboard.party.application.PartyNotFound;
import org.javaquestline.guildboard.party.application.PartyStore;
import org.javaquestline.guildboard.party.domain.AdventurerAlreadyInParty;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyMember;
import org.javaquestline.guildboard.party.domain.PartyQuestCapacityReached;
import org.javaquestline.guildboard.party.domain.PartyRank;
import org.javaquestline.guildboard.party.domain.PartyRosterLocked;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Transactional(isolation = Isolation.READ_COMMITTED, timeout = 15)
public class JpaPartyStore implements PartyStore {
  private final EntityManager entities;

  public JpaPartyStore(EntityManager entities) {
    this.entities = entities;
  }

  @Override
  public Party create(Party party) {
    entities.persist(PartyEntity.from(party));
    entities.flush();
    var founder = party.members().getFirst();
    if (insertMember(party.id(), founder, 1) == 0) {
      throw new AdventurerAlreadyInParty(founder.adventurerId());
    }
    return party;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Party> findById(UUID id) {
    return Optional.ofNullable(entities.find(PartyEntity.class, id)).map(this::toDomain);
  }

  @Override
  public PartyClaimProfile lockForQuestClaim(UUID id) {
    var entity = entities.find(PartyEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
    if (entity == null) throw new PartyNotFound(id);
    var party = toDomain(entity);
    return new PartyClaimProfile(
        party.id(), party.guildId(), party.name(), party.rank(), party.members().size());
  }

  @Override
  public int activeQuestAttemptCount(UUID partyId) {
    return entities
        .createQuery(
            "select count(r) from PartyQuestReservationEntity r where r.partyId = :partyId",
            Long.class)
        .setParameter("partyId", partyId)
        .getSingleResult()
        .intValue();
  }

  @Override
  public void reserveQuestAttempt(UUID partyId, UUID attemptId) {
    if (entities.find(PartyEntity.class, partyId, LockModeType.PESSIMISTIC_WRITE) == null) {
      throw new PartyNotFound(partyId);
    }
    if (activeQuestAttemptCount(partyId) >= 3) throw new PartyQuestCapacityReached();
    entities.persist(PartyQuestReservationEntity.from(partyId, attemptId));
  }

  @Override
  public void releaseQuestAttempt(UUID partyId, UUID attemptId) {
    if (entities.find(PartyEntity.class, partyId, LockModeType.PESSIMISTIC_WRITE) == null) {
      throw new PartyNotFound(partyId);
    }
    var removed =
        entities
            .createNativeQuery(
                "DELETE FROM party_quest_reservations WHERE party_id = :partyId AND attempt_id = :attemptId")
            .setParameter("partyId", partyId)
            .setParameter("attemptId", attemptId)
            .executeUpdate();
    if (removed != 1)
      throw new IllegalStateException("Active party quest reservation was not found");
  }

  @Override
  public Optional<Party> addMember(UUID partyId, PartyMember member) {
    var entity = entities.find(PartyEntity.class, partyId, LockModeType.PESSIMISTIC_WRITE);
    if (entity == null) return Optional.empty();
    requireMutableRoster(partyId);

    var party = toDomain(entity);
    var updated = party.addMember(member);
    if (updated == party) return Optional.of(party);

    var lastOrder =
        entities
            .createQuery(
                "select max(m.joinedOrder) from PartyMemberEntity m where m.partyId = :partyId",
                Integer.class)
            .setParameter("partyId", partyId)
            .getSingleResult();
    var nextOrder = lastOrder == null ? 1 : lastOrder + 1;
    if (insertMember(partyId, member, nextOrder) == 0) {
      throw new AdventurerAlreadyInParty(member.adventurerId());
    }
    return Optional.of(toDomain(entity));
  }

  @Override
  public void removeMember(UUID partyId, UUID adventurerId) {
    var entity = entities.find(PartyEntity.class, partyId, LockModeType.PESSIMISTIC_WRITE);
    if (entity == null) throw new PartyNotFound(partyId);
    requireMutableRoster(partyId);
    var party = toDomain(entity);
    party.removeMember(adventurerId);
    entities
        .createNativeQuery(
            "DELETE FROM party_members WHERE party_id = :partyId AND adventurer_id = :adventurerId")
        .setParameter("partyId", partyId)
        .setParameter("adventurerId", adventurerId)
        .executeUpdate();
  }

  @Override
  public Optional<Party> updateRank(UUID partyId, PartyRank rank) {
    var entity = entities.find(PartyEntity.class, partyId, LockModeType.PESSIMISTIC_WRITE);
    if (entity == null) return Optional.empty();
    entity.changeRank(rank);
    return Optional.of(toDomain(entity));
  }

  private int insertMember(UUID partyId, PartyMember member, int joinedOrder) {
    return entities
        .createNativeQuery(
            """
            INSERT INTO party_members (adventurer_id, party_id, name, character_class, joined_order)
            VALUES (:adventurerId, :partyId, :name, :characterClass, :joinedOrder)
            ON CONFLICT (adventurer_id) DO NOTHING
            """)
        .setParameter("adventurerId", member.adventurerId())
        .setParameter("partyId", partyId)
        .setParameter("name", member.name())
        .setParameter("characterClass", member.characterClass())
        .setParameter("joinedOrder", joinedOrder)
        .executeUpdate();
  }

  private void requireMutableRoster(UUID partyId) {
    if (activeQuestAttemptCount(partyId) > 0) throw new PartyRosterLocked(partyId);
  }

  private Party toDomain(PartyEntity entity) {
    List<PartyMember> members =
        entities
            .createQuery(
                "select m from PartyMemberEntity m where m.partyId = :partyId order by m.joinedOrder",
                PartyMemberEntity.class)
            .setParameter("partyId", entity.id())
            .getResultList()
            .stream()
            .map(member -> member.toDomain(entity.guildId()))
            .toList();
    return entity.toDomain(members);
  }
}
