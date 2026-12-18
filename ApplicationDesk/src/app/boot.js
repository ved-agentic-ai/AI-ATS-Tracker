// ---------- routing & boot ----------
function route() {
  const v = (location.hash || "").replace("#", "");
  S.view = VIEWS.includes(v) ? v : "new";
  S.ui.confirm = null;
  render(); window.scrollTo(0, 0);
}
window.addEventListener("hashchange", route);
document.addEventListener("keydown", e => { if (e.key === "Escape" && S.ui.railMenu) { S.ui.railMenu = null; S.ui.railConfirm = null; renderRail(); } });
document.addEventListener("click", e => { if (S.ui.railMenu && !e.target.closest(".rmenu,.more")) { S.ui.railMenu = null; S.ui.railConfirm = null; renderRail(); } });
let resizeT; window.addEventListener("resize", () => { clearTimeout(resizeT); resizeT = setTimeout(() => { if ($("#preview")) schedulePreview(0); }, 300); });

function applyDocs(data, merge) {
  const jobs = [], projects = [];
  Object.entries(data).forEach(([id, v]) => { if (!v || typeof v !== "object") return; if (id.startsWith("job-") || v.kind === "job") jobs.push(v); else if (id.startsWith("pf-") || v.kind === "project") projects.push(v); });
  const m = data.master || (merge ? S.master : {}) || {};
  S.master = { cv: normCV(m.cv), letterFacts: m.letterFacts || "", styleLetter: "", letter: m.letter ? normLetter(m.letter) : seedMasterLetter(m) };
  const normJob = j => Object.assign({ status: "saved", role: "", company: "", location: "", url: "", description: "", notes: "" }, j, { cv: j.cv ? normCV(j.cv) : null, letter: j.letter ? normLetter(j.letter) : null, replies: Array.isArray(j.replies) ? j.replies : [], chat: Array.isArray(j.chat) ? j.chat : [] });
  const nj = jobs.filter(j => j && j.id).map(normJob);
  if (merge) { nj.forEach(j => { const i = S.jobs.findIndex(x => x.id === j.id); if (i >= 0) S.jobs[i] = j; else S.jobs.push(j); }); } else S.jobs = nj;
  const np = projects.filter(p => p && p.id).map(p => Object.assign({ kind: "project", title: "Untitled project", summary: "", use: true }, p));
  if (merge) { np.forEach(p => { const i = S.projects.findIndex(x => x.id === p.id); if (i >= 0) S.projects[i] = p; else S.projects.push(p); }); } else S.projects = np;
  S.projects.sort((a, b) => (a.order ?? 1e9) - (b.order ?? 1e9) || (a.addedAt || 0) - (b.addedAt || 0));
  if (data.history && Array.isArray(data.history.messages)) S.history = data.history;
  if (data.prefs) S.prefs = Object.assign(S.prefs, data.prefs);
  if (data.prefs && data.prefs.theme) applyTheme(data.prefs.theme);
  if (!Array.isArray(S.prefs.folderOrder)) S.prefs.folderOrder = [];
  if (!S.prefs.collapsed || typeof S.prefs.collapsed !== "object") S.prefs.collapsed = {};
  if (!S.jobs.some(j => j.id === S.prefs.activeJobId)) S.prefs.activeJobId = S.jobs.length ? S.jobs.slice().sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))[0].id : null;
}
async function boot() {
  const hv = (location.hash || "").slice(1);
  S.view = VIEWS.includes(hv) ? hv : "new";
  // Inside claude.ai only; when the Application Desk service provides window.claude, a browser key is still allowed.
  AI.framed = !!(window.claude && typeof window.claude.use === "function") && !window.__appdeskServer;
  render();
  capUse("sample").then(s => { AI.sample = s; if (S.loaded) render(); });
  capUse("downloads").then(d => { S.caps.downloads = d; });
  await Store.init();
  let data = {};
  try { data = await Store.load(); } catch (e) { S.loadError = true; Store.mode = "unreachable"; }
  applyDocs(data, false);
  if (!hv && !AI.framed && !window.__appdeskServer && !AI.configured) S.view = "settings";
  else if (!hv && cvEmpty(S.master.cv)) S.view = "master";
  S.loaded = true;
  render();
}
boot();

})();
