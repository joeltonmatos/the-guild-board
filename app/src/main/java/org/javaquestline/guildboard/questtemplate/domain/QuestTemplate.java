package org.javaquestline.guildboard.questtemplate.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record QuestTemplate(
    UUID id, Details details, boolean active, Instant createdAt, Instant updatedAt) {
  public static final int MAX_REWARD_GOLD = Integer.MAX_VALUE;

  public enum Category {
    EXPLORATION,
    INVESTIGATION,
    HUNTING,
    RESCUE,
    ESCORT,
    DELIVERY,
    DEFENSE,
    RECOVERY,
    DIPLOMACY,
    CRAFTING
  }

  public enum Difficulty {
    EASY,
    MODERATE,
    HARD
  }

  public record Details(
      String name,
      String description,
      Category category,
      String suggestedTitle,
      String suggestedDescription,
      Difficulty defaultDifficulty,
      Integer defaultRewardGold,
      List<String> tags) {
    public Details {
      if (defaultRewardGold != null && defaultRewardGold < 0) {
        throw new IllegalArgumentException("Gold cannot be negative");
      }
      tags = tags == null ? null : List.copyOf(tags);
    }
  }

  public QuestTemplate edit(Details patch, Instant now) {
    var updated =
        new Details(
            retain(patch.name(), details.name()),
            retain(patch.description(), details.description()),
            retain(patch.category(), details.category()),
            retain(patch.suggestedTitle(), details.suggestedTitle()),
            retain(patch.suggestedDescription(), details.suggestedDescription()),
            retain(patch.defaultDifficulty(), details.defaultDifficulty()),
            retain(patch.defaultRewardGold(), details.defaultRewardGold()),
            retain(patch.tags(), details.tags()));
    return details.equals(updated) ? this : new QuestTemplate(id, updated, true, createdAt, now);
  }

  public QuestTemplate archive(Instant now) {
    return new QuestTemplate(id, details, false, createdAt, now);
  }

  private static <T> T retain(T replacement, T current) {
    return replacement == null ? current : replacement;
  }
}
