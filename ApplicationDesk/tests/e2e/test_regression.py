"""End-to-end regression suite. Each test names the spec requirement it covers
(specs/SPEC.md); specs/TRACEABILITY.md maps every requirement to its tests."""
import json
import pathlib

import pytest

FIX = pathlib.Path(__file__).parent / "fixtures"
JD = ("Panorama Solution is hiring a Lead Java Developer in Trondheim, Norway. Java, Spring Boot, AWS, SQL, "
      "big data, Kafka. Lead a small team (20%). Use AI in development.")
JD_SV = """Vi söker en Senior Javautvecklare till vårt team i Stockholm. Du kommer att arbeta med Java och Spring Boot i en molnbaserad miljö.

Krav:
- Minst 5 års erfarenhet av Java och Spring Boot
- Erfarenhet av Kafka och AWS
- SQL
- Flytande svenska och engelska

Meriterande: Kubernetes. Vi erbjuder en flexibel arbetsplats och goda utvecklingsmöjligheter för dig som vill växa med oss."""


def text(app, sel):
    return app.page.evaluate(f"(document.querySelector({json.dumps(sel)})||{{}}).innerText || ''")


def test_boot_all_views_without_errors(app):
    """NFR-REL-01: every view renders with no script errors."""
    app.open()
    for label in ["New application", "Applications", "Replies", "Ask your history", "My work and projects",
                  "Master CV and letter", "Settings"]:
        app.nav(label)
        app.page.wait_for_timeout(150)
    assert app.errors == []


def test_generate_application_with_knowledge_base(app):
    """F-WORK-01 import projects, F-GEN-01 CV + letter + fit in one go, F-GEN-02 RAG evidence in prompts,
    F-ORG-01 company folder in the rail."""
    app.open("work")
    app.page.set_input_files("#work-file", str(FIX / "portfolio.json"))
    app.page.wait_for_timeout(400)
    assert "Screening Gateway" in text(app, "#main")
    app.generate(JD)
    prompts = app.prompts()
    cv_prompt = next(p for p in prompts if "tailor a candidate" in p)
    assert "project knowledge base" in cv_prompt and "Screening Gateway" in cv_prompt
    assert any("Write a cover letter" in p for p in prompts)
    assert any("Assess honestly" in p for p in prompts)
    assert "Panorama Solution" in text(app, "#rail")
    assert app.errors == []


def test_improve_shows_before_and_after(app):
    """F-ATS-01 CV score, F-ATS-02 cover-letter score, F-ATS-03 improve with before → after."""
    app.generate(JD)
    app.page.click("text=Improve score")
    app.page.click("text=Get suggestions")
    app.page.wait_for_timeout(400)
    assert "Add SQL to summary" in text(app, "#main")
    app.page.click("text=Improve score automatically")
    app.page.wait_for_function("Object.entries(window.__store).some(([k, v]) => k.includes('/job-') && (v.scoreLog || []).length)", timeout=10000)
    j = next(v for k, v in app.store().items() if "/job-" in k)
    assert j.get("scoreLog"), "score history must be recorded"
    entry = j["scoreLog"][-1]
    assert {"kind", "before", "after"} <= set(entry)
    app.page.click('role=tab[name="Cover letter"]')
    app.page.wait_for_timeout(300)
    assert "ATS" in text(app, "#main")
    assert app.errors == []


def test_fit_check_and_gap_answer(app):
    """F-FIT-01 requirement-by-requirement fit, F-FIT-02 suggested answers for gaps."""
    app.generate(JD)
    app.page.click('role=tab[name="Fit check"]')
    app.page.wait_for_timeout(200)
    body = text(app, "#main")
    assert "Fluent Swedish" in body and "People management" in body
    app.page.click("text=Suggest an answer >> nth=0")
    app.page.wait_for_timeout(600)
    assert app.errors == []


def test_replies_chat_and_history_rag(app):
    """F-REP-01 recruiter thread + suggested reply, F-CHAT-01 per-application chat,
    F-CHAT-02 history chat retrieves past replies and projects."""
    app.open("work")
    app.page.set_input_files("#work-file", str(FIX / "portfolio.json"))
    app.page.wait_for_timeout(300)
    app.generate(JD)
    app.page.click("role=tab[name=/Replies/]")
    app.page.fill("#reply-in", "Hi, Lead SW Engineer position in Norway. Could this be of interest?")
    app.page.click("text=Add to conversation")
    app.page.click("text=Suggest a reply")
    app.page.wait_for_timeout(600)
    app.page.click("text=Mark as sent")
    app.page.wait_for_function("Object.entries(window.__store).some(([k, v]) => k.includes('/job-') && (v.replies || []).length >= 2)")
    app.page.click('role=tab[name="Chat"]')
    app.page.fill("#chat-in", "Which project shows Kafka?")
    app.page.press("#chat-in", "Enter")
    app.page.wait_for_timeout(700)
    app.nav("Ask your history")
    app.page.fill("#chat-in", "What did the recruiter say about the Lead SW Engineer position in Norway?")
    app.page.press("#chat-in", "Enter")
    app.page.wait_for_timeout(700)
    last = app.prompts()[-1]
    assert "Could this be of interest" in last and "Screening" in last
    assert app.errors == []


@pytest.mark.parametrize("fmt,ext", [("PDF (as shown)", ".pdf"), ("Word (.docx)", ".docx"), ("Plain text (.txt)", ".txt")])
def test_downloads(app, fmt, ext):
    """F-EXP-01..03 preview then download PDF, Word and plain text."""
    app.generate(JD)
    app.page.click("text=Preview and download CV")
    app.page.wait_for_timeout(1200)
    app.page.click(".dl-side >> text=" + fmt)
    app.page.wait_for_timeout(800)
    names = [d[0] for d in app.downloads()]
    assert any(n.endswith(ext) for n in names), names
    assert all(d[1] > 100 for d in app.downloads())
    assert app.errors == []


def test_master_cover_letter_and_pdf(app):
    """F-MASTER-01 master CV and master cover letter, with PDF download."""
    app.open("master")
    app.page.click('role=tab[name="Cover letter"]')
    app.page.wait_for_timeout(1000)
    app.page.click("text=Preview and download")
    app.page.wait_for_timeout(1000)
    app.page.click(".dl-side >> text=PDF (as shown)")
    app.page.wait_for_timeout(600)
    assert any(d[0].endswith(".pdf") for d in app.downloads())


def test_backup_and_reload_persistence(app):
    """F-DATA-01 saved to the account and restored after reload, F-DATA-02 full JSON backup."""
    app.generate(JD)
    app.nav("Settings")
    app.page.click('button:has-text("Download full backup")')
    app.page.wait_for_function("window.__downloads.some(d => d[0].endsWith('.json'))", timeout=10000)
    assert any(d[0].endswith(".json") for d in app.downloads())
    # hand the fake runtime's database to the reloaded page (the real one is server-side)
    app.page.wait_for_function("Object.keys(window.__store).some(k => k.includes('/job-'))", timeout=10000)
    app.page.wait_for_timeout(900)  # let debounced writes (700 ms) reach the fake database
    app.page.context.add_init_script("window.__persistedStore = " + json.dumps(app.store()) + ";")
    app.page.reload()
    try:
        app.page.wait_for_function("(document.querySelector('#rail') || {}).innerText?.includes('Panorama Solution')", timeout=15000)
    except Exception:
        print("\nDIAG rail:", text(app, "#rail")[:200].replace("\n", " | "))
        print("DIAG main:", text(app, "#main")[:200].replace("\n", " | "))
        print("DIAG store keys:", list(app.store().keys()), "errors:", app.errors, "url:", app.page.url)
        raise


def test_foreign_posting_is_translated(app):
    """F-LANG-01 detect a non-English posting, show an English translation, score ATS on it."""
    app.generate(JD_SV)
    app.page.click('role=tab[name="Posting and match"]')
    app.page.wait_for_timeout(300)
    assert "Senior Java Developer" in text(app, "#main")
    app.page.click(".post-head >> text=Side by side")
    assert any("Identify the language" in p for p in app.prompts())
    assert app.errors == []


def test_themes_switch_and_persist(app):
    """F-THEME-01 seven themes, quick switch in the top bar, saved to preferences."""
    app.open("apps")
    for name in ["Ocean", "Sakura", "Sunset", "Aurora", "Midnight", "Graphite", "Nordic"]:
        app.page.click(f'.tb-tile[data-name="{name}"]')
        assert (app.page.evaluate("document.documentElement.dataset.skin") or "nordic") == name.lower()
    app.page.click('.tb-tile[data-name="Graphite"]')
    app.page.wait_for_timeout(600)
    app.page.reload()
    app.page.wait_for_timeout(800)
    assert app.page.evaluate("document.documentElement.dataset.skin") == "graphite"
    assert app.errors == []


def test_self_hosted_openai_key_mode(make_app):
    """F-AI-01 outside Claude, a user-supplied key drives an OpenAI-compatible provider."""
    seen = []

    def fake_openai(route):
        if "api.openai.com" not in route.request.url:
            return False
        body = json.loads(route.request.post_data)
        seen.append((route.request.headers.get("authorization"), body["model"]))
        prompt = body["messages"][-1]["content"]
        if "Write a cover letter" in prompt:
            out = json.dumps({"company": "Acme", "role": "Engineer", "paragraphs": ["Hi **there**."]})
        elif "Assess honestly" in prompt:
            out = json.dumps({"verdict": "good", "score": 70, "summary": "ok", "fits": [], "gaps": []})
        elif "tailor a candidate" in prompt:
            out = json.dumps({"summary": "S", "experience": []})
        else:
            out = "OK"
        if body.get("stream"):
            ev = "".join("data: " + json.dumps({"choices": [{"delta": {"content": w + " "}}]}) + "\n\n" for w in out.split(" "))
            route.fulfill(status=200, body=ev + "data: [DONE]\n\n", headers={"content-type": "text/event-stream"})
        else:
            route.fulfill(status=200, body=json.dumps({"choices": [{"message": {"content": out}}]}),
                          headers={"content-type": "application/json"})
        return True

    app = make_app(framed=False, route_extra=fake_openai)
    app.open()
    app.page.select_option("#connect select", "openai")
    app.page.fill("#connect input[type=password]", "sk-test")
    app.page.fill("#connect input[list=model-list]", "gpt-test-model")
    app.page.click('#connect button:text-is("Save")')
    app.page.goto(app.page.url.split("#")[0] + "#master")
    app.page.wait_for_timeout(400)
    app.page.fill('[data-path="name"]', "A Person")
    app.page.click('role=tab[name="Summary"]')
    app.page.fill('[data-path="summary"]', "Backend engineer with Java and AWS experience in banking and payments.")
    app.page.wait_for_timeout(200)
    app.nav("New application")
    app.page.fill("#posting", "Acme Engineer Java")
    app.page.click("text=Generate CV, cover letter and fit check")
    app.page.wait_for_timeout(1500)
    assert seen and seen[0] == ("Bearer sk-test", "gpt-test-model")
    assert app.errors == []


def test_employer_documents_feed_every_step(app, tmp_path):
    """F-JOB-DOCS: documents the employer shared are attached before generating, used by CV, letter and fit
    prompts, kept on the application, and can be marked to count in the ATS score."""
    doc = tmp_path / "Role profile.txt"
    doc.write_text("Role profile from the employer. The team uses Kubernetes and Terraform every day.", encoding="utf-8")
    app.open("new")
    app.page.set_input_files("#edocs-draft", str(doc))
    app.page.wait_for_selector(".edoc >> text=Role profile.txt", timeout=5000)
    app.page.fill("#posting", JD)
    app.page.click("text=Generate CV, cover letter and fit check")
    app.page.wait_for_selector('role=tab[name="Fit check"]', timeout=10000)
    prompts = app.prompts()
    for marker in ["tailor a candidate", "cover letter"]:
        p = next(x for x in prompts if marker in x)
        assert "EMPLOYER DOCUMENTS" in p and "Kubernetes and Terraform" in p, marker
    assert any("EMPLOYER DOCUMENTS" in x and "requirement" in x.lower() for x in prompts)   # fit check

    app.page.click('role=tab[name^="Posting"]')
    item = app.page.locator(".edoc", has_text="Role profile.txt")
    item.wait_for(timeout=5000)
    item.get_by_label("Count in ATS score").check()
    app.page.wait_for_function("Object.values(window.__store||{}).some(v => v && v.kind === 'job' && v.docs && v.docs[0] && v.docs[0].ats)", timeout=5000)
    stored = [v for v in app.store().values() if isinstance(v, dict) and v.get("kind") == "job"]
    assert stored and stored[0]["docs"][0]["name"] == "Role profile.txt" and stored[0]["docs"][0]["ats"] is True
    assert "Kubernetes" in text(app, "#main")      # now part of the ATS keyword source shown on the page

    # Later steps read the documents too (chat).
    app.page.click('role=tab[name="Chat"]')
    app.page.fill("#main textarea", "What does the employer's role profile emphasise?")
    app.page.keyboard.press("Enter")
    app.page.wait_for_timeout(800)
    assert "Kubernetes and Terraform" in app.prompts()[-1] or any("Kubernetes and Terraform" in p for p in app.prompts()[-2:])
    assert app.errors == []


def test_document_can_be_marked_as_the_posting(app, tmp_path):
    """F-JOB-DOCS: "This is the job posting" fills the posting from the document, shows where it came from, and
    unchecking puts back what was pasted before."""
    doc = tmp_path / "Job description.txt"
    doc.write_text("Lead Java Developer. Java, Spring Boot, Kafka, AWS.", encoding="utf-8")
    app.open("new")
    app.page.fill("#posting", "Short note I pasted")
    app.page.set_input_files("#edocs-draft", str(doc))
    item = app.page.locator(".edoc", has_text="Job description.txt")
    item.wait_for(timeout=5000)
    assert "Reference" in item.inner_text()
    item.get_by_label("This is the job posting").check()
    app.page.wait_for_timeout(200)
    assert app.page.input_value("#posting").startswith("Lead Java Developer")
    assert "from Job description.txt" in text(app, ".new-panel")
    item = app.page.locator(".edoc", has_text="Job description.txt")
    assert "Job posting" in item.inner_text()
    assert item.get_by_label("Count in ATS score").is_checked() and item.get_by_label("Count in ATS score").is_disabled()
    item.get_by_label("This is the job posting").uncheck()
    app.page.wait_for_timeout(200)
    assert app.page.input_value("#posting") == "Short note I pasted"
    assert app.errors == []


def _job(app):
    return next(v for k, v in app.store().items() if "/job-" in k)


def test_apply_several_suggestions_at_once(app):
    """F-ATS-MULTI: pick suggestions with checkboxes, apply them in one revision, see them marked; Undo un-marks."""
    app.generate(JD)
    app.page.click("text=Improve score")
    app.page.click("text=Get suggestions")
    app.page.wait_for_selector(".sugg-check", timeout=5000)
    assert app.page.locator(".sugg-box[open]").count() == 1
    app.page.get_by_label("Select suggestion 1: Add SQL to summary").check()
    app.page.get_by_label("Select suggestion 3: Name AWS services").check()
    app.page.click("text=Apply selected (2)")
    app.page.wait_for_selector(".sugg.applied", timeout=10000)
    last = [p for p in app.prompts() if "tailor a candidate" in p][-1]
    assert "Make all of these changes together" in last and "Add SQL to summary" in last and "Name AWS services" in last
    assert "Lead with Kafka" not in last
    assert app.page.locator(".sugg.applied").count() == 2
    assert "2 applied" in text(app, ".sugg-box > summary")
    app.page.wait_for_function("Object.values(window.__store).some(v => v && v.kind === 'job' && v.improve && v.improve.suggestions.filter(s => s.applied).length === 2)", timeout=5000)
    applied = [s for s in _job(app)["improve"]["suggestions"] if s.get("applied")]
    assert [s["title"] for s in applied] == ["Add SQL to summary", "Name AWS services"]
    app.page.click(".sugg-box > summary")                      # collapsible
    assert app.page.locator(".sugg-box[open]").count() == 0
    app.page.click("text=Undo last change")
    app.page.wait_for_timeout(300)
    assert app.page.locator(".sugg.applied").count() == 0
    assert app.errors == []


def test_status_change_offers_an_optional_note(app):
    """F-STATUS-NOTE: changing the status asks for an optional note, keeps a history, and Skip changes nothing else."""
    app.generate(JD)
    app.page.select_option("#main .page-head select.status", "applied")
    app.page.wait_for_selector("#status-note", timeout=3000)
    app.page.click("role=dialog >> text=Skip")
    app.page.select_option("#main .page-head select.status", "rejected")
    app.page.fill("#status-note", "Position filled internally.")
    app.page.click("text=Save note")
    app.page.wait_for_function("Object.values(window.__store).some(v => v && (v.statusLog||[]).some(e => e.note === 'Position filled internally.'))", timeout=5000)
    log = _job(app)["statusLog"]
    assert [(e["from"], e["to"]) for e in log] == [("saved", "applied"), ("applied", "rejected")]
    assert log[0]["note"] == ""
    assert "Position filled internally." in text(app, ".status-hist")
    app.nav("Applications")
    app.page.wait_for_timeout(200)
    assert "Closed: Position filled internally." in text(app, "#main")
    assert app.errors == []


def test_chat_changes_the_cv_and_its_layout(app):
    """F-CHAT-EDIT + F-CV-LAYOUT: chat messages that ask for changes are carried out (layout or content), questions
    are only answered."""
    app.generate(JD)
    app.page.click('role=tab[name="Chat"]')
    app.page.fill("#chat-in", "Page 2 has a big empty gap at the bottom, fix it")
    app.page.keyboard.press("Enter")
    app.page.wait_for_selector("text=Changed the CV layout", timeout=10000)
    app.page.wait_for_function("Object.values(window.__store).some(v => v && v.kind === 'job' && v.cv.layout && v.cv.layout.flow)", timeout=5000)
    assert _job(app)["cv"].get("layout") == {"flow": True}
    assert "sections now continue on the next page" in text(app, "#chat-log")

    app.page.fill("#chat-in", "Make the summary shorter")
    app.page.keyboard.press("Enter")
    app.page.wait_for_selector("text=Changed the CV >> nth=1", timeout=10000)
    assert "Make the summary shorter." in [p for p in app.prompts() if "tailor a candidate" in p][-1]
    app.page.wait_for_timeout(600)
    assert _job(app)["cv"].get("layout") == {"flow": True}           # content edits keep the layout
    app.page.locator("#chat-log").get_by_role("button", name="Undo").click()
    app.page.wait_for_selector("text=Undone.", timeout=3000)

    n = len(app.prompts())
    app.page.fill("#chat-in", "What will they ask me in the interview?")
    app.page.keyboard.press("Enter")
    app.page.wait_for_timeout(800)
    assert not any("You route one chat message" in p for p in app.prompts()[n:])
    assert app.errors == []


def test_layout_panel_fits_pages(app):
    """F-CV-LAYOUT: the layout options change page breaks without changing words; Fit to N pages picks the smallest
    change that fits."""
    app.generate(JD)
    app.page.click("text=Page layout")
    app.page.get_by_label("Let sections continue on the next page (removes big empty gaps at the bottom of a page)").check()
    app.page.wait_for_function("Object.values(window.__store).some(v => v && v.kind === 'job' && v.cv.layout && v.cv.layout.flow)", timeout=5000)
    assert "no gaps" in text(app, ".layout-panel > summary")
    app.page.wait_for_selector("#cv-pages:has-text('page')", timeout=10000)
    app.page.click(".layout-panel >> text=Undo")
    app.page.wait_for_function("Object.values(window.__store).some(v => v && v.kind === 'job' && !v.cv.layout)", timeout=5000)
    app.page.click(".layout-panel >> text=Fit")
    app.page.wait_for_timeout(1500)
    assert app.errors == []


def test_reply_tone_and_refine_my_own_draft(app):
    """F-REPLY-TONE: a tone dropdown shapes the reply and is remembered; Refine my draft is enabled as soon as the
    user types a draft (no suggestion needed first)."""
    app.generate(JD)
    app.page.click("role=tab[name=/Replies/]")
    refine = app.page.get_by_role("button", name="Refine my draft")
    assert refine.is_disabled()
    app.page.fill("#reply-draft", "Hi, thanks for reaching out, I am interested. Is the role permanent?")
    assert refine.is_enabled()                       # enabled while typing, before any suggestion
    app.page.select_option("#reply-tone", "humble")
    refine.click()
    app.page.wait_for_timeout(600)
    p = [x for x in app.prompts() if "reply to a recruiter" in x][-1]
    assert "Refine this draft" in p and "Is the role permanent?" in p
    assert "Tone: write it humble and modest" in p
    app.page.wait_for_function("Object.values(window.__store).some(v => v && v.kind === 'job' && v.replyTone === 'humble')", timeout=5000)
    app.page.select_option("#reply-tone", "")
    app.page.click("text=Suggest a reply")
    app.page.wait_for_timeout(600)
    assert "Tone:" not in [x for x in app.prompts() if "reply to a recruiter" in x][-1]   # default prompt unchanged
    assert app.errors == []


def _served(route):
    """Serve the built app and its fonts over http, as the Claude artifact and Vercel do (fonts load by relative URL)."""
    url = route.request.url
    if not url.startswith("http://appdesk.test/"):
        return False
    rel = url[len("http://appdesk.test/"):].split("#")[0].split("?")[0] or "index.html"
    path = (pathlib.Path(__file__).parent / ".." / ".." / rel).resolve()
    if not path.is_file():
        route.fulfill(status=404, body="")
        return True
    ctype = "text/html" if rel.endswith(".html") else "font/ttf" if rel.endswith(".ttf") else "application/octet-stream"
    route.fulfill(path=str(path), content_type=ctype)
    return True


def _pdf_text(app, tmp_path):
    import base64
    import subprocess
    app.page.wait_for_function("window.__pdf", timeout=10000)
    pdf = tmp_path / "out.pdf"
    pdf.write_bytes(base64.b64decode(app.page.evaluate("window.__pdf")))
    return subprocess.run(["pdftotext", "-layout", str(pdf), "-"], capture_output=True, text=True).stdout, pdf.read_bytes()


def test_pdf_prints_every_character(make_app, tmp_path):
    """F-EXP-UNICODE: a CV or letter with letters outside Western European (Polish, Czech, Greek, Cyrillic) embeds a
    Unicode font and prints them exactly; a CV without them keeps the standard font (nothing embedded)."""
    app = make_app(framed=True, route_extra=_served)
    app.page.goto("http://appdesk.test/index.html#new")
    app.page.wait_for_selector("#posting", timeout=8000)
    app.page.fill("#posting", JD)
    app.page.click("text=Generate CV, cover letter and fit check")
    app.page.wait_for_selector('role=tab[name="Fit check"]', timeout=10000)

    # Plain CV first: standard font, no embedded font file.
    app.page.click("text=Preview and download CV")
    app.page.click("text=PDF (as shown)")
    text, raw = _pdf_text(app, tmp_path)
    assert b"FontFile2" not in raw and b"/Helvetica" in raw

    # Now a hiring manager and contact with special characters, in the letter.
    app.page.evaluate("window.__pdf = null")
    app.page.click("role=dialog >> [aria-label=Close]")
    app.page.click('role=tab[name="Cover letter"]')
    app.page.wait_for_timeout(300)
    app.page.fill('input[data-path="toLine"]', "Anna Sławińska, Łódź · Ελένη · Иван Петров · Dvořák")
    app.page.wait_for_timeout(500)
    app.page.click("text=Preview and download letter")
    app.page.click("text=PDF (as shown)")
    text, raw = _pdf_text(app, tmp_path)
    assert b"FontFile2" in raw and b"LiberationSans" in raw
    for word in ["Sławińska", "Łódź", "Ελένη", "Иван", "Dvořák"]:
        assert word in text, (word, text[:400])
    assert "S?aw" not in text
    assert app.errors == []
