package io.collabd.service;

import io.collabd.crdt.DocumentSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileSnapshotRepositoryTest {

    @Test
    void savesAndLoadsSnapshots(@TempDir Path tempDir) throws Exception {
        try (FileSnapshotRepository repository = new FileSnapshotRepository(tempDir)) {
            DocumentSnapshot snapshot = new DocumentSnapshot("doc-1", "hello", 4, 5, 5, 123L);
            repository.save(snapshot).join();

            DocumentSnapshot restored = repository.load("doc-1").join().orElseThrow();
            assertEquals(snapshot, restored);
        }
    }
}
