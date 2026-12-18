package com.applicationdesk.adapter.in.web;

import com.applicationdesk.application.port.in.FitCheckUseCase;
import com.applicationdesk.application.port.in.GenerateApplicationUseCase;
import com.applicationdesk.application.port.in.ImproveDocumentUseCase;
import com.applicationdesk.application.port.in.ManageApplicationsUseCase;
import com.applicationdesk.domain.ats.AtsResult;
import com.applicationdesk.domain.model.ApplicationStatus;
import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.JobApplication;
import com.applicationdesk.domain.model.ScoreEntry;
import com.applicationdesk.domain.text.CvTextRenderer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Applications: generate (F-GEN-01), read, edit, score, improve, fit check, export (TXT in Phase 1). */
@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications")
public class ApplicationController {

    private final GenerateApplicationUseCase generation;
    private final ManageApplicationsUseCase apps;
    private final FitCheckUseCase fit;
    private final ImproveDocumentUseCase improve;

    public ApplicationController(GenerateApplicationUseCase generation, ManageApplicationsUseCase apps, FitCheckUseCase fit, ImproveDocumentUseCase improve) {
        this.generation = generation;
        this.apps = apps;
        this.fit = fit;
        this.improve = improve;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Generate a tailored CV, cover letter and fit check from a job posting")
    public ApplicationView generate(@Valid @RequestBody Requests.Generate body) {
        return view(generation.generate(new GenerateApplicationUseCase.Command(body.posting(), body.url())));
    }

    @GetMapping
    @Operation(summary = "All applications, newest first")
    public List<ApplicationView.Summary> list() {
        return apps.list().stream().map(j -> new ApplicationView.Summary(j.id(), j.company(), j.role(), j.location(), j.status().wire(),
                j.createdAt(), apps.scoreValue(j, DocumentKind.CV).orElse(null), j.fit() == null ? null : j.fit().verdict().wire(),
                j.messages().size())).toList();
    }

    @GetMapping("/{id}")
    public ApplicationView get(@PathVariable String id) {
        return view(apps.get(id));
    }

    @PatchMapping("/{id}")
    public ApplicationView details(@PathVariable String id, @Valid @RequestBody Requests.Details b) {
        return view(apps.updateDetails(id, b.company(), b.role(), b.location(), b.hiringManager(), b.url(), b.notes()));
    }

    @PutMapping("/{id}/status")
    public ApplicationView status(@PathVariable String id, @Valid @RequestBody Requests.Status b) {
        return view(apps.changeStatus(id, ApplicationStatus.fromWire(b.status())));
    }

    @PutMapping("/{id}/cv")
    @Operation(summary = "Save a manually edited CV (F-EDIT-01)")
    public ApplicationView editCv(@PathVariable String id, @RequestBody Cv cv) {
        return view(apps.editCv(id, cv));
    }

    @PutMapping("/{id}/letter")
    public ApplicationView editLetter(@PathVariable String id, @RequestBody CoverLetter letter) {
        return view(apps.editLetter(id, letter));
    }

    @PostMapping("/{id}/{kind}/undo")
    @Operation(summary = "Restore the version before the last AI revision")
    public ApplicationView undo(@PathVariable String id, @PathVariable String kind) {
        return view(apps.undo(id, kind(kind)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        apps.delete(id);
    }

    @GetMapping("/{id}/{kind}/ats")
    @Operation(summary = "ATS analysis of the CV or cover letter against the posting (F-ATS-01/02)")
    public ResponseEntity<AtsResult> ats(@PathVariable String id, @PathVariable String kind) {
        return ResponseEntity.of(apps.score(id, kind(kind)));
    }

    @GetMapping("/{id}/truth-check")
    @Operation(summary = "Terms and numbers in the tailored CV that the master CV and project notes don't contain (F-ATS-04)")
    public List<String> truthCheck(@PathVariable String id) {
        return apps.truthCheck(id);
    }

    @PostMapping("/{id}/{kind}/suggestions")
    @Operation(summary = "Evidence-backed improvement suggestions (F-ATS-03)")
    public ImproveDocumentUseCase.Suggestions suggestions(@PathVariable String id, @PathVariable String kind) {
        return improve.suggest(id, kind(kind));
    }

    @PostMapping("/{id}/{kind}/improve")
    @Operation(summary = "Improve the ATS score automatically; returns before → after")
    public ScoreEntry improveAutomatically(@PathVariable String id, @PathVariable String kind) {
        return improve.improveAutomatically(id, kind(kind));
    }

    @PostMapping("/{id}/{kind}/revise")
    @Operation(summary = "Apply a suggestion or any instruction; returns before → after (F-EDIT-02)")
    public ScoreEntry revise(@PathVariable String id, @PathVariable String kind, @Valid @RequestBody Requests.Instruction b) {
        return improve.revise(id, kind(kind), b.instruction());
    }

    @PostMapping("/{id}/fit")
    @Operation(summary = "Re-run the requirement-by-requirement fit check (F-FIT-01)")
    public ApplicationView reassess(@PathVariable String id) {
        return view(fit.reassess(id));
    }

    @PostMapping("/{id}/fit/gaps/{index}/suggestion")
    @Operation(summary = "Suggest an honest answer to one gap (F-FIT-02)")
    public ApplicationView suggestGap(@PathVariable String id, @PathVariable int index) {
        return view(fit.suggestGapAnswer(id, index));
    }

    @PutMapping("/{id}/fit/gaps/{index}")
    public ApplicationView answerGap(@PathVariable String id, @PathVariable int index, @Valid @RequestBody Requests.GapAnswer b) {
        return view(fit.answerGap(id, index, b.answer()));
    }

    @GetMapping(value = "/{id}/{kind}/export", produces = MediaType.TEXT_PLAIN_VALUE)
    @Operation(summary = "Download as plain text (F-EXP-03). PDF and Word follow in Phase 3.")
    public ResponseEntity<byte[]> export(@PathVariable String id, @PathVariable String kind, @RequestParam(defaultValue = "txt") String format) {
        if (!"txt".equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("Only format=txt is available in this version");
        }
        JobApplication j = apps.get(id);
        DocumentKind k = kind(kind);
        String text = k == DocumentKind.CV ? CvTextRenderer.cvToText(j.cv()) : CvTextRenderer.letterToText(j.letter());
        String name = (j.cv().name().isBlank() ? "CV" : j.cv().name().replaceAll("[^\\p{L}\\p{N}]+", "_"))
                + (k == DocumentKind.CV ? "_CV" : "_Cover_Letter") + ".txt";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                .body(text.getBytes(StandardCharsets.UTF_8));
    }

    private ApplicationView view(JobApplication j) {
        return ApplicationView.of(j, apps.scoreValue(j, DocumentKind.CV).orElse(null), apps.scoreValue(j, DocumentKind.LETTER).orElse(null));
    }

    static DocumentKind kind(String k) {
        return switch (k.toLowerCase(Locale.ROOT)) {
            case "cv" -> DocumentKind.CV;
            case "letter", "cover-letter" -> DocumentKind.LETTER;
            default -> throw new IllegalArgumentException("kind must be cv or letter");
        };
    }
}
