package com.pizza.assistant.ask;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.function.Consumer;

import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.login.Person;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * The person comes from the signed token, see TokenFilter. No text in a question can change it.
 * "Cache-Control: no-cache" is the usual HTTP way to ask for a new answer.
 */
@RestController
public class AskController {

    static final int MAX_LENGTH = 500;
    private static final long STREAM_MILLIS = 120_000;

    /** @param conversationId optional; with it, the assistant remembers the last few questions */
    public record Question(String question, String conversationId) {
    }

    private final AskService service;
    private final Brands brands;
    private final Numbers numbers;

    public AskController(AskService service, Brands brands, Numbers numbers) {
        this.service = service;
        this.brands = brands;
        this.numbers = numbers;
    }

    /** One complete answer. */
    @PostMapping("/v1/ask")
    public Answer ask(@RequestBody Question body, @RequestAttribute(Person.ATTRIBUTE) Person person,
                      @RequestHeader(name = "Cache-Control", defaultValue = "") String cacheControl) {
        return answer(prepare(body, person, cacheControl, null));
    }

    /**
     * The same answer as server-sent events: many "text" events while the model writes, then one "done" event.
     * The text in "done" counts. It can differ, for example if the order system failed on the way.
     */
    @PostMapping(path = "/v1/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestBody Question body, @RequestAttribute(Person.ATTRIBUTE) Person person,
                             @RequestHeader(name = "Cache-Control", defaultValue = "") String cacheControl) {
        SseEmitter events = new SseEmitter(STREAM_MILLIS);
        AskService.Ask ask = prepare(body, person, cacheControl, text -> send(events, "text", Map.of("text", text)));

        // A virtual thread waits for the model, so a slow answer doesn't block a thread of the web server.
        Map<String, String> requestId = MDC.getCopyOfContextMap();
        Thread.startVirtualThread(() -> {
            if (requestId != null) {
                MDC.setContextMap(requestId);
            }
            try {
                send(events, "done", answer(ask));
                events.complete();
            } catch (RuntimeException e) {
                events.completeWithError(e);
            }
        });
        return events;
    }

    private Answer answer(AskService.Ask ask) {
        Answer answer = service.ask(ask);
        if (ask.useCache()) { // a quality check is not a real customer
            numbers.count(answer.meta());
        }
        return answer;
    }

    /** Checks everything before the answer starts, because afterwards the status code can't change. */
    private AskService.Ask prepare(Question body, Person person, String cacheControl, Consumer<String> onText) {
        String question = body.question() == null ? "" : body.question().strip();
        if (question.isEmpty() || question.length() > MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The question must have 1 to " + MAX_LENGTH + " characters");
        }
        brands.readerOf(person);
        return new AskService.Ask(question, person, body.conversationId(), !cacheControl.contains("no-cache"), onText);
    }

    private static void send(SseEmitter events, String name, Object data) {
        try {
            events.send(SseEmitter.event().name(name).data(data, MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            throw new UncheckedIOException("The customer closed the page", e);
        } catch (IllegalStateException e) {
            throw new UncheckedIOException("The answer took too long", new IOException(e));
        }
    }

    @ExceptionHandler(Brands.UnknownBrand.class)
    public ProblemDetail unknownBrand() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "We don't know this brand");
    }
}
