// ---------- New application ----------
function viewNew(main) {
  main.append(h("div", { class: "page-head" }, h("div", null,
    h("h1", { text: "New application" }),
    h("div", { class: "sub", text: "Paste a job posting from LinkedIn or anywhere else. Claude tailors your master CV to it and writes a matching cover letter." }))));
  if (cvEmpty(S.master.cv)) {
    main.append(h("div", { class: "empty" }, emptyArt("cv"), h("h2", { text: "Add your master CV first" }), h("p", { text: "Every application starts from your master CV. Import your current CV as a PDF or Word file." }), h("a", { class: "btn primary", href: "#master" }, "Set up master CV")));
    return;
  }
  const g = S.ui.gen, busy = g && !g.error;
  main.append(steps(busy ? 1 : 0));
  const ta = h("textarea", { id: "posting", rows: "16", value: S.ui.draft.posting, disabled: busy, placeholder: "Paste the full posting: title, company, about the role, requirements…", oninput: e => { S.ui.draft.posting = e.target.value; } });
  main.append(h("div", { class: "panel new-panel" },
    h("label", { class: "field" }, postingDoc(S.ui.draft) ? h("span", null, "Job posting ", h("span", { class: "store-tag", text: "from " + postingDoc(S.ui.draft).name })) : "Job posting", ta),
    employerDocsPanel(S.ui.draft, () => renderView(), { disabled: busy,
      posting: { get: () => S.ui.draft.posting || "", set: t => { S.ui.draft.posting = t; } } }),
    h("label", { class: "field" }, "Link to the posting (optional)", h("input", { type: "url", value: S.ui.draft.url, disabled: busy, placeholder: "https://www.linkedin.com/jobs/view/…", oninput: e => { S.ui.draft.url = e.target.value; } })),
    g && g.error ? h("div", { class: "notice err", text: g.error }) : null,
    busy ? h("div", { class: "gen" }, h("div", { class: "gen-bar" }, h("span")), h("div", { id: "gen-status", class: "gen-steps" }), h("p", { class: "muted small", text: "This usually takes about a minute." }), h("button", { class: "btn small", onclick: () => g.ctl.abort() }, "Stop"))
      : h("div", { class: "actions" },
        AI.ready() ? h("button", { class: "btn primary big", onclick: generateApplication }, ibtn("sparkle", "Generate CV, cover letter and fit check"))
          : h("p", { class: "muted small", text: "Claude isn’t available in this view, so documents can’t be generated here. Open the page in claude.ai." }))));
  if (busy) renderGenStatus();
  if (!busy && !S.ui.draft.posting) setTimeout(() => { const t = $("#posting"); if (t) t.focus(); }, 0);
}

