package io.collabd.crdt;

public record SnapshotCharacter(
        CharacterId id,
        CharacterId leftId,
        char value,
        boolean deleted
) {}
