package io.collabd.transport;

import io.collabd.crdt.DocumentSnapshot;
import io.collabd.service.CollabService;
import io.collabd.service.FileSnapshotRepository;
import io.collabd.service.InMemoryEventBus;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.nio.file.Path;

class CollabControllerTest {
    @Test
    void createsAndReadsDocumentSnapshots() throws Exception {
        CollabService collabService = new CollabService(
                "controller-test",
                new InMemoryEventBus(),
                new FileSnapshotRepository(Path.of("target/test-snapshots/controller-" + System.nanoTime()))
        );
        WebTestClient webTestClient = WebTestClient.bindToController(new CollabController(collabService))
                .build();

        try {
            webTestClient.get()
                    .uri("/api/documents/demo-doc")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.text").isEqualTo("");

            webTestClient.post()
                    .uri("/api/documents/demo-doc/operations")
                    .bodyValue(new OperationRequest(
                            OperationRequest.OperationType.INSERT,
                            "alice",
                            1,
                            null,
                            null,
                            "H"
                    ))
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody(DocumentSnapshot.class)
                    .value(snapshot -> org.junit.jupiter.api.Assertions.assertEquals("H", snapshot.text()));

            webTestClient.get()
                    .uri("/api/documents/demo-doc")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.text").isEqualTo("H");
        } finally {
            collabService.close();
        }
    }
}
