package com.tacticalarena.api.i18n;

import com.tacticalarena.api.matches.MatchReplay;
import com.tacticalarena.api.matches.PlayRound;
import com.tacticalarena.api.rooms.RoomView;
import com.tacticalarena.engine.model.RoundSummary;
import org.springframework.core.MethodParameter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.web.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Localizes public API copy and supplies message descriptors so loaded replays can change language in place. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class LocalizedResponses implements ResponseBodyAdvice<Object> {
    @Override public boolean supports(MethodParameter type, Class<? extends HttpMessageConverter<?>> converter) { return true; }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalid(IllegalArgumentException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage() == null ? "Invalid request. Check the supplied values." : error.getMessage());
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ProblemDetail malformed(Exception error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request. Check the supplied values.");
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> other(Exception error) {
        int status = error instanceof ErrorResponse response ? response.getStatusCode().value() : 500;
        String detail = switch (status) {
            case 404 -> "The requested resource was not found.";
            case 405 -> "This request method is not supported.";
            case 415 -> "This content type is not supported. Send JSON.";
            default -> status >= 500 ? "The server could not complete the request. Try again." : "Invalid request. Check the supplied values.";
        };
        HttpHeaders headers = error instanceof ErrorResponse response ? response.getHeaders() : new HttpHeaders();
        return ResponseEntity.status(status).headers(headers).body(ProblemDetail.forStatusAndDetail(org.springframework.http.HttpStatusCode.valueOf(status), detail));
    }
    @Override public Object beforeBodyWrite(Object body, MethodParameter type, MediaType media,
            Class<? extends HttpMessageConverter<?>> converter, ServerHttpRequest request, ServerHttpResponse response) {
        Locale locale = ApiMessages.locale(request.getHeaders().getFirst(HttpHeaders.ACCEPT_LANGUAGE));
        response.getHeaders().setContentLanguage(locale);
        response.getHeaders().add(HttpHeaders.VARY, HttpHeaders.ACCEPT_LANGUAGE);
        if (body instanceof ProblemDetail problem && problem.getStatus() >= 400) {
            ApiMessages.Message message = ApiMessages.message(problem.getDetail());
            String title = switch (problem.getStatus()) {
                case 404 -> "title.notFound";
                case 405 -> "title.method";
                case 415 -> "title.media";
                default -> problem.getStatus() >= 500 ? "title.server" : "title.badRequest";
            };
            problem.setTitle(ApiMessages.text(title, locale));
            problem.setDetail(ApiMessages.render(message, locale));
            problem.setProperty("messageKey", message.key());
            problem.setProperty("messageValues", message.values());
            return problem;
        }
        if (body instanceof MatchReplay replay) {
            Map<String, Object> out = fields(replay);
            out.put("rounds", replay.rounds().stream().map(round -> round(round, locale)).toList());
            return out;
        }
        if (body instanceof PlayRound play) {
            Map<String, Object> out = fields(play);
            out.put("round", round(play.round(), locale));
            return out;
        }
        if (body instanceof RoomView room) {
            Map<String, Object> out = fields(room);
            out.put("rounds", room.rounds().stream().map(round -> round(round, locale)).toList());
            return out;
        }
        return body;
    }
    private Map<String, Object> round(MatchReplay.Round round, Locale locale) {
        Map<String, Object> out = fields(round);
        Map<String, Object> summary = fields(round.summary());
        summary.put("keyEvents", round.summary().keyEvents().stream().map(event -> keyEvent(event, locale)).toList());
        out.put("summary", summary);
        return out;
    }
    private Map<String, Object> keyEvent(RoundSummary.KeyEvent event, Locale locale) {
        Map<String, Object> out = fields(event);
        List<ApiMessages.Message> messages = event.explanations().stream().map(ApiMessages::message).toList();
        out.put("explanations", messages.stream().map(message -> ApiMessages.render(message, locale)).toList());
        out.put("explanationMessages", messages);
        return out;
    }
    /** Called only for the four explicitly selected public record types above; other fields stay untouched. */
    private static Map<String, Object> fields(Record record) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (var component : record.getClass().getRecordComponents()) {
            try { out.put(component.getName(), component.getAccessor().invoke(record)); }
            catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot project public response", error); }
        }
        return out;
    }
}
