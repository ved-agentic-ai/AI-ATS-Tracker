// ---------- local copy of every document (IndexedDB) ----------
const IDB = {
  db: null,
  open() {
    if (this.db) return Promise.resolve(this.db);
    return new Promise((res, rej) => {
      let r; try { r = indexedDB.open("application-desk", 1); } catch (e) { rej(e); return; }
      r.onupgradeneeded = () => r.result.createObjectStore("docs");
      r.onsuccess = () => { this.db = r.result; res(this.db); };
      r.onerror = () => rej(r.error);
    });
  },
  async tx(mode, fn) { const db = await this.open(); return new Promise((res, rej) => { const t = db.transaction("docs", mode); const st = t.objectStore("docs"); const out = fn(st); t.oncomplete = () => res(out && out.result); t.onerror = () => rej(t.error); }); },
  put(id, v) { return this.tx("readwrite", st => st.put(v, id)).catch(() => {}); },
  del(id) { return this.tx("readwrite", st => st.delete(id)).catch(() => {}); },
  async all() {
    const db = await this.open();
    return new Promise((res, rej) => {
      const out = {}; const t = db.transaction("docs", "readonly"); const c = t.objectStore("docs").openCursor();
      c.onsuccess = () => { const cur = c.result; if (cur) { out[cur.key] = cur.value; cur.continue(); } };
      t.oncomplete = () => res(out); t.onerror = () => rej(t.error);
    });
  }
};

