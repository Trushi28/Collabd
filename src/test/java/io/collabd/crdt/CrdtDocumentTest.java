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

    @Test
    void preservesCharacterIdsAcrossSnapshotRoundTrips() {
        ReplicaClock alice = new ReplicaClock("alice");
        ReplicaClock bob = new ReplicaClock("bob");
        ReplicaClock charlie = new ReplicaClock("charlie");

        InsertOperation h = alice.insert("doc-1", CharacterId.ROOT, 'H');
        InsertOperation i = alice.insert("doc-1", h.characterId(), 'i');

        CrdtDocument original = new CrdtDocument("doc-1");
        original.apply(h);
        original.apply(i);

        DocumentSnapshot snapshot = original.snapshot();
        CrdtDocument restoredA = CrdtDocument.fromSnapshot(snapshot);
        CrdtDocument restoredB = CrdtDocument.fromSnapshot(snapshot);

        assertEquals(snapshot.characters(), restoredA.snapshot().characters());
        assertEquals(snapshot.characters(), restoredB.snapshot().characters());

        InsertOperation bang = bob.insert("doc-1", h.characterId(), '!');
        InsertOperation question = charlie.insert("doc-1", h.characterId(), '?');

        restoredA.apply(bang);
        restoredA.apply(question);

        restoredB.apply(question);
        restoredB.apply(bang);

        assertEquals(restoredA.snapshot().text(), restoredB.snapshot().text());
    }
}
