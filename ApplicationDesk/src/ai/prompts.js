const TRUTH_BASE = "Hard rules: every statement must be true to the master CV or the candidate’s project knowledge base. Never invent employers, titles, dates, numbers, percentages, tools, certifications, clients or achievements. You may reword, reorder and re-emphasise what is there, and use the posting’s terminology only where the CV already supports it.";
const TRUTH = TRUTH_BASE + " The job posting may be in any language; read it in full, and write in English unless told otherwise.";
function cvPrompt(master, posting, extra) { return withKB(cvPromptBase(master, posting, extra), posting + " " + (extra || ""), 8); }
function cvPromptBase(master, posting, extra) {
  const m = master.cv;
  const compact = {
    title: m.title, summary: m.summary,
    experience: m.experience.map((e, i) => ({ i, role: e.role, company: e.company, bullets: e.bullets })),
    projects: m.projects.map((p, i) => ({ i, name: p.name, bullets: p.bullets })),
    skillCategories: m.skills.map(s => s.category)
  };
  return "You tailor a candidate’s CV to one job posting. " + TRUTH + "\n\n" +
    "Style to keep: CV bullets start with a short bold label and colon, like \"**AI Workflows:** Collaborated ...\" (roles) or plain sentences (projects); mark key technologies and real numbers in **double asterisks** for bold, as the master does. Summary: one paragraph of 110–150 words, no \"I\", with a few **bold** key terms most relevant to the posting. Keep each role’s bullet count the same or one fewer (never fewer than 2) and put the most relevant bullets first. Keep bullets under 50 words.\n\n" +
    (extra ? "Extra instruction from the candidate: " + extra + "\n\n" : "") +
    "Reply with only JSON:\n{\"title\":\"CV headline; keep the master title unless a closer truthful variant fits the posting\",\"summary\":\"...\",\"experience\":[{\"i\":0,\"bullets\":[\"...\"]}],\"projects\":[{\"i\":0,\"bullets\":[\"...\"]}],\"projectOrder\":[0,1,2],\"skillsOrder\":[\"category names, most relevant first\"]}\n\n" +
    "Job posting:\n\"\"\"\n" + posting.slice(0, 30000) + "\n\"\"\"\n\nMaster CV:\n" + JSON.stringify(compact);
}
function letterPrompt(master, posting, extra) { return withKB(letterPromptBase(master, posting, extra), posting + " " + (extra || ""), 7); }
function letterPromptBase(master, posting, extra) {
  return "Write a cover letter for this job, in the same structure and voice as the example letter. " + TRUTH + " Facts not in the CV may come only from the candidate notes.\n\n" +
    "Structure: an opening paragraph without a label that connects the posting’s main need to the candidate’s current role; then two or three paragraphs that each start with a short bold label ending in a full stop, like \"**GenAI in practice.**\", chosen to match what this posting asks for, using concrete facts from the CV with key numbers in **bold**; then a final \"**Next steps.**\" paragraph using the candidate notes. 300–400 words in total. Plain, direct Nordic tone, first person, no clichés, no bracketed placeholders.\n\n" +
    (extra ? "Extra instruction from the candidate: " + extra + "\n\n" : "") +
    "Reply with only JSON:\n{\"company\":\"hiring company\",\"role\":\"job title from the posting\",\"location\":\"job location or empty\",\"hiringManager\":\"named contact person or empty\",\"toLabel\":\"Hiring Team\",\"toLine\":\"<contact name>, <company> — or just <company>\",\"re\":\"Re: Application for <job title>\",\"salutation\":\"Dear <contact name>, — or Dear Hiring Team,\",\"paragraphs\":[\"...\"],\"closing\":\"Sincerely,\"}\n\n" +
    "Candidate notes: " + (master.letterFacts || "(none)") + "\n\nExample letter (style only, do not copy its facts blindly):\n\"\"\"\n" + (master.styleLetter || stripMd(((master.letter || {}).paragraphs || []).join("\n\n")) || "").slice(0, 6000) + "\n\"\"\"\n\nJob posting:\n\"\"\"\n" + posting.slice(0, 30000) + "\n\"\"\"\n\nCandidate CV:\n\"\"\"\n" + DESK.cvToText(master.cv) + "\n\"\"\"";
}
