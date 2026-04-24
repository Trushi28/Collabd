package io.collabd.crdt;

public record DeleteOperation(
        String documentId,
        String operationId,
        String actor,
        long timestamp,
        CharacterId targetId
) implements CrdtOperation {}
