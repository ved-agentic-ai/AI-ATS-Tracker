import React, { useState } from 'react';
import { 
  Upload, 
  FileText, 
  CheckCircle, 
  AlertCircle, 
  Sparkles, 
  MapPin, 
  Building2, 
  Briefcase,
  ArrowRight,
  RefreshCw
} from 'lucide-react';
import { parsePdfFile } from '../services/pdfParser';
import { parseDocxFile } from '../services/docxParser';
import { SAMPLE_JOBS } from '../data/sampleJobs';

export default function UploadSection({ 
  resumeText, 
  setResumeText, 
  parsedResume, 
  setParsedResume, 
  targetJob, 
  setTargetJob, 
  onAnalyzeATS 
}) {
  const [isParsing, setIsParsing] = useState(false);
  const [uploadStatus, setUploadStatus] = useState(null);
  const [dragActive, setDragActive] = useState(false);

  // Handle File Upload & Extract Text
  const handleFileUpload = async (file) => {
    if (!file) return;
    setIsParsing(true);
    setUploadStatus({ type: 'info', message: `Extracting text from ${file.name}...` });

    try {
      let text = "";
      if (file.name.endsWith('.pdf')) {
        text = await parsePdfFile(file);
      } else if (file.name.endsWith('.docx')) {
        text = await parseDocxFile(file);
      } else {
        text = await file.text();
      }

      setResumeText(text);
      setUploadStatus({ 
        type: 'success', 
        message: `Successfully extracted ${text.split(/\s+/).length} words from ${file.name}!` 
      });

      // Update resume text in parsed structure summary if basic
      if (parsedResume) {
        setParsedResume({
          ...parsedResume,
          summary: parsedResume.summary || text.slice(0, 300)
        });
      }
    } catch (err) {
      console.error("Upload parse error:", err);
      setUploadStatus({ 
        type: 'error', 
        message: `Could not parse file. Try pasting your resume text directly below.` 
      });
    } finally {
      setIsParsing(false);
    }
  };

  const handleDrag = (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.type === "dragenter" || e.type === "dragover") {
      setDragActive(true);
    } else if (e.type === "dragleave") {
      setDragActive(false);
    }
  };

  const handleDrop = (e) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      handleFileUpload(e.dataTransfer.files[0]);
    }
  };

  return (
    <div className="upload-container">
      {/* Hero Banner */}
      <div className="upload-hero">
        <div className="hero-badge">
          <Sparkles size={14} /> 100% Free & Unlimited • Stockholm & European ATS Compliant
        </div>
        <h1 className="hero-title">
          Tailor Your Resume for <span className="highlight-text">Swedish & EU Jobs</span>
        </h1>
        <p className="hero-description">
          Upload your existing resume and paste the job description. Our system checks your ATS score against top recruiters in Stockholm (Spotify, Klarna, Volvo) and generates optimized Word & PDF exports.
        </p>
      </div>

      <div className="upload-grid">
        {/* Left Card: Resume Upload / Input */}
        <div className="upload-card">
          <div className="card-header">
            <div className="card-step">Step 1</div>
            <h2 className="card-title">Upload Your Resume</h2>
            <p className="card-subtitle">Support PDF, DOCX, or Plain Text files</p>
          </div>

          {/* Drag & Drop Zone */}
          <div 
            className={`dropzone ${dragActive ? 'drag-active' : ''} ${isParsing ? 'parsing' : ''}`}
            onDragEnter={handleDrag}
            onDragLeave={handleDrag}
            onDragOver={handleDrag}
            onDrop={handleDrop}
          >
            <input 
              type="file" 
              id="resume-file-input" 
              accept=".pdf,.docx,.txt"
              onChange={(e) => e.target.files?.[0] && handleFileUpload(e.target.files[0])}
              style={{ display: 'none' }} 
            />

            {isParsing ? (
              <div className="dropzone-state">
                <RefreshCw className="spin-icon" size={36} />
                <p>Analyzing document structure & text...</p>
              </div>
            ) : (
              <label htmlFor="resume-file-input" className="dropzone-label">
                <div className="dropzone-icon-bg">
                  <Upload size={28} />
                </div>
                <div className="dropzone-text">
                  <span className="upload-primary-text">Click to upload</span> or drag and drop file here
                </div>
                <div className="dropzone-formats">PDF, DOCX, or TXT (Max 10MB)</div>
              </label>
            )}
          </div>

          {/* Status Message */}
          {uploadStatus && (
            <div className={`status-banner ${uploadStatus.type}`}>
              {uploadStatus.type === 'success' ? <CheckCircle size={18} /> : <AlertCircle size={18} />}
              <span>{uploadStatus.message}</span>
            </div>
          )}

          {/* Or Paste Raw Text */}
          <div className="raw-text-section">
            <label className="input-label">
              <FileText size={15} /> Resume Text Preview / Direct Input:
            </label>
            <textarea 
              className="text-area-input"
              rows={8}
              placeholder="Paste your resume text here if you don't have a PDF file..."
              value={resumeText}
              onChange={(e) => setResumeText(e.target.value)}
            />
          </div>
        </div>

        {/* Right Card: Target Job Description Input */}
        <div className="upload-card">
          <div className="card-header">
            <div className="card-step">Step 2</div>
            <h2 className="card-title">Target Job Details</h2>
            <p className="card-subtitle">Paste the Swedish/EU job posting you are applying to</p>
          </div>

          {/* Preset Buttons */}
          <div className="job-presets-bar">
            <span className="preset-chip-title">Try Stockholm Jobs:</span>
            {SAMPLE_JOBS.map(j => (
              <button 
                key={j.id} 
                className={`preset-chip ${targetJob.company === j.company ? 'active' : ''}`}
                onClick={() => setTargetJob(j)}
              >
                {j.company} ({j.role.split('-')[0].trim()})
              </button>
            ))}
          </div>

          <div className="form-grid">
            <div className="form-group">
              <label className="input-label"><Briefcase size={14} /> Target Job Title:</label>
              <input 
                type="text" 
                className="text-input" 
                placeholder="e.g. Senior Frontend Engineer"
                value={targetJob.role || ""}
                onChange={(e) => setTargetJob({ ...targetJob, role: e.target.value })}
              />
            </div>

            <div className="form-group">
              <label className="input-label"><Building2 size={14} /> Company Name:</label>
              <input 
                type="text" 
                className="text-input" 
                placeholder="e.g. Spotify / Klarna"
                value={targetJob.company || ""}
                onChange={(e) => setTargetJob({ ...targetJob, company: e.target.value })}
              />
            </div>
          </div>

          <div className="form-group margin-top">
            <label className="input-label"><MapPin size={14} /> Job Location:</label>
            <input 
              type="text" 
              className="text-input" 
              placeholder="e.g. Stockholm, Sweden"
              value={targetJob.location || "Stockholm, Sweden"}
              onChange={(e) => setTargetJob({ ...targetJob, location: e.target.value })}
            />
          </div>

          <div className="form-group margin-top">
            <label className="input-label"><FileText size={14} /> Job Description Text:</label>
            <textarea 
              className="text-area-input"
              rows={8}
              placeholder="Paste full job description including requirements, responsibilities, and qualifications..."
              value={targetJob.description || ""}
              onChange={(e) => setTargetJob({ ...targetJob, description: e.target.value })}
            />
          </div>
        </div>
      </div>

      {/* Action Footer */}
      <div className="upload-action-footer">
        <button className="btn-analyze-primary" onClick={onAnalyzeATS}>
          <Sparkles size={20} />
          <span>Analyze ATS Score & Match Resume</span>
          <ArrowRight size={20} />
        </button>
      </div>
    </div>
  );
}
