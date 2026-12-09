package org.javaquestline.guildboard.quest.adapter.http;

import org.javaquestline.guildboard.quest.application.QuestNotFound;
import org.javaquestline.guildboard.quest.domain.QuestAlreadyClaimed;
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
