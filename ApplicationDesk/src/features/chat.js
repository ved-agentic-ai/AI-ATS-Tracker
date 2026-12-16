// =====================================================================
// Chat: per application, and over your whole history
// =====================================================================
function chatUI(msgs, key, send, emptyText, placeholder) {
  const busy = isBusy(key);
  const log = h("div", { class: "chat-log", id: "chat-log" });
  if (!msgs.length) log.append(h("p", { class: "muted small", text: emptyText }));
  msgs.forEach(m => log.append(h("div", { class: "cmsg " + (m.role === "user" ? "me" : "ai") }, h("div", { class: "msg-text", text: m.content }))));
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
    const t = await AI.text(buildTurns(q), { signal: ctl.signal, onText: ({ text }) => { const el = $("#chat-stream"); if (el) { el.textContent = text; const l = $("#chat-log"); if (l) l.scrollTop = l.scrollHeight; } } });
    store.push({ role: "assistant", content: t.trim(), at: Date.now() });
  } catch (e) { if (e && e.text) store.push({ role: "assistant", content: e.text, at: Date.now() }); const m = claudeErr(e); if (m) toast(m); }
  save(); S.ui.busy = null; renderView();
  setTimeout(() => { const i = $("#chat-in"); if (i) i.focus(); }, 0);
}
const chatTurns = (ctx, msgs) => [{ role: "user", content: ctx }, { role: "assistant", content: "Understood. Ask me anything." }].concat(msgs.slice(-24).map(m => ({ role: m.role, content: m.content })));
function jobChatTab(main, j) {
  const C = j.chat || (j.chat = []);
  main.append(h("div", { class: "panel chat-panel" },
    h("div", { class: "chat-head" }, h("span", { class: "muted small", text: "Ask about this job, your fit, the CV, the cover letter, interview prep or replies. Claude uses this application and your project notes." }),
      C.length ? h("button", { class: "btn small", onclick: () => { if (S.ui.confirm !== "clearchat") { S.ui.confirm = "clearchat"; renderView(); return; } j.chat = []; S.ui.confirm = null; saveJob(j); renderView(); } }, S.ui.confirm === "clearchat" ? "Confirm clear" : "Clear chat") : null),
    chatUI(C, "chat:" + j.id, () => runChat(C, "chat:" + j.id, q => {
      const ctx = withKB("You are the candidate’s job-search assistant for one application. Be specific and practical; use the material below; " + TRUTH + " If asked to write CV or letter text, keep it truthful.\n\n" + profileContext() +
        "\n\nApplication: " + (j.role || "") + " at " + (j.company || "") + ", " + (j.location || "") + ". Status: " + (j.status || "saved") + ".\n\nJob posting:\n\"\"\"\n" + (j.description || "").slice(0, 15000) + "\n\"\"\"\n\nTailored CV:\n\"\"\"\n" + cvText(j.cv) + "\n\"\"\"\n\nCover letter:\n\"\"\"\n" + stripMd((j.letter && j.letter.paragraphs || []).join("\n\n")) + "\n\"\"\"" +
        (j.fit ? "\n\nFit check: " + j.fit.summary + " Gaps: " + j.fit.gaps.map(g => g.point + (g.answer ? " (my answer: " + g.answer + ")" : "")).join("; ") : "") +
        ((j.replies || []).length ? "\n\nMessages with the recruiter:\n" + j.replies.map(m => (m.from === "me" ? "ME: " : "THEM: ") + m.text).join("\n---\n") : ""), q, 6);
      return chatTurns(ctx, C);
    }, () => saveJob(j)), "No messages yet. Try: “What will they ask me in the interview?” or “Is the salary likely to fit my level?”", "Ask about this application…")));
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
    const ctx = "You answer the candidate’s questions about their own job-search history. Use only the records below; say plainly when something isn’t in them; cite the application (role and company) and date for facts. Today is " + todayLong() + ".\n\nAll applications:\n" + (index || "(none)") + "\n\nRelevant records found for this question:\n\"\"\"\n" + (fmtChunks(hits) || "(nothing matched)") + "\n\"\"\"";
    return chatTurns(ctx, M);
  }, saveHistory), "Try: “Which companies replied to me in November?”, “What did I tell Robin about relocation?” or “Which of my projects show Kafka experience?”", "Ask about your applications, replies or projects…")));
}

