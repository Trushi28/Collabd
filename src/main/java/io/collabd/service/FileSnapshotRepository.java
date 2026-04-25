package io.collabd.service;

import io.collabd.crdt.DocumentSnapshot;
import io.collabd.crdt.SnapshotCharacter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class FileSnapshotRepository implements SnapshotRepository, AutoCloseable {
    private final Path rootDirectory;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public FileSnapshotRepository(Path rootDirectory) {
        this.rootDirectory = rootDirectory;
    }

    @Override
    public CompletableFuture<Void> save(DocumentSnapshot snapshot) {
        return CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(rootDirectory);
                String encodedText = Base64.getEncoder().encodeToString(snapshot.text().getBytes(StandardCharsets.UTF_8));
                List<String> lines = List.of(
                        snapshot.documentId(),
                        Long.toString(snapshot.version()),
                        Integer.toString(snapshot.visibleCharacterCount()),
                        Integer.toString(snapshot.totalCharacterCount()),
                        Long.toString(snapshot.lastModified()),
                        encodedText,
                        objectMapper.writeValueAsString(snapshot.characters())
                );
                Files.write(snapshotPath(snapshot.documentId()), lines, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to save snapshot", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Optional<DocumentSnapshot>> load(String documentId) {
        return CompletableFuture.supplyAsync(() -> {
            Path path = snapshotPath(documentId);
            if (!Files.exists(path)) {
                return Optional.empty();
            }
            try {
                List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
                String text = new String(Base64.getDecoder().decode(lines.get(5)), StandardCharsets.UTF_8);
                List<SnapshotCharacter> characters = lines.size() > 6
                        ? objectMapper.readValue(
                                lines.get(6),
                                objectMapper.getTypeFactory().constructCollectionType(List.class, SnapshotCharacter.class)
                        )
                        : List.of();
                return Optional.of(new DocumentSnapshot(
                        lines.get(0),
                        text,
                        Long.parseLong(lines.get(1)),
                        Integer.parseInt(lines.get(2)),
                        Integer.parseInt(lines.get(3)),
                        Long.parseLong(lines.get(4)),
                        characters
                ));
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load snapshot", e);
            }
        }, executor);
    }

    private Path snapshotPath(String documentId) {
        return rootDirectory.resolve(documentId + ".snapshot");
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
