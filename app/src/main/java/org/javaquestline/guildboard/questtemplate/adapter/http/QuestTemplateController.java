package org.javaquestline.guildboard.questtemplate.adapter.http;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;
import org.javaquestline.guildboard.questtemplate.application.QuestTemplateService;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Category;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Details;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Difficulty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@Profile("!test-memory")
@RequestMapping("/api/v2/quest-templates")
class QuestTemplateController {
  private static final Set<String> FIELDS =
      Set.of(
          "name",
          "description",
          "category",
          "suggestedTitle",
          "suggestedDescription",
          "defaultDifficulty",
          "defaultRewardGold",
          "tags");
  private static final Set<String> FILTERS = Set.of("category", "difficulty", "tag");
  private static final Pattern TAG = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
  private final QuestTemplateService templates;

  QuestTemplateController(QuestTemplateService templates) {
    this.templates = templates;
  }

  @PostMapping
  ResponseEntity<TemplateResponse> create(@RequestBody JsonNode body) {
    var created = templates.create(details(body, true));
    return ResponseEntity.created(URI.create("/api/v2/quest-templates/" + created.id()))
        .body(TemplateResponse.from(created));
  }

  @GetMapping("/{id}")
  TemplateResponse read(@PathVariable String id) {
    return TemplateResponse.from(templates.read(uuid(id)));
  }

  @GetMapping
  List<TemplateResponse> browse(@RequestParam MultiValueMap<String, String> filters) {
    filters.forEach(
        (key, values) -> {
          if (!FILTERS.contains(key) || values.size() != 1 || values.getFirst().isBlank()) {
            throw invalid("Invalid filter: " + key);
          }
        });
    var tag = filters.getFirst("tag");
    return templates
        .list(
            classification(Category.class, filters.getFirst("category")),
            classification(Difficulty.class, filters.getFirst("difficulty")),
            tag == null ? null : label(tag))
        .stream()
        .map(TemplateResponse::from)
        .toList();
  }

  @PatchMapping("/{id}")
  TemplateResponse patch(@PathVariable String id, @RequestBody JsonNode body) {
    return TemplateResponse.from(templates.edit(uuid(id), details(body, false)));
  }

  @PostMapping("/{id}/archive")
  TemplateResponse archive(@PathVariable String id, @RequestBody(required = false) byte[] body) {
    if (body != null && body.length > 0) {
      throw invalid("Archive does not take a request body");
    }
    return TemplateResponse.from(templates.archive(uuid(id)));
  }

  @ExceptionHandler(QuestTemplateService.NotFound.class)
  ProblemDetail notFound(QuestTemplateService.NotFound failure) {
    return problem(HttpStatus.NOT_FOUND, "quest_template_not_found", failure.getMessage());
  }

  @ExceptionHandler(QuestTemplateService.Archived.class)
  ProblemDetail archived(QuestTemplateService.Archived failure) {
    return problem(HttpStatus.CONFLICT, "quest_template_archived", failure.getMessage());
  }

  @ExceptionHandler({InvalidTemplateRequest.class, HttpMessageNotReadableException.class})
  ProblemDetail invalidRequest(Exception failure) {
    return problem(
        HttpStatus.BAD_REQUEST,
        "invalid_request",
        failure instanceof InvalidTemplateRequest
            ? failure.getMessage()
            : "A valid JSON object is required");
  }

  private static Details details(JsonNode body, boolean create) {
    if (!body.isObject() || body.isEmpty()) {
      throw invalid("A nonempty JSON object is required");
    }
    body.properties()
        .forEach(
            field -> {
              if (!FIELDS.contains(field.getKey()) || field.getValue().isNull()) {
                throw invalid("Invalid field: " + field.getKey());
              }
            });
    return new Details(
        text(body, "name", 80, create),
        text(body, "description", 1000, create),
        classification(Category.class, text(body, "category", 20, create)),
        text(body, "suggestedTitle", 120, create),
        text(body, "suggestedDescription", 1000, create),
        classification(Difficulty.class, text(body, "defaultDifficulty", 8, create)),
        gold(body.get("defaultRewardGold"), create),
        tags(body.get("tags"), create));
  }

  private static String text(JsonNode body, String field, int limit, boolean required) {
    var node = body.get(field);
    if (node == null && !required) {
      return null;
    }
    if (node == null || !node.isTextual()) {
      throw invalid(field + " must be a string");
    }
    var value = node.asText().strip();
    if (value.isEmpty() || value.length() > limit) {
      throw invalid(field + " must contain 1 to " + limit + " characters");
    }
    return value;
  }

  private static Integer gold(JsonNode value, boolean required) {
    if (value == null && !required) {
      return null;
    }
    if (value == null
        || !value.isIntegralNumber()
        || !value.canConvertToInt()
        || value.intValue() < 0) {
      throw invalid(
          "defaultRewardGold must be a whole number from 0 to " + QuestTemplate.MAX_REWARD_GOLD);
    }
    return value.intValue();
  }

  private static List<String> tags(JsonNode node, boolean create) {
    if (node == null) {
      return create ? List.of() : null;
    }
    if (!node.isArray() || node.size() > 10) {
      throw invalid("Tags must be an array with up to ten entries");
    }
    var tags =
        StreamSupport.stream(node.spliterator(), false)
            .map(
                item -> {
                  if (!item.isTextual()) {
                    throw invalid("Tags must be strings");
                  }
                  return label(item.asText());
                })
            .distinct()
            .sorted()
            .toList();
    if (tags.size() != node.size()) {
      throw invalid("Tags must be distinct");
    }
    return tags;
  }

  private static String label(String input) {
    var normalized = input.strip().toLowerCase(Locale.ROOT);
    if (normalized.length() > 40 || !TAG.matcher(normalized).matches()) {
      throw invalid("A tag must be a lowercase hyphenated label of up to 40 characters");
    }
    return normalized;
  }

  private static <T extends Enum<T>> T classification(Class<T> type, String input) {
    if (input == null) {
      return null;
    }
    try {
      return Enum.valueOf(type, input);
    } catch (IllegalArgumentException failure) {
      throw invalid("Invalid " + type.getSimpleName().toLowerCase(Locale.ROOT));
    }
  }

  private static UUID uuid(String value) {
    try {
      var parsed = UUID.fromString(value);
      if (parsed.toString().equalsIgnoreCase(value)) {
        return parsed;
      }
    } catch (IllegalArgumentException failure) {
      throw invalid("ID must be a UUID");
    }
    throw invalid("ID must be a UUID");
  }

  private static ProblemDetail problem(HttpStatus status, String code, String detail) {
    var problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty("code", code);
    return problem;
  }

  private static InvalidTemplateRequest invalid(String message) {
    return new InvalidTemplateRequest(message);
  }

  private static final class InvalidTemplateRequest extends RuntimeException {
    InvalidTemplateRequest(String message) {
      super(message);
    }
  }

  record TemplateResponse(
      UUID id,
      String name,
      String description,
      Category category,
      String suggestedTitle,
      String suggestedDescription,
      Difficulty defaultDifficulty,
      int defaultRewardGold,
      List<String> tags,
      boolean active,
      Instant createdAt,
      Instant updatedAt) {
    static TemplateResponse from(QuestTemplate template) {
      var detail = template.details();
      return new TemplateResponse(
          template.id(),
          detail.name(),
          detail.description(),
          detail.category(),
          detail.suggestedTitle(),
          detail.suggestedDescription(),
          detail.defaultDifficulty(),
          detail.defaultRewardGold(),
          detail.tags(),
          template.active(),
          template.createdAt(),
          template.updatedAt());
    }
  }
}
