package io.collabd.transport;

import io.collabd.crdt.CharacterId;
import io.collabd.crdt.CrdtOperation;
import io.collabd.crdt.DeleteOperation;
import io.collabd.crdt.InsertOperation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OperationRequest(
        @NotNull OperationType type,
        @NotBlank String actor,
        @Min(1) long clientSequence,
        @Valid CharacterRef left,
        @Valid CharacterRef target,
        @Size(min = 1, max = 1) String value
) {
    public CrdtOperation toOperation(String documentId) {
        long now = System.currentTimeMillis();
        String operationId = actor + "-" + type.name().toLowerCase() + "-" + clientSequence;

        return switch (type) {
            case INSERT -> {
                if (value == null || value.isBlank()) {
                    throw new IllegalArgumentException("Insert operations require a single character value");
                }
                yield new InsertOperation(
                        documentId,
                        operationId,
                        actor,
                        now,
                        left == null ? CharacterId.ROOT : left.toCharacterId(),
                        new CharacterId(actor, clientSequence),
                        value.charAt(0)
                );
            }
            case DELETE -> {
                if (target == null) {
                    throw new IllegalArgumentException("Delete operations require a target character reference");
                }
                yield new DeleteOperation(
                        documentId,
                        operationId,
                        actor,
                        now,
                        target.toCharacterId()
                );
            }
        };
    }

    public enum OperationType {
        INSERT,
        DELETE
    }
}
