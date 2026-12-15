package org.javaquestline.guildboard.quest.domain;

public final class QuestHistoryException extends RuntimeException {
  public enum Reason {
    ATTEMPT_NOT_FOUND("Quest attempt not found"),
    ATTEMPT_ENDED("Quest attempt has already ended"),
    ATTEMPT_ACTIVE("Release the quest attempt before reporting"),
    REPORT_EXISTS("Quest attempt already has a report"),
    REPORT_NOT_FOUND("Quest attempt report not found");

    private final String detail;

    Reason(String detail) {
      this.detail = detail;
    }
  }

  private final Reason reason;

  public QuestHistoryException(Reason reason) {
    super(reason.detail);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}
