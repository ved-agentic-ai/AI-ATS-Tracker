package com.applicationdesk.adapter.in.web;

import com.applicationdesk.domain.model.CoverLetter;
import com.applicationdesk.domain.model.Cv;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request bodies, validated at the edge (bean validation) before any use case runs. */
public final class Requests {
    private Requests() {
    }

    public record Generate(@NotBlank @Size(max = 60_000) String posting, @Size(max = 2000) String url) {
    }

    public record Details(@Size(max = 300) String company, @Size(max = 300) String role, @Size(max = 300) String location,
                          @Size(max = 300) String hiringManager, @Size(max = 2000) String url, @Size(max = 20_000) String notes) {
    }

    public record Status(@NotBlank String status) {
    }

    public record Profile(Cv cv, CoverLetter letter, @Size(max = 20_000) String notes, @Size(max = 20_000) String styleExample) {
    }

    public record ImportCv(@NotBlank @Size(max = 100_000) String text) {
    }

    public record ImportNotes(@NotBlank @Size(max = 2_000_000) String content, @Size(max = 300) String title) {
    }

    public record Use(boolean use) {
    }

    public record GapAnswer(@Size(max = 5000) String answer) {
    }

    public record Instruction(@NotBlank @Size(max = 5000) String instruction) {
    }

    public record IncomingMessage(@NotBlank @Size(max = 50_000) String text, @Size(max = 200) String name) {
    }

    public record SuggestReply(@Size(max = 5000) String instruction, @Size(max = 50_000) String draft) {
    }

    public record SentMessage(@NotBlank @Size(max = 50_000) String text) {
    }

    public record Question(@NotBlank @Size(max = 5000) String question) {
    }

    public record Search(@NotBlank String query, @Min(1) @Max(20) Integer k) {
    }
}
