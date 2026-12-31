package org.javaquestline.guildboard.quest.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GuildQuestTest {
  private static final UUID QUEST_ID = UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941");
  private static final UUID GUILD_ID = UUID.fromString("9b40f553-a7e6-4bde-b254-1b767e25d941");
  private static final Instant CREATED_AT = Instant.parse("2026-12-28T10:00:00Z");

  @Test
  void createsGuildQuestWithItsPublicationFields() {
    var deadline = CREATED_AT.plusSeconds(3_600);
    var quest =
        new GuildQuest(
            QUEST_ID,
            GUILD_ID,
            "The Bell",
            "Silence the bell",
            GuildQuest.Difficulty.EASY,
            125,
            CREATED_AT,
            "Northreach",
            deadline,
            "A pouch of silver");

    assertThat(quest.id()).isEqualTo(QUEST_ID);
    assertThat(quest.issuerGuildId()).isEqualTo(GUILD_ID);
    assertThat(quest.title()).isEqualTo("The Bell");
    assertThat(quest.description()).isEqualTo("Silence the bell");
    assertThat(quest.difficulty()).isEqualTo(GuildQuest.Difficulty.EASY);
    assertThat(quest.rewardGold()).isEqualTo(125);
    assertThat(quest.createdAt()).isEqualTo(CREATED_AT);
    assertThat(quest.region()).isEqualTo("Northreach");
    assertThat(quest.claimDeadline()).isEqualTo(deadline);
    assertThat(quest.prize()).isEqualTo("A pouch of silver");
  }

  @Test
  void requiresAllIdentityAndPublicationValues() {
    assertThatThrownBy(
            () ->
                newQuest(
                    null,
                    GUILD_ID,
                    "The Bell",
                    "Silence the bell",
                    GuildQuest.Difficulty.EASY,
                    0,
                    CREATED_AT))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(
            () ->
                newQuest(
                    QUEST_ID,
                    null,
                    "The Bell",
                    "Silence the bell",
                    GuildQuest.Difficulty.EASY,
                    0,
                    CREATED_AT))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(
            () ->
                newQuest(
                    QUEST_ID,
                    GUILD_ID,
                    null,
                    "Silence the bell",
                    GuildQuest.Difficulty.EASY,
                    0,
                    CREATED_AT))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(
            () ->
                newQuest(
                    QUEST_ID,
                    GUILD_ID,
                    "The Bell",
                    null,
                    GuildQuest.Difficulty.EASY,
                    0,
                    CREATED_AT))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(
            () -> newQuest(QUEST_ID, GUILD_ID, "The Bell", "Silence the bell", null, 0, CREATED_AT))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(
            () ->
                newQuest(
                    QUEST_ID,
                    GUILD_ID,
                    "The Bell",
                    "Silence the bell",
                    GuildQuest.Difficulty.EASY,
                    0,
                    null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void rejectsBlankRequiredText() {
    assertThatThrownBy(
            () ->
                newQuest(
                    QUEST_ID,
                    GUILD_ID,
                    "  ",
                    "Silence the bell",
                    GuildQuest.Difficulty.EASY,
                    0,
                    CREATED_AT))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                newQuest(
                    QUEST_ID,
                    GUILD_ID,
                    "The Bell",
                    " \t ",
                    GuildQuest.Difficulty.EASY,
                    0,
                    CREATED_AT))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsNegativeReward() {
    assertThatThrownBy(
            () ->
                newQuest(
                    QUEST_ID,
                    GUILD_ID,
                    "The Bell",
                    "Silence the bell",
                    GuildQuest.Difficulty.EASY,
                    -1,
                    CREATED_AT))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static GuildQuest newQuest(
      UUID id,
      UUID issuerGuildId,
      String title,
      String description,
      GuildQuest.Difficulty difficulty,
      int rewardGold,
      Instant createdAt) {
    return new GuildQuest(
        id, issuerGuildId, title, description, difficulty, rewardGold, createdAt, null, null, null);
  }
}
