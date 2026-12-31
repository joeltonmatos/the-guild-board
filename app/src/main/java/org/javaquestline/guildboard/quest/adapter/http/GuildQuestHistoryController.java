package org.javaquestline.guildboard.quest.adapter.http;

import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.GuildQuestService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v2/parties/{partyId}/quest-attempts")
class GuildQuestHistoryController {
  private final GuildQuestService quests;

  GuildQuestHistoryController(GuildQuestService quests) {
    this.quests = quests;
  }

  @GetMapping
  List<GuildQuestAttemptResponse> history(@PathVariable String partyId) {
    return quests.attemptsForParty(parseId(partyId)).stream()
        .map(GuildQuestAttemptResponse::from)
        .toList();
  }

  private static UUID parseId(String value) {
    try {
      var id = UUID.fromString(value);
      if (!id.toString().equalsIgnoreCase(value)) throw new IllegalArgumentException();
      return id;
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID must be a UUID");
    }
  }
}
