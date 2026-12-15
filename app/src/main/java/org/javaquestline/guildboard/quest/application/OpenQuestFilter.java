package org.javaquestline.guildboard.quest.application;

import org.javaquestline.guildboard.quest.domain.Quest.Difficulty;

public record OpenQuestFilter(String region, Difficulty difficulty) {
  public static final OpenQuestFilter ALL = new OpenQuestFilter(null, null);
}
