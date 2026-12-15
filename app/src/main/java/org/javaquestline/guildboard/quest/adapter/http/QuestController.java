package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.javaquestline.guildboard.quest.application.OpenQuestFilter;
import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestEdit;
import org.javaquestline.guildboard.quest.domain.QuestReport;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/v1/quests")
class QuestController {
  private static final Set<String> EDITABLE_FIELDS =
      Set.of("title", "description", "region", "difficulty", "claimDeadline", "prize");
  private final QuestService quests;

  QuestController(QuestService quests) {
    this.quests = quests;
  }

  @PostMapping
  ResponseEntity<QuestResponse> post(@Valid @RequestBody PostQuestRequest request) {
    var quest =
        quests.post(
            request.title(),
            request.description(),
            optionalRegion(request.region()),
            parseEnum(Quest.Difficulty.class, request.difficulty()),
            parseDeadline(optionalText(request.claimDeadline())),
            optionalPrize(optionalText(request.prize())));
    return ResponseEntity.created(URI.create("/api/v1/quests/" + quest.id()))
        .body(QuestResponse.from(quest));
  }

  @GetMapping
  List<QuestResponse> browse(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String region,
      @RequestParam(required = false) String difficulty) {
    if (status != null && !status.equals("OPEN")) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only OPEN status is supported");
    }
    var filter =
        new OpenQuestFilter(optionalRegion(region), parseEnum(Quest.Difficulty.class, difficulty));
    return quests.browseOpen(filter).stream().map(QuestResponse::from).toList();
  }

  @GetMapping("/{id}")
  QuestResponse read(@PathVariable String id) {
    return QuestResponse.from(quests.read(parseId(id)));
  }

  @PatchMapping("/{id}")
  QuestResponse edit(@PathVariable String id, @RequestBody JsonNode body) {
    if (!body.isObject()
        || body.size() == 0
        || EDITABLE_FIELDS.stream().filter(body::has).count() != body.size()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Supply only editable quest fields");
    }
    var edit =
        new QuestEdit(
            editField(body, "title", value -> requiredLabel(value, "Title", 120)),
            editField(body, "description", value -> requiredLabel(value, "Description", 1000)),
            editField(body, "region", QuestController::optionalRegion),
            editField(body, "difficulty", value -> parseEnum(Quest.Difficulty.class, value)),
            editField(body, "claimDeadline", QuestController::parseDeadline),
            editField(body, "prize", QuestController::optionalPrize));
    return QuestResponse.from(quests.edit(parseId(id), edit));
  }

  @PostMapping("/{id}/claim")
  QuestResponse claim(@PathVariable String id, @Valid @RequestBody ClaimQuestRequest request) {
    return QuestResponse.from(quests.claim(parseId(id), request.partyName()));
  }

  @GetMapping("/claimed")
  List<QuestResponse> claimed(@RequestParam String partyName) {
    return quests.browseClaimed(requiredLabel(partyName, "Party name")).stream()
        .map(QuestResponse::from)
        .toList();
  }

  @PostMapping("/{id}/attempts/{attemptId}/release")
  QuestResponse release(@PathVariable String id, @PathVariable String attemptId) {
    return QuestResponse.from(quests.release(parseId(id), parseId(attemptId)));
  }

  @PostMapping("/{id}/attempts/{attemptId}/report")
  ResponseEntity<QuestReportResponse> recordReport(
      @PathVariable String id,
      @PathVariable String attemptId,
      @Valid @RequestBody QuestReportRequest request) {
    var report =
        quests.recordReport(
            parseId(id),
            parseId(attemptId),
            parseEnum(QuestReport.Outcome.class, request.outcome()),
            request.account());
    return ResponseEntity.created(
            URI.create(
                "/api/v1/quests/"
                    + report.questId()
                    + "/attempts/"
                    + report.attemptId()
                    + "/report"))
        .body(QuestReportResponse.from(report));
  }

  @GetMapping("/{id}/attempts/{attemptId}/report")
  QuestReportResponse readReport(@PathVariable String id, @PathVariable String attemptId) {
    return QuestReportResponse.from(quests.readReport(parseId(id), parseId(attemptId)));
  }

  private static <T> QuestEdit.Field<T> editField(
      JsonNode body, String name, Function<String, T> parse) {
    if (!body.has(name)) return new QuestEdit.Field<>(false, null);
    return new QuestEdit.Field<>(true, parse.apply(optionalText(body.get(name))));
  }

  private static String optionalText(JsonNode node) {
    if (node == null || node.isNull()) return null;
    if (!node.isTextual())
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field must be a string");
    return node.asText();
  }

  private static Instant parseDeadline(String value) {
    if (value == null) return null;
    try {
      return OffsetDateTime.parse(value.strip()).toInstant();
    } catch (DateTimeParseException exception) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Claim deadline must be a timestamp with an offset");
    }
  }

  private static String optionalPrize(String prize) {
    return prize == null ? null : requiredLabel(prize, "Prize", 200);
  }

  private static String optionalRegion(String region) {
    return region == null ? null : requiredLabel(region, "Region");
  }

  private static String requiredLabel(String raw, String field) {
    return requiredLabel(raw, field, 80);
  }

  private static String requiredLabel(String raw, String field, int maxLength) {
    var value = raw == null ? "" : raw.strip();
    if (value.isEmpty() || value.length() > maxLength) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, field + " must contain 1 to " + maxLength + " characters");
    }
    return value;
  }

  private static <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
    if (value == null) return null;
    try {
      return Enum.valueOf(type, value);
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid " + type.getSimpleName());
    }
  }

  private UUID parseId(String id) {
    try {
      var parsed = UUID.fromString(id);
      if (!parsed.toString().equalsIgnoreCase(id)) {
        throw new IllegalArgumentException();
      }
      return parsed;
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID must be a UUID");
    }
  }
}
