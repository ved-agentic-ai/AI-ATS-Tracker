import React from 'react';
import { Mail, Phone, MapPin, Linkedin, Github, Globe } from 'lucide-react';

export default function ResumePreview({ 
  resume, 
  template = 'ats_minimal', 
  themeColor = '#1E293B',
  fontFamily = 'Inter'
}) {
  if (!resume) return null;

  const { personalInfo, summary, experience, education, skills, certifications, projects } = resume;

  return (
    <div className="resume-preview-container">
      <div 
        id="resume-paper-preview" 
        className={`resume-paper template-${template}`}
        style={{ fontFamily: fontFamily || 'Inter' }}
      >
        {/* Template Style 1: ATS Minimalist Standard */}
        {template === 'ats_minimal' && (
          <div className="layout-ats-minimal">
            {/* Header */}
            <header className="paper-header">
              <h1 className="header-name" style={{ color: themeColor }}>
                {personalInfo?.fullName || "Your Full Name"}
              </h1>
              {personalInfo?.jobTitle && (
                <div className="header-title">{personalInfo.jobTitle}</div>
              )}
              <div className="header-contacts">
                {personalInfo?.email && <span><Mail size={12} /> {personalInfo.email}</span>}
                {personalInfo?.phone && <span><Phone size={12} /> {personalInfo.phone}</span>}
                {personalInfo?.location && <span><MapPin size={12} /> {personalInfo.location}</span>}
                {personalInfo?.linkedin && <span><Linkedin size={12} /> {personalInfo.linkedin}</span>}
                {personalInfo?.github && <span><Github size={12} /> {personalInfo.github}</span>}
              </div>
            </header>

            {/* Summary */}
            {summary && (
              <section className="paper-section">
                <h2 className="section-heading" style={{ color: themeColor, borderColor: themeColor }}>
                  Professional Summary
                </h2>
                <p className="summary-text">{summary}</p>
              </section>
            )}

            {/* Experience */}
            {Array.isArray(experience) && experience.length > 0 && (
              <section className="paper-section">
                <h2 className="section-heading" style={{ color: themeColor, borderColor: themeColor }}>
                  Work Experience
                </h2>
                <div className="experience-list">
                  {experience.map((exp, i) => (
                    <div key={exp.id || i} className="experience-item">
                      <div className="exp-row-top">
                        <span className="exp-role">{exp.role}</span>
                        <span className="exp-date">
                          {exp.startDate} – {exp.current ? "Present" : exp.endDate}
                        </span>
                      </div>
                      <div className="exp-company-row">
                        <span className="exp-company">{exp.company}</span>
                        {exp.location && <span className="exp-location">• {exp.location}</span>}
                      </div>
                      {Array.isArray(exp.description) && (
                        <ul className="exp-bullets">
                          {exp.description.map((b, idx) => (
                            <li key={idx}>{b}</li>
                          ))}
                        </ul>
                      )}
                    </div>
                  ))}
                </div>
              </section>
            )}

            {/* Skills */}
            {skills && (
              <section className="paper-section">
                <h2 className="section-heading" style={{ color: themeColor, borderColor: themeColor }}>
                  Skills & Languages
                </h2>
                <div className="skills-block">
                  {Array.isArray(skills.technical) && skills.technical.length > 0 && (
                    <div className="skill-line">
                      <strong>Technical Skills: </strong>
                      {skills.technical.join(", ")}
                    </div>
                  )}
                  {Array.isArray(skills.soft) && skills.soft.length > 0 && (
                    <div className="skill-line">
                      <strong>Soft Skills: </strong>
                      {skills.soft.join(", ")}
                    </div>
                  )}
                  {Array.isArray(skills.languages) && skills.languages.length > 0 && (
                    <div className="skill-line">
                      <strong>Languages: </strong>
                      {skills.languages.join(" | ")}
                    </div>
                  )}
                </div>
              </section>
            )}

            {/* Education */}
            {Array.isArray(education) && education.length > 0 && (
              <section className="paper-section">
                <h2 className="section-heading" style={{ color: themeColor, borderColor: themeColor }}>
                  Education
                </h2>
                <div className="education-list">
                  {education.map((edu, i) => (
                    <div key={edu.id || i} className="edu-item">
                      <div className="edu-row">
                        <span className="edu-degree">{edu.degree}</span>
                        <span className="edu-date">{edu.startDate} – {edu.endDate}</span>
                      </div>
                      <div className="edu-institution">{edu.institution} ({edu.location})</div>
                    </div>
                  ))}
                </div>
              </section>
            )}
          </div>
        )}

        {/* Template Style 2: Nordic Modern Clean */}
        {template === 'nordic_modern' && (
          <div className="layout-nordic">
            <header className="nordic-header" style={{ backgroundColor: themeColor }}>
              <h1 className="nordic-name">{personalInfo?.fullName || "Your Full Name"}</h1>
              <div className="nordic-title">{personalInfo?.jobTitle}</div>
              <div className="nordic-contacts">
                {personalInfo?.email && <span>{personalInfo.email}</span>}
                {personalInfo?.phone && <span>• {personalInfo.phone}</span>}
                {personalInfo?.location && <span>• {personalInfo.location}</span>}
              </div>
            </header>

            <div className="nordic-body">
              {summary && (
                <section className="nordic-section">
                  <h2 className="nordic-heading" style={{ color: themeColor }}>Professional Profile</h2>
                  <p>{summary}</p>
                </section>
              )}

              {Array.isArray(experience) && (
                <section className="nordic-section">
                  <h2 className="nordic-heading" style={{ color: themeColor }}>Career Experience</h2>
                  {experience.map((exp, i) => (
                    <div key={i} className="nordic-exp">
                      <div className="nordic-exp-head">
                        <strong>{exp.role}</strong> at <em>{exp.company}</em>
                        <span className="nordic-date">{exp.startDate} – {exp.current ? "Present" : exp.endDate}</span>
                      </div>
                      <ul className="nordic-bullets">
                        {Array.isArray(exp.description) && exp.description.map((b, idx) => (
                          <li key={idx}>{b}</li>
                        ))}
                      </ul>
                    </div>
                  ))}
                </section>
              )}

              {skills && (
                <section className="nordic-section">
                  <h2 className="nordic-heading" style={{ color: themeColor }}>Core Competencies</h2>
                  <div className="nordic-pills">
                    {Array.isArray(skills.technical) && skills.technical.map((s, i) => (
                      <span key={i} className="nordic-pill" style={{ borderColor: themeColor }}>{s}</span>
                    ))}
                  </div>
                </section>
              )}

              {Array.isArray(education) && (
                <section className="nordic-section">
                  <h2 className="nordic-heading" style={{ color: themeColor }}>Education & Degrees</h2>
                  {education.map((edu, i) => (
                    <div key={i} className="nordic-edu">
                      <strong>{edu.degree}</strong> — {edu.institution} ({edu.startDate} – {edu.endDate})
                    </div>
                  ))}
                </section>
              )}
            </div>
          </div>
        )}

        {/* Template Style 3: Executive Sidebar */}
        {template === 'executive' && (
          <div className="layout-executive">
            <aside className="exec-sidebar" style={{ backgroundColor: themeColor }}>
              <h1 className="exec-name">{personalInfo?.fullName}</h1>
              <div className="exec-title">{personalInfo?.jobTitle}</div>

              <div className="exec-side-block">
                <h3>Contact</h3>
                <p>{personalInfo?.email}</p>
                <p>{personalInfo?.phone}</p>
                <p>{personalInfo?.location}</p>
              </div>

              {skills && (
                <div className="exec-side-block">
                  <h3>Key Skills</h3>
                  {Array.isArray(skills.technical) && skills.technical.map((s, i) => (
                    <div key={i} className="exec-skill-tag">{s}</div>
                  ))}
                </div>
              )}

              {skills?.languages && (
                <div className="exec-side-block">
                  <h3>Languages</h3>
                  {skills.languages.map((l, i) => <div key={i}>{l}</div>)}
                </div>
              )}
            </aside>

            <main className="exec-main">
              {summary && (
                <section className="exec-section">
                  <h2>Executive Summary</h2>
                  <p>{summary}</p>
                </section>
              )}

              {Array.isArray(experience) && (
                <section className="exec-section">
                  <h2>Work History</h2>
                  {experience.map((exp, i) => (
                    <div key={i} className="exec-exp-item">
                      <div className="exec-exp-title">{exp.role} | {exp.company}</div>
                      <div className="exec-exp-date">{exp.startDate} – {exp.current ? "Present" : exp.endDate}</div>
                      <ul>
                        {Array.isArray(exp.description) && exp.description.map((b, idx) => (
                          <li key={idx}>{b}</li>
                        ))}
                      </ul>
                    </div>
                  ))}
                </section>
              )}
            </main>
          </div>
        )}
      </div>
    </div>
  );
}
