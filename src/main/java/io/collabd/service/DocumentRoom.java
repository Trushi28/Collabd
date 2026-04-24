package io.collabd.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class DocumentRoom {
    private final Map<String, Consumer<DocumentEvent>> listeners = new ConcurrentHashMap<>();

    public void join(String clientId, Consumer<DocumentEvent> listener) {
        listeners.put(clientId, listener);
    }

    public void leave(String clientId) {
        listeners.remove(clientId);
    }

    public void broadcast(DocumentEvent event) {
        for (Consumer<DocumentEvent> listener : listeners.values()) {
            listener.accept(event);
        }
    }
}
