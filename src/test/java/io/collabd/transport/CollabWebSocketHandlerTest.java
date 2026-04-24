package io.collabd.transport;

import io.collabd.service.CollabService;
import io.collabd.service.FileSnapshotRepository;
import io.collabd.service.InMemoryEventBus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.reactivestreams.Publisher;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.socket.CloseStatus;
import org.springframework.web.reactive.socket.HandshakeInfo;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CollabWebSocketHandlerTest {
    @Test
    void streamsRealtimeSnapshotUpdatesOverWebSocket() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        CollabService collabService = new CollabService(
                "websocket-test",
                new InMemoryEventBus(),
                new FileSnapshotRepository(Path.of("target/test-snapshots/websocket-" + System.nanoTime()))
        );
        CollabWebSocketHandler handler = new CollabWebSocketHandler(collabService, objectMapper, validator);
        String inboundPayload = objectMapper.writeValueAsString(new OperationRequest(
                OperationRequest.OperationType.INSERT,
                "alice",
                1,
                null,
                null,
                "A"
        ));
        TestWebSocketSession session = new TestWebSocketSession(
                "session-1",
                URI.create("ws://localhost/ws/documents/demo-ws"),
                List.of(inboundPayload)
        );

        try {
            handler.handle(session).block(Duration.ofSeconds(5));

            assertEquals(2, session.outboundPayloads().size());

            DocumentEventDto initial = objectMapper.readValue(session.outboundPayloads().get(0), DocumentEventDto.class);
            DocumentEventDto update = objectMapper.readValue(session.outboundPayloads().get(1), DocumentEventDto.class);

            assertEquals("", initial.snapshot().text());
            assertEquals("A", update.snapshot().text());
            assertFalse(update.remote());
        } finally {
            collabService.close();
        }
    }

    private static final class TestWebSocketSession implements WebSocketSession {
        private final String id;
        private final HandshakeInfo handshakeInfo;
        private final DataBufferFactory bufferFactory = DefaultDataBufferFactory.sharedInstance;
        private final List<String> inboundPayloads;
        private final List<String> outboundPayloads = new CopyOnWriteArrayList<>();
        private volatile boolean open = true;
        private volatile CloseStatus closeStatus;

        private TestWebSocketSession(String id, URI uri, List<String> inboundPayloads) {
            this.id = id;
            this.handshakeInfo = new HandshakeInfo(uri, HttpHeaders.EMPTY, Mono.empty(), null);
            this.inboundPayloads = inboundPayloads;
        }

        public List<String> outboundPayloads() {
            return outboundPayloads;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public HandshakeInfo getHandshakeInfo() {
            return handshakeInfo;
        }

        @Override
        public DataBufferFactory bufferFactory() {
            return bufferFactory;
        }

        @Override
        public Map<String, Object> getAttributes() {
            return Map.of();
        }

        @Override
        public Flux<WebSocketMessage> receive() {
            return Flux.fromIterable(inboundPayloads).map(this::textMessage);
        }

        @Override
        public Mono<Void> send(Publisher<WebSocketMessage> messages) {
            return Flux.from(messages)
                    .take(2)
                    .doOnNext(message -> outboundPayloads.add(message.getPayloadAsText()))
                    .then();
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public Mono<Void> close(CloseStatus status) {
            open = false;
            closeStatus = status;
            return Mono.empty();
        }

        @Override
        public Mono<CloseStatus> closeStatus() {
            return Mono.justOrEmpty(closeStatus);
        }

        @Override
        public WebSocketMessage textMessage(String payload) {
            DataBuffer buffer = bufferFactory.wrap(payload.getBytes(StandardCharsets.UTF_8));
            return new WebSocketMessage(WebSocketMessage.Type.TEXT, buffer);
        }

        @Override
        public WebSocketMessage binaryMessage(java.util.function.Function<DataBufferFactory, DataBuffer> payloadFactory) {
            return new WebSocketMessage(WebSocketMessage.Type.BINARY, payloadFactory.apply(bufferFactory));
        }

        @Override
        public WebSocketMessage pingMessage(java.util.function.Function<DataBufferFactory, DataBuffer> payloadFactory) {
            return new WebSocketMessage(WebSocketMessage.Type.PING, payloadFactory.apply(bufferFactory));
        }

        @Override
        public WebSocketMessage pongMessage(java.util.function.Function<DataBufferFactory, DataBuffer> payloadFactory) {
            return new WebSocketMessage(WebSocketMessage.Type.PONG, payloadFactory.apply(bufferFactory));
        }
    }
}
