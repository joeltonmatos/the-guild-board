package org.javaquestline.guildboard.quest.domain;

public final class QuestAlreadyClaimed extends RuntimeException {
  public QuestAlreadyClaimed() {
    super("Quest already has a claiming party");
  }
}
