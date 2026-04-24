package io.collabd.crdt;

public record CharacterId(String replicaId, long sequence) implements Comparable<CharacterId> {
    public static final CharacterId ROOT = new CharacterId("root", 0);

    @Override
    public int compareTo(CharacterId other) {
        int sequenceCompare = Long.compare(this.sequence, other.sequence);
        if (sequenceCompare != 0) {
            return sequenceCompare;
        }
        return this.replicaId.compareTo(other.replicaId);
    }
}
