package io.collabd.transport;

import io.collabd.crdt.DocumentSnapshot;
import io.collabd.service.CollabService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping(path = "/api/documents", produces = MediaType.APPLICATION_JSON_VALUE)
public class CollabController {
    private final CollabService collabService;

    public CollabController(CollabService collabService) {
        this.collabService = collabService;
    }

    @GetMapping("/{documentId}")
    public Mono<DocumentSnapshot> getDocument(@PathVariable String documentId) {
        return Mono.fromSupplier(() -> collabService.currentSnapshot(documentId));
    }

    @PostMapping(path = "/{documentId}/operations", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<DocumentSnapshot> applyOperation(
            @PathVariable String documentId,
            @Valid @RequestBody OperationRequest request
    ) {
        return Mono.fromSupplier(() -> collabService.applyOperation(documentId, request.toOperation(documentId)));
    }
}
