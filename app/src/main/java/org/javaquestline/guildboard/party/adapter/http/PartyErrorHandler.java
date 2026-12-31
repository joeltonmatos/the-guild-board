package org.javaquestline.guildboard.party.adapter.http;

import org.javaquestline.guildboard.party.application.PartyAdventurerNotFound;
import org.javaquestline.guildboard.party.application.PartyNotFound;
import org.javaquestline.guildboard.party.domain.AdventurerAlreadyInParty;
import org.javaquestline.guildboard.party.domain.AdventurerNotInPartyGuild;
import org.javaquestline.guildboard.party.domain.PartyMemberNotFound;
import org.javaquestline.guildboard.party.domain.PartyRequiresMember;
import org.javaquestline.guildboard.party.domain.PartyRosterFull;
import org.javaquestline.guildboard.party.domain.PartyRosterLocked;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice(assignableTypes = PartyController.class)
class PartyErrorHandler extends ResponseEntityExceptionHandler {
  @ExceptionHandler({PartyAdventurerNotFound.class, AdventurerNotInPartyGuild.class})
  ResponseEntity<Object> adventurerNotFound(RuntimeException exception) {
    return error(HttpStatus.NOT_FOUND, "adventurer_not_found", exception.getMessage());
  }

  @ExceptionHandler(PartyNotFound.class)
  ResponseEntity<Object> partyNotFound(PartyNotFound exception) {
    return error(HttpStatus.NOT_FOUND, "party_not_found", exception.getMessage());
  }

  @ExceptionHandler(PartyMemberNotFound.class)
  ResponseEntity<Object> partyMemberNotFound(PartyMemberNotFound exception) {
    return error(HttpStatus.NOT_FOUND, "party_member_not_found", exception.getMessage());
  }

  @ExceptionHandler(InvalidPartyRequest.class)
  ResponseEntity<Object> invalidRequest(InvalidPartyRequest exception) {
    return error(HttpStatus.BAD_REQUEST, "invalid_request", exception.getMessage());
  }

  @ExceptionHandler(AdventurerAlreadyInParty.class)
  ResponseEntity<Object> adventurerAlreadyInParty(AdventurerAlreadyInParty exception) {
    return error(HttpStatus.CONFLICT, "adventurer_already_in_party", exception.getMessage());
  }

  @ExceptionHandler(PartyRosterFull.class)
  ResponseEntity<Object> partyRosterFull(PartyRosterFull exception) {
    return error(HttpStatus.CONFLICT, "party_roster_full", exception.getMessage());
  }

  @ExceptionHandler(PartyRosterLocked.class)
  ResponseEntity<Object> partyRosterLocked(PartyRosterLocked exception) {
    return error(HttpStatus.CONFLICT, "party_roster_locked", exception.getMessage());
  }

  @ExceptionHandler(PartyRequiresMember.class)
  ResponseEntity<Object> partyRequiresMember(PartyRequiresMember exception) {
    return error(HttpStatus.CONFLICT, "party_requires_member", exception.getMessage());
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception exception,
      Object body,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    if (status.value() == 400) {
      body = problem(HttpStatus.BAD_REQUEST, "invalid_request", "Party request is invalid");
    }
    return super.handleExceptionInternal(exception, body, headers, status, request);
  }

  private ResponseEntity<Object> error(HttpStatus status, String code, String detail) {
    return ResponseEntity.status(status).body(problem(status, code, detail));
  }

  private ProblemDetail problem(HttpStatus status, String code, String detail) {
    var problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty("code", code);
    return problem;
  }
}
