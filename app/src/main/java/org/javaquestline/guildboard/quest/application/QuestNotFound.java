package org.javaquestline.guildboard.quest.application;

public final class QuestNotFound extends RuntimeException {
  public QuestNotFound() {
    super("Quest was not found");
  }
}
