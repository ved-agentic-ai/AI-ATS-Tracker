import React from 'react';
import { 
  FileText, 
  Sparkles, 
  BarChart3, 
  Mail, 
  Download, 
  Globe, 
  Briefcase,
  CheckCircle2
} from 'lucide-react';
import { SAMPLE_RESUMES } from '../data/sampleResumes';
import { SAMPLE_JOBS } from '../data/sampleJobs';

export default function Navbar({ 
  activeTab, 
  setActiveTab, 
  onResumeLoad, 
  onJobLoad, 
  atsScore, 
  onExportClick 
}) {
  return (
    <header className="app-navbar">
      <div className="navbar-container">
        {/* Brand Logo & Region Indicator */}
        <div className="navbar-brand">
          <div className="brand-icon">
            <Sparkles className="icon-sparkle" size={22} />
          </div>
          <div className="brand-text">
            <div className="brand-title">
              ATS Optimizer <span className="brand-badge">PRO</span>
            </div>
            <div className="brand-subtitle">
              <span className="flag-icon">🇸🇪</span> Stockholm & EU Edition
            </div>
          </div>
        </div>

        {/* Quick Presets Dropdown */}
        <div className="navbar-presets">
          <div className="preset-group">
            <label className="preset-label">
              <Briefcase size={14} /> Quick Demo Profile:
            </label>
            <select 
              className="preset-select" 
              onChange={(e) => {
                if (e.target.value && SAMPLE_RESUMES[e.target.value]) {
                  onResumeLoad(SAMPLE_RESUMES[e.target.value]);
                }
              }}
              defaultValue="software_engineer"
            >
              <option value="software_engineer">Alex (Senior Engineer)</option>
              <option value="product_manager">Elin (Product Manager)</option>
            </select>
          </div>

          <div className="preset-group">
            <label className="preset-label">
              <Globe size={14} /> Stockholm Job:
            </label>
            <select 
              className="preset-select"
              onChange={(e) => {
                const selected = SAMPLE_JOBS.find(j => j.id === e.target.value);
                if (selected) onJobLoad(selected);
              }}
              defaultValue="spotify_frontend"
            >
              <option value="spotify_frontend">Spotify (Senior Frontend)</option>
              <option value="klarna_fullstack">Klarna (Fullstack Engineer)</option>
              <option value="ericsson_cloud">Ericsson (Cloud DevOps)</option>
            </select>
          </div>
        </div>

        {/* Tab Navigation */}
        <nav className="navbar-nav">
          <button 
            className={`nav-tab ${activeTab === 'upload' ? 'active' : ''}`}
            onClick={() => setActiveTab('upload')}
          >
            <FileText size={16} />
            <span>Upload & Job</span>
          </button>

          <button 
            className={`nav-tab ${activeTab === 'score' ? 'active' : ''}`}
            onClick={() => setActiveTab('score')}
          >
            <BarChart3 size={16} />
            <span>ATS Audit</span>
            {atsScore !== null && (
              <span className={`score-pill ${atsScore >= 75 ? 'high' : atsScore >= 50 ? 'med' : 'low'}`}>
                {atsScore}%
              </span>
            )}
          </button>

          <button 
            className={`nav-tab ${activeTab === 'builder' ? 'active' : ''}`}
            onClick={() => setActiveTab('builder')}
          >
            <Sparkles size={16} />
            <span>Novoresume Editor</span>
          </button>

          <button 
            className={`nav-tab ${activeTab === 'cover_letter' ? 'active' : ''}`}
            onClick={() => setActiveTab('cover_letter')}
          >
            <Mail size={16} />
            <span>Cover Letter</span>
          </button>
        </nav>

        {/* Export Quick Action Button */}
        <div className="navbar-actions">
          <button className="btn-export-primary" onClick={onExportClick}>
            <Download size={16} />
            <span>Export (DOCX / PDF)</span>
          </button>
        </div>
      </div>
    </header>
  );
}
