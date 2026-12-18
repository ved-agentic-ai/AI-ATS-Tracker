// ---------- company folders in the side panel ----------
const folderKey = j => (String(j.company || "").trim().toLowerCase().replace(/\s+/g, " ")) || "~none";
function jobOrderVal(j) { return typeof j.order === "number" ? j.order : -(j.createdAt || 0); }
function buildFolders() {
  const map = new Map();
  S.jobs.forEach(j => {
    const k = folderKey(j);
    if (!map.has(k)) map.set(k, { key: k, name: String(j.company || "").trim() || "No company", jobs: [], newest: 0 });
    const f = map.get(k); f.jobs.push(j); f.newest = Math.max(f.newest, j.createdAt || 0);
  });
  map.forEach(f => f.jobs.sort((a, b) => jobOrderVal(a) - jobOrderVal(b)));
  const order = (S.prefs.folderOrder || []).filter(k => map.has(k));
  const rest = [...map.keys()].filter(k => !order.includes(k)).sort((a, b) => map.get(b).newest - map.get(a).newest);
  return rest.concat(order).map(k => map.get(k));
}
function commitFolderOrder(keys) { S.prefs.folderOrder = keys; savePrefs(); }
function moveFolder(key, delta) {
  const keys = buildFolders().map(f => f.key), i = keys.indexOf(key), n = i + delta;
  if (i < 0 || n < 0 || n >= keys.length) return;
  keys.splice(n, 0, keys.splice(i, 1)[0]); commitFolderOrder(keys); renderRail();
}
function reorderJobs(list) { list.forEach((j, i) => { if (j.order !== i) { j.order = i; saveJob(j); } }); }
function moveJob(j, delta) {
  const f = buildFolders().find(f => f.key === folderKey(j)); if (!f) return;
  const list = f.jobs.slice(), i = list.indexOf(j), n = i + delta;
  if (n < 0 || n >= list.length) return;
  list.splice(n, 0, list.splice(i, 1)[0]); reorderJobs(list); renderRail();
}
function deleteJobs(ids) {
  S.jobs = S.jobs.filter(x => !ids.includes(x.id));
  ids.forEach(id => Store.remove(id));
  if (ids.includes(S.prefs.activeJobId)) { S.prefs.activeJobId = null; savePrefs(); if (S.view === "app") { location.hash = "apps"; } }
  S.ui.railMenu = null; S.ui.railConfirm = null;
  render();
}
function renameFolder(f, name) {
  name = String(name || "").trim(); S.ui.renaming = null;
  if (!name || name === f.name) { renderRail(); return; }
  const oldKey = f.key, before = buildFolders().map(x => x.key);
  f.jobs.forEach(j => { j.company = name; saveJob(j); });
  const newKey = folderKey(f.jobs[0]);
  const keys = before.includes(newKey) && newKey !== oldKey ? before.filter(k => k !== oldKey) : before.map(k => k === oldKey ? newKey : k);
  if (oldKey !== newKey) { if (S.prefs.collapsed[oldKey]) { S.prefs.collapsed[newKey] = true; delete S.prefs.collapsed[oldKey]; } }
  commitFolderOrder(keys);
  render(); toast("Renamed to " + name + ".");
}
let dragInfo = null;
function railTree() {
  const folders = buildFolders();
  const q = (S.ui.railFilter || "").trim().toLowerCase();
  const act = activeJob(), actKey = act ? folderKey(act) : null;
  const wrap = h("div", { class: "tree", "aria-label": "Applications by company" });
  if (!S.loaded) return wrap;
  const head = h("div", { class: "tree-head" },
    h("span", { class: "tree-title", text: "Companies" }),
    folders.length ? h("span", { class: "tree-tools" },
      h("button", { class: "tbtn", title: "Expand all", "aria-label": "Expand all companies", onclick: () => { S.prefs.collapsed = {}; savePrefs(); renderRail(); } }, "⊞"),
      h("button", { class: "tbtn", title: "Collapse all", "aria-label": "Collapse all companies", onclick: () => { const c = {}; folders.forEach(f => { c[f.key] = true; }); S.prefs.collapsed = c; savePrefs(); renderRail(); } }, "⊟")) : null);
  wrap.append(head);
  if (!folders.length) { wrap.append(h("p", { class: "tree-empty", text: "Applications you create appear here, grouped by company." })); return wrap; }
  if (folders.length > 4 || q) wrap.append(h("input", { type: "text", class: "tree-filter", placeholder: "Find a company or role", value: S.ui.railFilter || "", "aria-label": "Find a company or role",
    oninput: e => { S.ui.railFilter = e.target.value; const pos = e.target.selectionStart; renderRail(); const n = $(".tree-filter"); if (n) { n.focus(); n.setSelectionRange(pos, pos); } } }));
  const list = h("ul", { class: "folders", role: "tree" });
  let shown = 0;
  folders.forEach((f, fi) => {
    const nameHit = !q || f.name.toLowerCase().includes(q);
    const jobs = nameHit ? f.jobs : f.jobs.filter(j => (j.role || "").toLowerCase().includes(q));
    if (!jobs.length) return;
    shown++;
    const open = q ? true : !S.prefs.collapsed[f.key];
    const menuOpen = S.ui.railMenu === "f:" + f.key;
    const li = h("li", { class: "folder" + (f.key === actKey ? " has-active" : ""), role: "treeitem", "aria-expanded": String(open), "data-key": f.key });
    const toggle = () => { if (S.prefs.collapsed[f.key]) delete S.prefs.collapsed[f.key]; else S.prefs.collapsed[f.key] = true; savePrefs(); renderRail(); };
    const row = h("div", { class: "frow", draggable: q ? null : "true" },
      h("button", { class: "caret", "aria-label": (open ? "Collapse " : "Expand ") + f.name, onclick: toggle }, open ? "▾" : "▸"),
      S.ui.renaming === f.key
        ? h("input", { type: "text", class: "rename", value: f.name, "aria-label": "Company name", onkeydown: e => { if (e.key === "Enter") renameFolder(f, e.target.value); if (e.key === "Escape") { S.ui.renaming = null; renderRail(); } }, onblur: e => renameFolder(f, e.target.value) })
        : h("button", { class: "fname", onclick: toggle, title: f.name }, h("span", { class: "ficon", "aria-hidden": "true" }), h("span", { class: "fn", text: f.name }), h("span", { class: "fcount", text: String(f.jobs.length) })),
      h("button", { class: "more", "aria-label": "Actions for " + f.name, "aria-expanded": String(menuOpen), onclick: () => { S.ui.railMenu = menuOpen ? null : "f:" + f.key; S.ui.railConfirm = null; renderRail(); } }, "⋯"));
    if (!q) {
      row.addEventListener("dragstart", e => { dragInfo = { type: "folder", key: f.key }; e.dataTransfer.effectAllowed = "move"; try { e.dataTransfer.setData("text/plain", f.name); } catch (er) {} li.classList.add("dragging"); });
      row.addEventListener("dragend", () => { dragInfo = null; document.querySelectorAll(".drop-before,.drop-after,.drop-into,.dragging").forEach(n => n.classList.remove("drop-before", "drop-after", "drop-into", "dragging")); });
      row.addEventListener("dragover", e => {
        if (!dragInfo) return;
        if (dragInfo.type === "folder" && dragInfo.key !== f.key) { e.preventDefault(); const r = row.getBoundingClientRect(); const after = e.clientY > r.top + r.height / 2; li.classList.toggle("drop-after", after); li.classList.toggle("drop-before", !after); }
        if (dragInfo.type === "job" && dragInfo.key !== f.key) { e.preventDefault(); li.classList.add("drop-into"); }
      });
      row.addEventListener("dragleave", () => li.classList.remove("drop-before", "drop-after", "drop-into"));
      row.addEventListener("drop", e => {
        e.preventDefault(); const d = dragInfo; dragInfo = null; if (!d) return;
        if (d.type === "folder") {
          const keys = buildFolders().map(x => x.key).filter(k => k !== d.key);
          let idx = keys.indexOf(f.key); if (li.classList.contains("drop-after")) idx++;
          keys.splice(idx, 0, d.key); commitFolderOrder(keys); renderRail();
        } else if (d.type === "job") {
          const j = S.jobs.find(x => x.id === d.id); if (!j) return;
          j.company = f.name === "No company" ? "" : f.name; j.order = -Date.now(); saveJob(j); render(); toast("Moved to " + f.name + ".");
        }
      });
    }
    li.append(row);
    if (menuOpen) {
      const conf = S.ui.railConfirm === "f:" + f.key;
      li.append(h("div", { class: "rmenu" },
        h("button", { disabled: fi === 0, onclick: () => moveFolder(f.key, -1) }, "Move up"),
        h("button", { disabled: fi === folders.length - 1, onclick: () => moveFolder(f.key, 1) }, "Move down"),
        h("button", { onclick: () => { S.ui.renaming = f.key; S.ui.railMenu = null; renderRail(); const n = $(".rename"); if (n) { n.focus(); n.select(); } } }, "Rename"),
        h("button", { class: "danger", onclick: () => { if (!conf) { S.ui.railConfirm = "f:" + f.key; renderRail(); return; } deleteJobs(f.jobs.map(j => j.id)); toast(`Deleted ${f.name} and its ${f.jobs.length} application${f.jobs.length === 1 ? "" : "s"}.`); } },
          conf ? `Delete ${f.jobs.length} application${f.jobs.length === 1 ? "" : "s"}?` : "Delete folder")));
    }
    if (open) {
      const ul = h("ul", { class: "files", role: "group" });
      jobs.forEach((j, ji) => {
        const mOpen = S.ui.railMenu === "j:" + j.id, conf = S.ui.railConfirm === "j:" + j.id;
        const isAct = act && act.id === j.id;
        const item = h("li", { class: "file" + (isAct ? " active" : ""), role: "treeitem", "data-id": j.id });
        const a = h("a", { href: "#app", class: "flink", draggable: q ? null : "true", "aria-current": isAct && S.view === "app" ? "page" : null,
          onclick: e => { e.preventDefault(); S.prefs.activeJobId = j.id; S.ui.tab = "cv"; savePrefs(); if (location.hash !== "#app") location.hash = "app"; else render(); } },
          h("span", { class: "sdot st-" + (j.status || "saved"), title: (STATUSES.find(s => s[0] === (j.status || "saved")) || [, ""])[1] }),
          h("span", { class: "fr", text: j.role || "Untitled role", title: j.role || "" }),
          h("span", { class: "fd", text: new Date(j.createdAt || Date.now()).toLocaleDateString("en-GB", { day: "numeric", month: "short" }) }));
        if (!q) {
          a.addEventListener("dragstart", e => { e.stopPropagation(); dragInfo = { type: "job", id: j.id, key: f.key }; e.dataTransfer.effectAllowed = "move"; try { e.dataTransfer.setData("text/plain", j.role || ""); } catch (er) {} item.classList.add("dragging"); });
          a.addEventListener("dragend", () => { dragInfo = null; document.querySelectorAll(".drop-before,.drop-after,.drop-into,.dragging").forEach(n => n.classList.remove("drop-before", "drop-after", "drop-into", "dragging")); });
          a.addEventListener("dragover", e => {
            if (!dragInfo || dragInfo.type !== "job" || dragInfo.id === j.id) return;
            e.preventDefault(); e.stopPropagation(); const r = a.getBoundingClientRect(); const after = e.clientY > r.top + r.height / 2;
            item.classList.toggle("drop-after", after); item.classList.toggle("drop-before", !after);
          });
          a.addEventListener("dragleave", () => item.classList.remove("drop-before", "drop-after"));
          a.addEventListener("drop", e => {
            e.preventDefault(); e.stopPropagation(); const d = dragInfo; dragInfo = null; if (!d || d.type !== "job") return;
            const moved = S.jobs.find(x => x.id === d.id); if (!moved) return;
            const after = item.classList.contains("drop-after");
            if (folderKey(moved) !== f.key) { moved.company = f.name === "No company" ? "" : f.name; }
            const listJ = buildFolders().find(x => x.key === f.key).jobs.filter(x => x.id !== moved.id);
            let idx = listJ.indexOf(j) + (after ? 1 : 0); listJ.splice(idx, 0, moved);
            reorderJobs(listJ); saveJob(moved); render();
          });
        }
        item.append(h("div", { class: "jrow" }, a, h("button", { class: "more", "aria-label": "Actions for " + (j.role || "application"), "aria-expanded": String(mOpen), onclick: () => { S.ui.railMenu = mOpen ? null : "j:" + j.id; S.ui.railConfirm = null; renderRail(); } }, "⋯")));
        if (mOpen) item.append(h("div", { class: "rmenu" },
          h("button", { disabled: ji === 0 || !!q, onclick: () => moveJob(j, -1) }, "Move up"),
          h("button", { disabled: ji === jobs.length - 1 || !!q, onclick: () => moveJob(j, 1) }, "Move down"),
          h("button", { class: "danger", onclick: () => { if (!conf) { S.ui.railConfirm = "j:" + j.id; renderRail(); return; } deleteJobs([j.id]); toast("Application deleted."); } }, conf ? "Confirm delete" : "Delete")));
        ul.append(item);
      });
      li.append(ul);
    }
    list.append(li);
  });
  wrap.append(list);
  if (!shown) wrap.append(h("p", { class: "tree-empty", text: "Nothing matches “" + S.ui.railFilter + "”." }));
  return wrap;
}
function renderRail() {
  const rail = $("#rail");
  const prevTree = rail.querySelector(".folders"); const scroll = prevTree ? prevTree.scrollTop : 0;
  rail.textContent = "";
  const link = (v, label, extra) => h("a", { href: "#" + v, "aria-current": S.view === v ? "page" : null }, h("span", { class: "icw" }, icon(v)), h("span", { class: "nl" }, label), extra);
  append(rail, [
    h("div", { class: "brand" }, brandSvg(), h("span", { class: "brand-name", text: "Application Desk" })),
    h("nav", { class: "nav", "aria-label": "Sections" },
      link("new", [h("span", { class: "long", text: "New application" }), h("span", { class: "short", text: "New" })]),
      link("apps", "Applications", h("span", { class: "count", text: S.loaded ? String(S.jobs.length) : "" })),
      link("replies", "Replies", h("span", { class: "count", text: S.loaded ? String(S.jobs.filter(j => { const r = j.replies || []; return r.length && r[r.length - 1].from !== "me"; }).length || "") : "" })),
      link("history", [h("span", { class: "long", text: "Ask your history" }), h("span", { class: "short", text: "Ask" })]),
      link("work", [h("span", { class: "long", text: "My work and projects" }), h("span", { class: "short", text: "Work" })], h("span", { class: "count", text: S.loaded ? String(S.projects.length || "") : "" })),
      link("master", [h("span", { class: "long", text: "Master CV and letter" }), h("span", { class: "short", text: "CV" })]),
      link("settings", "Settings", !AI.framed && S.loaded && !AI.ready() ? h("span", { class: "count needkey", text: "Add key" }) : null)),
    railTree(),
    h("div", { class: "rail-bottom" }, h("div", { class: "rail-foot", id: "save-state" }), themeQuick())]);
  const nt = rail.querySelector(".folders"); if (nt) nt.scrollTop = scroll;
  updateSaveState();
}
// Where the work is being kept, in words the user understands (F-STORE-02). Shown in the header on every screen.
// tone: "ok" (permanent), "warn" (temporary: lost on restart / not saved), "busy" (still loading)
function storageInfo() {
  const st = typeof window !== "undefined" ? window.__appdeskStorage : null;
  if (typeof window !== "undefined" && window.__appdeskServer) {
    if (!st) return { tone: "busy", text: "Service storage", title: "Checking where the service stores your data…" };
    // A pending switch is marked with ↻ (the full sentence is in the tooltip and in Settings).
    const mark = st.restartRequired ? " ↻" : "";
    const next = st.restartRequired ? " After a restart it switches to " + (st.selected === "file" ? "permanent storage on this computer." : "temporary storage.") : "";
    if (st.active === "file") return { tone: "ok", text: "Saved on this computer" + mark, title: "Permanent: saved in a database file in " + st.location + "." + next, detail: "Permanent: kept when the service restarts." + next };
    if (st.active === "memory") return { tone: "warn", text: "Temporary · cleared on restart" + mark, title: "The service keeps your data in memory only; it is gone when the service stops." + (next || " Switch to permanent storage in Settings → Storage."), detail: "Everything is gone when the service stops." + (next || " Choose “On this computer” below to keep your work.") };
    return { tone: "ok", text: "Saved in the server database", title: st.location || "Server database" };
  }
  if (Store.mode === "cloud") return { tone: "ok", text: "Saved to your Claude account", title: "Permanent: saved to your Claude account (and a copy in this browser)" };
  if (Store.mode === "local") return { tone: "ok", text: "Saved in this browser", title: "Saved in this browser’s storage on this device. Use Settings → Backup to keep a copy." };
  if (Store.mode === "loading") return { tone: "busy", text: "Loading…", title: "" };
  return { tone: "warn", text: "Not saved", title: "This browser does not allow saving here. Download a backup in Settings." };
}
function storageChip() {
  const i = storageInfo();
  return h("button", { class: "tb-store " + i.tone, id: "tb-store", title: i.title, "aria-label": "Storage: " + i.text + ". " + i.title,
    onclick: () => { S.view = "settings"; render(); setTimeout(() => { const el = $("#storage-card"); if (el) el.scrollIntoView({ behavior: "smooth", block: "center" }); }, 50); } },
    icon("database", 15), h("span", { class: "tb-store-t", text: i.text }));
}

function updateSaveState() {
  const el = $("#save-state"); if (!el) return;
  el.textContent = "";
  let cls = "", txt;
  if (S.save.error) { cls = "err"; txt = S.save.error; }
  else if (!S.loaded) { cls = "busy"; txt = "Loading…"; }
  else if (Store.mode === "cloud") { const b = Store.busy(); cls = b ? "busy" : ""; txt = b ? "Saving…" : window.__appdeskServer ? (window.__appdeskStorage && window.__appdeskStorage.active === "memory" ? "Saved (temporary)" : "Saved to the service") : "Saved to your account"; }
  else if (Store.mode === "local") txt = "Saved in this browser";
  else { cls = "err"; txt = Store.mode === "unreachable" ? "Saved data unreachable" : "Changes aren’t saved here"; }
  if (Store.fromMirror && !S.save.error) { cls = "busy"; txt = "Showing your local copy"; }
  el.title = txt;
  el.append(h("span", { class: "dot " + cls }), h("span", { class: "txt", text: txt }));
}
function statusSelect(j) {
  const sel = h("select", { class: "status st-" + (j.status || "saved"), "aria-label": "Application status", onclick: e => e.stopPropagation(),
    onchange: e => { setStatus(j, e.target.value); } },
    STATUSES.map(([v, l]) => h("option", { value: v, text: l })));
  sel.value = j.status || "saved";
  return sel;
}
// F-STATUS-NOTE: every status change is logged (j.statusLog) and offers an optional note: why it was closed, who
// called, the interview date… Skipping keeps the change without a note.
function setStatus(j, status) {
  const from = j.status || "saved";
  if (status === from) return;
  j.status = status;
  if (status === "applied" && !j.appliedAt) j.appliedAt = Date.now();
  (j.statusLog || (j.statusLog = [])).push({ from, to: status, at: Date.now(), note: "" });
  saveJob(j);
  S.ui.statusNote = { jobId: j.id, i: j.statusLog.length - 1 };
  render();
  setTimeout(() => { const t = $("#status-note"); if (t) t.focus(); }, 0);
}
const statusLabel = v => (STATUSES.find(s => s[0] === v) || [, v])[1];
function statusNoteModal() {
  const x = S.ui.statusNote; if (!x) return null;
  const j = S.jobs.find(k => k.id === x.jobId), e = j && j.statusLog && j.statusLog[x.i];
  if (!e) { S.ui.statusNote = null; return null; }
  const close = save => {
    if (save) { e.note = ($("#status-note") || { value: "" }).value.trim(); saveJob(j); if (e.note) toast("Note saved."); }
    S.ui.statusNote = null; render();
  };
  const hints = { rejected: "Why was it closed? (e.g. rejected after the interview, position filled, I withdrew)", interview: "Interview date, who you meet, what to prepare…", offer: "Salary, start date, deadline to answer…", applied: "Where or how you applied, reference number…", saved: "Anything to remember…" };
  return h("div", { class: "modal-bg", onclick: ev => { if (ev.target === ev.currentTarget) close(false); } },
    h("div", { class: "modal small-modal", role: "dialog", "aria-modal": "true", "aria-label": "Add a note to the status change" },
      h("div", { class: "modal-head" }, h("h2", { text: "Marked as " + statusLabel(e.to) }), h("button", { class: "icon-btn", "aria-label": "Close", onclick: () => close(false) }, "×")),
      h("div", { class: "modal-body stack", style: "display:flex;flex-direction:column;gap:10px" },
        h("p", { class: "muted small", style: "margin:0", text: (j.role || "Application") + (j.company ? " at " + j.company : "") + " · " + statusLabel(e.from) + " → " + statusLabel(e.to) + ". A note is optional." }),
        h("label", { class: "field" }, "Note (optional)", h("textarea", { id: "status-note", rows: "3", placeholder: hints[e.to] || hints.saved, value: e.note || "",
          onkeydown: ev => { if (ev.key === "Enter" && (ev.ctrlKey || ev.metaKey)) close(true); if (ev.key === "Escape") close(false); } })),
        h("div", { class: "actions" }, h("button", { class: "btn primary", onclick: () => close(true) }, "Save note"), h("button", { class: "btn", onclick: () => close(false) }, "Skip")))));
}
// Status history with notes, newest first (application page).
function statusHistory(j) {
  const L = (j.statusLog || []).slice().reverse();
  if (!L.length) return null;
  const last = L[0];
  return h("details", { class: "status-hist" },
    h("summary", null, h("span", { class: "sdot st-" + last.to }), h("span", { text: " " + statusLabel(last.to) + " · " + new Date(last.at).toLocaleDateString([], { day: "numeric", month: "short" }) }),
      last.note ? h("span", { class: "muted", text: " — " + (last.note.length > 80 ? last.note.slice(0, 80) + "…" : last.note) }) : null,
      h("span", { class: "muted small", text: L.length > 1 ? "  ·  history (" + L.length + ")" : "" })),
    h("ol", null, L.map(e => h("li", null,
      h("strong", { text: statusLabel(e.from) + " → " + statusLabel(e.to) }),
      h("span", { class: "muted small", text: " · " + new Date(e.at).toLocaleString([], { day: "numeric", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" }) }),
      e.note ? h("div", { class: "small", text: e.note }) : null,
      h("button", { class: "btn small ghost", onclick: () => { S.ui.statusNote = { jobId: j.id, i: j.statusLog.indexOf(e) }; render(); } }, e.note ? "Edit note" : "Add note")))));
}
function renderView() {
  const main = $("#main"); main.textContent = "";
  if (!S.loaded) { main.append(h("p", { class: "muted", text: "Loading…" })); return; }
  if (S.loadError) main.append(h("div", { class: "notice err", text: "Couldn’t reach your saved data. Reload the page to try again. Changes you make now won’t be saved." }));
  if (S.save.error) main.append(h("div", { class: "notice err", text: S.save.error }));
  ({ new: viewNew, apps: viewApps, app: viewApp, master: viewMaster, replies: viewReplies, history: viewHistory, work: viewWork, settings: viewSettings })[S.view](main);
  if (!AI.ready() && S.view !== "settings" && S.view !== "master" && S.view !== "work") main.prepend(h("div", { class: "notice warn" }, AI.framed ? "Claude isn’t available right now, so generating is off. Reload the page to allow it. " : "No AI model is connected yet. Add your API key (Claude, OpenAI, Gemini, OpenRouter or a local model) to start. ", h("a", { href: "#settings" }, AI.framed ? "Settings" : "Add your key")));
  main.prepend(topBar());
  const mod = exportModal(); if (mod) main.append(mod);
  const sn = statusNoteModal(); if (sn) main.append(sn);
  if ($("#preview")) schedulePreview(0);
}

