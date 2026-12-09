package org.javaquestline.guildboard.quest.domain;

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QuestTest {
  private final Quest open =
      Quest.post(
          UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941"),
          "The Bell",
          "Silence the bell",
          Instant.parse("2026-12-08T16:00:00Z"));

  @Test
  void claimCreatesANewStateAndPreservesPostingDetails() {
    var claimed = open.claim("The Lantern Company");
    assertThat(open.status()).isEqualTo(Quest.Status.OPEN);
    assertThat(open.claimedBy()).isNull();
    assertThat(claimed)
        .isEqualTo(
            new Quest(
                open.id(),
                open.title(),
                open.description(),
                open.createdAt(),
                Quest.Status.CLAIMED,
                "The Lantern Company"));
  }

  @Test
  void repeatsIncludingTheSamePartyCannotReplaceAClaim() {
    var claimed = open.claim("The Lantern Company");
    assertThatThrownBy(() -> claimed.claim("The Lantern Company"))
        .isInstanceOf(QuestAlreadyClaimed.class);
    assertThatThrownBy(() -> claimed.claim("The Stonebridge Circle"))
        .isInstanceOf(QuestAlreadyClaimed.class);
    assertThat(claimed.claimedBy()).isEqualTo("The Lantern Company");
  }

  @Test
  void statusAndClaimingPartyMustAgree() {
    assertThatThrownBy(() -> open.claim(" ")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                new Quest(
                    open.id(),
                    open.title(),
                    open.description(),
                    open.createdAt(),
                    Quest.Status.OPEN,
                    "A party"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
