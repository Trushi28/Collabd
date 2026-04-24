package io.collabd.service;

import java.util.function.Consumer;

public interface EventBus {
    AutoCloseable subscribe(String documentId, Consumer<DocumentEvent> listener);

    void publish(DocumentEvent event);
}
