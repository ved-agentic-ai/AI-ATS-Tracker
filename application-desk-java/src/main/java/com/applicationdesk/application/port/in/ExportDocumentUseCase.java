package com.applicationdesk.application.port.in;

import com.applicationdesk.application.export.DocumentExporter.ExportedFile;
import com.applicationdesk.application.export.ExportFormat;
import com.applicationdesk.domain.model.DocumentKind;

/** F-EXP-01..04: download a tailored or master CV / cover letter as PDF, Word, OpenDocument or text. */
public interface ExportDocumentUseCase {
    ExportedFile exportApplication(String applicationId, DocumentKind kind, ExportFormat format);

    ExportedFile exportMaster(DocumentKind kind, ExportFormat format);
}
