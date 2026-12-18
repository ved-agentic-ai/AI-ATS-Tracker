// Drives every AI feature of the app with fixed inputs and a recording fake AI, and
// returns the exact prompt text each feature sends. Used by prompts.test.mjs to prove
// that prompt changes are intentional (golden snapshots in tests/unit/golden/).
import { readFileSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import vm from "node:vm";
import { readSource } from "../../scripts/build.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const manifest = JSON.parse(readFileSync(join(root, "build.manifest.json"), "utf8"));
const appFiles = manifest.bundles.find(b => b.name === "app").files;

// Everything the prompt builders need; UI-only files are left out and stubbed.
const WANTED = [
  "generated:prompts", "generated:schemas", "src/ai/prompt-registry.js", "src/ai/rag.js", "src/export/blocks.js", "src/export/exporters.js", "src/domain/cv-model.js",
  "src/ai/errors.js", "src/ai/prompts.js", "src/domain/merge.js", "src/ai/knowledge-base.js",
  "src/features/fit.js", "src/features/replies.js", "src/features/chat.js", "src/features/scores.js",
  "src/features/improve.js", "src/features/language.js", "src/features/employer-docs.js", "src/ui/views/master.js",
];

export const FIXED_NOW = Date.UTC(2026, 0, 15, 9, 0, 0);
const MASTER = {
  cv: { name: "Alex Example", title: "Senior Java Developer", contacts: [{ label: "Email", value: "alex@example.com" }],
    summary: "Backend engineer with **Java 21**, **Spring Boot**, **Kafka** and **AWS**.",
    experience: [{ role: "Senior Java Developer", company: "Example Consulting AB", dates: "2018 – Present", location: "Stockholm", blurb: "IT services",
      bullets: ["**Data Streaming:** Tuned **Apache Kafka** consumers, **40%** faster.", "**APIs:** Built Spring Boot REST services."] }],
    projects: [{ name: "Payments pipeline", bullets: ["Kafka delta pipeline, **35,000** events a day."] }],
    skills: [{ category: "Programming", items: "Java, SQL" }, { category: "Cloud", items: "AWS" }],
    certifications: [], education: [], languages: [{ name: "English", level: "Fluent" }] },
  letterFacts: "Based in Stockholm. Notice period three months.",
  styleLetter: "**GenAI in practice.** I use AI daily.",
};
const POSTING = "Acme is hiring a Lead Java Developer in Oslo. Java, Spring Boot, Kafka, AWS, SQL. Lead a small team. Mainframe integration is a plus.";
const PROJECT = { id: "pf-gw", title: "Screening Gateway API", use: true,
  data: { title: "Screening Gateway API", oneLiner: "Spring Boot facade with a 3-second mainframe budget.", keywords: ["Java", "Kafka", "mainframe"], toConfirm: ["start month"] } };

function makeJob() {
  return {
    id: "job-1", company: "Acme", role: "Lead Java Developer", location: "Oslo", status: "applied", createdAt: FIXED_NOW,
    description: POSTING, cv: JSON.parse(JSON.stringify(MASTER.cv)),
    letter: { date: "15 January 2026", toLabel: "Hiring Team", toLine: "Acme", re: "Re: Application for Lead Java Developer", salutation: "Dear Hiring Team,",
      paragraphs: ["I build Java services.", "**Streaming.** Kafka at **35,000** events a day."], closing: "Sincerely," },
    fit: { verdict: "good", score: 72, summary: "Good Java match.", fits: [{ point: "Java" }],
      gaps: [{ point: "People management", severity: "medium", suggestion: "Mentoring", answer: "I mentor two juniors." }, { point: "Norwegian", severity: "low", suggestion: "", answer: "" }] },
    replies: [{ from: "them", name: "Robin", at: FIXED_NOW, text: "Is relocation to Oslo possible?" }, { from: "me", at: FIXED_NOW + 1000, text: "Yes, I am open to relocating." }],
    chat: [{ role: "user", content: "What will they ask?", at: FIXED_NOW }, { role: "assistant", content: "Kafka design.", at: FIXED_NOW }],
  };
}

export async function capturePrompts() {
  const sent = [];
  const fakeAI = {
    ready: () => true,
    json: async (p) => { sent.push(p); return { paragraphs: ["x"], english: "x", language: "English", suggestions: [], canAdd: [], cannotAdd: [], verdict: "good", score: 1, fits: [], gaps: [] }; },
    text: async (p) => { sent.push(typeof p === "string" ? p : JSON.stringify(p)); return "ok"; },
  };
  const captured = {};
  const RealDate = Date;
  class FixedDate extends RealDate { constructor(...a) { super(...(a.length ? a : [FIXED_NOW])); } static now() { return FIXED_NOW; } }
  const desk = readFileSync(join(root, "src/export/desk-pdf.js"), "utf8");
  const engine = readFileSync(join(root, "src/domain/ats-engine.js"), "utf8");
  const ctx = vm.createContext({
    console, Date: FixedDate, AbortController, structuredClone,
    AI: fakeAI, toast: () => {}, renderView: () => {}, saveJob: () => {}, saveHistory: () => {},
    h: () => ({ append() {}, addEventListener() {} }), append: () => {}, $: () => null, emptyArt: () => null, ibtn: () => [], icon: () => null,
    clone: o => JSON.parse(JSON.stringify(o == null ? null : o)), uid: () => "u", listJoin: a => a.join(", "),
    loadScript: async () => {}, LIBS: {},
  });
  vm.runInContext(engine + "\n" + desk, ctx);
  const files = appFiles.filter(f => WANTED.includes(f));
  const code = files.map(readSource).join("\n");
  vm.runInContext(code + `
    ;globalThis.__api = { S: typeof S !== "undefined" ? S : undefined, cvPrompt, letterPrompt, fitPrompt, replyPrompt, translatePosting, suggestGapAnswer,
      suggestImprovements, importCV, jobChatTab, viewHistory };`, ctx);
  const api = ctx.__api;
  // S lives in state.js (UI shell); give the builders a state object of their own.
  const S = api.S || {};
  ctx.S = S;
  Object.assign(S, { master: JSON.parse(JSON.stringify(MASTER)), projects: [PROJECT], jobs: [makeJob()], history: { messages: [{ role: "user", content: "Earlier question about Kafka", at: FIXED_NOW }] },
    ui: { chatDraft: "", replyInstr: "" }, prefs: {} });
  vm.runInContext("S = globalThis.S", ctx);
  const job = S.jobs[0];

  const out = {};
  out["cv.tailor"] = api.cvPrompt(S.master, POSTING, "");
  out["cv.tailor+extra"] = api.cvPrompt({ cv: job.cv }, POSTING, "Emphasise Kafka");
  out["letter.write"] = api.letterPrompt(S.master, POSTING, "");
  out["letter.revise"] = api.letterPrompt(Object.assign({}, S.master, { cv: job.cv, styleLetter: job.letter.paragraphs.join("\n\n") }), POSTING, "Revise the current letter (shown as the example) with this change: shorter");
  out["fit.assess"] = api.fitPrompt(job.cv, POSTING);
  out["reply.draft"] = api.replyPrompt(job, "", "");
  out["reply.refine"] = api.replyPrompt(job, "Ask about salary", "Hi Robin, yes.");
  const take = async (fn) => { sent.length = 0; await fn(); return sent[sent.length - 1]; };
  out["posting.translate"] = await take(() => api.translatePosting("Vi söker en utvecklare.", null));
  out["fit.gap-answer"] = await take(() => api.suggestGapAnswer(job, 0));
  out["improve.suggest.cv"] = await take(() => api.suggestImprovements(job, "cv"));
  out["improve.suggest.letter"] = await take(() => api.suggestImprovements(job, "letter"));
  ctx.readFileText = async () => "Alex Example\nSenior Java Developer\nExperience: Example Consulting";
  vm.runInContext("readFileText = globalThis.readFileText", ctx);
  out["cv.import"] = await take(() => api.importCV({ name: "cv.txt" }));
  // Chat builders are closures inside the views: capture them through stubbed chat helpers.
  ctx.chatUI = (msgs, key, send) => { captured.send = send; return null; };
  ctx.runChat = (store, key, build) => { captured.build = build; };
  vm.runInContext("chatUI = globalThis.chatUI; runChat = globalThis.runChat;", ctx);
  api.jobChatTab({ append() {} }, job); captured.send();
  out["chat.application"] = JSON.stringify(captured.build("How should I prepare?"));
  api.viewHistory({ append() {} }); captured.send();
  out["chat.history"] = JSON.stringify(captured.build("Which companies asked about relocation?"));
  return out;
}
