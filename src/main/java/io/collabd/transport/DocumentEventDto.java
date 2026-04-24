package io.collabd.transport;

import io.collabd.crdt.DocumentSnapshot;

public record DocumentEventDto(
        String documentId,
        String sourceInstanceId,
        DocumentSnapshot snapshot,
        boolean remote
) {}
