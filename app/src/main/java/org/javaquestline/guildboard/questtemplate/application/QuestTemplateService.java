package org.javaquestline.guildboard.questtemplate.application;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Category;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Details;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Difficulty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!test-memory")
public class QuestTemplateService {
  private final QuestTemplateStore store;
  private final Clock clock = Clock.tick(Clock.systemUTC(), Duration.ofNanos(1000));

  public QuestTemplateService(QuestTemplateStore store) {
    this.store = store;
  }

  public QuestTemplate create(Details details) {
    var now = clock.instant();
    return store.create(new QuestTemplate(UUID.randomUUID(), details, true, now, now));
  }

  public QuestTemplate read(UUID id) {
    return store.find(id).orElseThrow(NotFound::new);
  }

  public List<QuestTemplate> list(Category category, Difficulty difficulty, String tag) {
    return store.listActive(category, difficulty, tag);
  }

  public QuestTemplate edit(UUID id, Details details) {
    return store
        .update(id, current -> requireActive(current).edit(details, clock.instant()))
        .orElseThrow(NotFound::new);
  }

  public QuestTemplate archive(UUID id) {
    return store
        .update(id, current -> requireActive(current).archive(clock.instant()))
        .orElseThrow(NotFound::new);
  }

  private static QuestTemplate requireActive(QuestTemplate template) {
    if (!template.active()) {
      throw new Archived();
    }
    return template;
  }

  public static final class NotFound extends RuntimeException {
    public NotFound() {
      super("Quest template was not found");
    }
  }

  public static final class Archived extends RuntimeException {
    public Archived() {
      super("Quest template is archived");
    }
  }
}
