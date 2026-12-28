package org.javaquestline.guildboard.party.adapter.http;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.javaquestline.guildboard.party.application.PartyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v2/parties")
class PartyController {
  private final PartyService parties;

  PartyController(PartyService parties) {
    this.parties = parties;
  }

  @PostMapping
  ResponseEntity<PartyResponse> create(@Valid @RequestBody CreatePartyRequest request) {
    var party = parties.create(request.name(), parseId(request.founderAdventurerId()));
    return ResponseEntity.created(URI.create("/api/v2/parties/" + party.id()))
        .body(PartyResponse.from(party));
  }

  @GetMapping("/{id}")
  PartyResponse read(@PathVariable String id) {
    return PartyResponse.from(parties.read(parseId(id)));
  }

  @PutMapping("/{id}/rank")
  PartyResponse setRank(@PathVariable String id, @Valid @RequestBody SetPartyRankRequest request) {
    return PartyResponse.from(parties.setRank(parseId(id), request.rank()));
  }

  @PostMapping("/{id}/members")
  PartyResponse addMember(
      @PathVariable String id, @Valid @RequestBody AddPartyMemberRequest request) {
    return PartyResponse.from(parties.addMember(parseId(id), parseId(request.adventurerId())));
  }

  @DeleteMapping("/{id}/members/{adventurerId}")
  ResponseEntity<Void> removeMember(@PathVariable String id, @PathVariable String adventurerId) {
    parties.removeMember(parseId(id), parseId(adventurerId));
    return ResponseEntity.noContent().build();
  }

  private UUID parseId(String value) {
    try {
      var parsed = UUID.fromString(value);
      if (!parsed.toString().equalsIgnoreCase(value)) throw new IllegalArgumentException();
      return parsed;
    } catch (IllegalArgumentException exception) {
      throw new InvalidPartyRequest("Party and adventurer IDs must be UUIDs");
    }
  }
}
