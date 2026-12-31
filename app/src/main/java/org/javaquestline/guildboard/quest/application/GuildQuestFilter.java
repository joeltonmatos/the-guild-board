package org.javaquestline.guildboard.quest.application;

import org.javaquestline.guildboard.quest.domain.GuildQuest.Difficulty;

public record GuildQuestFilter(String region, Difficulty difficulty) {
  public static final GuildQuestFilter ALL = new GuildQuestFilter(null, null);
}
