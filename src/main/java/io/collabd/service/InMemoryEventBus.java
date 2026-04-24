package io.collabd.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class InMemoryEventBus implements EventBus {
    private final Map<String, Map<String, Consumer<DocumentEvent>>> listenersByDocument = new ConcurrentHashMap<>();

    @Override
    public AutoCloseable subscribe(String documentId, Consumer<DocumentEvent> listener) {
        String listenerId = UUID.randomUUID().toString();
        listenersByDocument
                .computeIfAbsent(documentId, ignored -> new ConcurrentHashMap<>())
                .put(listenerId, listener);

        return () -> {
            Map<String, Consumer<DocumentEvent>> listeners = listenersByDocument.get(documentId);
            if (listeners != null) {
                listeners.remove(listenerId);
                if (listeners.isEmpty()) {
                    listenersByDocument.remove(documentId);
                }
            }
        };
    }

    @Override
    public void publish(DocumentEvent event) {
        Map<String, Consumer<DocumentEvent>> listeners = listenersByDocument.get(event.documentId());
        if (listeners == null) {
            return;
        }
        for (Consumer<DocumentEvent> listener : listeners.values()) {
            listener.accept(event);
        }
    }
}
