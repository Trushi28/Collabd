package io.collabd.crdt;

public record InsertOperation(
        String documentId,
        String operationId,
        String actor,
        long timestamp,
        CharacterId leftId,
        CharacterId characterId,
        char value
) implements CrdtOperation {}
