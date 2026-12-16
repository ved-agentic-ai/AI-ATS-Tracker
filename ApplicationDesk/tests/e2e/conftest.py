"""Shared fixtures for the Application Desk end-to-end suite.

The app runs from the built index.html (file://) with a fake Claude runtime injected
before any page script (fixtures/mock-claude.js). Third-party libraries (jsPDF, pdf.js,
docx, JSZip) load from the CDN, or from a local node_modules folder when LIB_DIR is set
(offline runs). Every other network request is blocked, so tests never reach a real AI.
"""
import os
import pathlib

import pytest
from playwright.sync_api import sync_playwright

HERE = pathlib.Path(__file__).parent
APP = (HERE / ".." / ".." / "index.html").resolve()
MOCK = (HERE / "fixtures" / "mock-claude.js").read_text(encoding="utf-8")
LIB_DIR = os.environ.get("LIB_DIR")  # e.g. /path/to/node_modules
LOCAL_LIBS = {
    "jspdf.umd.min.js": "jspdf/dist/jspdf.umd.min.js",
    "build/pdf.min.js": "pdfjs-dist/build/pdf.min.js",
    "pdf.worker.min.js": "pdfjs-dist/build/pdf.worker.min.js",
    "docx@9.7.1/dist/index.iife.js": "docx/dist/index.iife.js",
    "jszip.min.js": "jszip/dist/jszip.min.js",
    "mammoth.browser.min.js": "mammoth/mammoth.browser.min.js",
}
CDN = "https://cdn.jsdelivr.net/"


def app_url(view=""):
    return APP.as_uri() + (("#" + view) if view else "")


@pytest.fixture(scope="session")
def browser():
    with sync_playwright() as p:
        exe = os.environ.get("CHROMIUM_PATH")
        b = p.chromium.launch(executable_path=exe) if exe else p.chromium.launch()
        yield b
        b.close()


class AppPage:
    """Small page object: one place for the selectors the tests share."""

    def __init__(self, page, errors):
        self.page, self.errors = page, errors

    def open(self, view=""):
        self.page.goto(app_url(view))
        self.page.wait_for_selector("#main h1, #main h2", timeout=8000)
        return self

    def nav(self, label):
        self.page.click(f"nav >> text={label}")

    def prompts(self):
        return self.page.evaluate("window.__prompts")

    def downloads(self):
        return self.page.evaluate("window.__downloads")

    def store(self):
        return self.page.evaluate("window.__store")

    def generate(self, posting):
        self.open("new")
        self.page.fill("#posting", posting)
        self.page.click("text=Generate CV, cover letter and fit check")
        self.page.wait_for_selector('role=tab[name="Fit check"]', timeout=10000)


def _context(browser, framed=True, route_extra=None, **kw):
    ctx = browser.new_context(viewport={"width": 1400, "height": 900}, **kw)

    def handle(route):
        url = route.request.url
        if route_extra and route_extra(route):
            return
        if LIB_DIR:
            for suffix, rel in LOCAL_LIBS.items():
                if url.endswith(suffix):
                    return route.fulfill(path=os.path.join(LIB_DIR, rel), content_type="application/javascript")
        if url.startswith(CDN) and not LIB_DIR:
            return route.continue_()
        if url.startswith("http"):
            return route.abort()
        return route.continue_()

    ctx.route("**/*", handle)
    if framed:
        ctx.add_init_script(MOCK)
    return ctx


def _page(ctx):
    page = ctx.new_page()
    errors = []
    page.on("pageerror", lambda e: errors.append(str(e)))
    return AppPage(page, errors)


@pytest.fixture
def app(browser):
    """The app inside a (fake) Claude artifact: db, user, sample and downloads available."""
    ctx = _context(browser)
    yield _page(ctx)
    ctx.close()


@pytest.fixture
def make_app(browser):
    """Factory for custom contexts: make_app(framed=False, route_extra=fn, color_scheme='dark')."""
    made = []

    def factory(**kw):
        ctx = _context(browser, **kw)
        made.append(ctx)
        return _page(ctx)

    yield factory
    for c in made:
        c.close()
