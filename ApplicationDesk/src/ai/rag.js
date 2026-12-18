// ---------- retrieval over your work and past interactions ----------
const RAG_STOP = new Set("a an and are as at be by for from has have in is it of on or that the this to was were with will i my me we our you your they their it's its not no but if then than so such into over under about after before".split(" "));
const ragTok = s => String(s || "").toLowerCase().replace(/[^\p{L}\p{N}+#.\s-]/gu, " ").split(/\s+/).map(w => w.replace(/^[.\-]+|[.\-]+$/g, "")).filter(w => w.length > 1 && !RAG_STOP.has(w));
function flattenText(v, depth) {
  if (v == null) return "";
  if (typeof v !== "object") return String(v);
  if (Array.isArray(v)) return v.map(x => (typeof x === "object" ? flattenText(x, (depth || 0) + 1) : "- " + x)).join("\n");
  return Object.entries(v).filter(([k]) => k !== "toConfirm" && k !== "id").map(([k, x]) => (typeof x === "object" ? k + ":\n" + flattenText(x, (depth || 0) + 1) : k + ": " + x)).join("\n");
}
function projectChunks(p) {
  const title = p.title || "Project";
  const out = [], push = (part, text) => { text = String(text || "").trim(); if (text) out.push({ src: "project", ref: p.id, title: title + (part ? " — " + part : ""), text }); };
  const d = p.data;
  if (d && typeof d === "object" && !Array.isArray(d)) {
    const headKeys = ["title", "oneLiner", "clientLabel", "period", "role", "domain", "problem", "architecture"];
    push("overview", headKeys.filter(k => d[k]).map(k => k + ": " + d[k]).join("\n"));
    Object.keys(d).filter(k => !headKeys.includes(k) && k !== "id" && k !== "toConfirm").forEach(k => {
      const v = d[k];
      if (Array.isArray(v) && v.length && typeof v[0] === "object") v.forEach((x, i) => push(k + " " + (i + 1), flattenText(x)));
      else push(k, flattenText(v));
    });
  } else {
    const txt = typeof d === "string" ? d : flattenText(d);
    let buf = "";
    txt.split(/\n\s*\n/).forEach(par => { if ((buf + par).length > 1200 && buf) { push("", buf); buf = ""; } buf += (buf ? "\n\n" : "") + par; });
    push("", buf);
  }
  return out;
}
function jobChunks(j) {
  const t = (j.role || "Role") + " at " + (j.company || "company"), out = [], push = (part, text) => { text = String(text || "").trim(); if (text) out.push({ src: "application", ref: j.id, title: t + " — " + part, when: j.createdAt, text }); };
  push("job posting", (j.description || "").slice(0, 2500));
  jobDocs(j).forEach(d => push("employer document " + d.name, d.text.slice(0, 2500)));
  push("status", `Status: ${j.status || "saved"}. Created ${new Date(j.createdAt || 0).toDateString()}.${j.notes ? " Notes: " + j.notes : ""}`);
  if (j.fit) push("fit check", [j.fit.summary, "Fits: " + (j.fit.fits || []).map(f => f.point).join("; "), "Gaps: " + (j.fit.gaps || []).map(g => g.point + (g.answer ? " (my answer: " + g.answer + ")" : "")).join("; ")].join("\n"));
  if (j.letter) push("cover letter", (j.letter.paragraphs || []).join("\n\n").replace(/\*\*/g, ""));
  (j.replies || []).forEach(m => push((m.from === "me" ? "my message" : "their message") + " " + new Date(m.at || 0).toDateString(), m.text));
  const ch = j.chat || [];
  for (let i = 0; i < ch.length; i += 2) push("chat " + new Date(ch[i].at || 0).toDateString(), ch.slice(i, i + 2).map(m => (m.role === "user" ? "Me: " : "Claude: ") + m.content).join("\n"));
  return out;
}
function retrieve(query, chunks, k, budget) {
  if (!chunks.length) return [];
  const docs = chunks.map(c => ragTok(c.title + " " + c.text));
  const N = docs.length, avg = docs.reduce((a, d) => a + d.length, 0) / N, df = {};
  docs.forEach(d => new Set(d).forEach(w => { df[w] = (df[w] || 0) + 1; }));
  const q = [...new Set(ragTok(query))];
  const scored = docs.map((d, i) => {
    const tf = {}; d.forEach(w => { tf[w] = (tf[w] || 0) + 1; });
    let s = 0;
    q.forEach(w => { if (!tf[w]) return; const idf = Math.log(1 + (N - df[w] + 0.5) / (df[w] + 0.5)); s += idf * (tf[w] * 2.2) / (tf[w] + 1.2 * (0.25 + 0.75 * d.length / avg)); });
    return { c: chunks[i], s };
  }).filter(x => x.s > 0).sort((a, b) => b.s - a.s);
  const out = []; let used = 0;
  for (const x of scored) { if (out.length >= (k || 8)) break; const len = x.c.text.length + x.c.title.length; if (used + len > (budget || 9000) && out.length) continue; out.push(x.c); used += len; }
  return out;
}
const fmtChunks = cs => cs.map((c, i) => `[${i + 1}] ${c.title}\n${c.text}`).join("\n\n");

