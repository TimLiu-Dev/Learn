package payvault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Domain errors know nothing about HTTP. Only the handler at the edge maps them to a status. */
public final class Errors {
    private Errors() {}

    public static class InsufficientFunds extends RuntimeException {}
    public static class AccountNotFound extends RuntimeException {}
    public static class KeyReused extends RuntimeException {}

    @RestControllerAdvice
    static class Handler {
        @ExceptionHandler ProblemDetail handle(InsufficientFunds e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Insufficient funds");
        }
        @ExceptionHandler ProblemDetail handle(AccountNotFound e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Account not found");
        }
        @ExceptionHandler ProblemDetail handle(KeyReused e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, "Idempotency-Key was used for a different request");
        }
        @ExceptionHandler ProblemDetail handle(IllegalArgumentException e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }
}
