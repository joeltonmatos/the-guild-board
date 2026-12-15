package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.OpenQuestFilter;
import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestReport;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/quests")
class QuestController {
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
            parseEnum(Quest.Difficulty.class, request.difficulty()));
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

  private static String optionalRegion(String region) {
    return region == null ? null : requiredLabel(region, "Region");
  }

  private static String requiredLabel(String raw, String field) {
    var value = raw.strip();
    if (value.isEmpty() || value.length() > 80) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, field + " must contain 1 to 80 characters");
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
