import React, { useState } from 'react';
import { 
  Sparkles, 
  User, 
  FileText, 
  Briefcase, 
  GraduationCap, 
  Wrench, 
  Palette, 
  Plus, 
  Trash2, 
  Check, 
  Wand2,
  Eye
} from 'lucide-react';
import ResumePreview from './ResumePreview';
import { tailorResumeForJob } from '../services/aiTailor';

export default function ResumeEditor({ 
  resume, 
  setResume, 
  targetJob, 
  onExportClick 
}) {
  const [activeSection, setActiveSection] = useState('summary');
  const [template, setTemplate] = useState('ats_minimal');
  const [themeColor, setThemeColor] = useState('#1E293B');
  const [isTailoring, setIsTailoring] = useState(false);
  const [tailorSuccessMsg, setTailorSuccessMsg] = useState(null);

  if (!resume) return null;

  // 1-Click AI Tailor trigger
  const handleAutoTailor = () => {
    setIsTailoring(true);
    setTimeout(() => {
      const tailored = tailorResumeForJob(resume, targetJob.description, targetJob.role, targetJob.company);
      if (tailored) {
        setResume(tailored);
        setTailorSuccessMsg(`Successfully tailored resume for ${targetJob.role || "Job"} at ${targetJob.company || "Target Company"}!`);
        setTimeout(() => setTailorSuccessMsg(null), 5000);
      }
      setIsTailoring(false);
    }, 600);
  };

  // Field update helpers
  const updatePersonalInfo = (field, val) => {
    setResume({
      ...resume,
      personalInfo: { ...(resume.personalInfo || {}), [field]: val }
    });
  };

  const updateExperienceBullet = (expIndex, bulletIndex, val) => {
    const updatedExp = [...(resume.experience || [])];
    if (updatedExp[expIndex] && updatedExp[expIndex].description) {
      updatedExp[expIndex].description[bulletIndex] = val;
      setResume({ ...resume, experience: updatedExp });
    }
  };

  const addExperienceBullet = (expIndex) => {
    const updatedExp = [...(resume.experience || [])];
    if (updatedExp[expIndex]) {
      updatedExp[expIndex].description = [...(updatedExp[expIndex].description || []), "Delivered project milestones ahead of schedule."];
      setResume({ ...resume, experience: updatedExp });
    }
  };

  const removeExperienceBullet = (expIndex, bulletIndex) => {
    const updatedExp = [...(resume.experience || [])];
    if (updatedExp[expIndex] && updatedExp[expIndex].description) {
      updatedExp[expIndex].description.splice(bulletIndex, 1);
      setResume({ ...resume, experience: updatedExp });
    }
  };

  const addSkill = (type, skillName) => {
    if (!skillName.trim()) return;
    const current = resume.skills?.[type] || [];
    setResume({
      ...resume,
      skills: {
        ...(resume.skills || {}),
        [type]: [...current, skillName.trim()]
      }
    });
  };

  const removeSkill = (type, skillIndex) => {
    const current = [...(resume.skills?.[type] || [])];
    current.splice(skillIndex, 1);
    setResume({
      ...resume,
      skills: { ...(resume.skills || {}), [type]: current }
    });
  };

  return (
    <div className="novoresume-editor-container">
      {/* AI Tailor Action Bar */}
      <div className="editor-action-bar">
        <div className="action-bar-info">
          <div className="target-job-tag">
            Target: <strong>{targetJob.role || "Job Role"}</strong> @ {targetJob.company || "Company"}
          </div>
        </div>

        <div className="action-bar-btns">
          <button 
            className={`btn-ai-tailor-sparkle ${isTailoring ? 'loading' : ''}`}
            onClick={handleAutoTailor}
            disabled={isTailoring}
          >
            <Wand2 size={18} />
            <span>{isTailoring ? "Tailoring Content..." : "⚡ 1-Click AI Auto-Tailor to JD"}</span>
          </button>

          <button className="btn-export-quick" onClick={onExportClick}>
            Export Word / PDF
          </button>
        </div>
      </div>

      {tailorSuccessMsg && (
        <div className="tailor-success-toast">
          <Check size={18} />
          <span>{tailorSuccessMsg}</span>
        </div>
      )}

      {/* Split Screen Layout: Left Editor | Right Paper Preview */}
      <div className="novoresume-split-layout">
        {/* Left Side Controls Panel */}
        <div className="editor-controls-panel">
          {/* Section Navigation Tabs */}
          <div className="section-tabs-header">
            <button className={activeSection === 'summary' ? 'active' : ''} onClick={() => setActiveSection('summary')}>
              <FileText size={15} /> Summary
            </button>
            <button className={activeSection === 'experience' ? 'active' : ''} onClick={() => setActiveSection('experience')}>
              <Briefcase size={15} /> Experience
            </button>
            <button className={activeSection === 'skills' ? 'active' : ''} onClick={() => setActiveSection('skills')}>
              <Wrench size={15} /> Skills
            </button>
            <button className={activeSection === 'personal' ? 'active' : ''} onClick={() => setActiveSection('personal')}>
              <User size={15} /> Contact Info
            </button>
            <button className={activeSection === 'education' ? 'active' : ''} onClick={() => setActiveSection('education')}>
              <GraduationCap size={15} /> Education
            </button>
            <button className={activeSection === 'style' ? 'active' : ''} onClick={() => setActiveSection('style')}>
              <Palette size={15} /> Template
            </button>
          </div>

          {/* Editor Form Content */}
          <div className="editor-form-body">
            {/* 1. Professional Summary Editor */}
            {activeSection === 'summary' && (
              <div className="form-section-block">
                <h3>Professional Summary</h3>
                <p className="form-help-text">Craft a 3-4 sentence hook summarizing your expertise for Stockholm recruiters.</p>
                <textarea 
                  className="editor-textarea"
                  rows={6}
                  value={resume.summary || ""}
                  onChange={(e) => setResume({ ...resume, summary: e.target.value })}
                />
              </div>
            )}

            {/* 2. Experience Editor */}
            {activeSection === 'experience' && (
              <div className="form-section-block">
                <h3>Work Experience Bullet Points</h3>
                {Array.isArray(resume.experience) && resume.experience.map((exp, expIdx) => (
                  <div key={exp.id || expIdx} className="exp-edit-card">
                    <div className="exp-card-head">
                      <strong>{exp.role}</strong> at {exp.company}
                    </div>
                    <div className="exp-bullets-edit-list">
                      {Array.isArray(exp.description) && exp.description.map((bullet, bulletIdx) => (
                        <div key={bulletIdx} className="bullet-edit-row">
                          <textarea 
                            className="bullet-input"
                            rows={2}
                            value={bullet}
                            onChange={(e) => updateExperienceBullet(expIdx, bulletIdx, e.target.value)}
                          />
                          <button 
                            className="btn-icon-danger"
                            onClick={() => removeExperienceBullet(expIdx, bulletIdx)}
                            title="Delete Bullet Point"
                          >
                            <Trash2 size={14} />
                          </button>
                        </div>
                      ))}
                    </div>
                    <button className="btn-add-bullet" onClick={() => addExperienceBullet(expIdx)}>
                      <Plus size={14} /> Add Bullet Point
                    </button>
                  </div>
                ))}
              </div>
            )}

            {/* 3. Skills Editor */}
            {activeSection === 'skills' && (
              <div className="form-section-block">
                <h3>Technical & Soft Skills</h3>
                <div className="skills-edit-group">
                  <label className="input-label">Technical Skills & Tools:</label>
                  <div className="skills-chip-cloud">
                    {resume.skills?.technical?.map((s, i) => (
                      <span key={i} className="skill-edit-chip">
                        {s}
                        <button onClick={() => removeSkill('technical', i)}><Trash2 size={12} /></button>
                      </span>
                    ))}
                  </div>
                </div>
              </div>
            )}

            {/* 4. Personal Info Editor */}
            {activeSection === 'personal' && (
              <div className="form-section-block">
                <h3>Personal Information</h3>
                <div className="form-grid-2col">
                  <div>
                    <label className="input-label">Full Name:</label>
                    <input 
                      type="text" 
                      className="text-input"
                      value={resume.personalInfo?.fullName || ""}
                      onChange={(e) => updatePersonalInfo('fullName', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="input-label">Target Job Title:</label>
                    <input 
                      type="text" 
                      className="text-input"
                      value={resume.personalInfo?.jobTitle || ""}
                      onChange={(e) => updatePersonalInfo('jobTitle', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="input-label">Email:</label>
                    <input 
                      type="text" 
                      className="text-input"
                      value={resume.personalInfo?.email || ""}
                      onChange={(e) => updatePersonalInfo('email', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="input-label">Phone:</label>
                    <input 
                      type="text" 
                      className="text-input"
                      value={resume.personalInfo?.phone || ""}
                      onChange={(e) => updatePersonalInfo('phone', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="input-label">Location (Stockholm, Sweden):</label>
                    <input 
                      type="text" 
                      className="text-input"
                      value={resume.personalInfo?.location || ""}
                      onChange={(e) => updatePersonalInfo('location', e.target.value)}
                    />
                  </div>
                  <div>
                    <label className="input-label">LinkedIn Profile:</label>
                    <input 
                      type="text" 
                      className="text-input"
                      value={resume.personalInfo?.linkedin || ""}
                      onChange={(e) => updatePersonalInfo('linkedin', e.target.value)}
                    />
                  </div>
                </div>
              </div>
            )}

            {/* 5. Style & Template Picker */}
            {activeSection === 'style' && (
              <div className="form-section-block">
                <h3>Choose ATS Template & Accent</h3>
                <div className="template-grid">
                  <button 
                    className={`template-card ${template === 'ats_minimal' ? 'selected' : ''}`}
                    onClick={() => setTemplate('ats_minimal')}
                  >
                    <div className="tpl-name">ATS Standard Minimal</div>
                    <div className="tpl-desc">100% scanner safe single column layout</div>
                  </button>

                  <button 
                    className={`template-card ${template === 'nordic_modern' ? 'selected' : ''}`}
                    onClick={() => setTemplate('nordic_modern')}
                  >
                    <div className="tpl-name">Nordic Modern Tech</div>
                    <div className="tpl-desc">Sleek header banner with accent chips</div>
                  </button>

                  <button 
                    className={`template-card ${template === 'executive' ? 'selected' : ''}`}
                    onClick={() => setTemplate('executive')}
                  >
                    <div className="tpl-name">Executive Sidebar</div>
                    <div className="tpl-desc">Structured two-column layout for senior roles</div>
                  </button>
                </div>

                <div className="color-picker-group margin-top">
                  <label className="input-label">Accent Theme Color:</label>
                  <div className="color-swatches">
                    {['#1E293B', '#0F766E', '#1D4ED8', '#6D28D9', '#B91C1C'].map(c => (
                      <button 
                        key={c}
                        className={`swatch ${themeColor === c ? 'active' : ''}`}
                        style={{ backgroundColor: c }}
                        onClick={() => setThemeColor(c)}
                      />
                    ))}
                  </div>
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Right Side Live Paper Preview */}
        <div className="editor-preview-panel">
          <div className="preview-toolbar">
            <span className="preview-title"><Eye size={14} /> Live A4 Paper Preview</span>
            <span className="preview-template-tag">Template: {template}</span>
          </div>

          <div className="preview-paper-stage">
            <ResumePreview 
              resume={resume} 
              template={template} 
              themeColor={themeColor} 
            />
          </div>
        </div>
      </div>
    </div>
  );
}
