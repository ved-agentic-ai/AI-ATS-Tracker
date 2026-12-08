import React from 'react';
import { 
  Sparkles, 
  CheckCircle, 
  AlertTriangle, 
  XCircle, 
  Plus, 
  ArrowRight, 
  Building2, 
  Award, 
  Check,
  ShieldCheck,
  Globe2
} from 'lucide-react';

export default function ATSScoreDashboard({ 
  atsResults, 
  targetJob, 
  onAddKeywordToResume, 
  onOpenEditor 
}) {
  if (!atsResults) {
    return (
      <div className="empty-audit-state">
        <AlertTriangle size={48} />
        <h2>No Audit Results Yet</h2>
        <p>Please upload your resume and paste a job description first.</p>
      </div>
    );
  }

  const {
    overallScore,
    keywordScore,
    hardSkillsScore,
    softSkillsScore,
    formatScore,
    swedishMarketScore,
    matchedKeywords,
    missingKeywords,
    auditChecks,
    swedishAdvice
  } = atsResults;

  const scoreColor = overallScore >= 75 ? '#10B981' : overallScore >= 55 ? '#F59E0B' : '#EF4444';
  const scoreLabel = overallScore >= 75 ? 'Strong ATS Match' : overallScore >= 55 ? 'Moderate Match (Tailoring Recommended)' : 'Low Match (Optimization Required)';

  return (
    <div className="ats-dashboard-container">
      {/* Top Banner */}
      <div className="audit-header">
        <div className="audit-header-info">
          <div className="target-company-badge">
            <Building2 size={14} /> Targeting: <strong>{targetJob.company || "Target Company"}</strong> — {targetJob.role || "Job Role"}
          </div>
          <h1 className="audit-title">ATS Resume Match Report</h1>
          <p className="audit-subtitle">
            Detailed breakdown of how your resume scores against Applicant Tracking Systems used in Sweden.
          </p>
        </div>

        <button className="btn-tailor-now-cta" onClick={onOpenEditor}>
          <Sparkles size={18} />
          <span>Open Novoresume Editor & 1-Click Auto Tailor</span>
          <ArrowRight size={18} />
        </button>
      </div>

      {/* Main Grid: Gauge Meter + Metric Cards */}
      <div className="audit-score-grid">
        {/* Left: Overall Score Gauge */}
        <div className="gauge-card">
          <div className="gauge-wrapper">
            <svg viewBox="0 0 100 100" className="gauge-svg">
              <circle
                cx="50"
                cy="50"
                r="42"
                className="gauge-bg"
              />
              <circle
                cx="50"
                cy="50"
                r="42"
                className="gauge-progress"
                style={{
                  strokeDasharray: 264,
                  strokeDashoffset: 264 - (264 * overallScore) / 100,
                  stroke: scoreColor
                }}
              />
            </svg>
            <div className="gauge-value">
              <span className="number" style={{ color: scoreColor }}>{overallScore}</span>
              <span className="percent">%</span>
            </div>
          </div>
          <div className="gauge-label" style={{ color: scoreColor }}>
            {scoreLabel}
          </div>
          <p className="gauge-hint">
            Resumes scoring 80%+ have a 4x higher response rate for Swedish tech roles.
          </p>
        </div>

        {/* Right: Sub-Score Cards */}
        <div className="metrics-grid">
          <div className="metric-card">
            <div className="metric-header">
              <span className="metric-name">Hard Skills Match</span>
              <span className="metric-val">{hardSkillsScore}%</span>
            </div>
            <div className="progress-bar-bg">
              <div className="progress-bar-fill" style={{ width: `${hardSkillsScore}%`, backgroundColor: '#3B82F6' }} />
            </div>
          </div>

          <div className="metric-card">
            <div className="metric-header">
              <span className="metric-name">Keyword Density</span>
              <span className="metric-val">{keywordScore}%</span>
            </div>
            <div className="progress-bar-bg">
              <div className="progress-bar-fill" style={{ width: `${keywordScore}%`, backgroundColor: '#8B5CF6' }} />
            </div>
          </div>

          <div className="metric-card">
            <div className="metric-header">
              <span className="metric-name">ATS Format Audit</span>
              <span className="metric-val">{formatScore}%</span>
            </div>
            <div className="progress-bar-bg">
              <div className="progress-bar-fill" style={{ width: `${formatScore}%`, backgroundColor: '#10B981' }} />
            </div>
          </div>

          <div className="metric-card">
            <div className="metric-header">
              <span className="metric-name">Stockholm / EU Fit</span>
              <span className="metric-val">{swedishMarketScore}%</span>
            </div>
            <div className="progress-bar-bg">
              <div className="progress-bar-fill" style={{ width: `${swedishMarketScore}%`, backgroundColor: '#06B6D4' }} />
            </div>
          </div>
        </div>
      </div>

      {/* Keywords Breakdown Section */}
      <div className="keywords-analysis-grid">
        {/* Missing Keywords Box */}
        <div className="keywords-card missing-card">
          <div className="keywords-card-header">
            <AlertTriangle className="icon-warning" size={20} />
            <div>
              <h3>Missing Critical Keywords ({missingKeywords?.length || 0})</h3>
              <p>Click any keyword to instantly inject it into your resume!</p>
            </div>
          </div>

          <div className="chips-wrapper">
            {missingKeywords && missingKeywords.length > 0 ? (
              missingKeywords.map((kw, i) => (
                <button 
                  key={i} 
                  className="chip chip-missing"
                  onClick={() => onAddKeywordToResume(kw)}
                  title="Click to add to Technical Skills"
                >
                  <Plus size={14} />
                  <span>{kw}</span>
                </button>
              ))
            ) : (
              <div className="all-matched-msg">
                <CheckCircle size={18} /> Fantastic! All major job posting keywords found in your resume.
              </div>
            )}
          </div>
        </div>

        {/* Matched Keywords Box */}
        <div className="keywords-card matched-card">
          <div className="keywords-card-header">
            <CheckCircle className="icon-success" size={20} />
            <div>
              <h3>Successfully Matched Keywords ({matchedKeywords?.length || 0})</h3>
              <p>Found in your resume text & skills</p>
            </div>
          </div>

          <div className="chips-wrapper">
            {matchedKeywords && matchedKeywords.map((kw, i) => (
              <span key={i} className="chip chip-matched">
                <Check size={14} />
                <span>{kw}</span>
              </span>
            ))}
          </div>
        </div>
      </div>

      {/* Audit Checklist & Swedish Market Recommendations */}
      <div className="audit-checks-grid">
        {/* Format Audit Checklist */}
        <div className="audit-box">
          <div className="box-title">
            <ShieldCheck size={20} />
            <h3>ATS Formatting & Structure Audit</h3>
          </div>

          <div className="checklist-items">
            {auditChecks && auditChecks.map((item, idx) => (
              <div key={idx} className={`check-item ${item.status}`}>
                <div className="check-icon">
                  {item.status === 'pass' && <CheckCircle size={18} className="pass-icon" />}
                  {item.status === 'warning' && <AlertTriangle size={18} className="warn-icon" />}
                  {item.status === 'fail' && <XCircle size={18} className="fail-icon" />}
                </div>
                <div className="check-text">
                  <div className="check-label">{item.label}</div>
                  <div className="check-detail">{item.detail}</div>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Swedish Market Specific Advice */}
        <div className="audit-box sweden-box">
          <div className="box-title">
            <Globe2 size={20} />
            <h3>Stockholm & Swedish Job Market Tips</h3>
          </div>

          <div className="advice-items">
            {swedishAdvice && swedishAdvice.map((adv, i) => (
              <div key={i} className="advice-item">
                <span className="flag-bullet">🇸🇪</span>
                <p>{adv}</p>
              </div>
            ))}
          </div>

          <div className="sweden-cta-box">
            <p>Ready to update your resume and generate a cover letter?</p>
            <button className="btn-launch-editor" onClick={onOpenEditor}>
              <Sparkles size={16} /> Open Editor & Live Preview
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
