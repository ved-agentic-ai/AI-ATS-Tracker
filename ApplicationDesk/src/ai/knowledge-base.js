// =====================================================================
// Knowledge base: your work and projects (used as evidence by Claude)
// =====================================================================
function kbChunks() { return S.projects.filter(p => p.use !== false).flatMap(projectChunks); }
function historyChunks() { return kbChunks().concat(S.jobs.flatMap(jobChunks)); }
function withKB(prompt, query, k) {
  const hits = retrieve(query, kbChunks(), k || 8, 10000);
  if (!hits.length) return prompt;
  return prompt + renderPrompt("kb.evidence", { chunks: fmtChunks(hits) });
}
const cvText = cv => DESK.cvToText(cv || S.master.cv);
const candidateNotes = () => S.master.letterFacts || "(none)";

