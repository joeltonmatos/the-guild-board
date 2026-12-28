package org.javaquestline.guildboard.guild.adapter.http;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.guild.application.GuildService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v2")
public class GuildController {
  private final GuildService guilds;

  public GuildController(GuildService guilds) {
    this.guilds = guilds;
  }

  @GetMapping("/guild")
  GuildResponse readGuild() {
    return GuildResponse.from(guilds.readConfiguredGuild());
  }

  @GetMapping("/adventurer-classes")
  List<AdventurerClassResponse> listClasses() {
    return guilds.listClasses().stream().map(AdventurerClassResponse::from).toList();
  }

  @PostMapping("/adventurers")
  ResponseEntity<AdventurerResponse> registerAdventurer(
      @Valid @RequestBody RegisterAdventurerRequest request) {
    var adventurer =
        guilds.registerAdventurer(request.name(), request.characterClass(), request.description());
    return ResponseEntity.created(URI.create("/api/v2/adventurers/" + adventurer.id()))
        .body(AdventurerResponse.from(adventurer));
  }

  @GetMapping("/adventurers/{id}")
  AdventurerResponse readAdventurer(@PathVariable String id) {
    return AdventurerResponse.from(guilds.readAdventurer(parseId(id)));
  }

  private UUID parseId(String id) {
    try {
      var parsed = UUID.fromString(id);
      if (!parsed.toString().equalsIgnoreCase(id)) {
        throw new IllegalArgumentException();
      }
      return parsed;
    } catch (IllegalArgumentException exception) {
      throw new InvalidAdventurerRequest("Adventurer ID must be a UUID");
    }
  }
}
