package com.applicationdesk.application.service;

import com.applicationdesk.application.export.DocumentExporter;
import com.applicationdesk.application.export.DocumentExporter.ExportedFile;
import com.applicationdesk.application.export.ExportFormat;
import com.applicationdesk.application.port.in.ExportDocumentUseCase;
import com.applicationdesk.application.port.in.ManageApplicationsUseCase;
import com.applicationdesk.application.port.in.ProfileUseCase;
import com.applicationdesk.domain.model.CandidateProfile;
import com.applicationdesk.domain.model.DocumentKind;
import com.applicationdesk.domain.model.JobApplication;

/** Exports in the Application Desk design; the tailored documents use the application's company in the file name. */
public class ExportService implements ExportDocumentUseCase {

    private final ManageApplicationsUseCase apps;
    private final ProfileUseCase profile;
    private final DocumentExporter exporter;

    public ExportService(ManageApplicationsUseCase apps, ProfileUseCase profile, DocumentExporter exporter) {
        this.apps = apps;
        this.profile = profile;
        this.exporter = exporter;
    }

    @Override
    public ExportedFile exportApplication(String id, DocumentKind kind, ExportFormat format) {
        JobApplication j = apps.get(id);
        return exporter.export(kind, format, j.cv(), j.letter(), j.company());
    }

    @Override
    public ExportedFile exportMaster(DocumentKind kind, ExportFormat format) {
        CandidateProfile p = profile.get();
        return exporter.export(kind, format, p.cv(), p.letter(), "");
    }
}
