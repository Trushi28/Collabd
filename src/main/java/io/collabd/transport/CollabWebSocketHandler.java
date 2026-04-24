package io.collabd.transport;

import io.collabd.service.CollabService;
import io.collabd.service.DocumentEvent;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

@Component
public class CollabWebSocketHandler implements WebSocketHandler {
    private final CollabService collabService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public CollabWebSocketHandler(CollabService collabService, ObjectMapper objectMapper, Validator validator) {
        this.collabService = collabService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        String documentId = extractDocumentId(session);
        // Replay the initial snapshot event emitted during connect before the outbound
        // websocket subscriber is attached, while still streaming subsequent updates.
        Sinks.Many<DocumentEventDto> outboundSink = Sinks.many().replay().limit(1);

        AutoCloseable registration = collabService.connect(
                documentId,
                session.getId(),
                event -> outboundSink.tryEmitNext(toDto(event))
        );

        Flux<WebSocketMessage> outbound = outboundSink.asFlux()
                .map(this::toJson)
                .map(session::textMessage);

        Mono<Void> send = session.send(outbound);
        Mono<Void> receive = session.receive()
                .map(WebSocketMessage::getPayloadAsText)
                .flatMap(payload -> applyIncomingOperation(documentId, payload))
                .then();

        return Mono.when(send, receive)
                .doFinally(signal -> closeQuietly(registration));
    }

    private Mono<Void> applyIncomingOperation(String documentId, String payload) {
        return Mono.fromCallable(() -> objectMapper.readValue(payload, OperationRequest.class))
                .cast(OperationRequest.class)
                .flatMap(request -> validate(request))
                .doOnNext(request -> collabService.applyOperation(documentId, request.toOperation(documentId)))
                .then();
    }

    private Mono<OperationRequest> validate(OperationRequest request) {
        Set<ConstraintViolation<OperationRequest>> violations = validator.validate(request);
        if (violations.isEmpty()) {
            return Mono.just(request);
        }
        return Mono.error(new IllegalArgumentException(violations.iterator().next().getMessage()));
    }

    private DocumentEventDto toDto(DocumentEvent event) {
        return new DocumentEventDto(event.documentId(), event.sourceInstanceId(), event.snapshot(), event.remote());
    }

    private String toJson(DocumentEventDto event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize websocket event", e);
        }
    }

    private String extractDocumentId(WebSocketSession session) {
        String path = session.getHandshakeInfo().getUri().getPath();
        String prefix = "/ws/documents/";
        int index = path.indexOf(prefix);
        if (index < 0) {
            throw new IllegalArgumentException("Unsupported websocket path: " + path);
        }
        return path.substring(index + prefix.length());
    }

    private void closeQuietly(AutoCloseable closeable) {
        try {
            closeable.close();
        } catch (Exception ignored) {
            // Nothing to do on websocket shutdown.
        }
    }
}
