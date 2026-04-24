package io.collabd.crdt;

import java.util.concurrent.atomic.AtomicLong;

public final class ReplicaClock {
    private final String replicaId;
    private final AtomicLong nextCharacterSequence = new AtomicLong();
    private final AtomicLong nextOperationSequence = new AtomicLong();

    public ReplicaClock(String replicaId) {
        this.replicaId = replicaId;
    }

    public InsertOperation insert(String documentId, CharacterId leftId, char value) {
        CharacterId characterId = new CharacterId(replicaId, nextCharacterSequence.incrementAndGet());
        return new InsertOperation(
                documentId,
                replicaId + "-op-" + nextOperationSequence.incrementAndGet(),
                replicaId,
                System.currentTimeMillis(),
                leftId,
                characterId,
                value
        );
    }

    public DeleteOperation delete(String documentId, CharacterId targetId) {
        return new DeleteOperation(
                documentId,
                replicaId + "-op-" + nextOperationSequence.incrementAndGet(),
                replicaId,
                System.currentTimeMillis(),
                targetId
        );
    }
}
