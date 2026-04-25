package io.collabd.crdt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Set;
import java.util.TreeSet;

public final class CrdtDocument {
    private final String documentId;
    private final Map<CharacterId, Node> nodes = new HashMap<>();
    private final Map<CharacterId, NavigableSet<CharacterId>> children = new HashMap<>();
    private final Map<CharacterId, List<InsertOperation>> pendingInserts = new HashMap<>();
    private final Map<CharacterId, List<DeleteOperation>> pendingDeletes = new HashMap<>();
    private final Set<String> appliedOperationIds = new HashSet<>();
    private long version;
    private long lastModified;

    public CrdtDocument(String documentId) {
        this.documentId = documentId;
        this.nodes.put(CharacterId.ROOT, Node.root());
        this.lastModified = System.currentTimeMillis();
    }

    public static CrdtDocument fromSnapshot(DocumentSnapshot snapshot) {
        CrdtDocument document = new CrdtDocument(snapshot.documentId());
        document.version = snapshot.version();
        document.lastModified = snapshot.lastModified();

        if (!snapshot.characters().isEmpty()) {
            for (SnapshotCharacter character : snapshot.characters()) {
                Node node = new Node(character.id(), character.leftId(), character.value());
                node.deleted = character.deleted();
                document.attachNode(node);
            }
            return document;
        }

        CharacterId left = CharacterId.ROOT;
        long sequence = 1;
        for (char value : snapshot.text().toCharArray()) {
            CharacterId id = new CharacterId("snapshot", sequence++);
            document.attachNode(new Node(id, left, value));
            left = id;
        }
        return document;
    }

    public synchronized boolean apply(CrdtOperation operation) {
        if (!documentId.equals(operation.documentId())) {
            throw new IllegalArgumentException("Operation belongs to " + operation.documentId() + ", expected " + documentId);
        }
        if (!appliedOperationIds.add(operation.operationId())) {
            return false;
        }

        version++;
        lastModified = Math.max(lastModified, operation.timestamp());
        if (operation instanceof InsertOperation insert) {
            applyInsert(insert);
        } else if (operation instanceof DeleteOperation delete) {
            applyDelete(delete);
        }
        return true;
    }

    public synchronized DocumentSnapshot snapshot() {
        StringBuilder text = new StringBuilder();
        List<SnapshotCharacter> snapshotCharacters = new ArrayList<>();
        appendVisible(CharacterId.ROOT, text);
        appendSnapshotCharacters(CharacterId.ROOT, snapshotCharacters);
        int total = Math.max(nodes.size() - 1, 0);
        return new DocumentSnapshot(documentId, text.toString(), version, text.length(), total, lastModified, snapshotCharacters);
    }

    private void applyInsert(InsertOperation operation) {
        if (nodes.containsKey(operation.characterId())) {
            return;
        }
        if (!nodes.containsKey(operation.leftId())) {
            pendingInserts.computeIfAbsent(operation.leftId(), ignored -> new ArrayList<>()).add(operation);
            return;
        }

        attachNode(new Node(operation.characterId(), operation.leftId(), operation.value()));
        replayPending(operation.characterId());
    }

    private void applyDelete(DeleteOperation operation) {
        Node target = nodes.get(operation.targetId());
        if (target == null) {
            pendingDeletes.computeIfAbsent(operation.targetId(), ignored -> new ArrayList<>()).add(operation);
            return;
        }
        target.deleted = true;
    }

    private void attachNode(Node node) {
        nodes.put(node.id, node);
        children.computeIfAbsent(node.leftId, ignored -> new TreeSet<>()).add(node.id);
    }

    private void replayPending(CharacterId anchorId) {
        List<InsertOperation> waitingInserts = pendingInserts.remove(anchorId);
        if (waitingInserts != null) {
            waitingInserts.sort((left, right) -> left.characterId().compareTo(right.characterId()));
            for (InsertOperation waiting : waitingInserts) {
                applyInsert(waiting);
            }
        }

        List<DeleteOperation> waitingDeletes = pendingDeletes.remove(anchorId);
        if (waitingDeletes != null) {
            for (DeleteOperation waiting : waitingDeletes) {
                applyDelete(waiting);
            }
        }
    }

    private void appendVisible(CharacterId parentId, StringBuilder text) {
        for (CharacterId childId : children.getOrDefault(parentId, new TreeSet<>())) {
            Node node = nodes.get(childId);
            if (node != null) {
                if (!node.deleted) {
                    text.append(node.value);
                }
                appendVisible(childId, text);
            }
        }
    }

    private void appendSnapshotCharacters(CharacterId parentId, List<SnapshotCharacter> charactersOut) {
        for (CharacterId childId : children.getOrDefault(parentId, new TreeSet<>())) {
            Node node = nodes.get(childId);
            if (node != null) {
                charactersOut.add(new SnapshotCharacter(node.id, node.leftId, node.value, node.deleted));
                appendSnapshotCharacters(childId, charactersOut);
            }
        }
    }

    private static final class Node {
        private final CharacterId id;
        private final CharacterId leftId;
        private final char value;
        private boolean deleted;

        private Node(CharacterId id, CharacterId leftId, char value) {
            this.id = id;
            this.leftId = leftId;
            this.value = value;
        }

        private static Node root() {
            return new Node(CharacterId.ROOT, CharacterId.ROOT, '\0');
        }
    }
}
