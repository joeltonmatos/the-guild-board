package org.javaquestline.guildboard.questtemplate.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Category;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Difficulty;

public interface QuestTemplateStore {
  QuestTemplate create(QuestTemplate template);

  Optional<QuestTemplate> find(UUID id);

  List<QuestTemplate> listActive(Category category, Difficulty difficulty, String tag);

  Optional<QuestTemplate> update(UUID id, UnaryOperator<QuestTemplate> change);
}
