// =====================================================================
// My work & projects
// =====================================================================
function normalizeProjects(input) {
  let list = [];
  if (Array.isArray(input)) list = input;
  else if (input && Array.isArray(input.projects)) list = input.projects;
  else if (input && typeof input === "object") list = [input];
  return list.filter(x => x && typeof x === "object").map(x => ({ kind: "project", id: "pf-" + String(x.id || uid()).replace(/[^\w.-]+/g, "-").slice(0, 80), title: String(x.title || x.name || "Untitled project"), summary: String(x.oneLiner || x.summary || x.description || "").slice(0, 400), data: x, use: true, addedAt: Date.now() }));
}
function textProject(text) {
  const t = text.trim(), first = t.split("\n")[0].replace(/^#+\s*/, "").slice(0, 120);
  return { kind: "project", id: "pf-" + uid(), title: first || "Notes", summary: t.split("\n").slice(1).join(" ").slice(0, 300), data: t, use: true, addedAt: Date.now() };
}
function addProjects(list) {
  let added = 0, updated = 0;
  list.forEach(p => {
    const i = S.projects.findIndex(x => x.id === p.id);
    if (i >= 0) { p.use = S.projects[i].use; S.projects[i] = p; updated++; } else { S.projects.push(p); added++; }
    saveProject(p);
  });
  render(); toast(`${added} project${added === 1 ? "" : "s"} added${updated ? `, ${updated} updated` : ""}.`);
}
function importWork(text, name) {
  const t = String(text || "").trim(); if (!t) { toast("Nothing to import."); return; }
  if (/^[\[{]/.test(t)) {
    let j; try { j = JSON.parse(t); } catch (e) { toast("That JSON couldn’t be read" + (name ? " from " + name : "") + ". Check it, or paste it as plain text."); return; }
    const list = normalizeProjects(j); if (!list.length) { toast("No projects found in that JSON."); return; }
    addProjects(list); return;
  }
  addProjects([textProject(t)]);
}
function renderProjectData(d) {
  if (typeof d === "string") return h("div", { class: "pf-text", text: d });
  const box = h("div", { class: "pf-fields" });
  const label = k => k.replace(/([a-z])([A-Z])/g, "$1 $2").replace(/[_-]/g, " ").replace(/^./, c => c.toUpperCase());
  Object.entries(d || {}).forEach(([k, v]) => {
    if (k === "id" || k === "title" || v == null || (Array.isArray(v) && !v.length)) return;
    let body;
    if (Array.isArray(v)) body = h("ul", null, v.map(x => h("li", { text: typeof x === "object" ? Object.entries(x).map(([a, b]) => label(a) + ": " + (Array.isArray(b) ? b.join(", ") : b)).join("\n") : String(x) })));
    else if (typeof v === "object") body = h("div", null, Object.entries(v).filter(([, x]) => !(Array.isArray(x) && !x.length)).map(([a, b]) => h("div", { class: "small" }, h("strong", { text: label(a) + ": " }), Array.isArray(b) ? b.join(", ") : String(b))));
    else body = h("div", { text: String(v) });
    box.append(h("div", { class: "pf-field" + (k === "toConfirm" ? " tc" : "") }, h("div", { class: "pf-k", text: k === "toConfirm" ? "To confirm (not used as fact)" : label(k) }), body));
  });
  return box;
}
function viewWork(main) {
  main.append(h("div", { class: "page-head" },
    h("div", null, h("h1", { text: "My work and projects" }), h("div", { class: "sub", text: "Your detailed project notes. Claude searches them for evidence when it writes CVs, cover letters, fit checks, replies and chat answers." })),
    h("div", { class: "actions" },
      h("input", { type: "file", id: "work-file", class: "sr", accept: ".json,.txt,.md", multiple: true, onchange: async e => { const fs = [...e.target.files]; e.target.value = ""; for (const f of fs) importWork(await f.text(), f.name); } }),
      h("button", { class: "btn primary", onclick: () => $("#work-file").click() }, ibtn("upload", "Import JSON or text files")),
      S.projects.length ? h("button", { class: "btn", onclick: () => saveFile("my-work-projects.json", new Blob([JSON.stringify({ version: 1, exportedAt: new Date().toISOString(), projects: S.projects.map(p => p.data) }, null, 2)], { type: "application/json" })) }, "Export as JSON") : null)));
  const paste = h("textarea", { rows: "5", placeholder: "Paste project notes as plain text, or JSON like {\"projects\":[…]}" });
  main.append(h("details", { class: "panel add-work", open: !S.projects.length }, h("summary", { text: "Add by pasting" }),
    h("div", { class: "stack", style: "margin-top:10px" }, paste, h("div", { class: "actions" }, h("button", { class: "btn primary", onclick: () => { importWork(paste.value); } }, "Add")))));
  if (!S.projects.length) { main.append(h("p", { class: "muted", text: "No projects yet. Import your project JSON or paste notes above." })); return; }
  const used = S.projects.filter(p => p.use !== false).length;
  main.append(h("p", { class: "muted small", text: `${S.projects.length} projects, ${used} used by Claude.` }));
  main.append(h("div", { class: "pf-list" }, S.projects.map((p, i) => {
    const open = S.ui.pfOpen === p.id, edit = S.ui.pfEdit === p.id;
    const kw = p.data && typeof p.data === "object" && Array.isArray(p.data.keywords) ? p.data.keywords : [];
    return h("div", { class: "panel pf" + (p.use === false ? " off" : "") },
      h("div", { class: "pf-head" },
        h("button", { class: "pf-title", onclick: () => { S.ui.pfOpen = open ? null : p.id; S.ui.pfEdit = null; renderView(); } }, h("span", { class: "caret-s", text: open ? "▾" : "▸" }), h("span", { text: p.title })),
        h("label", { class: "check-inline small" }, h("input", { type: "checkbox", checked: p.use !== false, onchange: e => { p.use = e.target.checked; saveProject(p); renderView(); } }), "Use")),
      p.summary ? h("div", { class: "muted small pf-sum", text: p.summary }) : null,
      kw.length && !open ? h("div", { class: "chips", style: "margin-top:8px" }, kw.slice(0, 10).map(k => h("span", { class: "chip", text: k })), kw.length > 10 ? h("span", { class: "muted small", text: "+" + (kw.length - 10) }) : null) : null,
      open ? h("div", { style: "margin-top:12px" },
        edit ? h("div", { class: "stack" },
          h("label", { class: "field" }, "Title", h("input", { type: "text", id: "pf-t", value: p.title })),
          h("label", { class: "field" }, typeof p.data === "string" ? "Notes" : "Details (JSON)", h("textarea", { id: "pf-d", rows: "18", class: "mono", value: typeof p.data === "string" ? p.data : JSON.stringify(p.data, null, 2) })),
          h("div", { class: "actions" },
            h("button", { class: "btn primary", onclick: () => {
              const raw = $("#pf-d").value; let d = raw;
              if (typeof p.data !== "string") { try { d = JSON.parse(raw); } catch (e) { toast("The JSON isn’t valid. Fix it before saving."); return; } }
              p.data = d; p.title = $("#pf-t").value.trim() || p.title; if (d && typeof d === "object") p.summary = String(d.oneLiner || d.summary || p.summary);
              saveProject(p); S.ui.pfEdit = null; renderView(); toast("Project saved.");
            } }, "Save"),
            h("button", { class: "btn", onclick: () => { S.ui.pfEdit = null; renderView(); } }, "Cancel")))
          : h("div", null, renderProjectData(p.data),
            h("div", { class: "actions", style: "margin-top:12px" },
              h("button", { class: "btn small", onclick: () => { S.ui.pfEdit = p.id; renderView(); } }, "Edit"),
              i > 0 ? h("button", { class: "btn small", onclick: () => { S.projects.splice(i - 1, 0, S.projects.splice(i, 1)[0]); S.projects.forEach((x, k) => { x.order = k; saveProject(x); }); renderView(); } }, "Move up") : null,
              h("button", { class: "btn small danger", onclick: () => { if (S.ui.confirm !== "pf" + p.id) { S.ui.confirm = "pf" + p.id; renderView(); return; } S.projects.splice(i, 1); Store.remove(p.id); S.ui.confirm = null; render(); toast("Project deleted."); } }, S.ui.confirm === "pf" + p.id ? "Confirm delete" : "Delete")))) : null);
  })));
}

