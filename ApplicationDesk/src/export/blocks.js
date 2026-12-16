// ---------- document blocks shared by Word, ODT and plain-text exports ----------
function cvBlocks(cv) {
  const B = [];
  B.push({ t: "name", text: cv.name || "" });
  if (cv.title) B.push({ t: "sub", text: cv.title });
  const c = (cv.contacts || []).filter(x => x && x.value).map(x => (x.label ? x.label + ": " : "") + x.value);
  if (c.length) B.push({ t: "contact", text: c.join("  |  ") });
  if ((cv.summary || "").trim()) { B.push({ t: "h", text: "Summary" }); B.push({ t: "p", text: cv.summary }); }
  const ex = (cv.experience || []).filter(e => e.role || e.company);
  if (ex.length) {
    B.push({ t: "h", text: "Work experience" });
    ex.forEach(e => {
      B.push({ t: "h3", text: [e.role, e.company].filter(Boolean).join(", "), right: [e.dates, e.location].filter(Boolean).join(", ") });
      if (e.blurb) B.push({ t: "meta", text: e.blurb });
      (e.bullets || []).filter(b => b.trim()).forEach(b => B.push({ t: "li", text: b }));
    });
  }
  const lp = cv.liveProjects;
  if (lp && ((lp.links || []).length || lp.intro)) {
    B.push({ t: "h", text: lp.title || "Live projects" });
    if (lp.intro) B.push({ t: "p", text: lp.intro });
    if (lp.tech) B.push({ t: "meta", text: lp.tech });
    (lp.links || []).forEach(u => B.push({ t: "li", text: u }));
  }
  const pr = (cv.projects || []).filter(p => p.name);
  if (pr.length) {
    B.push({ t: "h", text: "Selected projects" });
    pr.forEach(p => {
      B.push({ t: "h3", text: p.name });
      if (p.client) B.push({ t: "meta", text: p.client });
      if (p.tech) B.push({ t: "meta", text: "Technologies: " + p.tech });
      (p.bullets || []).filter(b => b.trim()).forEach(b => B.push({ t: "li", text: b }));
    });
  }
  const sk = (cv.skills || []).filter(s => s.category || s.items);
  if (sk.length) { B.push({ t: "h", text: "Technical skills" }); sk.forEach(s => B.push({ t: "p", text: (s.category ? "**" + s.category + ":** " : "") + (s.items || "") })); }
  const ce = (cv.certifications || []).filter(c => c.name);
  if (ce.length) { B.push({ t: "h", text: "Certifications" }); ce.forEach(c => B.push({ t: "li", text: c.name + ([c.issuer, c.date].filter(Boolean).length ? " — " + [c.issuer, c.date].filter(Boolean).join(", ") : "") })); }
  const ed = (cv.education || []).filter(e => e.degree || e.school);
  if (ed.length) { B.push({ t: "h", text: "Education" }); ed.forEach(e => B.push({ t: "p", text: "**" + (e.degree || "") + "**" + (e.school ? ", " + e.school : "") })); }
  const la = (cv.languages || []).filter(l => l.name);
  if (la.length) { B.push({ t: "h", text: "Languages" }); B.push({ t: "p", text: la.map(l => l.name + (l.level ? " (" + l.level + ")" : "")).join(", ") }); }
  return B;
}
function letterBlocks(cv, L) {
  const B = [];
  B.push({ t: "name", text: cv.name || "" });
  if (cv.title) B.push({ t: "sub", text: cv.title });
  const c = (cv.contacts || []).filter(x => x && x.value).map(x => x.value);
  if (c.length) B.push({ t: "contact", text: c.join("  |  ") });
  B.push({ t: "gap" });
  if (L.date) B.push({ t: "p", text: L.date });
  if (L.toLabel) B.push({ t: "p", text: "**" + L.toLabel + "**" });
  if (L.toLine) B.push({ t: "p", text: L.toLine });
  if (L.re) { B.push({ t: "gap" }); B.push({ t: "p", text: "**" + L.re + "**" }); }
  B.push({ t: "gap" });
  if (L.salutation) B.push({ t: "p", text: L.salutation });
  (L.paragraphs || []).filter(p => p.trim()).forEach(p => B.push({ t: "p", text: p }));
  B.push({ t: "p", text: L.closing || "Sincerely," });
  B.push({ t: "gap" });
  B.push({ t: "p", text: cv.name || "" });
  return B;
}
