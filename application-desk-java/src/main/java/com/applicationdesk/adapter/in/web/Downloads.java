package com.applicationdesk.adapter.in.web;

import com.applicationdesk.application.export.DocumentExporter.ExportedFile;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** HTTP download response for an exported file (attachment with a UTF-8 file name). */
final class Downloads {
    private Downloads() {
    }

    static ResponseEntity<byte[]> of(ExportedFile f) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(f.fileName(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(f.mediaType()))
                .body(f.bytes());
    }
}
