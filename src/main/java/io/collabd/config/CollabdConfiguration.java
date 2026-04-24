package io.collabd.config;

import io.collabd.service.CollabService;
import io.collabd.service.EventBus;
import io.collabd.service.FileSnapshotRepository;
import io.collabd.service.InMemoryEventBus;
import io.collabd.service.RedisEventBus;
import io.collabd.service.SnapshotRepository;
import io.collabd.transport.CollabWebSocketHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.listener.ReactiveRedisMessageListenerContainer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.web.reactive.HandlerMapping;
import org.springframework.web.reactive.handler.SimpleUrlHandlerMapping;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.server.support.WebSocketHandlerAdapter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
public class CollabdConfiguration {

    @Bean
    SnapshotRepository snapshotRepository(CollabdProperties properties) {
        return new FileSnapshotRepository(Path.of(properties.snapshot().rootDir()));
    }

    @Bean
    @ConditionalOnProperty(prefix = "collabd.redis", name = "enabled", havingValue = "true")
    ReactiveRedisMessageListenerContainer redisMessageListenerContainer(ReactiveRedisConnectionFactory connectionFactory) {
        return new ReactiveRedisMessageListenerContainer(connectionFactory);
    }

    @Bean
    @ConditionalOnProperty(prefix = "collabd.redis", name = "enabled", havingValue = "true")
    ReactiveRedisTemplate<String, String> reactiveRedisTemplate(ReactiveRedisConnectionFactory connectionFactory) {
        RedisSerializationContext<String, String> context = RedisSerializationContext
                .<String, String>newSerializationContext(new StringRedisSerializer())
                .value(new StringRedisSerializer())
                .build();
        return new ReactiveRedisTemplate<>(connectionFactory, context);
    }

    @Bean
    EventBus eventBus(
            CollabdProperties properties,
            ObjectProvider<ReactiveRedisTemplate<String, String>> redisTemplateProvider,
            ObjectProvider<ReactiveRedisMessageListenerContainer> listenerContainerProvider,
            ObjectMapper objectMapper
    ) {
        if (properties.redis().enabled()) {
            ReactiveRedisTemplate<String, String> redisTemplate = redisTemplateProvider.getIfAvailable();
            ReactiveRedisMessageListenerContainer listenerContainer = listenerContainerProvider.getIfAvailable();
            if (redisTemplate != null && listenerContainer != null) {
                return new RedisEventBus(redisTemplate, listenerContainer, objectMapper);
            }
        }
        return new InMemoryEventBus();
    }

    @Bean
    CollabService collabService(
            @Value("${spring.application.name:collabd}") String applicationName,
            EventBus eventBus,
            SnapshotRepository snapshotRepository
    ) {
        return new CollabService(applicationName + "-" + UUID.randomUUID(), eventBus, snapshotRepository);
    }

    @Bean
    HandlerMapping webSocketMapping(CollabWebSocketHandler handler) {
        Map<String, WebSocketHandler> map = Map.of("/ws/documents/**", handler);
        SimpleUrlHandlerMapping mapping = new SimpleUrlHandlerMapping();
        mapping.setOrder(Ordered.HIGHEST_PRECEDENCE);
        mapping.setUrlMap(map);
        return mapping;
    }

    @Bean
    WebSocketHandlerAdapter webSocketHandlerAdapter() {
        return new WebSocketHandlerAdapter();
    }
}
