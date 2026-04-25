package io.collabd.crdt;

import java.util.List;

public record DocumentSnapshot(
        String documentId,
        String text,
        long version,
        int visibleCharacterCount,
        int totalCharacterCount,
        long lastModified,
        List<SnapshotCharacter> characters
) {
    public DocumentSnapshot {
        characters = characters == null ? List.of() : List.copyOf(characters);
    }

    public DocumentSnapshot(
            String documentId,
            String text,
            long version,
            int visibleCharacterCount,
            int totalCharacterCount,
            long lastModified
    ) {
        this(documentId, text, version, visibleCharacterCount, totalCharacterCount, lastModified, List.of());
    }
}
