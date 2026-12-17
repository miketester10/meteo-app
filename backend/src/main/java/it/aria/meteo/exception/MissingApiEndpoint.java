package it.aria.meteo.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class MissingApiEndpoint {

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ProblemDetail> notFound(Exception ex, HttpServletRequest request)
            throws Exception {
        String path = request.getServletPath();
        // Per le pagine e le risorse del sito lasciamo a Spring la gestione del 404.
        if (!path.equals("/api") && !path.startsWith("/api/")) {
            throw ex;
        }

        var problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND, "Endpoint API inesistente"
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .body(problem);
    }
}
