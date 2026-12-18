// =====================================================================
// Replies: recruiter messages and your answers
// =====================================================================
// F-REPLY-TONE: the tone of the reply, chosen per application and remembered. "" keeps the prompt's default
// (polite, professional, warm and direct), so the default prompt is unchanged.
const REPLY_TONES = [
  ["", "Default (polite and professional)"],
  ["humble", "Humble", "humble and modest: appreciative, never boastful, happy to learn"],
  ["polite", "Polite", "especially polite and courteous"],
  ["professional", "Professional", "professional and to the point, neutral and businesslike"],
  ["warm", "Warm and friendly", "warm and friendly, personable but still professional"],
  ["confident", "Confident", "confident and assertive about my fit, without arrogance"],
  ["enthusiastic", "Enthusiastic", "enthusiastic and genuinely excited about the role"],
  ["formal", "Formal", "formal, as in a traditional business letter"],
  ["concise", "Short and direct", "short and direct: as few sentences as possible"],
  ["grateful", "Grateful", "grateful and appreciative of their time and the opportunity"]
];
const toneText = id => ((REPLY_TONES.find(t => t[0] === id) || [])[2]) || "";
function replyPrompt(j, extra, draft) {
  const thread = (j.replies || []).map(m => (m.from === "me" ? "ME" : "THEM") + " (" + new Date(m.at).toDateString() + "):\n" + m.text).join("\n\n---\n\n");
  const last = (j.replies || []).filter(m => m.from !== "me").slice(-1)[0];
  const prompt = renderPrompt("reply.draft", {
    truth: TRUTH, draft: draft || "", instruction: extra || "", tone: toneText(j.replyTone), notes: candidateNotes(),
    gap_answers: (j.fit && j.fit.gaps || []).filter(g => g.answer).map(g => g.point + " → " + g.answer).join(" | ") || "(none)",
    role: j.role || "", company: j.company || "", status: j.status || "saved",
    thread: thread || "(no messages yet; write a first message)", posting: postingWithDocs(j, 12000), cv: cvText(j.cv)
  });
  return withKB(prompt, (last ? last.text : "") + " " + (extra || "") + " " + (j.description || "").slice(0, 300), 6);
}
async function draftReply(j, mode) {
  if (!AI.ready()) { toast(claudeErr({ code: "no_ai" })); return; }
  const ctl = new AbortController(); S.ui.busy = { key: "reply:" + j.id, ctl };
  const prev = j.replyDraft || ""; S.ui.replyUndo = { id: j.id, text: prev }; renderView();
  try {
    const t = await AIService.text("reply.draft", replyPrompt(j, S.ui.replyInstr || "", mode === "refine" ? prev : ""), { signal: ctl.signal, onText: ({ text }) => { const ta = $("#reply-draft"); if (ta) ta.value = text; } });
    j.replyDraft = t.trim(); saveJob(j);
  } catch (e) { if (e && e.text) { j.replyDraft = e.text; saveJob(j); } const m = claudeErr(e); if (m) toast(m); }
  S.ui.busy = null; renderView();
}
function replyThread(j) {
  const R = j.replies || (j.replies = []);
  const busy = isBusy("reply:" + j.id);
  const box = h("div", { class: "thread" });
  if (!R.length) box.append(h("p", { class: "muted small", text: "No messages yet. Paste the recruiter’s message below, or write your first message." }));
  R.forEach((m, i) => box.append(h("div", { class: "msg " + (m.from === "me" ? "me" : "them") },
    h("div", { class: "msg-meta" }, h("span", { text: m.from === "me" ? "You" : (m.name || "Them") }), h("span", { text: new Date(m.at).toLocaleString("en-GB", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" }) }),
      h("button", { class: "linkbtn", onclick: async () => { try { await navigator.clipboard.writeText(m.text); toast("Copied."); } catch (e) {} } }, "Copy"),
      h("button", { class: "linkbtn danger", onclick: () => { if (S.ui.confirm !== "msg" + i) { S.ui.confirm = "msg" + i; renderView(); return; } R.splice(i, 1); S.ui.confirm = null; saveJob(j); renderView(); } }, S.ui.confirm === "msg" + i ? "Confirm delete" : "Delete")),
    h("div", { class: "msg-text", text: m.text }))));
  const incoming = h("textarea", { rows: "4", id: "reply-in", placeholder: "Paste their reply here (LinkedIn message, email…)" });
  const nameIn = h("input", { type: "text", placeholder: "Their name (optional)", value: (R.filter(m => m.from !== "me").slice(-1)[0] || {}).name || j.hiringManager || "" });
  return h("div", { class: "replies-wrap" },
    box,
    h("div", { class: "panel stack" },
      h("h2", { text: "Add their message", style: "margin:0" }), incoming, nameIn,
      h("div", { class: "actions" }, h("button", { class: "btn", onclick: () => { const t = incoming.value.trim(); if (!t) { toast("Paste their message first."); return; } R.push({ id: uid(), from: "them", name: nameIn.value.trim(), text: t, at: Date.now() }); if (j.status === "saved") j.status = "applied"; saveJob(j); render(); } }, "Add to conversation"))),
    h("div", { class: "panel stack" },
      h("h2", { text: "Your reply", style: "margin:0" }),
      h("textarea", { id: "reply-draft", rows: "9", value: j.replyDraft || "", readonly: busy, placeholder: "Write your reply here, or let Claude suggest one.",
        oninput: e => { j.replyDraft = e.target.value; saveJob(j);
          // Buttons that need a draft follow the text as it is typed (no redraw, so the cursor stays put).
          const has = !!j.replyDraft.trim();
          document.querySelectorAll("[data-needs-draft]").forEach(b => { b.disabled = !has || (b.dataset.needsAi === "1" && (!AI.ready() || !!S.ui.busy)); }); } }),
      h("div", { class: "reply-opts" },
        h("label", { class: "field tone-field" }, "Tone",
          h("select", { id: "reply-tone", disabled: busy, onchange: e => { j.replyTone = e.target.value; saveJob(j); } },
            REPLY_TONES.map(([v, l]) => { const o = h("option", { value: v, text: l }); if ((j.replyTone || "") === v) o.selected = true; return o; }))),
        h("label", { class: "field", style: "flex:1;min-width:220px" }, "Instruction (optional)",
          h("input", { type: "text", value: S.ui.replyInstr || "", placeholder: "e.g. say I’m interested and ask if it’s permanent", oninput: e => { S.ui.replyInstr = e.target.value; } }))),
      h("div", { class: "actions" },
        busy ? [h("span", { class: "thinking", text: "Claude is writing…" }), stopBtn()] : [
          h("button", { class: "btn primary", disabled: !AI.ready() || !!S.ui.busy, onclick: () => draftReply(j, "suggest") }, ibtn("sparkle", "Suggest a reply")),
          h("button", { class: "btn", "data-needs-draft": "1", "data-needs-ai": "1", title: "Write or paste your own draft above; Claude polishes it in the chosen tone", disabled: !AI.ready() || !!S.ui.busy || !(j.replyDraft || "").trim(), onclick: () => draftReply(j, "refine") }, ibtn("wand", "Refine my draft")),
          S.ui.replyUndo && S.ui.replyUndo.id === j.id ? h("button", { class: "btn", onclick: () => { const cur = j.replyDraft; j.replyDraft = S.ui.replyUndo.text; S.ui.replyUndo.text = cur; saveJob(j); renderView(); } }, "Undo") : null,
          copyBtn(() => j.replyDraft || ""),
          h("button", { class: "btn", "data-needs-draft": "1", disabled: !(j.replyDraft || "").trim(), onclick: () => { R.push({ id: uid(), from: "me", text: j.replyDraft.trim(), at: Date.now() }); j.replyDraft = ""; S.ui.replyUndo = null; saveJob(j); render(); toast("Saved to the conversation."); } }, "Mark as sent")]),
      h("p", { class: "muted small", style: "margin:0", text: "Claude uses the posting, your CV, your project notes and the whole conversation. Copy the text and send it yourself, then mark it as sent." })));
}
function viewReplies(main) {
  main.append(h("div", { class: "page-head" }, h("div", null, h("h1", { text: "Replies" }), h("div", { class: "sub", text: "Messages from recruiters and companies, and your answers, per application." }))));
  if (!S.jobs.length) { main.append(h("div", { class: "empty" }, h("h2", { text: "No applications yet" }), h("p", { text: "Replies are kept with an application. If a recruiter contacted you first, create the application from their message." }), h("a", { class: "btn primary", href: "#new" }, "New application"))); return; }
  const sorted = S.jobs.slice().sort((a, b) => lastMsgAt(b) - lastMsgAt(a));
  const sel = activeJob() || sorted[0];
  main.append(h("div", { class: "replies-grid" },
    h("div", { class: "panel inbox" }, sorted.map(j => {
      const last = (j.replies || []).slice(-1)[0];
      return h("button", { class: "inbox-item" + (sel && sel.id === j.id ? " active" : ""), onclick: () => { S.prefs.activeJobId = j.id; savePrefs(); render(); } },
        h("div", { class: "ib-top" }, h("strong", { text: j.company || "No company" }), last && last.from !== "me" ? h("span", { class: "needs", text: "Reply needed" }) : null),
        h("div", { class: "small", text: j.role || "Untitled role" }),
        h("div", { class: "muted small ib-snip", text: last ? (last.from === "me" ? "You: " : "") + last.text.slice(0, 80) : "No messages" }));
    })),
    h("div", null, h("h2", { class: "thread-title", text: (sel.role || "Untitled role") + (sel.company ? " — " + sel.company : "") }), replyThread(sel))));
}
const lastMsgAt = j => { const r = j.replies || []; return r.length ? r[r.length - 1].at : (j.createdAt || 0) / 10; };

