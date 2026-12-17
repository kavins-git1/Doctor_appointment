package app.exception;

import java.time.DateTimeException;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(Problem.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  Map<String, String> problem(Problem p) {
    return Map.of("message", p.getMessage());
  }

  @ExceptionHandler({
    DataAccessException.class,
    IllegalArgumentException.class,
    DateTimeException.class,
  })
  @ResponseStatus(HttpStatus.CONFLICT)
  Map<String, String> conflict() {
    return Map.of(
      "message",
      "Check fields, duplicate email or registration number, and refresh availability."
    );
  }
}
