package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.QuestService;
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
    var quest = quests.post(request.title(), request.description());
    return ResponseEntity.created(URI.create("/api/v1/quests/" + quest.id()))
        .body(QuestResponse.from(quest));
  }

  @GetMapping
  List<QuestResponse> browse(@RequestParam(required = false) String status) {
    if (status != null && !status.equals("OPEN")) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only OPEN status is supported");
    }
    return quests.browseOpen().stream().map(QuestResponse::from).toList();
  }

  @GetMapping("/{id}")
  QuestResponse read(@PathVariable String id) {
    return QuestResponse.from(quests.read(parseId(id)));
  }

  @PostMapping("/{id}/claim")
  QuestResponse claim(@PathVariable String id, @Valid @RequestBody ClaimQuestRequest request) {
    return QuestResponse.from(quests.claim(parseId(id), request.partyName()));
  }

  private UUID parseId(String id) {
    try {
      var parsed = UUID.fromString(id);
      if (!parsed.toString().equalsIgnoreCase(id)) {
        throw new IllegalArgumentException();
      }
      return parsed;
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quest ID must be a UUID");
    }
  }
}
