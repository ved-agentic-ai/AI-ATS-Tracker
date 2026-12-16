// Prompt text lives in prompts/*.md (versioned); these builders only gather the values.
const TRUTH_BASE = PROMPTS["rules.truth"].body;
const TRUTH = TRUTH_BASE + PROMPTS["rules.language-short"].body;
function cvPrompt(master, posting, extra) { return withKB(cvPromptBase(master, posting, extra), posting + " " + (extra || ""), 8); }
function cvPromptBase(master, posting, extra) {
  const m = master.cv;
  const compact = {
    title: m.title, summary: m.summary,
    experience: m.experience.map((e, i) => ({ i, role: e.role, company: e.company, bullets: e.bullets })),
    projects: m.projects.map((p, i) => ({ i, name: p.name, bullets: p.bullets })),
    skillCategories: m.skills.map(s => s.category)
  };
  return renderPrompt("cv.tailor", { truth: TRUTH, extra: extra || "", posting: posting.slice(0, 30000), master_cv: JSON.stringify(compact) });
}
function letterPrompt(master, posting, extra) { return withKB(letterPromptBase(master, posting, extra), posting + " " + (extra || ""), 7); }
function letterPromptBase(master, posting, extra) {
  return renderPrompt("letter.write", {
    truth: TRUTH, extra: extra || "", notes: master.letterFacts || "(none)",
    example: (master.styleLetter || stripMd(((master.letter || {}).paragraphs || []).join("\n\n")) || "").slice(0, 6000),
    posting: posting.slice(0, 30000), cv: DESK.cvToText(master.cv)
  });
}
