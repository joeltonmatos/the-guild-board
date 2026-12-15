package org.javaquestline.guildboard.quest.adapter.http;

import org.javaquestline.guildboard.quest.application.QuestNotFound;
import org.javaquestline.guildboard.quest.domain.QuestAlreadyClaimed;
import org.javaquestline.guildboard.quest.domain.QuestAvailabilityException;
import org.javaquestline.guildboard.quest.domain.QuestHistoryException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice(assignableTypes = QuestController.class)
class QuestErrorHandler extends ResponseEntityExceptionHandler {
  @ExceptionHandler(QuestNotFound.class)
  ResponseEntity<Object> notFound(QuestNotFound exception) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(problem(HttpStatus.NOT_FOUND, "quest_not_found", exception.getMessage()));
  }

  @ExceptionHandler(QuestAlreadyClaimed.class)
  ResponseEntity<Object> alreadyClaimed(QuestAlreadyClaimed exception) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(problem(HttpStatus.CONFLICT, "quest_already_claimed", exception.getMessage()));
  }

  @ExceptionHandler(QuestHistoryException.class)
  ResponseEntity<Object> historyError(QuestHistoryException exception) {
    var status =
        switch (exception.reason()) {
          case ATTEMPT_NOT_FOUND, REPORT_NOT_FOUND -> HttpStatus.NOT_FOUND;
          case ATTEMPT_ACTIVE, ATTEMPT_ENDED, REPORT_EXISTS -> HttpStatus.CONFLICT;
        };
    var code =
        switch (exception.reason()) {
          case ATTEMPT_NOT_FOUND -> "quest_attempt_not_found";
          case ATTEMPT_ENDED -> "quest_attempt_ended";
          case ATTEMPT_ACTIVE -> "quest_attempt_active";
          case REPORT_EXISTS -> "quest_report_exists";
          case REPORT_NOT_FOUND -> "quest_report_not_found";
        };
    return ResponseEntity.status(status).body(problem(status, code, exception.getMessage()));
  }

  @ExceptionHandler(QuestAvailabilityException.class)
  ResponseEntity<Object> availabilityError(QuestAvailabilityException exception) {
    var status =
        exception.reason() == QuestAvailabilityException.Reason.INVALID_DEADLINE
            ? HttpStatus.BAD_REQUEST
            : HttpStatus.CONFLICT;
    var code =
        switch (exception.reason()) {
          case INVALID_DEADLINE -> "invalid_request";
          case EXPIRED -> "quest_expired";
          case PARTY_LIMIT -> "party_quest_limit_reached";
          case NOT_EDITABLE -> "quest_not_editable";
        };
    return ResponseEntity.status(status).body(problem(status, code, exception.getMessage()));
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
