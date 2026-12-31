package org.javaquestline.guildboard.quest.domain;

public final class GuildQuestClaimException extends RuntimeException {
  public enum Reason {
    QUEST_ALREADY_CLAIMED("quest_already_claimed", "Quest already has an active attempt"),
    QUEST_EXPIRED("quest_expired", "Quest claim deadline has passed"),
    PARTY_NOT_ELIGIBLE("party_not_eligible", "Party does not meet the quest roster requirements"),
    PARTY_RANK_INSUFFICIENT("party_rank_insufficient", "Party rank is too low for this quest"),
    PARTY_QUEST_LIMIT_REACHED(
        "party_quest_limit_reached", "Party already has three active quest attempts");

    private final String code;
    private final String detail;

    Reason(String code, String detail) {
      this.code = code;
      this.detail = detail;
    }

    public String code() {
      return code;
    }
  }

  private final Reason reason;

  public GuildQuestClaimException(Reason reason) {
    super(reason.detail);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}
