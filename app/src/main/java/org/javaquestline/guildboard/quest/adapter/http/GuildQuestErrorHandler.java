package org.javaquestline.guildboard.quest.adapter.http;

import org.javaquestline.guildboard.party.application.PartyNotFound;
import org.javaquestline.guildboard.party.domain.PartyQuestCapacityReached;
import org.javaquestline.guildboard.quest.application.QuestNotFound;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttemptException;
import org.javaquestline.guildboard.quest.domain.GuildQuestClaimException;
import org.javaquestline.guildboard.quest.domain.QuestAvailabilityException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice(
    assignableTypes = {GuildQuestController.class, GuildQuestHistoryController.class})
class GuildQuestErrorHandler extends ResponseEntityExceptionHandler {
  @ExceptionHandler(PartyNotFound.class)
  ResponseEntity<Object> partyNotFound(PartyNotFound exception) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(problem(HttpStatus.NOT_FOUND, "party_not_found", exception.getMessage()));
  }

  @ExceptionHandler(QuestNotFound.class)
  ResponseEntity<Object> notFound(QuestNotFound exception) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(problem(HttpStatus.NOT_FOUND, "quest_not_found", exception.getMessage()));
  }

  @ExceptionHandler(GuildQuestClaimException.class)
  ResponseEntity<Object> claimConflict(GuildQuestClaimException exception) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(problem(HttpStatus.CONFLICT, exception.reason().code(), exception.getMessage()));
  }

  @ExceptionHandler(PartyQuestCapacityReached.class)
  ResponseEntity<Object> partyCapacityReached(PartyQuestCapacityReached exception) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(problem(HttpStatus.CONFLICT, "party_quest_limit_reached", exception.getMessage()));
  }

  @ExceptionHandler(GuildQuestAttemptException.class)
  ResponseEntity<Object> attemptFailure(GuildQuestAttemptException exception) {
    var status =
        exception.reason() == GuildQuestAttemptException.Reason.ATTEMPT_NOT_FOUND
            ? HttpStatus.NOT_FOUND
            : HttpStatus.CONFLICT;
    return ResponseEntity.status(status)
        .body(problem(status, exception.reason().code(), exception.getMessage()));
  }

  @ExceptionHandler(QuestAvailabilityException.class)
  ResponseEntity<Object> invalidDeadline(QuestAvailabilityException exception) {
    return ResponseEntity.badRequest()
        .body(problem(HttpStatus.BAD_REQUEST, "invalid_request", exception.getMessage()));
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception exception,
      Object body,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    if (status.value() == 400) {
      body =
          problem(
              HttpStatus.BAD_REQUEST,
              "invalid_request",
              "Request fields, JSON, query parameters or quest ID are invalid");
    }
    return super.handleExceptionInternal(exception, body, headers, status, request);
  }

  private ProblemDetail problem(HttpStatus status, String code, String detail) {
    var problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty("code", code);
    return problem;
  }
}
