package io.collabd.service;

import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.ReactiveRedisMessageListenerContainer;
import reactor.core.Disposable;
import tools.jackson.databind.ObjectMapper;

import java.util.function.Consumer;

public final class RedisEventBus implements EventBus {
    private final ReactiveRedisTemplate<String, String> redisTemplate;
    private final ReactiveRedisMessageListenerContainer listenerContainer;
    private final ObjectMapper objectMapper;

    public RedisEventBus(
            ReactiveRedisTemplate<String, String> redisTemplate,
            ReactiveRedisMessageListenerContainer listenerContainer,
            ObjectMapper objectMapper
    ) {
        this.redisTemplate = redisTemplate;
        this.listenerContainer = listenerContainer;
        this.objectMapper = objectMapper;
    }

    @Override
    public AutoCloseable subscribe(String documentId, Consumer<DocumentEvent> listener) {
        Disposable subscription = listenerContainer
                .receive(ChannelTopic.of(channel(documentId)))
                .map(message -> deserialize(message.getMessage()))
                .subscribe(listener);
        return subscription::dispose;
    }

    @Override
    public void publish(DocumentEvent event) {
        String payload = serialize(event);
        redisTemplate.convertAndSend(channel(event.documentId()), payload).subscribe();
    }

    private String channel(String documentId) {
        return "collabd:documents:" + documentId;
    }

    private String serialize(DocumentEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize event", e);
        }
    }

    private DocumentEvent deserialize(String payload) {
        try {
            return objectMapper.readValue(payload, DocumentEvent.class);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialize event", e);
        }
    }
}
