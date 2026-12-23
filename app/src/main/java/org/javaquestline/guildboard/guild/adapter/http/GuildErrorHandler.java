package org.javaquestline.guildboard.guild.adapter.http;

import org.javaquestline.guildboard.guild.application.AdventurerNotFound;
import org.javaquestline.guildboard.guild.application.InvalidAdventurerClass;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice(assignableTypes = GuildController.class)
class GuildErrorHandler extends ResponseEntityExceptionHandler {
  @ExceptionHandler(AdventurerNotFound.class)
  ResponseEntity<Object> notFound(AdventurerNotFound exception) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(problem(HttpStatus.NOT_FOUND, "adventurer_not_found", exception.getMessage()));
  }

  @ExceptionHandler({InvalidAdventurerClass.class, InvalidAdventurerRequest.class})
  ResponseEntity<Object> invalidRequest(RuntimeException exception) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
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
      body = problem(HttpStatus.BAD_REQUEST, "invalid_request", "Adventurer request is invalid");
    }
    return super.handleExceptionInternal(exception, body, headers, status, request);
  }

  private ProblemDetail problem(HttpStatus status, String code, String detail) {
    var problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty("code", code);
    return problem;
  }
}
