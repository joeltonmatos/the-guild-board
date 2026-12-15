package org.javaquestline.guildboard.quest.domain;

public final class QuestAvailabilityException extends RuntimeException {
  public enum Reason {
    INVALID_DEADLINE("Claim deadline must be in the future"),
    EXPIRED("Quest claim deadline has passed"),
    PARTY_LIMIT("A party can hold up to three active quests"),
    NOT_EDITABLE("A quest with an active attempt cannot be edited");

    private final String detail;

    Reason(String detail) {
      this.detail = detail;
    }
  }

  private final Reason reason;

  public QuestAvailabilityException(Reason reason) {
    super(reason.detail);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}
