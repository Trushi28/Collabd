package io.collabd.service;

import io.collabd.crdt.CrdtOperation;
import io.collabd.crdt.DocumentSnapshot;

public record DocumentEvent(
        String documentId,
        String sourceInstanceId,
        DocumentSnapshot snapshot,
        CrdtOperation operation,
        boolean remote
) {}
