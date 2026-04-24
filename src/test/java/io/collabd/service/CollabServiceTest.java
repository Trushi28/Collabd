package io.collabd.service;

import io.collabd.crdt.CharacterId;
import io.collabd.crdt.DocumentSnapshot;
import io.collabd.crdt.ReplicaClock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollabServiceTest {

    @Test
    void propagatesOperationsAcrossInstancesAndPersistsSnapshots(@TempDir Path tempDir) throws Exception {
        InMemoryEventBus eventBus = new InMemoryEventBus();
        Path nodeAPath = tempDir.resolve("node-a");
        Path nodeBPath = tempDir.resolve("node-b");

        try (CollabService nodeA = new CollabService("node-a", eventBus, new FileSnapshotRepository(nodeAPath));
             CollabService nodeB = new CollabService("node-b", eventBus, new FileSnapshotRepository(nodeBPath))) {

            CountDownLatch remoteUpdate = new CountDownLatch(1);
            AtomicReference<DocumentSnapshot> latestRemoteSnapshot = new AtomicReference<>();
            nodeB.connect("doc-1", "client-b", event -> {
                if (event.operation() != null) {
                    latestRemoteSnapshot.set(event.snapshot());
                    remoteUpdate.countDown();
                }
            });

            ReplicaClock replica = new ReplicaClock("alice");
            nodeA.applyOperation("doc-1", replica.insert("doc-1", CharacterId.ROOT, 'A'));

            assertTrue(remoteUpdate.await(2, TimeUnit.SECONDS));
            assertEquals("A", latestRemoteSnapshot.get().text());
            assertEquals("A", nodeB.currentSnapshot("doc-1").text());

            waitForFile(nodeAPath.resolve("doc-1.snapshot"));
            waitForFile(nodeBPath.resolve("doc-1.snapshot"));

            assertTrue(Files.exists(nodeAPath.resolve("doc-1.snapshot")));
            assertTrue(Files.exists(nodeBPath.resolve("doc-1.snapshot")));
        }
    }

    private void waitForFile(Path path) throws InterruptedException {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(2));
        while (Instant.now().isBefore(deadline)) {
            if (Files.exists(path)) {
                return;
            }
            Thread.sleep(25);
        }
    }
}
