// ---------- CV / letter shapes ----------
function emptyCV() {
  return { name: "", title: "", contacts: [{ label: "Email", value: "" }, { label: "Phone", value: "" }, { label: "Location", value: "" }, { label: "LinkedIn", value: "" }],
    summary: "", experience: [], liveProjects: null, projects: [], skills: [], certifications: [], education: [], languages: [] };
}
function normCV(c) {
  const e = emptyCV(); if (!c || typeof c !== "object") return e;
  const o = Object.assign(e, clone(c));
  ["contacts", "experience", "projects", "skills", "certifications", "education", "languages"].forEach(k => { if (!Array.isArray(o[k])) o[k] = []; });
  o.experience.forEach(x => { x.bullets = Array.isArray(x.bullets) ? x.bullets.map(String) : []; });
  o.projects.forEach(x => { x.bullets = Array.isArray(x.bullets) ? x.bullets.map(String) : []; });
  if (o.liveProjects && !Array.isArray(o.liveProjects.links)) o.liveProjects.links = [];
  return o;
}
function normLetter(l) {
  const o = Object.assign({ date: "", toLabel: "Hiring Team", toLine: "", re: "", salutation: "Dear Hiring Team,", paragraphs: [], closing: "Sincerely," }, clone(l) || {});
  if (!Array.isArray(o.paragraphs)) o.paragraphs = [];
  return o;
}
const todayLong = () => new Date().toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric" });
const cvEmpty = cv => !cv || DESK.cvToText(cv).replace(/\W/g, "").length < 30;

