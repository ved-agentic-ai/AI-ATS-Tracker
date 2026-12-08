import React, { useState, useEffect } from 'react';
import Navbar from './components/Navbar';
import UploadSection from './components/UploadSection';
import ATSScoreDashboard from './components/ATSScoreDashboard';
import ResumeEditor from './components/ResumeEditor';
import CoverLetterBuilder from './components/CoverLetterBuilder';
import ExportModal from './components/ExportModal';

import { SAMPLE_RESUMES } from './data/sampleResumes';
import { SAMPLE_JOBS } from './data/sampleJobs';
import { analyzeATSScore, extractResumeText } from './services/atsEngine';

export default function App() {
  const [activeTab, setActiveTab] = useState('upload');
  
  // Resume & Job Posting state initialized with realistic Stockholm defaults
  const [parsedResume, setParsedResume] = useState(SAMPLE_RESUMES.software_engineer);
  const [resumeText, setResumeText] = useState(extractResumeText(SAMPLE_RESUMES.software_engineer));
  const [targetJob, setTargetJob] = useState(SAMPLE_JOBS[0]);
  
  const [atsResults, setAtsResults] = useState(null);
  const [isExportModalOpen, setIsExportModalOpen] = useState(false);

  // Auto-calculate initial ATS score on load
  useEffect(() => {
    if (parsedResume && targetJob) {
      const results = analyzeATSScore(parsedResume, targetJob.description);
      setAtsResults(results);
    }
  }, []);

  // Run ATS analysis
  const handleAnalyzeATS = () => {
    const results = analyzeATSScore(parsedResume || resumeText, targetJob.description);
    setAtsResults(results);
    setActiveTab('score');
  };

  // Quick 1-click add keyword to technical skills
  const handleAddKeywordToResume = (keyword) => {
    if (!keyword || !parsedResume) return;

    const currentSkills = parsedResume.skills?.technical || [];
    if (!currentSkills.map(s => s.toLowerCase()).includes(keyword.toLowerCase())) {
      const updatedResume = {
        ...parsedResume,
        skills: {
          ...(parsedResume.skills || {}),
          technical: [...currentSkills, keyword]
        }
      };

      setParsedResume(updatedResume);
      
      // Recalculate score immediately
      const updatedResults = analyzeATSScore(updatedResume, targetJob.description);
      setAtsResults(updatedResults);
    }
  };

  // Preset Loaders
  const handleResumeLoad = (newResume) => {
    setParsedResume(newResume);
    setResumeText(extractResumeText(newResume));
    const results = analyzeATSScore(newResume, targetJob.description);
    setAtsResults(results);
  };

  const handleJobLoad = (newJob) => {
    setTargetJob(newJob);
    const results = analyzeATSScore(parsedResume, newJob.description);
    setAtsResults(results);
  };

  return (
    <div className="app-root">
      <Navbar 
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        onResumeLoad={handleResumeLoad}
        onJobLoad={handleJobLoad}
        atsScore={atsResults ? atsResults.overallScore : null}
        onExportClick={() => setIsExportModalOpen(true)}
      />

      <main className="app-main">
        {activeTab === 'upload' && (
          <UploadSection 
            resumeText={resumeText}
            setResumeText={setResumeText}
            parsedResume={parsedResume}
            setParsedResume={setParsedResume}
            targetJob={targetJob}
            setTargetJob={setTargetJob}
            onAnalyzeATS={handleAnalyzeATS}
          />
        )}

        {activeTab === 'score' && (
          <ATSScoreDashboard 
            atsResults={atsResults}
            targetJob={targetJob}
            onAddKeywordToResume={handleAddKeywordToResume}
            onOpenEditor={() => setActiveTab('builder')}
          />
        )}

        {activeTab === 'builder' && (
          <ResumeEditor 
            resume={parsedResume}
            setResume={(updated) => {
              setParsedResume(updated);
              setAtsResults(analyzeATSScore(updated, targetJob.description));
            }}
            targetJob={targetJob}
            onExportClick={() => setIsExportModalOpen(true)}
          />
        )}

        {activeTab === 'cover_letter' && (
          <CoverLetterBuilder 
            resume={parsedResume}
            targetJob={targetJob}
          />
        )}
      </main>

      <ExportModal 
        isOpen={isExportModalOpen}
        onClose={() => setIsExportModalOpen(false)}
        resume={parsedResume}
      />
    </div>
  );
}
