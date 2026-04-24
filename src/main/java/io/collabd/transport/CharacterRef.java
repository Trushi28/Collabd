package io.collabd.transport;

import io.collabd.crdt.CharacterId;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CharacterRef(
        @NotBlank String replicaId,
        @Min(0) long sequence
) {
    public CharacterId toCharacterId() {
        return new CharacterId(replicaId, sequence);
    }
}
