package org.javaquestline.guildboard.quest.domain;

public final class GuildQuestAttemptException extends RuntimeException {
  public enum Reason {
    ATTEMPT_NOT_FOUND("quest_attempt_not_found", "Quest attempt was not found"),
    ATTEMPT_ENDED("quest_attempt_ended", "Quest attempt has already ended");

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

  public GuildQuestAttemptException(Reason reason) {
    super(reason.detail);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}
