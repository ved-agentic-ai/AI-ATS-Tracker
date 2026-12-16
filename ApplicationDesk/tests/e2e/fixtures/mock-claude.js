
// Test double for the Claude artifact runtime (window.claude): db, user, sample (LLM) and downloads.
// The fake LLM answers by recognising a phrase from each prompt, so prompt edits that drop these
// phrases are caught by the e2e suite. Fictional candidate data only.
(() => {
  const store = {}; window.__store = store; window.__downloads = []; window.__prompts = [];
  const seed = {"data/users/u1/master": {"cv": {"name": "Alex Example", "title": "Senior Java Cloud Developer", "contacts": [{"label": "Email", "value": "alex@example.com"}, {"label": "Phone", "value": "+46 70 000 00 00"}, {"label": "Location", "value": "Stockholm, Sweden"}], "summary": "Senior engineer in banking with **Java 21 / Spring Boot**, **Kafka** and **AWS**.", "experience": [{"role": "Senior Java Cloud Developer", "company": "Example Consulting AB", "dates": "Nov 2018 \u2013 Present", "location": "Stockholm, Sweden", "blurb": "IT services", "bullets": ["**AI Workflows:** Owned backend integration contributing to a **35%** gain.", "**Data Streaming:** Tuned **Apache Kafka**, **40%** faster."]}], "projects": [], "skills": [{"category": "Programming", "items": "Java, Python, SQL"}, {"category": "Cloud", "items": "AWS S3, Lambda"}], "certifications": [{"name": "AWS Certified Developer \u2013 Associate", "issuer": "Amazon Web Services", "date": "Oct 2024"}], "education": [{"degree": "MCA", "school": "Example University"}], "languages": [{"name": "English", "level": "Full professional"}]}, "letterFacts": "Based in Stockholm. Notice period three months.", "styleLetter": "**GenAI in practice.** ..."}};
  // Initial data: a snapshot handed over by the test (window.__persistedStore, set by a later init
  // script, so read lazily), else this tab's sessionStorage, else the seed.
  let loaded = false;
  const ensure = () => {
    if (loaded) return; loaded = true;
    let persisted = null; try { persisted = sessionStorage.getItem('ms'); } catch (e) {}
    Object.assign(store, window.__persistedStore || (persisted ? JSON.parse(persisted) : seed));
    persist();
  };
  // persist synchronously on every change so a reload always sees the latest data
  const persist = () => { try { sessionStorage.setItem('ms', JSON.stringify(store)); } catch (e) {} };
  const snap = (id, v) => ({ id, exists: v !== undefined, data: () => v && JSON.parse(JSON.stringify(v)), metadata: {} });
  const db = Object.freeze({ collection(path) { ensure(); return { get: async () => ({ docs: Object.keys(store).filter(k => k.startsWith(path + '/')).map(k => snap(k.split('/').pop(), store[k])) }),
    doc(id) { const f = path + '/' + id; return { set: async d => { if (JSON.stringify(d).length > 262144) throw {code:'invalid_argument'}; store[f] = JSON.parse(JSON.stringify(d)); persist(); }, delete: async () => { delete store[f]; persist(); } }; } }; } });
  const wait = ms => new Promise(r => setTimeout(r, ms));
  const sample = async (input, o) => { window.__prompts.push(typeof input === 'string' ? input : JSON.stringify(input)); const t = typeof input === 'string' && input.includes('reply to a recruiter') ? "Hi Robin,\n\nThank you — I'm interested and open to relocating to Trondheim." : "Based on your Screening Internal API project, you have strong Kafka and mainframe timeout experience."; let acc=''; for (const w of t.split(' ')) { acc += (acc?' ':'') + w; o && o.onText && o.onText({text: acc, delta: w}); await wait(4); } return { text: t, truncated: false }; };
  sample.json = async (input) => { window.__prompts.push(input); await wait(120);
    if (input.includes('tailor a candidate')) return { title: "Senior Java Cloud Developer", summary: "Tailored summary with **Kafka** and **Spring Boot**.", experience: [{ i: 0, bullets: ["**Mainframe SLA:** Capped a two-call chain at a 3-second budget with a dedicated thread pool.", "**Data Streaming:** Tuned **Apache Kafka**, **40%** faster."] }], skillsOrder: ["Cloud"] };
    if (input.includes('Revise the current letter')) return { company: "Panorama Solution", role: "Lead Java Developer", re: "Re: Application for Lead Java Developer", salutation: "Dear Robin,", paragraphs: ["Opening about Java, Spring Boot and AWS.", "**Big data in practice.** I built a Kafka delta pipeline over **35,000** events a day with SQL checks.", "**Next steps.** Notice period three months."], closing: "Sincerely," };
    if (input.includes('Write a cover letter')) return { company: "Panorama Solution", role: "Lead Java Developer", location: "Trondheim, Norway", hiringManager: "Robin Sørensen", toLabel: "Hiring Team", toLine: "Robin Sørensen, Panorama Solution", re: "Re: Application for Lead Java Developer", salutation: "Dear Robin,", paragraphs: ["Opening.", "**Big data in practice.** I built a delta pipeline over **35,000** events a day.", "**Next steps.** Notice period three months."], closing: "Sincerely," };
    if (input.includes('Identify the language')) return { language: "Swedish", english: "We are looking for a Senior Java Developer in Stockholm.\n\nRequirements:\n- 5+ years of Java and Spring Boot\n- Experience with Kafka and AWS\n- SQL\n- Fluent Swedish and English\n\nNice to have: Kubernetes." };
    if (input.includes('Assess honestly')) return { requirements: [{requirement:"5+ years of Java and Spring Boot",type:"must",status:"met",evidence:"Java/Spring Boot at Example Consulting since 2018"},{requirement:"Kafka and AWS",type:"must",status:"met",evidence:"Kafka tuning, AWS certified"},{requirement:"SQL",type:"must",status:"met",evidence:"Skills list"},{requirement:"Fluent Swedish",type:"must",status:"missing",evidence:"Limited Swedish"},{requirement:"Kubernetes",type:"nice",status:"partial",evidence:"OpenShift experience"}], verdict: "good", score: 74, summary: "Strong Java and AWS match; people management is new.", fits: [{ point: "Java, Spring Boot, AWS", evidence: "8+ years at Example Consulting" }], gaps: [{ point: "People management", severity: "medium", suggestion: "Point to mentoring and training the team" }, { point: "Norwegian language", severity: "low", suggestion: "Mention willingness to learn" }], questions: ["Is the role permanent?"], dealbreakers: ["Relocation to Trondheim required"] };
    if (input.includes('ATS expert')) return { suggestions: [{ title: "Add SQL to summary", detail: "Mention SQL in the summary", evidence: "Skills list" }], canAdd: ["SQL"], cannotAdd: ["Scala"] };
    return {};
  };
  const downloads = Object.freeze({ save: async ({ filename, data }) => { window.__downloads.push([filename, data.size || data.length]); if (filename.endsWith('.html')) data.text().then(t => { window.__html = t; }); return 'saved'; } });
  const caps = { db, user: Object.freeze({ id: async () => 'u1' }), sample, downloads };
  window.claude = Object.freeze({ use: n => new Promise(r => setTimeout(() => { ensure(); r(caps[n] || null); }, 30)) });
})();
