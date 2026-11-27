package tokentally.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import tokentally.api.dto.ErrorMessage;
import tokentally.cost.WorkloadParser;

// owner: Abhinav Pandey, Nishan Giri
// one place that turns errors into short answers for the page, never a stack trace.
// only for our controllers, so unknown urls still get spring's normal 404
@RestControllerAdvice(basePackages = "tokentally.api")
public class ApiErrors {

    // bad input -> 400
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorMessage> badInput(IllegalArgumentException e) {
        String field = e instanceof WorkloadParser.FieldProblem problem ? problem.field : null;
        return ResponseEntity.badRequest().body(new ErrorMessage(e.getMessage(), field));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorMessage> missingParameter(MissingServletRequestParameterException e) {
        return ResponseEntity.badRequest().body(new ErrorMessage("\"" + e.getParameterName() + "\" is missing, fill it in"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorMessage> badBody(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ErrorMessage("the request could not be read, check the values and try again"));
    }

    // other errors -> 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorMessage> unexpected(Exception e) {
        e.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new ErrorMessage("something went wrong on the server, nothing was changed. Please try again"));
    }
}
