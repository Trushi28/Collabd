package io.collabd.crdt;

public record DocumentSnapshot(
        String documentId,
        String text,
        long version,
        int visibleCharacterCount,
        int totalCharacterCount,
        long lastModified
) {}
