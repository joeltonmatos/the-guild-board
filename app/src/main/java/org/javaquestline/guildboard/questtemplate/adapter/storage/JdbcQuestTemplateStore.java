package org.javaquestline.guildboard.questtemplate.adapter.storage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.javaquestline.guildboard.questtemplate.application.QuestTemplateStore;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Category;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Details;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Difficulty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("!test-memory")
public class JdbcQuestTemplateStore implements QuestTemplateStore {
  private final JdbcClient jdbc;

  public JdbcQuestTemplateStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public QuestTemplate create(QuestTemplate template) {
    bind(
            jdbc.sql(
                """
        INSERT INTO quest_templates
          (id, name, description, category, suggested_title, suggested_description,
           default_difficulty, default_reward_gold, tags, active, created_at, updated_at)
        VALUES (:id, :name, :description, :category, :title, :suggestion, :difficulty,
                :gold, string_to_array(:tags, ','), :active, :createdAt, :updatedAt)
        """),
            template)
        .param("createdAt", OffsetDateTime.ofInstant(template.createdAt(), ZoneOffset.UTC))
        .update();
    return template;
  }

  @Override
  public Optional<QuestTemplate> find(UUID id) {
    return jdbc.sql("SELECT * FROM quest_templates WHERE id = :id")
        .param("id", id)
        .query(JdbcQuestTemplateStore::read)
        .optional();
  }

  @Override
  public List<QuestTemplate> listActive(Category category, Difficulty difficulty, String tag) {
    return jdbc.sql(
            """
        SELECT * FROM quest_templates
        WHERE active
          AND (CAST(:category AS text) IS NULL OR category = :category)
          AND (CAST(:difficulty AS text) IS NULL OR default_difficulty = :difficulty)
          AND (CAST(:tag AS text) IS NULL OR :tag = ANY(tags))
        ORDER BY created_at, id
        """)
        .param("category", category == null ? null : category.name())
        .param("difficulty", difficulty == null ? null : difficulty.name())
        .param("tag", tag)
        .query(JdbcQuestTemplateStore::read)
        .list();
  }

  @Override
  @Transactional
  public Optional<QuestTemplate> update(UUID id, UnaryOperator<QuestTemplate> change) {
    return jdbc.sql("SELECT * FROM quest_templates WHERE id = :id FOR UPDATE")
        .param("id", id)
        .query(JdbcQuestTemplateStore::read)
        .optional()
        .map(
            current -> {
              var updated = change.apply(current);
              if (!updated.equals(current)) {
                bind(
                        jdbc.sql(
                            """
                UPDATE quest_templates
                SET name = :name, description = :description, category = :category,
                    suggested_title = :title, suggested_description = :suggestion,
                    default_difficulty = :difficulty, default_reward_gold = :gold,
                    tags = string_to_array(:tags, ','), active = :active, updated_at = :updatedAt
                WHERE id = :id
                """),
                        updated)
                    .update();
              }
              return updated;
            });
  }

  private static JdbcClient.StatementSpec bind(
      JdbcClient.StatementSpec sql, QuestTemplate template) {
    var details = template.details();
    return sql.param("id", template.id())
        .param("name", details.name())
        .param("description", details.description())
        .param("category", details.category().name())
        .param("title", details.suggestedTitle())
        .param("suggestion", details.suggestedDescription())
        .param("difficulty", details.defaultDifficulty().name())
        .param("gold", details.defaultRewardGold())
        .param("tags", String.join(",", details.tags()))
        .param("active", template.active())
        .param("updatedAt", OffsetDateTime.ofInstant(template.updatedAt(), ZoneOffset.UTC));
  }

  private static QuestTemplate read(ResultSet row, int index) throws SQLException {
    return new QuestTemplate(
        row.getObject("id", UUID.class),
        new Details(
            row.getString("name"),
            row.getString("description"),
            Category.valueOf(row.getString("category")),
            row.getString("suggested_title"),
            row.getString("suggested_description"),
            Difficulty.valueOf(row.getString("default_difficulty")),
            row.getInt("default_reward_gold"),
            List.of((String[]) row.getArray("tags").getArray())),
        row.getBoolean("active"),
        row.getObject("created_at", OffsetDateTime.class).toInstant(),
        row.getObject("updated_at", OffsetDateTime.class).toInstant());
  }
}
