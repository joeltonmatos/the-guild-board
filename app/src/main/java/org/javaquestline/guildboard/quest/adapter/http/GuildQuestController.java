package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.GuildQuestService;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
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
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/v2/quests")
class GuildQuestController {
  private final GuildQuestService quests;

  GuildQuestController(GuildQuestService quests) {
    this.quests = quests;
  }

  @PostMapping
  ResponseEntity<GuildQuestResponse> post(@Valid @RequestBody PostGuildQuestRequest request) {
    var quest =
        quests.post(
            request.title(),
            request.description(),
            parseDifficulty(request.difficulty()),
            request.rewardGold(),
            request.region(),
            parseDeadline(request.claimDeadline()),
            request.prize());
    return ResponseEntity.created(URI.create("/api/v2/quests/" + quest.id()))
        .body(GuildQuestResponse.from(quest));
  }

  @GetMapping
  List<GuildQuestResponse> browse(
      @RequestParam(required = false) String region,
      @RequestParam(required = false) String difficulty) {
    return quests.browse(parseRegionFilter(region), parseOptionalDifficulty(difficulty)).stream()
        .map(GuildQuestResponse::from)
        .toList();
  }

  @GetMapping("/{id}")
  GuildQuestResponse read(@PathVariable String id) {
    return GuildQuestResponse.from(quests.read(parseId(id)));
  }

  @PostMapping("/{id}/claim")
  ResponseEntity<GuildQuestResponse> claim(
      @PathVariable String id, @Valid @RequestBody ClaimGuildQuestRequest request) {
    return ResponseEntity.ok(GuildQuestResponse.from(quests.claim(parseId(id), request.partyId())));
  }

  @PostMapping("/{id}/attempts/{attemptId}/release")
  ResponseEntity<GuildQuestResponse> release(
      @PathVariable String id, @PathVariable String attemptId) {
    return ResponseEntity.ok(
        GuildQuestResponse.from(quests.release(parseId(id), parseId(attemptId))));
  }

  private static GuildQuest.Difficulty parseDifficulty(String value) {
    try {
      return GuildQuest.Difficulty.valueOf(value.strip());
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid quest difficulty");
    }
  }

  private static GuildQuest.Difficulty parseOptionalDifficulty(String value) {
    return value == null ? null : parseDifficulty(value);
  }

  private static String parseRegionFilter(String region) {
    if (region == null) return null;
    var trimmed = region.strip();
    if (trimmed.isEmpty() || trimmed.length() > 80) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid region filter");
    }
    return trimmed;
  }

  private static UUID parseId(String id) {
    try {
      var parsed = UUID.fromString(id);
      if (!parsed.toString().equalsIgnoreCase(id)) throw new IllegalArgumentException();
      return parsed;
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID must be a UUID");
    }
  }

  private static Instant parseDeadline(JsonNode value) {
    if (value == null || value.isNull()) return null;
    if (!value.isString()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Claim deadline must be a timestamp with an offset");
    }
    try {
      return OffsetDateTime.parse(value.stringValue().strip()).toInstant();
    } catch (DateTimeParseException exception) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Claim deadline must be a timestamp with an offset");
    }
  }
}
