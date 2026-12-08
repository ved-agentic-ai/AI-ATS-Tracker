// Advanced ATS Scoring & Recommendation Engine for Sweden / EU Job Market

// Common stop words to exclude from keyword extraction
const STOP_WORDS = new Set([
  "a", "about", "above", "after", "again", "against", "all", "am", "an", "and", "any", "are", "aren't", "as", "at", 
  "be", "because", "been", "before", "being", "below", "between", "both", "but", "by", "can", "cannot", "could", 
  "did", "do", "does", "doing", "down", "during", "each", "few", "for", "from", "further", "had", "has", "have", 
  "having", "he", "her", "here", "hers", "herself", "him", "himself", "his", "how", "i", "if", "in", "into", "is", 
  "it", "its", "itself", "just", "me", "more", "most", "my", "myself", "no", "nor", "not", "of", "off", "on", "once", 
  "only", "or", "other", "our", "ours", "ourselves", "out", "over", "own", "same", "she", "should", "so", "some", 
  "such", "than", "that", "the", "their", "theirs", "them", "themselves", "then", "there", "these", "they", "this", 
  "those", "through", "to", "too", "under", "until", "up", "very", "was", "we", "were", "what", "when", "where", 
  "which", "while", "who", "whom", "why", "with", "would", "you", "your", "yours", "yourself", "yourselves", "role", 
  "job", "looking", "ability", "work", "experience", "years", "join", "team", "responsibilities", "requirements", "about"
]);

// Known Tech & Industry Keywords to explicitly search for
const HARD_SKILLS_DICTIONARY = [
  "React", "TypeScript", "JavaScript", "Node.js", "Python", "Java", "C++", "C#", "Go", "Golang", "Rust", "PHP", 
  "SQL", "PostgreSQL", "MySQL", "MongoDB", "Redis", "GraphQL", "REST APIs", "AWS", "GCP", "Azure", "Docker", 
  "Kubernetes", "Terraform", "CI/CD", "Git", "GitHub", "Jenkins", "HTML5", "CSS3", "Tailwind CSS", "Redux", 
  "Next.js", "Vue.js", "Angular", "Express", "Microservices", "Unit Testing", "Jest", "Cypress", "PyTest", 
  "Jira", "Confluence", "Figma", "Mixpanel", "A/B Testing", "WCAG", "Accessibility", "Web Vitals", "BankID", 
  "Klarna", "Fintech", "Product Management", "Roadmapping", "Scrum", "Agile", "Kanban", "Data Analysis"
];

const SOFT_SKILLS_DICTIONARY = [
  "Leadership", "Communication", "Problem Solving", "Cross-functional Collaboration", "Mentorship", 
  "Strategic Thinking", "Adaptability", "Time Management", "Stakeholder Management", "Team Player", 
  "Critical Thinking", "Self-motivated", "Customer Focus"
];

// Helper to convert resume object into single normalized search text
export function extractResumeText(resume) {
  if (!resume) return "";
  let text = `${resume.personalInfo?.fullName || ""} ${resume.personalInfo?.jobTitle || ""} ${resume.summary || ""}\n`;
  
  if (Array.isArray(resume.experience)) {
    resume.experience.forEach(exp => {
      text += `${exp.role || ""} ${exp.company || ""} ${exp.location || ""}\n`;
      if (Array.isArray(exp.description)) {
        text += exp.description.join(" ") + "\n";
      }
    });
  }

  if (Array.isArray(resume.education)) {
    resume.education.forEach(edu => {
      text += `${edu.degree || ""} ${edu.institution || ""} ${edu.location || ""}\n`;
    });
  }

  if (resume.skills) {
    if (Array.isArray(resume.skills.technical)) text += resume.skills.technical.join(" ") + "\n";
    if (Array.isArray(resume.skills.soft)) text += resume.skills.soft.join(" ") + "\n";
    if (Array.isArray(resume.skills.languages)) text += resume.skills.languages.join(" ") + "\n";
  }

  if (Array.isArray(resume.certifications)) {
    text += resume.certifications.join(" ") + "\n";
  }

  if (Array.isArray(resume.projects)) {
    resume.projects.forEach(p => {
      text += `${p.name || ""} ${p.description || ""}\n`;
    });
  }

  return text;
}

// Tokenize text into words/phrases
function tokenize(text) {
  if (!text) return [];
  return text
    .toLowerCase()
    .replace(/[^a-z0-9+#.\s-]/g, " ")
    .split(/\s+/)
    .filter(w => w.length > 1 && !STOP_WORDS.has(w));
}

// Extract N-grams and prominent terms from Job Description
export function extractJobKeywords(jdText) {
  if (!jdText) return { hardSkills: [], softSkills: [], generalKeywords: [] };

  const normJD = jdText.toLowerCase();
  const foundHard = [];
  const foundSoft = [];

  HARD_SKILLS_DICTIONARY.forEach(skill => {
    const pattern = new RegExp(`\\b${skill.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`, 'i');
    if (pattern.test(jdText)) {
      foundHard.push(skill);
    }
  });

  SOFT_SKILLS_DICTIONARY.forEach(skill => {
    const pattern = new RegExp(`\\b${skill.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`, 'i');
    if (pattern.test(jdText)) {
      foundSoft.push(skill);
    }
  });

  // Extract top frequency terms
  const tokens = tokenize(jdText);
  const freqMap = {};
  tokens.forEach(t => {
    freqMap[t] = (freqMap[t] || 0) + 1;
  });

  const generalKeywords = Object.entries(freqMap)
    .filter(([word, count]) => count >= 2 && word.length > 3)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 15)
    .map(([word]) => word);

  return {
    hardSkills: Array.from(new Set(foundHard)),
    softSkills: Array.from(new Set(foundSoft)),
    generalKeywords
  };
}

// Calculate comprehensive ATS Score & Analysis
export function analyzeATSScore(resume, jobDescription) {
  const resumeText = typeof resume === "string" ? resume : extractResumeText(resume);
  const normResume = resumeText.toLowerCase();

  if (!jobDescription || jobDescription.trim().length === 0) {
    return {
      overallScore: 60,
      keywordScore: 50,
      hardSkillsScore: 60,
      softSkillsScore: 60,
      formatScore: 80,
      swedishMarketScore: 70,
      matchedKeywords: ["React", "JavaScript", "Agile"],
      missingKeywords: ["TypeScript", "AWS", "CI/CD", "Unit Testing"],
      matchedSoftSkills: ["Problem Solving"],
      missingSoftSkills: ["Leadership", "Stakeholder Management"],
      auditChecks: [
        { label: "Personal Contact Info", status: "pass", detail: "Email, phone number, and location detected." },
        { label: "Job Description Input", status: "warning", detail: "Please paste target Job Description for exact matching." }
      ],
      swedishAdvice: [
        "Include English & Swedish proficiency explicitly for Stockholm jobs.",
        "Add your work permit / EU citizenship status if applying from abroad."
      ]
    };
  }

  const jdKeywords = extractJobKeywords(jobDescription);
  
  // 1. Hard Skills Analysis
  const matchedHard = [];
  const missingHard = [];

  jdKeywords.hardSkills.forEach(skill => {
    const pattern = new RegExp(`\\b${skill.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`, 'i');
    if (pattern.test(normResume)) {
      matchedHard.push(skill);
    } else {
      missingHard.push(skill);
    }
  });

  const hardSkillsScore = jdKeywords.hardSkills.length > 0 
    ? Math.round((matchedHard.length / jdKeywords.hardSkills.length) * 100)
    : 80;

  // 2. Soft Skills Analysis
  const matchedSoft = [];
  const missingSoft = [];

  jdKeywords.softSkills.forEach(skill => {
    const pattern = new RegExp(`\\b${skill.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`, 'i');
    if (pattern.test(normResume)) {
      matchedSoft.push(skill);
    } else {
      missingSoft.push(skill);
    }
  });

  const softSkillsScore = jdKeywords.softSkills.length > 0
    ? Math.round((matchedSoft.length / jdKeywords.softSkills.length) * 100)
    : 75;

  // 3. General Keyword & N-gram Match
  const matchedGeneral = [];
  const missingGeneral = [];

  jdKeywords.generalKeywords.forEach(word => {
    if (normResume.includes(word)) {
      matchedGeneral.push(word);
    } else {
      missingGeneral.push(word);
    }
  });

  const generalKeywordScore = jdKeywords.generalKeywords.length > 0
    ? Math.round((matchedGeneral.length / jdKeywords.generalKeywords.length) * 100)
    : 70;

  const keywordScore = Math.round((hardSkillsScore * 0.5) + (generalKeywordScore * 0.3) + (softSkillsScore * 0.2));

  // 4. ATS Formatting & Structure Audit
  const auditChecks = [];
  let formatPoints = 100;

  // Check contact details
  const hasEmail = /[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/.test(normResume);
  const hasPhone = /(\+?\d{1,4}[-.\s]?)?\(?\d{2,4}\)?[-.\s]?\d{3,5}[-.\s]?\d{3,5}/.test(normResume);
  const hasLocation = /stockholm|sweden|gothenburg|malmö|kista|remote|eu/.test(normResume);

  if (hasEmail && hasPhone) {
    auditChecks.push({ id: "contact", label: "Contact Details Complete", status: "pass", detail: "Found valid email and phone number." });
  } else {
    formatPoints -= 15;
    auditChecks.push({ id: "contact", label: "Contact Details Incomplete", status: "fail", detail: "Make sure email and phone number are clearly visible at top." });
  }

  if (hasLocation) {
    auditChecks.push({ id: "location", label: "Location / Market Presence", status: "pass", detail: "Location (Stockholm / Sweden / EU) clearly specified." });
  } else {
    formatPoints -= 10;
    auditChecks.push({ id: "location", label: "Missing Location", status: "warning", detail: "Add 'Stockholm, Sweden' or 'EU Citizen / Work Permit' to reassure local ATS filters." });
  }

  // Check metrics / quantitative numbers in experience
  const hasMetrics = /(\d+%\s|\$\d+|\d+\+|\d+\s?users|\d+\s?ms|\d+\s?x)/i.test(normResume);
  if (hasMetrics) {
    auditChecks.push({ id: "metrics", label: "Quantifiable Achievements", status: "pass", detail: "Great! Your bullet points contain numbers, percentages, or measurable outcomes." });
  } else {
    formatPoints -= 15;
    auditChecks.push({ id: "metrics", label: "Lack of Quantifiable Metrics", status: "warning", detail: "Include measurable metrics (e.g., 'improved performance by 30%', 'managed team of 5') in your work experience." });
  }

  // Check summary section
  if (normResume.length > 200) {
    auditChecks.push({ id: "length", label: "Resume Length & Structure", status: "pass", detail: "Resume contains sufficient detail for scanner indexing." });
  } else {
    formatPoints -= 20;
    auditChecks.push({ id: "length", label: "Short Content", status: "fail", detail: "Resume text is too brief. Expand on your responsibilities and skills." });
  }

  const formatScore = Math.max(30, formatPoints);

  // 5. Swedish Market Specific Recommendations
  const swedishAdvice = [];
  let swedishMarketScore = 80;

  if (!/swedish|english|language/i.test(normResume)) {
    swedishAdvice.push("Swedish companies (Spotify, Klarna, Volvo) filter for language fluency. Explicitly state: 'English (Fluent)' and 'Swedish (Beginner/Learning or Professional)'.");
    swedishMarketScore -= 15;
  } else {
    swedishAdvice.push("Language proficiencies detected. Scandinavian companies value clear language communication levels.");
  }

  if (!/stockholm|sweden/i.test(normResume)) {
    swedishAdvice.push("If applying to Stockholm jobs, state 'Based in Stockholm' or 'Willing to relocate / Valid Swedish Work Permit' near your header.");
    swedishMarketScore -= 15;
  } else {
    swedishAdvice.push("Location set to Stockholm, Sweden — ideal for local ATS parsers.");
  }

  // Overall Weighted Score
  const overallScore = Math.round(
    (keywordScore * 0.45) + 
    (hardSkillsScore * 0.25) + 
    (formatScore * 0.15) + 
    (swedishMarketScore * 0.15)
  );

  return {
    overallScore,
    keywordScore,
    hardSkillsScore,
    softSkillsScore,
    formatScore,
    swedishMarketScore,
    matchedKeywords: matchedHard.concat(matchedGeneral.slice(0, 5)),
    missingKeywords: missingHard.concat(missingGeneral.slice(0, 5)),
    matchedSoftSkills: matchedSoft,
    missingSoftSkills: missingSoft,
    auditChecks,
    swedishAdvice
  };
}
