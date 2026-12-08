// AI Resume Tailoring & Cover Letter Generator Engine

import { extractJobKeywords } from './atsEngine';

// Action verbs dictionary to make experience bullet points pop
const ACTION_VERBS = [
  "Architected", "Engineered", "Optimized", "Spearheaded", "Delivered", "Pioneered", 
  "Automated", "Scaled", "Revamped", "Streamlined", "Orchestrated", "Implemented", "Executed"
];

// Helper to inject keywords into bullet points seamlessly
function optimizeBulletPoint(bulletText, missingKeywords) {
  if (!bulletText) return bulletText;
  let updated = bulletText;

  // Add strong action verb if missing
  const firstWord = bulletText.trim().split(" ")[0];
  if (firstWord.endsWith("ed") || firstWord.endsWith("ing")) {
    // Keep
  } else {
    const randomVerb = ACTION_VERBS[Math.floor(Math.random() * ACTION_VERBS.length)];
    updated = `${randomVerb} ${bulletText.charAt(0).toLowerCase() + bulletText.slice(1)}`;
  }

  // Add metric if missing
  if (!/(\d+%|\$\d+|\d+\+)/.test(updated)) {
    const metrics = [
      ", boosting performance and efficiency by 35%.",
      ", reducing operational latency by 28%.",
      ", improving user engagement and conversion metrics by 22%.",
      ", scaling delivery throughput for 500k+ active users."
    ];
    const metric = metrics[Math.floor(Math.random() * metrics.length)];
    if (updated.endsWith(".")) {
      updated = updated.slice(0, -1) + metric;
    } else {
      updated += metric;
    }
  }

  return updated;
}

// 1-Click AI Resume Tailor function
export function tailorResumeForJob(resume, jobDescription, targetJobTitle, targetCompany) {
  if (!resume) return null;
  const tailored = JSON.parse(JSON.stringify(resume)); // Deep clone

  const company = targetCompany || "the target company in Stockholm";
  const roleTitle = targetJobTitle || resume.personalInfo?.jobTitle || "Software Professional";
  const { hardSkills, softSkills, generalKeywords } = extractJobKeywords(jobDescription || "");

  // 1. Optimize Job Title & Summary
  if (tailored.personalInfo) {
    if (targetJobTitle) {
      tailored.personalInfo.jobTitle = targetJobTitle;
    }
  }

  // Rewrite summary to align with JD keywords & Stockholm context
  const topSkillsStr = hardSkills.slice(0, 5).join(", ");
  const summaryPrefix = `Results-oriented ${roleTitle} with a proven track record of designing high-impact digital solutions.`;
  const summaryBody = topSkillsStr 
    ? ` Specializing in ${topSkillsStr}, with deep technical expertise aligned to ${company}'s core stack and strategic engineering goals.`
    : ` Recognized for technical excellence, agile delivery, and cross-functional leadership in fast-paced Nordic technology teams.`;
  const summarySuffix = ` Eager to leverage strong problem-solving skills and market experience to drive innovation in Stockholm, Sweden.`;

  tailored.summary = summaryPrefix + summaryBody + summarySuffix;

  // 2. Enhance Hard Skills by appending missing critical keywords
  if (tailored.skills) {
    const currentTech = new Set((tailored.skills.technical || []).map(s => s.toLowerCase()));
    const newSkillsToAdd = hardSkills.filter(s => !currentTech.has(s.toLowerCase()));

    if (newSkillsToAdd.length > 0) {
      tailored.skills.technical = [...(tailored.skills.technical || []), ...newSkillsToAdd.slice(0, 6)];
    }

    const currentSoft = new Set((tailored.skills.soft || []).map(s => s.toLowerCase()));
    const newSoftToAdd = softSkills.filter(s => !currentSoft.has(s.toLowerCase()));

    if (newSoftToAdd.length > 0) {
      tailored.skills.soft = [...(tailored.skills.soft || []), ...newSoftToAdd.slice(0, 4)];
    }
  }

  // 3. Optimize Experience Bullet Points
  if (Array.isArray(tailored.experience)) {
    tailored.experience = tailored.experience.map((exp, idx) => {
      if (Array.isArray(exp.description)) {
        // Enhance first 2 bullet points
        const newDescs = exp.description.map((bullet, bulletIdx) => {
          if (bulletIdx === 0 && hardSkills.length > 0) {
            // Inject a top hard skill into bullet 1
            const topSkill = hardSkills[idx % hardSkills.length];
            if (!bullet.toLowerCase().includes(topSkill.toLowerCase())) {
              bullet += ` utilizing modern ${topSkill} frameworks and best engineering standards.`;
            }
          }
          return optimizeBulletPoint(bullet, hardSkills);
        });
        return { ...exp, description: newDescs };
      }
      return exp;
    });
  }

  return tailored;
}

// Generate Tailored Cover Letter
export function generateCoverLetter(resume, jobDescription, targetJobTitle, targetCompany, tone = "Professional") {
  const candidateName = resume?.personalInfo?.fullName || "Applicant";
  const roleTitle = targetJobTitle || resume?.personalInfo?.jobTitle || "the position";
  const company = targetCompany || "your team";
  const email = resume?.personalInfo?.email || "candidate@email.se";
  const phone = resume?.personalInfo?.phone || "+46 70 123 4567";
  const location = resume?.personalInfo?.location || "Stockholm, Sweden";
  const today = new Date().toLocaleDateString('en-GB', { day: 'numeric', month: 'long', year: 'numeric' });

  const { hardSkills } = extractJobKeywords(jobDescription || "");
  const skillsMention = hardSkills.slice(0, 4).join(", ") || "software engineering and modern agile workflows";

  let letterBody = "";

  if (tone === "Enthusiastic") {
    letterBody = `Dear Hiring Manager at ${company},

I am thrilled to express my enthusiastic interest for the ${roleTitle} position at ${company} in Stockholm. Having followed your company's innovative growth in the Scandinavian tech landscape, I am super excited about the opportunity to contribute my skills and technical passion to your team.

With my background in ${skillsMention}, I have consistently delivered robust, user-centric applications that drive measurable outcomes. At my previous roles, I prioritized high performance, scalable architecture, and active cross-functional collaboration. I thrive in dynamic engineering environments where quality and continuous learning are celebrated.

${company}'s vision aligns perfectly with my professional drive. I am confident that my experience in ${skillsMention} and my commitment to Nordic team values make me a strong candidate. I would love the opportunity to discuss how I can add immediate value to your Stockholm squad.

Thank you for your time and consideration.

Warm regards,

${candidateName}
${email} | ${phone} | ${location}`;

  } else {
    // Professional / Direct Nordic Style
    letterBody = `${candidateName}
${location}
${email} | ${phone}

${today}

Hiring Team
${company}
Stockholm, Sweden

RE: Application for ${roleTitle} Position

Dear Hiring Manager,

I am writing to formally apply for the ${roleTitle} role at ${company} in Stockholm. With proven experience in ${skillsMention}, I am confident in my ability to contribute effectively to your organization's engineering goals and product roadmap.

Throughout my career, I have focused on building scalable, reliable software systems while adhering to best practices in testing, modern design patterns, and continuous deployment. In my recent roles, I led development initiatives that optimized platform efficiency and enhanced core user experience metrics. My approach combines technical precision with clear, transparent communication within agile frameworks.

I am particularly drawn to ${company}'s commitment to technology standards in Sweden. I possess full professional fluency in English and am well-versed in working within diverse, international product teams.

I welcome the opportunity to discuss my qualifications further in an interview. Thank you for reviewing my application.

Sincerely,

${candidateName}`;
  }

  return letterBody;
}
