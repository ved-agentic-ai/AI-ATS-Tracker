// ---------- ATS engine (ported from src/services/atsEngine.js, with fixes) ----------
const STOP_WORDS = new Set((
  "a about above after again against all am an and any are as at be because been before being below between both but by can cannot could " +
  "did do does doing down during each few for from further had has have having he her here hers him his how i if in into is it its itself just " +
  "me more most my no nor not of off on once only or other our ours out over own same she should so some such than that the their theirs them " +
  "then there these they this those through to too under until up very was we were what when where which while who whom why will with would you " +
  "your yours role job looking ability work experience years year join team responsibilities requirements also well within across using strong " +
  "good great new including etc plus able must need needs want like make help " +
  // Swedish
  "och att det som för med har är på av till vi du en ett om kommer inom samt eller kan din ditt dina våra vår vara hos oss dig ska bli mer " +
  // Finnish
  "ja on että sekä tai ole olla kanssa myös meidän sinä jotka joka sinun meillä tässä työ työssä"
).split(/\s+/));

const HARD_SKILLS = [
  "React","TypeScript","JavaScript","Node.js","Python","Java","C++","C#",".NET","Go","Golang","Rust","PHP","Kotlin","Swift","Scala","Ruby",
  "SQL","PostgreSQL","MySQL","MongoDB","Redis","DynamoDB","Elasticsearch","Kafka","Spark","Airflow","dbt","Snowflake","BigQuery",
  "GraphQL","REST","REST APIs","AWS","GCP","Azure","Docker","Kubernetes","Helm","Terraform","CI/CD","Git","GitHub","GitHub Actions","GitLab","Jenkins",
  "Linux","Prometheus","Grafana","ELK","Microservices","HTML","CSS","Tailwind CSS","Redux","Zustand","Next.js","Vue.js","Angular","Spring","Django","Flask",
  "Express","Unit Testing","Jest","Cypress","Playwright","PyTest","React Testing Library","Jira","Confluence","Figma","Mixpanel","Amplitude",
  "A/B Testing","WCAG","Accessibility","Web Vitals","OAuth2","BankID","Power BI","Tableau","Excel","Looker","Salesforce","SAP","HubSpot",
  "Machine Learning","Deep Learning","NLP","LLM","PyTorch","TensorFlow","Pandas","Data Analysis","Data Modeling","ETL","Statistics",
  "Product Management","Roadmapping","Scrum","Agile","Kanban","SAFe","ITIL","GDPR","ISO 27001","Fintech","Payments","Credit Risk","AML","KYC"
];

const SOFT_SKILLS = [
  "Leadership","Communication","Problem Solving","Cross-functional Collaboration","Collaboration","Mentorship","Mentoring",
  "Strategic Thinking","Adaptability","Time Management","Stakeholder Management","Team Player","Critical Thinking",
  "Self-motivated","Customer Focus","Ownership","Attention to Detail","Presentation Skills","Negotiation"
];

function escapeRe(s) { return s.replace(/[.*+?^${}()|[\]\\/]/g, "\\$&"); }

// Word-boundary match that also works for C++, C#, .NET, Node.js and non-ASCII letters
function termRegex(term, flags) {
  // Very short terms (Go, C#) are matched case-sensitively to avoid "go live", "c# " noise
  flags = flags || (term.replace(/[^A-Za-z]/g, "").length <= 2 ? "u" : "iu");
  return new RegExp("(?<![\\p{L}\\p{N}+#.])" + escapeRe(term) + "(?![\\p{L}\\p{N}+#]|\\.[\\p{L}\\p{N}])", flags);
}

function resumeToText(r) {
  if (!r) return "";
  const p = r.personalInfo || {};
  let t = [p.fullName, p.jobTitle, p.email, p.phone, p.location, p.linkedin, p.github, p.website].filter(Boolean).join(" ") + "\n";
  t += (r.summary || "") + "\n";
  (r.experience || []).forEach(e => {
    t += [e.role, e.company, e.location].filter(Boolean).join(" ") + "\n";
    t += (e.description || []).join("\n") + "\n";
  });
  (r.education || []).forEach(e => { t += [e.degree, e.institution, e.location].filter(Boolean).join(" ") + "\n"; });
  const s = r.skills || {};
  ["technical", "soft", "languages"].forEach(k => { if (Array.isArray(s[k])) t += s[k].join(", ") + "\n"; });
  (r.certifications || []).forEach(c => { t += c + "\n"; });
  (r.projects || []).forEach(pr => { t += (pr.name || "") + " " + (pr.description || "") + "\n"; });
  return t;
}

function tokenize(text) {
  if (!text) return [];
  return text.toLowerCase()
    .replace(/[^\p{L}\p{N}+#.\s-]/gu, " ")
    .split(/\s+/)
    .map(w => w.replace(/^[.\-]+|[.\-]+$/g, ""))
    .filter(w => w.length > 1 && !STOP_WORDS.has(w) && !/^\d+$/.test(w));
}

function extractJobKeywords(jd) {
  if (!jd) return { hardSkills: [], softSkills: [], generalKeywords: [] };
  const hard = HARD_SKILLS.filter(s => termRegex(s).test(jd));
  // Drop shorter terms covered by a longer found one (e.g. "REST" when "REST APIs" found, "Go" when "Golang")
  const hardSkills = hard.filter(s => !hard.some(o => o !== s && o.toLowerCase().includes(s.toLowerCase()) && termRegex(s).test(o)));
  const softSkills = SOFT_SKILLS.filter(s => termRegex(s).test(jd));
  const covered = new Set([...hardSkills, ...softSkills].flatMap(s => tokenize(s)));
  const freq = {};
  tokenize(jd).forEach(t => { freq[t] = (freq[t] || 0) + 1; });
  const generalKeywords = Object.entries(freq)
    .filter(([w, c]) => c >= 2 && w.length > 3 && !covered.has(w))
    .sort((a, b) => b[1] - a[1])
    .slice(0, 15)
    .map(([w]) => w);
  return { hardSkills, softSkills, generalKeywords };
}

function analyzeATS(resume, jd) {
  const text = typeof resume === "string" ? resume : resumeToText(resume);
  if (!jd || !jd.trim()) return null;
  const kw = extractJobKeywords(jd);

  const split = list => {
    const hit = [], miss = [];
    list.forEach(k => (termRegex(k).test(text) ? hit : miss).push(k));
    return [hit, miss];
  };
  const [hardHit, hardMiss] = split(kw.hardSkills);
  const [softHit, softMiss] = split(kw.softSkills);
  const lowerText = text.toLowerCase();
  const genHit = [], genMiss = [];
  kw.generalKeywords.forEach(w => (lowerText.includes(w) ? genHit : genMiss).push(w));

  const pct = (a, n, dflt) => (n ? Math.round((a / n) * 100) : dflt);
  const hardSkillsScore = pct(hardHit.length, kw.hardSkills.length, 80);
  const softSkillsScore = pct(softHit.length, kw.softSkills.length, 75);
  const generalScore = pct(genHit.length, kw.generalKeywords.length, 70);
  const keywordScore = Math.round(hardSkillsScore * 0.5 + generalScore * 0.3 + softSkillsScore * 0.2);

  // Format & structure checks
  const checks = [];
  let fmt = 100;
  const hasEmail = /[\w.%+-]+@[\w.-]+\.[a-z]{2,}/i.test(text);
  const hasPhone = /(\+?\d{1,4}[\s.-]?)?\(?\d{2,4}\)?[\s.-]?\d{3,5}[\s.-]?\d{2,5}/.test(text);
  if (hasEmail && hasPhone) checks.push({ status: "pass", label: "Contact details", detail: "Email and phone number found." });
  else { fmt -= 15; checks.push({ status: "fail", label: "Contact details incomplete", detail: "Put your email and phone number at the top of the resume." }); }

  const hasLocation = /stockholm|sweden|sverige|göteborg|gothenburg|malmö|uppsala|kista|helsinki|espoo|vantaa|tampere|turku|finland|suomi|oslo|norway|copenhagen|denmark|remote|\beu\b/i.test(text);
  if (hasLocation) checks.push({ status: "pass", label: "Location", detail: "Your location is stated." });
  else { fmt -= 10; checks.push({ status: "warning", label: "Location missing", detail: "Add your city and country, or your work-permit status, so location filters don’t skip you." }); }

  const hasMetrics = /(\d+\s?%|[$€£]\s?\d|\d+\s?(k|m)?\+|\d+\s?(x|ms|users|customers|clients|people|engineers|sek|eur|million|projects))/i.test(text);
  if (hasMetrics) checks.push({ status: "pass", label: "Measurable results", detail: "Your bullet points include numbers or measurable outcomes." });
  else { fmt -= 15; checks.push({ status: "warning", label: "No measurable results", detail: "Where you can, add real numbers to your bullets: team size, users, time saved, percentages." }); }

  const words = text.split(/\s+/).filter(Boolean).length;
  if (words >= 150) checks.push({ status: "pass", label: "Enough content", detail: `About ${words} words — enough for a scanner to index.` });
  else { fmt -= 20; checks.push({ status: "fail", label: "Very short resume", detail: `Only about ${words} words. Expand your experience and skills.` }); }

  const hasSummary = typeof resume === "object" && resume && (resume.summary || "").trim().length > 40;
  if (typeof resume === "object") {
    if (hasSummary) checks.push({ status: "pass", label: "Summary", detail: "You have a professional summary." });
    else { fmt -= 5; checks.push({ status: "warning", label: "No summary", detail: "Add 3–4 sentences at the top describing who you are and what you do." }); }
  }
  const formatScore = Math.max(30, fmt);

  // Nordic market fit
  const tips = [];
  let market = 80;
  if (!/swedish|english|finnish|svenska|engelska|suomi|englanti|ruotsi|language/i.test(text)) {
    market -= 15;
    tips.push("Nordic employers often filter on language. State your levels clearly, for example “English (fluent), Swedish (B1)”.");
  } else tips.push("Language levels are listed. Keep them specific (fluent, professional, B1/C1).");
  if (!hasLocation) {
    market -= 15;
    tips.push("If you’re applying from abroad, say “Willing to relocate” or state your EU citizenship or work permit near your name.");
  } else tips.push("Location is stated, which helps local ATS filters.");
  if (/swedish|svenska|finnish|suomi/i.test(jd) && !/swedish|svenska|finnish|suomi|ruotsi/i.test(text)) {
    market -= 10;
    tips.push("This posting mentions a Nordic language. If you have any level of it, add it to Languages.");
  }
  const swedishMarketScore = Math.max(30, market);

  const overallScore = Math.round(keywordScore * 0.45 + hardSkillsScore * 0.25 + formatScore * 0.15 + swedishMarketScore * 0.15);

  return {
    overallScore, keywordScore, hardSkillsScore, softSkillsScore, formatScore, swedishMarketScore,
    hardHit, hardMiss, softHit, softMiss, genHit, genMiss,
    checks, tips
  };
}

if (typeof module !== "undefined") module.exports = { analyzeATS, extractJobKeywords, resumeToText, termRegex, tokenize };

