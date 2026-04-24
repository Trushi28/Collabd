package io.collabd.crdt;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CrdtDocumentTest {

    @Test
    void convergesUnderOutOfOrderInsertAndDeleteDelivery() {
        ReplicaClock alice = new ReplicaClock("alice");
        ReplicaClock bob = new ReplicaClock("bob");

        InsertOperation h = alice.insert("doc-1", CharacterId.ROOT, 'H');
        InsertOperation i = alice.insert("doc-1", h.characterId(), 'i');
        InsertOperation bang = bob.insert("doc-1", h.characterId(), '!');
        DeleteOperation deleteI = bob.delete("doc-1", i.characterId());

        CrdtDocument firstReplica = new CrdtDocument("doc-1");
        for (CrdtOperation operation : List.of(bang, deleteI, i, h)) {
            firstReplica.apply(operation);
        }

        CrdtDocument secondReplica = new CrdtDocument("doc-1");
        for (CrdtOperation operation : List.of(h, i, bang, deleteI)) {
            secondReplica.apply(operation);
        }

        assertEquals("H!", firstReplica.snapshot().text());
        assertEquals(firstReplica.snapshot().text(), secondReplica.snapshot().text());
    }
}
