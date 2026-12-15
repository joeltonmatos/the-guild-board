package org.javaquestline.guildboard.quest.application;

import static org.assertj.core.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.javaquestline.guildboard.quest.adapter.storage.InMemoryQuestStore;
import org.javaquestline.guildboard.quest.domain.QuestAvailabilityException;
import org.javaquestline.guildboard.quest.domain.QuestReport;
import org.junit.jupiter.api.Test;

class QuestServiceTest {
  @Test
  void postingUsesTheServerClockAndIdSource() {
    var id = UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941");
    var now = Instant.parse("2026-12-08T16:00:00Z");
    var service =
        new QuestService(new InMemoryQuestStore(), Clock.fixed(now, ZoneOffset.UTC), () -> id);
    var quest = service.post("The Bell", "Silence the bell");
    assertThat(quest.id()).isEqualTo(id);
    assertThat(quest.createdAt()).isEqualTo(now);
    assertThat(service.read(id)).isEqualTo(quest);
    assertThat(service.browseOpen()).containsExactly(quest);
  }

  @Test
  void checksDeadlineAtMicrosecondBoundaryWithoutEndingAnActiveAttempt() {
    var deadline = Instant.parse("2026-12-08T16:00:00Z");
    var store = new InMemoryQuestStore();
    var before = serviceAt(store, deadline.minusNanos(1000));
    var claimed = before.post("First", "Claim before expiration", null, null, deadline, null);
    var open =
        before.post("Second", "Wait for expiration", null, null, deadline.plusNanos(999), null);
    var attempt = before.claim(claimed.id(), "Lantern Company").activeAttempt();
    assertThat(before.browseOpen()).containsExactly(open);
    var at = serviceAt(store, deadline);
    assertThat(at.browseOpen()).isEmpty();
    assertThat(at.read(open.id()).claimDeadline()).isEqualTo(deadline);
    assertExpired(at, open.id());
    var after = serviceAt(store, deadline.plusSeconds(1));
    assertExpired(after, open.id());
    assertThat(after.browseClaimed("Lantern Company")).hasSize(1);
    after.release(claimed.id(), attempt.id());
    assertThat(
            after
                .recordReport(claimed.id(), attempt.id(), QuestReport.Outcome.SUCCESS, "Done")
                .attemptId())
        .isEqualTo(attempt.id());
    assertThat(after.browseOpen()).isEmpty();
  }

  private QuestService serviceAt(QuestStore store, Instant time) {
    return new QuestService(store, Clock.fixed(time, ZoneOffset.UTC), UUID::randomUUID);
  }

  private void assertExpired(QuestService service, UUID id) {
    assertThatThrownBy(() -> service.claim(id, "Another Party"))
        .isInstanceOfSatisfying(
            QuestAvailabilityException.class,
            e -> assertThat(e.reason()).isEqualTo(QuestAvailabilityException.Reason.EXPIRED));
  }
}
