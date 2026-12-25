// =====================================================================
// Chat: per application, and over your whole history
// =====================================================================
function chatUI(msgs, key, send, emptyText, placeholder) {
  const busy = isBusy(key);
  const log = h("div", { class: "chat-log", id: "chat-log" });
  if (!msgs.length) log.append(h("p", { class: "muted small", text: emptyText }));
  msgs.forEach((m, i) => log.append(h("div", { class: "cmsg " + (m.role === "user" ? "me" : "ai") }, h("div", { class: "msg-text", text: m.content }),
    m.edit ? h("div", { class: "msg-edit" }, h("span", { class: "store-tag", text: m.edit === "letter" ? "Changed the cover letter" : m.edit === "layout" ? "Changed the CV layout" : "Changed the CV" }),
      i === msgs.length - 1 && S.ui.prevDoc && S.ui.prevDoc.kind === (m.edit === "letter" ? "letter" : "cv") && !busy && activeJob()
        ? h("button", { class: "btn small", onclick: () => { const j = activeJob(); undoDoc(j, m.edit === "letter" ? "letter" : "cv"); m.undone = true; j.chat.push({ role: "assistant", content: "Undone. The " + (m.edit === "letter" ? "cover letter" : "CV") + " is back to how it was.", at: Date.now() }); saveJob(j); renderView(); } }, ibtn("undo", "Undo"))
        : null,
      h("a", { href: "#app", class: "small", onclick: ev => { ev.preventDefault(); S.ui.tab = m.edit === "letter" ? "letter" : "cv"; renderView(); } }, m.edit === "letter" ? "Open the letter" : "Open the CV")) : null)));
  if (busy) log.append(h("div", { class: "cmsg ai" }, h("div", { class: "msg-text", id: "chat-stream" }, h("span", { class: "thinking", text: "Thinking…" }))));
  const ta = h("textarea", { rows: "3", id: "chat-in", placeholder, value: S.ui.chatDraft || "", oninput: e => { S.ui.chatDraft = e.target.value; },
    onkeydown: e => { if (e.key === "Enter" && !e.shiftKey && !busy) { e.preventDefault(); send(); } } });
  setTimeout(() => { const l = $("#chat-log"); if (l) l.scrollTop = l.scrollHeight; }, 0);
  return h("div", { class: "chat" }, log,
    h("div", { class: "chat-input" }, ta, h("div", { class: "actions" },
      busy ? stopBtn() : h("button", { class: "btn primary", disabled: !AI.ready(), onclick: send }, ibtn("send", "Send")),
      h("span", { class: "muted small", text: "Enter to send, Shift+Enter for a new line" }))));
}
async function runChat(store, key, buildTurns, save) {
  const q = (S.ui.chatDraft || "").trim(); if (!q || !AI.ready()) { if (!AI.ready()) toast(claudeErr({ code: "no_ai" })); return; }
  store.push({ role: "user", content: q, at: Date.now() }); S.ui.chatDraft = ""; save();
  const ctl = new AbortController(); S.ui.busy = { key, ctl }; renderView();
  try {
    const t = await AIService.text(key === "hist" ? "chat.history" : "chat.application", buildTurns(q), { signal: ctl.signal, onText: ({ text }) => { const el = $("#chat-stream"); if (el) { el.textContent = text; const l = $("#chat-log"); if (l) l.scrollTop = l.scrollHeight; } } });
    store.push({ role: "assistant", content: t.trim(), at: Date.now() });
  } catch (e) { if (e && e.text) store.push({ role: "assistant", content: e.text, at: Date.now() }); const m = claudeErr(e); if (m) toast(m); }
  save(); S.ui.busy = null; renderView();
  setTimeout(() => { const i = $("#chat-in"); if (i) i.focus(); }, 0);
}
// F-CHAT-EDIT: in an application's chat, a message that asks to change the CV, the cover letter or the CV's page
// layout is carried out, not just answered. A cheap check (an edit verb plus a CV word) decides whether to ask the
// chat.route prompt; everything else goes straight to the normal chat, so questions cost no extra call.
const EDIT_VERB = /\b(change|make|add|remove|delete|drop|replace|rewrite|reword|shorten|shrink|fit|move|reorder|update|edit|fix|put|cut|reduce|trim|tighten|expand|mention|include|highlight|emphasi[sz]e|use|avoid|bring)\b/i;
const EDIT_TARGET = /\b(cv|resume|résumé|letter|page|pages|summary|bullets?|sections?|skills?|experience|projects?|gap|space|blank|empty|layout|margins?|headline|title|certifications?|education)\b/i;
const looksLikeEdit = q => EDIT_VERB.test(q) && EDIT_TARGET.test(q);

async function jobChatSend(j) {
  const C = j.chat || (j.chat = []), key = "chat:" + j.id;
  const q = (S.ui.chatDraft || "").trim();
  const normal = () => runChat(C, key, q2 => jobChatTurns(j, q2), () => saveJob(j));
  if (!q || !AI.ready() || !looksLikeEdit(q)) return normal();
  C.push({ role: "user", content: q, at: Date.now() }); S.ui.chatDraft = ""; saveJob(j);
  const ctl = new AbortController(); S.ui.busy = { key, ctl }; renderView();
  let reply = null, edit = null;
  try {
    const l = layoutOf(j.cv);
    let pages = "?"; try { pages = await cvPageCount(j.cv); } catch (e) {}
    const r = await AIService.json("chat.route", renderPrompt("chat.route", { role: j.role || "the role", company: j.company || "the company", pages: String(pages),
      flow: l.flow ? "yes" : "no", compact: l.compact ? "yes" : "no", message: q }), { signal: ctl.signal });
    const action = r && r.action;
    if (action === "layout") {
      const L = r.layout || {};
      if (L.pages) reply = await fitCvToPages(j, Math.max(1, Math.min(5, L.pages | 0)), { shorten: true, signal: ctl.signal });
      else {
        const nl = Object.assign({}, l); if (typeof L.flow === "boolean") nl.flow = L.flow; if (typeof L.compact === "boolean") nl.compact = L.compact;
        if (!("flow" in L) && !("compact" in L)) nl.flow = true; // "fix the gap" with nothing specific: let sections flow
        setCvLayout(j, nl, "Layout (chat)");
        const n = await cvPageCount(j.cv);
        reply = (r.reply ? r.reply + " " : "") + "Done" + describeLayout(cleanLayout(nl)) + ". The CV is now " + n + " page" + (n > 1 ? "s" : "") + "; the words are unchanged.";
      }
      edit = "layout";
    } else if (action === "edit_cv" || action === "edit_letter") {
      const kind = action === "edit_cv" ? "cv" : "letter";
      const before = (scoreOf(j, kind) || {}).score;
      const instruction = String(r.instruction || q);
      if (kind === "cv") {
        const res = await AIService.json("cv.tailor", cvPrompt({ cv: j.cv }, postingWithDocs(j, 30000), instruction), { signal: ctl.signal, modelTier: "default" });
        S.ui.prevDoc = { kind, data: clone(j.cv), score: before };
        const keep = j.cv.layout; j.cv = mergeCV(j.cv, res); if (keep) j.cv.layout = keep;
      } else {
        const nl = await reviseLetter(j, instruction, ctl.signal);
        S.ui.prevDoc = { kind, data: clone(j.letter), score: before }; j.letter = nl;
      }
      logScore(j, kind, before, "Chat: " + q.slice(0, 60)); saveJob(j);
      const after = (scoreOf(j, kind) || {}).score;
      let tail = "";
      if (kind === "cv") { try { const n = await cvPageCount(j.cv); tail = ", " + n + " page" + (n > 1 ? "s" : ""); } catch (e) {} }
      reply = (r.reply || "Done.") + " The " + (kind === "cv" ? "CV" : "cover letter") + " is updated (ATS " + before + " → " + after + tail + "). Read it through; Undo is below and in the " + (kind === "cv" ? "CV" : "Cover letter") + " tab.";
      edit = kind;
    }
  } catch (e) { const m = claudeErr(e); if (m) reply = m; }
  if (reply == null) { C.pop(); S.ui.chatDraft = q; S.ui.busy = null; return normal(); } // it was a question after all
  C.push({ role: "assistant", content: reply, at: Date.now(), edit: edit || undefined });
  saveJob(j); S.ui.busy = null; renderView();
  setTimeout(() => { const i = $("#chat-in"); if (i) i.focus(); }, 0);
}
function jobChatTurns(j, q) {
  const C = j.chat;
  const ctx = withKB(renderPrompt("chat.application", {
    truth: TRUTH, notes: candidateNotes(), role: j.role || "", company: j.company || "", location: j.location || "", status: j.status || "saved",
    posting: postingWithDocs(j, 15000), cv: cvText(j.cv), letter: stripMd((j.letter && j.letter.paragraphs || []).join("\n\n")),
    has_fit: !!j.fit, fit_summary: j.fit ? j.fit.summary : "", fit_gaps: j.fit ? j.fit.gaps.map(g => g.point + (g.answer ? " (my answer: " + g.answer + ")" : "")).join("; ") : "",
    replies: (j.replies || []).length ? j.replies.map(m => (m.from === "me" ? "ME: " : "THEM: ") + m.text).join("\n---\n") : ""
  }), q, 6);
  return chatTurns(ctx, C.filter(m => !m.edit));
}
const chatTurns = (ctx, msgs) => [{ role: "user", content: ctx }, { role: "assistant", content: "Understood. Ask me anything." }].concat(msgs.slice(-24).map(m => ({ role: m.role, content: m.content })));
function jobChatTab(main, j) {
  const C = j.chat || (j.chat = []);
  main.append(h("div", { class: "panel chat-panel" },
    h("div", { class: "chat-head" }, h("span", { class: "muted small", text: "Ask about this job, your fit, interview prep or replies — or tell Claude what to change in the CV, its page layout or the cover letter, and it does it (with Undo)." }),
      C.length ? h("button", { class: "btn small", onclick: () => { if (S.ui.confirm !== "clearchat") { S.ui.confirm = "clearchat"; renderView(); return; } j.chat = []; S.ui.confirm = null; saveJob(j); renderView(); } }, S.ui.confirm === "clearchat" ? "Confirm clear" : "Clear chat") : null),
    chatUI(C, "chat:" + j.id, () => jobChatSend(j), "No messages yet. Ask “What will they ask me in the interview?”, or tell Claude what to change: “page 2 has a big empty gap, fix it”, “fit the CV on 2 pages”, “make the summary shorter”.", "Ask about this application, or tell Claude what to change in the CV or letter…")));
}
function viewHistory(main) {
  const M = S.history.messages;
  main.append(h("div", { class: "page-head" },
    h("div", null, h("h1", { text: "Ask your history" }), h("div", { class: "sub", text: "Ask anything about past applications, replies, chats and your projects. Claude searches all of it before answering." })),
    M.length ? h("div", { class: "actions" }, h("button", { class: "btn", onclick: () => { if (S.ui.confirm !== "clearhist") { S.ui.confirm = "clearhist"; renderView(); return; } S.history.messages = []; S.ui.confirm = null; saveHistory(); renderView(); } }, S.ui.confirm === "clearhist" ? "Confirm clear" : "Clear this chat")) : null));
  main.append(h("div", { class: "panel chat-panel tall" }, chatUI(M, "hist", () => runChat(M, "hist", q => {
    const prevQ = M.slice(-6).map(m => m.content).join(" ");
    const hits = retrieve(q + " " + prevQ.slice(-400), historyChunks(), 14, 16000);
    const index = S.jobs.slice().sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0)).map(j => `- ${new Date(j.createdAt || 0).toISOString().slice(0, 10)}: ${j.role || "?"} at ${j.company || "?"} (${j.location || ""}) — status ${j.status || "saved"}, ${(j.replies || []).length} messages, fit ${j.fit ? j.fit.verdict + " " + j.fit.score : "not checked"}`).join("\n");
    const ctx = renderPrompt("chat.history", { today: todayLong(), index: index || "(none)", records: fmtChunks(hits) || "(nothing matched)" });
    return chatTurns(ctx, M);
  }, saveHistory), "Try: “Which companies replied to me in November?”, “What did I tell Robin about relocation?” or “Which of my projects show Kafka experience?”", "Ask about your applications, replies or projects…")));
}

