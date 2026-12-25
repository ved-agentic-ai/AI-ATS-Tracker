// ---------- state ----------
const S = {
  loaded: false, loadError: false,
  master: null,            // { cv, letterFacts, styleLetter }
  jobs: [],
  projects: [],
  history: { messages: [] },
  prefs: { activeJobId: null, folderOrder: [], collapsed: {} },
  view: "new",
  caps: { sample: null, downloads: null },
  ui: { draft: { posting: "", url: "", docs: [] }, gen: null, tab: "cv", etab: "header", mtab: "header", filter: "all", confirm: null, revise: null, reviseText: "", importing: null },
  save: { error: null }
};
const activeJob = () => S.jobs.find(j => j.id === S.prefs.activeJobId) || null;
function localSnapshot() { return { master: S.master, prefs: S.prefs, jobs: S.jobs }; }

