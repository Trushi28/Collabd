package io.collabd.service;

import io.collabd.crdt.DocumentSnapshot;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public interface SnapshotRepository {
    CompletableFuture<Void> save(DocumentSnapshot snapshot);

    CompletableFuture<Optional<DocumentSnapshot>> load(String documentId);
}
