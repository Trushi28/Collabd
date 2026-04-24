package io.collabd.service;

import io.collabd.crdt.CrdtDocument;
import io.collabd.crdt.CrdtOperation;
import io.collabd.crdt.DocumentSnapshot;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class CollabService implements AutoCloseable {
    private final String instanceId;
    private final EventBus eventBus;
    private final SnapshotRepository snapshotRepository;
    private final Map<String, CrdtDocument> documents = new ConcurrentHashMap<>();
    private final Map<String, DocumentRoom> rooms = new ConcurrentHashMap<>();
    private final Set<String> subscribedDocuments = ConcurrentHashMap.newKeySet();
    private final CopyOnWriteArrayList<AutoCloseable> subscriptions = new CopyOnWriteArrayList<>();

    public CollabService(String instanceId, EventBus eventBus, SnapshotRepository snapshotRepository) {
        this.instanceId = instanceId;
        this.eventBus = eventBus;
        this.snapshotRepository = snapshotRepository;
    }

    public AutoCloseable connect(String documentId, String clientId, Consumer<DocumentEvent> listener) {
        ensureSubscribed(documentId);
        DocumentRoom room = rooms.computeIfAbsent(documentId, ignored -> new DocumentRoom());
        room.join(clientId, listener);
        listener.accept(new DocumentEvent(documentId, instanceId, currentSnapshot(documentId), null, false));
        return () -> room.leave(clientId);
    }

    public DocumentSnapshot applyOperation(String documentId, CrdtOperation operation) {
        ensureSubscribed(documentId);
        CrdtDocument document = documents.computeIfAbsent(documentId, this::loadDocument);
        boolean changed = document.apply(operation);
        DocumentSnapshot snapshot = document.snapshot();
        if (changed) {
            DocumentEvent localEvent = new DocumentEvent(documentId, instanceId, snapshot, operation, false);
            rooms.computeIfAbsent(documentId, ignored -> new DocumentRoom()).broadcast(localEvent);
            eventBus.publish(localEvent);
            snapshotRepository.save(snapshot);
        }
        return snapshot;
    }

    public DocumentSnapshot currentSnapshot(String documentId) {
        ensureSubscribed(documentId);
        return documents.computeIfAbsent(documentId, this::loadDocument).snapshot();
    }

    private void ensureSubscribed(String documentId) {
        if (!subscribedDocuments.add(documentId)) {
            return;
        }

        AutoCloseable subscription = eventBus.subscribe(documentId, event -> {
            if (instanceId.equals(event.sourceInstanceId()) || event.operation() == null) {
                return;
            }
            CrdtDocument document = documents.computeIfAbsent(documentId, this::loadDocument);
            if (!document.apply(event.operation())) {
                return;
            }
            DocumentSnapshot snapshot = document.snapshot();
            rooms.computeIfAbsent(documentId, ignored -> new DocumentRoom())
                    .broadcast(new DocumentEvent(documentId, event.sourceInstanceId(), snapshot, event.operation(), true));
            snapshotRepository.save(snapshot);
        });
        subscriptions.add(subscription);
    }

    private CrdtDocument loadDocument(String documentId) {
        return snapshotRepository.load(documentId)
                .join()
                .map(CrdtDocument::fromSnapshot)
                .orElseGet(() -> new CrdtDocument(documentId));
    }

    @Override
    public void close() throws Exception {
        for (AutoCloseable subscription : subscriptions) {
            subscription.close();
        }
        if (snapshotRepository instanceof AutoCloseable closeable) {
            closeable.close();
        }
    }
}
