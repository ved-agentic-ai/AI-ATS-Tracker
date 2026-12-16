// ---------- Editors (shared by master CV and per-application CV) ----------
function setPath(obj, path, val) {
  const ks = path.split("."); let o = obj;
  for (let i = 0; i < ks.length - 1; i++) o = o[/^\d+$/.test(ks[i]) ? +ks[i] : ks[i]];
  const last = ks[ks.length - 1]; o[/^\d+$/.test(last) ? +last : last] = val;
}
function getPath(obj, path) { return path.split(".").reduce((o, k) => (o == null ? o : o[/^\d+$/.test(k) ? +k : k]), obj); }

function cvEditor(cv, tabKey, onChange) {
  const inp = (path, label, ph) => h("label", { class: "field" }, label, h("input", { type: "text", "data-path": path, value: getPath(cv, path) || "", placeholder: ph || "" }));
  const area = (path, label, rows, ph) => h("label", { class: "field" }, label, h("textarea", { "data-path": path, rows: String(rows || 3), value: getPath(cv, path) || "", placeholder: ph || "" }));
  const structural = () => { onChange(); renderView(); };
  const del = (arr, i, label) => h("button", { class: "btn small danger", onclick: () => { arr.splice(i, 1); structural(); } }, label || "Remove");
  const bulletList = (arr, base) => h("div", { class: "stack", style: "gap:6px" }, h("div", { class: "field" }, "Bullet points"),
    arr.map((b, k) => h("div", { class: "bullet-row" }, h("textarea", { rows: "3", "data-path": base + "." + k, value: b, "aria-label": "Bullet " + (k + 1) }),
      h("div", { class: "bullet-tools" },
        k > 0 ? h("button", { class: "icon-btn", title: "Move up", "aria-label": "Move bullet up", onclick: () => { arr.splice(k - 1, 0, arr.splice(k, 1)[0]); structural(); } }, "↑") : null,
        h("button", { class: "icon-btn", title: "Remove", "aria-label": "Remove bullet", onclick: () => { arr.splice(k, 1); structural(); } }, "×")))),
    h("div", null, h("button", { class: "btn small", onclick: () => { arr.push(""); structural(); } }, "Add bullet")));
  const tabs = [["header", "Header"], ["summary", "Summary"], ["experience", "Experience"], ["projects", "Projects"], ["skills", "Skills"], ["other", "Certificates, education, languages"]];
  const t = S.ui[tabKey];
  const body = h("div", { class: "stack" });
  if (t === "header") {
    body.append(h("div", { class: "grid2" }, inp("name", "Name"), inp("title", "Headline")));
    cv.contacts.forEach((c, i) => body.append(h("div", { class: "contact-row" }, inp(`contacts.${i}.label`, "Label"), inp(`contacts.${i}.value`, "Value"), h("button", { class: "icon-btn", "aria-label": "Remove contact", onclick: () => { cv.contacts.splice(i, 1); structural(); } }, "×"))));
    body.append(h("div", null, h("button", { class: "btn small", onclick: () => { cv.contacts.push({ label: "", value: "" }); structural(); } }, "Add contact line")));
  }
  if (t === "summary") body.append(area("summary", "Summary", 10));
  if (t === "experience") {
    cv.experience.forEach((e, i) => body.append(h("div", { class: "role-card" },
      h("div", { class: "grid2" }, inp(`experience.${i}.role`, "Job title"), inp(`experience.${i}.company`, "Company")),
      h("div", { class: "grid2" }, inp(`experience.${i}.dates`, "Dates", "Nov 2018 – Present"), inp(`experience.${i}.location`, "Location")),
      area(`experience.${i}.blurb`, "Company description (one line)", 2),
      bulletList(e.bullets, `experience.${i}.bullets`),
      h("div", { class: "actions" }, i > 0 ? h("button", { class: "btn small", onclick: () => { cv.experience.splice(i - 1, 0, cv.experience.splice(i, 1)[0]); structural(); } }, "Move role up") : null, del(cv.experience, i, "Remove role")))));
    body.append(h("div", null, h("button", { class: "btn", onclick: () => { cv.experience.push({ role: "", company: "", dates: "", location: "", blurb: "", bullets: [""] }); structural(); } }, "Add role")));
  }
  if (t === "projects") {
    if (cv.liveProjects) {
      body.append(h("div", { class: "role-card" }, inp("liveProjects.title", "Section title"), area("liveProjects.intro", "Intro", 2), area("liveProjects.tech", "Technologies", 2),
        h("label", { class: "field" }, "Links (one per line)", h("textarea", { rows: "4", value: (cv.liveProjects.links || []).join("\n"), oninput: e => { cv.liveProjects.links = e.target.value.split("\n").map(s => s.trim()).filter(Boolean); onChange(); } })),
        h("div", null, h("button", { class: "btn small danger", onclick: () => { cv.liveProjects = null; structural(); } }, "Remove live projects section"))));
    } else body.append(h("div", null, h("button", { class: "btn small", onclick: () => { cv.liveProjects = { title: "Live projects", intro: "", tech: "", links: [] }; structural(); } }, "Add a live projects section")));
    cv.projects.forEach((p, i) => body.append(h("div", { class: "role-card" },
      inp(`projects.${i}.name`, "Project name"), inp(`projects.${i}.client`, "Client line"), area(`projects.${i}.tech`, "Technologies", 2),
      bulletList(p.bullets, `projects.${i}.bullets`),
      h("div", { class: "actions" }, i > 0 ? h("button", { class: "btn small", onclick: () => { cv.projects.splice(i - 1, 0, cv.projects.splice(i, 1)[0]); structural(); } }, "Move up") : null, del(cv.projects, i, "Remove project")))));
    body.append(h("div", null, h("button", { class: "btn", onclick: () => { cv.projects.push({ name: "", client: "", tech: "", bullets: [""] }); structural(); } }, "Add project")));
  }
  if (t === "skills") {
    cv.skills.forEach((s, i) => body.append(h("div", { class: "skill-row" }, inp(`skills.${i}.category`, "Category"), area(`skills.${i}.items`, "Skills", 2),
      h("div", { class: "bullet-tools" }, i > 0 ? h("button", { class: "icon-btn", "aria-label": "Move up", onclick: () => { cv.skills.splice(i - 1, 0, cv.skills.splice(i, 1)[0]); structural(); } }, "↑") : null,
        h("button", { class: "icon-btn", "aria-label": "Remove", onclick: () => { cv.skills.splice(i, 1); structural(); } }, "×")))));
    body.append(h("div", null, h("button", { class: "btn small", onclick: () => { cv.skills.push({ category: "", items: "" }); structural(); } }, "Add category")));
  }
  if (t === "other") {
    body.append(h("h3", { class: "sub-h", text: "Certifications" }));
    cv.certifications.forEach((c, i) => body.append(h("div", { class: "cert-row" }, inp(`certifications.${i}.name`, "Name"), inp(`certifications.${i}.issuer`, "Issuer"), inp(`certifications.${i}.date`, "Date"), h("button", { class: "icon-btn", "aria-label": "Remove", onclick: () => { cv.certifications.splice(i, 1); structural(); } }, "×"))));
    body.append(h("div", null, h("button", { class: "btn small", onclick: () => { cv.certifications.push({ name: "", issuer: "", date: "" }); structural(); } }, "Add certification")));
    body.append(h("h3", { class: "sub-h", text: "Education" }));
    cv.education.forEach((e, i) => body.append(h("div", { class: "cert-row two" }, inp(`education.${i}.degree`, "Degree"), inp(`education.${i}.school`, "School and place"), h("button", { class: "icon-btn", "aria-label": "Remove", onclick: () => { cv.education.splice(i, 1); structural(); } }, "×"))));
    body.append(h("div", null, h("button", { class: "btn small", onclick: () => { cv.education.push({ degree: "", school: "" }); structural(); } }, "Add education")));
    body.append(h("h3", { class: "sub-h", text: "Languages" }));
    cv.languages.forEach((l, i) => body.append(h("div", { class: "cert-row two" }, inp(`languages.${i}.name`, "Language"), inp(`languages.${i}.level`, "Level"), h("button", { class: "icon-btn", "aria-label": "Remove", onclick: () => { cv.languages.splice(i, 1); structural(); } }, "×"))));
    body.append(h("div", null, h("button", { class: "btn small", onclick: () => { cv.languages.push({ name: "", level: "" }); structural(); } }, "Add language")));
  }
  const wrap = h("div", { class: "panel" },
    h("div", { class: "tabs", role: "tablist" }, tabs.map(([v, l]) => h("button", { role: "tab", "aria-selected": String(t === v), onclick: () => { S.ui[tabKey] = v; renderView(); } }, l))),
    h("p", { class: "hint", text: "Put **double asterisks** around words to make them bold in the PDF." }),
    body);
  wrap.addEventListener("input", e => { const p = e.target.dataset && e.target.dataset.path; if (!p) return; setPath(cv, p, e.target.value); onChange(); });
  return wrap;
}
function letterEditor(job, L, save) {
  L = L || job.letter;
  const changed = () => { (save || (() => saveJob(job)))(); schedulePreview(); };
  const inp = (path, label) => h("label", { class: "field" }, label, h("input", { type: "text", "data-path": path, value: getPath(L, path) || "" }));
  const wrap = h("div", { class: "panel stack" },
    h("p", { class: "hint", style: "margin:0", text: "Put **double asterisks** around words to make them bold, like the paragraph labels." }),
    h("div", { class: "grid2" }, inp("date", "Date"), inp("toLabel", "Addressed to")),
    inp("toLine", "Contact and company"), inp("re", "Subject line"), inp("salutation", "Greeting"),
    L.paragraphs.map((p, i) => h("div", { class: "bullet-row" }, h("label", { class: "field" }, "Paragraph " + (i + 1), h("textarea", { rows: "6", "data-path": "paragraphs." + i, value: p })),
      h("div", { class: "bullet-tools", style: "padding-top:24px" },
        i > 0 ? h("button", { class: "icon-btn", "aria-label": "Move up", onclick: () => { L.paragraphs.splice(i - 1, 0, L.paragraphs.splice(i, 1)[0]); changed(); renderView(); } }, "↑") : null,
        h("button", { class: "icon-btn", "aria-label": "Remove paragraph", onclick: () => { L.paragraphs.splice(i, 1); changed(); renderView(); } }, "×")))),
    h("div", null, h("button", { class: "btn small", onclick: () => { L.paragraphs.push(""); changed(); renderView(); } }, "Add paragraph")),
    inp("closing", "Closing"));
  wrap.addEventListener("input", e => { const p = e.target.dataset && e.target.dataset.path; if (!p) return; setPath(L, p, e.target.value); changed(); });
  return wrap;
}
function revisePanel(job, kind) {
  if (!AI.ready()) return null;
  const busy = S.ui.revise && S.ui.revise.kind === kind;
  return h("div", { class: "panel revise" },
    h("label", { class: "field" }, kind === "cv" ? "Ask Claude to change the CV" : "Ask Claude to change the letter",
      h("textarea", { rows: "2", value: S.ui.reviseText, disabled: busy, placeholder: kind === "cv" ? "e.g. Put more weight on Kafka and AWS, shorter summary" : "e.g. Make it shorter and mention my notice period earlier", oninput: e => { S.ui.reviseText = e.target.value; } })),
    h("div", { class: "actions" },
      busy ? [h("span", { class: "thinking", text: "Claude is revising…" }), h("button", { class: "btn small", onclick: () => S.ui.revise.ctl.abort() }, "Stop")]
        : h("button", { class: "btn", onclick: () => reviseWithClaude(job, kind) }, ibtn("chat", "Revise with Claude")),
      !busy && S.ui.prevDoc && S.ui.prevDoc.kind === kind ? h("button", { class: "btn", onclick: () => undoDoc(job, kind) }, "Undo") : null));
}

