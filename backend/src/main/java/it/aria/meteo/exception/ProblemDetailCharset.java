package it.aria.meteo.exception;

import java.nio.charset.StandardCharsets;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice
public class ProblemDetailCharset implements ResponseBodyAdvice<ProblemDetail> {

    // 1. Spring chiama supports() dopo aver scelto il convertitore della risposta.
    // Se il tipo restituito è ProblemDetail o una sua sottoclasse, Spring chiama
    // beforeBodyWrite(). Altrimenti salta questo advice e prosegue con la risposta.
    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return ProblemDetail.class.isAssignableFrom(returnType.getParameterType());
    }

    // 2. Prima della serializzazione, Spring passa qui il corpo e il formato scelto.
    // Per application/problem+json aggiungiamo UTF-8 al Content-Type della risposta.
    // Restituiamo il corpo invariato, così il convertitore può scriverlo nella risposta HTTP.
    @Override
    public ProblemDetail beforeBodyWrite(ProblemDetail body, MethodParameter returnType, MediaType mediaType,
            Class<? extends HttpMessageConverter<?>> converterType, ServerHttpRequest request,
            ServerHttpResponse response) {
        // Alcuni browser richiedono il charset esplicito quando si apre direttamente un errore JSON.
        if (MediaType.APPLICATION_PROBLEM_JSON.isCompatibleWith(mediaType)) {
            response.getHeaders().setContentType(new MediaType(mediaType, StandardCharsets.UTF_8));
        }
        return body;
    }
}
