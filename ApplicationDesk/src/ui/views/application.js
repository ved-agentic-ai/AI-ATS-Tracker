// ---------- Application detail ----------
function highlightPosting(text, a) {
  const el = h("div", { class: "posting" });
  const cls = new Map();
  [[a.hardHit, "hit"], [a.softHit, "hit"], [a.genHit, "hit"], [a.hardMiss, "miss"], [a.softMiss, "miss"], [a.genMiss, "miss"]]
    .forEach(([arr, c]) => arr.forEach(t => { if (!cls.has(t.toLowerCase())) cls.set(t.toLowerCase(), c); }));
  const terms = [...cls.keys()].sort((x, y) => y.length - x.length);
  if (!terms.length) { el.textContent = text; return el; }
  const re = new RegExp("(?<![\\p{L}\\p{N}+#])(" + terms.map(t => t.replace(/[.*+?^${}()|[\]\\/]/g, "\\$&")).join("|") + ")(?![\\p{L}\\p{N}+#])", "giu");
  let last = 0, m;
  while ((m = re.exec(text))) {
    if (m.index > last) el.append(document.createTextNode(text.slice(last, m.index)));
    el.append(h("mark", { class: cls.get(m[0].toLowerCase()) || "hit", text: m[0] }));
    last = m.index + m[0].length;
  }
  if (last < text.length) el.append(document.createTextNode(text.slice(last)));
  return el;
}
function viewApp(main) {
  const j = activeJob();
  if (!j) { main.append(h("div", { class: "empty" }, h("h2", { text: "No application open" }), h("p", { text: "Open one from your list, or start a new one." }), h("div", { class: "actions" }, h("a", { class: "btn primary", href: "#new" }, "New application"), h("a", { class: "btn", href: "#apps" }, "Applications")))); return; }
  if (!j.cv) j.cv = normCV(S.master.cv);
  if (!j.letter) j.letter = normLetter({ date: todayLong(), toLine: j.company, re: "Re: Application for " + (j.role || "the role") });
  const safeUrl = /^https:\/\//i.test(j.url || "") ? j.url : null;
  main.append(h("div", { class: "page-head" },
    h("div", null, h("h1", { text: j.role || "Untitled role" }),
      h("div", { class: "sub" }, [j.company, j.location].filter(Boolean).join(", "), safeUrl ? h("span", null, "  ", h("a", { href: safeUrl, target: "_blank", rel: "noopener noreferrer" }, "Open posting")) : null),
      statusHistory(j)),
    h("div", { class: "actions" }, statusSelect(j),
      h("button", { class: "btn", onclick: () => openExport("letter", j) }, ibtn("letter", "Preview and download letter")),
      h("button", { class: "btn primary", onclick: () => openExport("cv", j) }, ibtn("download", "Preview and download CV")))));
  const nR = (j.replies || []).length;
  const tabs = [["cv", "CV", "cv"], ["letter", "Cover letter", "letter"], ["fit", "Fit check", "fit"], ["replies", "Replies" + (nR ? " (" + nR + ")" : ""), "replies"], ["chat", "Chat", "chat"], ["posting", "Posting and match", "posting"]];
  main.append(h("div", { class: "seg big-seg", role: "tablist" }, tabs.map(([v, l, ic]) => h("button", { role: "tab", "aria-pressed": String(S.ui.tab === v), onclick: () => { S.ui.tab = v; S.ui.reviseText = ""; renderView(); } }, icon(ic, 16), h("span", { text: l })))));
  if (S.ui.tab === "cv") {
    main.append(h("div", { class: "split" },
      h("div", null, improvePanel(j, "cv"), truthPanel(j), layoutPanel(j), revisePanel(j, "cv"), cvEditor(j.cv, "etab", () => { saveJob(j); schedulePreview(); renderRail(); })),
      h("div", { class: "preview-wrap" }, h("div", { id: "preview", class: "pdf-preview", "data-kind": "cv", "data-src": "job" }, h("p", { class: "muted small", text: "Rendering preview…" })))));
  } else if (S.ui.tab === "letter") {
    main.append(h("div", { class: "split" },
      h("div", null, improvePanel(j, "letter"), revisePanel(j, "letter"), letterEditor(j)),
      h("div", { class: "preview-wrap" }, h("div", { id: "preview", class: "pdf-preview", "data-kind": "letter", "data-src": "job" }, h("p", { class: "muted small", text: "Rendering preview…" })))));
  } else if (S.ui.tab === "fit") { fitTab(main, j);
  } else if (S.ui.tab === "replies") { main.append(replyThread(j));
  } else if (S.ui.tab === "chat") { jobChatTab(main, j);
  } else {
    const a = (j.description || "").trim() ? analyzeATS(DESK.cvToText(j.cv), postingForATS(j)) : null;
    const bar = (name, v) => h("div", { class: "bar" }, h("div", { class: "row" }, h("span", { text: name }), h("span", { text: v + "%" })), h("div", { class: "track" }, h("div", { class: "fill", style: "width:" + v + "%" })));
    main.append(h("div", { class: "match-grid" },
      h("div", { class: "panel stack" },
        postingPanel(j, a),
        h("div", { class: "panel" }, employerDocsPanel(j, () => { saveJob(j); render(); }, {
          // Changing the posting drops a translation made for the old text; the Posting tab offers to translate again.
          posting: { get: () => j.description || "", set: t => { if (t !== j.description) { j.description = t; j.postingEn = ""; j.postLang = looksEnglish(t) ? "English" : ""; } } } })),
        h("details", null, h("summary", { text: "Edit details" }), h("div", { class: "stack", style: "margin-top:12px" },
          h("div", { class: "grid2" },
            h("label", { class: "field" }, "Job title", h("input", { type: "text", value: j.role, oninput: e => { j.role = e.target.value; saveJob(j); } })),
            h("label", { class: "field" }, "Company", h("input", { type: "text", value: j.company, oninput: e => { j.company = e.target.value; saveJob(j); } }))),
          h("div", { class: "grid2" },
            h("label", { class: "field" }, "Location", h("input", { type: "text", value: j.location, oninput: e => { j.location = e.target.value; saveJob(j); } })),
            h("label", { class: "field" }, "Link", h("input", { type: "url", value: j.url, oninput: e => { j.url = e.target.value; saveJob(j); } }))),
          h("label", { class: "field" }, "Posting text", h("textarea", { rows: "8", value: j.description, oninput: e => { j.description = e.target.value; saveJob(j); } })),
          h("label", { class: "field" }, "Notes", h("textarea", { rows: "3", value: j.notes || "", placeholder: "Contacts, deadlines, interview dates…", oninput: e => { j.notes = e.target.value; saveJob(j); } })),
          h("div", null, h("button", { class: "btn", onclick: () => render() }, "Update"))))),
      a ? h("div", null,
        h("div", { class: "panel" },
          h("div", { class: "score-head" }, h("div", { class: "score-num " + scoreClass(a.overallScore), text: String(a.overallScore) }), h("div", null, h("div", { class: "score-lbl", text: a.overallScore >= 75 ? "Strong match" : a.overallScore >= 55 ? "Fair match" : "Weak match" }), h("div", { class: "muted small", text: "ATS keyword match of this CV, out of 100" }))),
          h("div", { class: "bars" }, bar("Hard skills", a.hardSkillsScore), bar("Keywords", a.keywordScore), bar("Format and structure", a.formatScore))),
        h("div", { class: "panel" }, h("h2", { text: "Skills the posting names that this CV doesn’t" }),
          (a.hardMiss.length + a.softMiss.length) ? h("div", { class: "chips" }, a.hardMiss.concat(a.softMiss).map(k => h("span", { class: "chip miss", text: k }))) : h("p", { class: "muted small", style: "margin:0", text: "None. Every named skill appears in the CV." }),
          (a.hardMiss.length + a.softMiss.length) ? h("p", { class: "muted small", style: "margin:10px 0 0", text: "Add one only if you really have it: put it in Master CV so every future application includes it, or ask Claude to work it into this CV." }) : null),
        h("div", { class: "panel" }, h("h2", { text: "Matched" }), h("div", { class: "chips" }, a.hardHit.concat(a.softHit, a.genHit).map(k => h("span", { class: "chip hit", text: k }))))) : null));
  }
}

