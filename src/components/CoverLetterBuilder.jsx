import React, { useState, useEffect } from 'react';
import { Mail, Sparkles, Download, FileText, Check } from 'lucide-react';
import { generateCoverLetter } from '../services/aiTailor';
import { exportCoverLetterToDocx } from '../services/docxExporter';
import { exportElementToPDF } from '../services/pdfExporter';

export default function CoverLetterBuilder({ 
  resume, 
  targetJob 
}) {
  const [tone, setTone] = useState("Professional");
  const [letterText, setLetterText] = useState("");
  const [isGenerating, setIsGenerating] = useState(false);

  useEffect(() => {
    if (resume) {
      const generated = generateCoverLetter(resume, targetJob.description, targetJob.role, targetJob.company, tone);
      setLetterText(generated);
    }
  }, [resume, targetJob, tone]);

  const handleRegenerate = () => {
    setIsGenerating(true);
    setTimeout(() => {
      const generated = generateCoverLetter(resume, targetJob.description, targetJob.role, targetJob.company, tone);
      setLetterText(generated);
      setIsGenerating(false);
    }, 400);
  };

  const handleExportDocx = () => {
    const filename = `${resume?.personalInfo?.fullName || "Candidate"}_Cover_Letter.docx`;
    exportCoverLetterToDocx(letterText, filename);
  };

  const handleExportPdf = () => {
    const filename = `${resume?.personalInfo?.fullName || "Candidate"}_Cover_Letter.pdf`;
    exportElementToPDF("cover-letter-paper-preview", filename);
  };

  return (
    <div className="cover-letter-container">
      {/* Header Bar */}
      <div className="cl-header">
        <div>
          <h1 className="cl-title">AI Cover Letter Generator</h1>
          <p className="cl-subtitle">
            Tailored cover letter written specifically for <strong>{targetJob.role || "Job Role"}</strong> at <strong>{targetJob.company || "Company"}</strong>.
          </p>
        </div>

        <div className="cl-header-actions">
          <button className="btn-export-docx" onClick={handleExportDocx}>
            <Download size={16} /> Word (.docx)
          </button>
          <button className="btn-export-pdf" onClick={handleExportPdf}>
            <Download size={16} /> PDF (.pdf)
          </button>
        </div>
      </div>

      <div className="cl-grid">
        {/* Left Side Controls */}
        <div className="cl-controls-card">
          <h3>Tone & Customization</h3>

          <div className="form-group margin-top">
            <label className="input-label">Select Tone:</label>
            <div className="tone-selector-group">
              {["Professional", "Enthusiastic"].map(t => (
                <button 
                  key={t}
                  className={`tone-btn ${tone === t ? 'active' : ''}`}
                  onClick={() => setTone(t)}
                >
                  {t}
                </button>
              ))}
            </div>
          </div>

          <button 
            className="btn-regenerate-cl margin-top"
            onClick={handleRegenerate}
            disabled={isGenerating}
          >
            <Sparkles size={16} />
            <span>{isGenerating ? "Generating..." : "Re-generate Cover Letter"}</span>
          </button>

          <div className="cl-tips-box margin-top">
            <h4>💡 Swedish Hiring Tips</h4>
            <ul>
              <li>Keep cover letters concise (1 page maximum).</li>
              <li>Focus on cultural alignment, team collaboration, and relevant technical impact.</li>
              <li>Address hiring manager professionally.</li>
            </ul>
          </div>
        </div>

        {/* Right Side Live Paper Preview */}
        <div className="cl-preview-card">
          <div className="cl-paper-toolbar">
            <span className="toolbar-title"><FileText size={14} /> Live Paper Preview</span>
          </div>

          <div id="cover-letter-paper-preview" className="cover-letter-paper">
            <textarea 
              className="cl-editable-textarea"
              value={letterText}
              onChange={(e) => setLetterText(e.target.value)}
              rows={22}
            />
          </div>
        </div>
      </div>
    </div>
  );
}
