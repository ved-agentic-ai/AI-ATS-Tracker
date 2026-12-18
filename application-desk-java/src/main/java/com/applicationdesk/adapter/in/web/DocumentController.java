package com.applicationdesk.adapter.in.web;

import com.applicationdesk.application.port.in.UserDocumentsUseCase;
import com.applicationdesk.domain.model.UserDocument;
import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * F-STORE-01: storage for the browser app when this service serves it. {@code service-bridge.js} maps the app's
 * {@code db.collection(..).get()}, {@code doc(id).set(data)} and {@code doc(id).delete()} onto these three calls.
 */
@RestController
@RequestMapping("/api/documents")
@Tag(name = "Browser app storage")
public class DocumentController {

    /** {@code data} is written as the stored JSON itself (no re-parsing on the way out). */
    public record DocumentView(String id, @JsonRawValue String data, Instant updatedAt) {
        static DocumentView of(UserDocument d) {
            return new DocumentView(d.id(), d.json(), d.updatedAt());
        }
    }

    private final UserDocumentsUseCase documents;

    public DocumentController(UserDocumentsUseCase documents) {
        this.documents = documents;
    }

    @GetMapping
    @Operation(summary = "All of the signed-in user's documents")
    public List<DocumentView> list() {
        return documents.list().stream().map(DocumentView::of).toList();
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create or replace one document (a JSON object, at most 1 MB)")
    public ResponseEntity<Void> put(@PathVariable String id, @RequestBody String json) {
        documents.put(id, json);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        documents.delete(id);
        return ResponseEntity.noContent().build();
    }
}
