function mergeCV(base, res) {
  const out = normCV(base);
  if (!res || typeof res !== "object") return out;
  if (typeof res.title === "string" && res.title.trim()) out.title = res.title.trim();
  if (typeof res.summary === "string" && res.summary.trim()) out.summary = res.summary.trim();
  (Array.isArray(res.experience) ? res.experience : []).forEach(x => {
    const e = out.experience[x && x.i]; if (e && Array.isArray(x.bullets) && x.bullets.length) e.bullets = x.bullets.map(String).filter(b => b.trim());
  });
  (Array.isArray(res.projects) ? res.projects : []).forEach(x => {
    const p = out.projects[x && x.i]; if (p && Array.isArray(x.bullets) && x.bullets.length) p.bullets = x.bullets.map(String).filter(b => b.trim());
  });
  if (Array.isArray(res.projectOrder)) {
    const seen = new Set(), ordered = [];
    res.projectOrder.forEach(i => { if (out.projects[i] && !seen.has(i)) { seen.add(i); ordered.push(out.projects[i]); } });
    out.projects.forEach((p, i) => { if (!seen.has(i)) ordered.push(p); });
    out.projects = ordered;
  }
  if (Array.isArray(res.skillsOrder)) {
    const names = res.skillsOrder.map(s => String(s).toLowerCase());
    out.skills = out.skills.slice().sort((a, b) => {
      const ia = names.indexOf(String(a.category).toLowerCase()), ib = names.indexOf(String(b.category).toLowerCase());
      return (ia < 0 ? 999 : ia) - (ib < 0 ? 999 : ib);
    });
  }
  return out;
}
function letterFrom(res) {
  return normLetter({ date: todayLong(), toLabel: res.toLabel || "Hiring Team", toLine: res.toLine || res.company || "", re: res.re || ("Re: Application for " + (res.role || "the role")), salutation: res.salutation || "Dear Hiring Team,", paragraphs: (res.paragraphs || []).map(String).filter(p => p.trim()), closing: res.closing || "Sincerely," });
}

