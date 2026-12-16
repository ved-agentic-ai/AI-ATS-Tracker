// =====================================================================
// Knowledge base: your work and projects (used as evidence by Claude)
// =====================================================================
function kbChunks() { return S.projects.filter(p => p.use !== false).flatMap(projectChunks); }
function historyChunks() { return kbChunks().concat(S.jobs.flatMap(jobChunks)); }
function withKB(prompt, query, k) {
  const hits = retrieve(query, kbChunks(), k || 8, 10000);
  if (!hits.length) return prompt;
  return prompt + "\n\nCandidate’s project knowledge base (the candidate’s own notes about real projects; you may use these facts as evidence, but never claim anything marked as unconfirmed, and never invent beyond them):\n\"\"\"\n" + fmtChunks(hits) + "\n\"\"\"";
}
const cvText = cv => DESK.cvToText(cv || S.master.cv);
function profileContext() { return "Candidate notes: " + (S.master.letterFacts || "(none)"); }

