// ---------- storage: your Claude account (cloud) + a full local copy in this browser ----------
const Store = {
  mode: "loading", db: null, uid: null, writers: new Map(), fromMirror: false,
  async init() {
    const [db, user] = await Promise.all([capUse("db"), capUse("user")]);
    let id = null;
    try { id = user ? await user.id() : null; } catch (e) { id = null; }
    if (db && id) { this.db = db; this.uid = id; this.mode = "cloud"; return; }
    try { await IDB.open(); this.mode = "local"; } catch (e) { this.mode = "none"; }
  },
  col() { return this.db.collection("data/users/" + this.uid); },
  async load() {
    if (this.mode === "cloud") {
      try {
        const snap = await withTimeout(this.col().get(), 12000);
        const docs = {}; snap.docs.forEach(d => { docs[d.id] = clone(d.data() || {}); });
        Object.entries(docs).forEach(([k, v]) => IDB.put(k, v));
        return docs;
      } catch (e) {
        const m = await IDB.all().catch(() => ({}));
        if (Object.keys(m).length) { this.fromMirror = true; return m; }
        throw e;
      }
    }
    if (this.mode === "local") {
      const docs = await IDB.all().catch(() => ({}));
      if (!Object.keys(docs).length) { // older versions kept everything in localStorage
        try { const old = JSON.parse(localStorage.getItem(LKEY) || "null"); if (old) { if (old.master) docs.master = old.master; if (old.prefs) docs.prefs = old.prefs; (old.jobs || []).forEach(j => { docs[j.id] = j; }); Object.entries(docs).forEach(([k, v]) => IDB.put(k, v)); } } catch (e) {}
      }
      return docs;
    }
    return {};
  },
  write(id, data) {
    const snap = clone(data);
    IDB.put(id, snap);
    if (this.mode !== "cloud") { updateSaveState(); return; }
    let w = this.writers.get(id);
    if (!w) { w = { inflight: false, pending: null, timer: null, retried: false }; this.writers.set(id, w); }
    w.pending = snap;
    clearTimeout(w.timer);
    w.timer = setTimeout(() => this.flush(id, w), 700);
    updateSaveState();
  },
  async flush(id, w) {
    clearTimeout(w.timer); w.timer = null;
    if (w.inflight || !w.pending) { updateSaveState(); return; }
    w.inflight = true; const data = w.pending; w.pending = null; updateSaveState();
    try { await this.col().doc(id).set(data); w.retried = false; S.save.error = null; }
    catch (e) {
      const code = e && e.code;
      if ((code === "unavailable" || code === "resource_exhausted") && !w.retried) {
        w.retried = true; if (!w.pending) w.pending = data;
        w.inflight = false; w.timer = setTimeout(() => this.flush(id, w), 1500 + Math.random() * 1500); updateSaveState(); return;
      }
      S.save.error = saveErrorText(code);
    }
    w.inflight = false;
    if (w.pending) this.flush(id, w); else updateSaveState();
  },
  async remove(id) {
    IDB.del(id);
    if (this.mode !== "cloud") return;
    const w = this.writers.get(id); if (w) { clearTimeout(w.timer); w.pending = null; }
    try { await this.col().doc(id).delete(); } catch (e) { S.save.error = saveErrorText(e && e.code); updateSaveState(); }
  },
  flushAll() { this.writers.forEach((w, id) => { if (w.timer && w.pending) this.flush(id, w); }); },
  busy() { let n = 0; this.writers.forEach(w => { if (w.inflight || w.pending) n++; }); return n; }
};
function saveErrorText(code) {
  if (code === "invalid_argument") return "You can view this page but not save to it, so changes aren’t kept.";
  if (code === "quota_exceeded") return "Your saved data is full. Delete some old applications to keep saving.";
  if (code === "revoked") return "Access to your saved data ended. Reload the page to continue.";
  return "A change couldn’t be saved. It will be retried with your next edit.";
}
const saveMaster = () => Store.write("master", S.master);
const savePrefs = () => Store.write("prefs", S.prefs);
function saveJob(j) {
  j.updatedAt = Date.now();
  if (Array.isArray(j.chat) && j.chat.length > 160) j.chat = j.chat.slice(-160);
  Store.write(j.id, j);
}
const saveProject = p => Store.write(p.id, p);
function saveHistory() { if (S.history.messages.length > 200) S.history.messages = S.history.messages.slice(-200); Store.write("history", S.history); }
document.addEventListener("visibilitychange", () => { if (document.visibilityState === "hidden") Store.flushAll(); });
window.addEventListener("pagehide", () => Store.flushAll());

let toastTimer;
function toast(msg) {
  let t = $("#toast");
  if (!t) { t = h("div", { id: "toast", class: "toast", role: "status" }); document.body.append(t); }
  t.textContent = msg; t.hidden = false; t.classList.remove("pop"); void t.offsetWidth; t.classList.add("pop");
  clearTimeout(toastTimer); toastTimer = setTimeout(() => { t.hidden = true; }, 3600);
}

