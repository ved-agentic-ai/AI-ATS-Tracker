import React from 'react';
import { X, FileText, Download, CheckCircle } from 'lucide-react';
import { exportResumeToDocx } from '../services/docxExporter';
import { exportElementToPDF } from '../services/pdfExporter';

export default function ExportModal({ 
  isOpen, 
  onClose, 
  resume 
}) {
  if (!isOpen || !resume) return null;

  const candidateName = resume.personalInfo?.fullName?.replace(/\s+/g, '_') || "Candidate";

  const handleDocxDownload = () => {
    exportResumeToDocx(resume, `${candidateName}_Resume.docx`);
  };

  const handlePdfDownload = () => {
    exportElementToPDF("resume-paper-preview", `${candidateName}_Resume.pdf`);
  };

  return (
    <div className="modal-overlay">
      <div className="modal-card">
        <div className="modal-header">
          <h2>Export Resume Files</h2>
          <button className="btn-close-modal" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        <div className="modal-body">
          <p className="modal-subtitle">
            Choose format to download your tailored ATS resume for job application.
          </p>

          <div className="export-options-grid">
            {/* DOCX Card */}
            <div className="export-option-card">
              <div className="option-icon docx-icon">
                <FileText size={32} />
              </div>
              <div className="option-info">
                <h3>Microsoft Word (.docx)</h3>
                <p>Fully editable native Word document with clean headings and standard ATS margins.</p>
              </div>
              <button className="btn-download-format" onClick={handleDocxDownload}>
                <Download size={16} /> Download .docx
              </button>
            </div>

            {/* PDF Card */}
            <div className="export-option-card">
              <div className="option-icon pdf-icon">
                <FileText size={32} />
              </div>
              <div className="option-info">
                <h3>PDF Document (.pdf)</h3>
                <p>Standard pixel-perfect A4 printable PDF ready to upload directly to company portals.</p>
              </div>
              <button className="btn-download-format pdf-btn" onClick={handlePdfDownload}>
                <Download size={16} /> Download .pdf
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
