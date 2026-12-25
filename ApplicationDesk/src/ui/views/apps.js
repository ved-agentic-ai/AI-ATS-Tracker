// ---------- Applications list ----------
function viewApps(main) {
  main.append(h("div", { class: "page-head" },
    h("div", null, h("h1", { text: "Applications" }), h("div", { class: "sub", text: "Every application with its own CV and cover letter." })),
    h("div", { class: "actions" }, h("a", { class: "btn primary", href: "#new" }, ibtn("new", "New application")))));
  if (!S.jobs.length) { main.append(h("div", { class: "empty" }, emptyArt("apps"), h("h2", { text: "No applications yet" }), h("p", { text: "Paste your first job posting to generate a tailored CV and cover letter." }), h("a", { class: "btn primary", href: "#new" }, "Start one"))); return; }
  const counts = { all: S.jobs.length }; S.jobs.forEach(j => { counts[j.status || "saved"] = (counts[j.status || "saved"] || 0) + 1; });
  main.append(statsStrip());
  const q = (S.ui.appQ || "").toLowerCase();
  main.append(h("input", { type: "text", class: "app-search", placeholder: "Search company, role or location", value: S.ui.appQ || "", "aria-label": "Search applications", oninput: e => { S.ui.appQ = e.target.value; const pos = e.target.selectionStart; renderView(); const n = $(".app-search"); if (n) { n.focus(); n.setSelectionRange(pos, pos); } } }));
  main.append(h("div", { class: "filters", role: "group", "aria-label": "Filter by status" },
    [["all", "All"]].concat(STATUSES).map(([v, l]) => h("button", { "aria-pressed": String(S.ui.filter === v), onclick: () => { S.ui.filter = v; renderView(); } }, `${l} ${counts[v] || 0}`))));
  const list = S.jobs.filter(j => (S.ui.filter === "all" || (j.status || "saved") === S.ui.filter) && (!q || [j.company, j.role, j.location].join(" ").toLowerCase().includes(q))).sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
  if (!list.length) { main.append(h("p", { class: "muted", text: "No applications with this status." })); return; }
  const open = j => { S.prefs.activeJobId = j.id; savePrefs(); S.ui.tab = "cv"; location.hash = "app"; if (S.view === "app") render(); };
  main.append(h("div", { class: "jobs" }, list.map(j => {
    const sc = jobScore(j), del = S.ui.confirm === "del-" + j.id;
    return h("div", { class: "job" + (j.id === S.prefs.activeJobId ? " active" : ""), tabindex: "0", onclick: () => open(j), onkeydown: e => { if (e.key === "Enter" && e.target === e.currentTarget) open(j); } },
      sc == null ? h("div", { class: "score-badge", title: "No score yet", text: "–" }) : ring(sc, 52, "list:" + j.id, "CV ATS score"),
      h("div", { style: "min-width:0" },
        h("div", { class: "t", text: j.role || "Untitled role" }),
        h("div", { class: "m", text: [j.company, j.location, new Date(j.createdAt || Date.now()).toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" })].filter(Boolean).join(", ") }),
        (() => { const L = j.statusLog || [], e = L[L.length - 1]; return e && e.note ? h("div", { class: "job-note small", title: e.note, text: statusLabel(e.to) + ": " + e.note }) : null; })()),
      h("div", { class: "right" },
        statusSelect(j),
        h("button", { class: "btn small danger", onclick: e => {
          e.stopPropagation();
          if (!del) { S.ui.confirm = "del-" + j.id; renderView(); return; }
          deleteJobs([j.id]); toast("Application deleted.");
        } }, del ? "Confirm delete" : "Delete")));
  })));
}

