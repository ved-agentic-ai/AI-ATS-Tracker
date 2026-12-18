package com.applicationdesk.adapter.in.web;

import com.applicationdesk.application.port.in.ExportDocumentUseCase;
import com.applicationdesk.application.port.in.KnowledgeBaseUseCase;
import com.applicationdesk.application.port.in.ProfileUseCase;
import com.applicationdesk.application.rag.Chunk;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.ProjectNote;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Master profile (F-MASTER-01..03) and the knowledge base of project notes (F-WORK-01). */
@RestController
@Tag(name = "Profile and knowledge base")
public class ProfileController {

    private final ProfileUseCase profile;
    private final KnowledgeBaseUseCase knowledge;
    private final ExportDocumentUseCase exporter;

    public ProfileController(ProfileUseCase profile, KnowledgeBaseUseCase knowledge, ExportDocumentUseCase exporter) {
        this.profile = profile;
        this.knowledge = knowledge;
        this.exporter = exporter;
    }

    @GetMapping("/api/profile/{kind}/export")
    @Operation(summary = "Download the master CV or master cover letter (pdf, docx, odt, txt)")
    public org.springframework.http.ResponseEntity<byte[]> exportMaster(@PathVariable String kind, @RequestParam(defaultValue = "pdf") String format) {
        return Downloads.of(exporter.exportMaster(ApplicationController.kind(kind), com.applicationdesk.application.export.ExportFormat.parse(format)));
    }

    @GetMapping("/api/profile")
    public CandidateProfile get() {
        return profile.get();
    }

    @PutMapping("/api/profile")
    @Operation(summary = "Save the master CV, master letter, candidate notes and example letter (null fields are kept)")
    public CandidateProfile update(@Valid @RequestBody Requests.Profile b) {
        return profile.update(b.cv(), b.letter(), b.notes(), b.styleExample());
    }

    @PostMapping("/api/profile/cv-import")
    @Operation(summary = "Convert raw CV text into the CV shape (review before saving)")
    public Cv importCv(@Valid @RequestBody Requests.ImportCv b) {
        return profile.importCv(b.text());
    }

    @GetMapping("/api/projects")
    public List<ProjectNote> projects() {
        return knowledge.list();
    }

    @PostMapping("/api/projects")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Import project notes: JSON object, array, {\"projects\":[...]} or plain text")
    public List<ProjectNote> importNotes(@Valid @RequestBody Requests.ImportNotes b) {
        return knowledge.importNotes(b.content(), b.title());
    }

    @PatchMapping("/api/projects/{id}")
    @Operation(summary = "Switch a note on or off for retrieval")
    public ProjectNote use(@PathVariable String id, @RequestBody Requests.Use b) {
        return knowledge.setUseInRetrieval(id, b.use());
    }

    @DeleteMapping("/api/projects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        knowledge.delete(id);
    }

    @GetMapping("/api/knowledge/search")
    @Operation(summary = "What retrieval returns for a query (transparency and debugging of RAG)")
    public List<Chunk> search(@RequestParam String q, @RequestParam(defaultValue = "6") int k) {
        return knowledge.search(q, k);
    }
}
