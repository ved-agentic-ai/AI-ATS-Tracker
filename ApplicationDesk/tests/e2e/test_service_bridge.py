"""The browser app served by the Java service (Phase 3).

A small in-test fake of the service answers /api/* the way the Spring controllers do, and serves index.html with
the <meta name="appdesk-server"> marker the service injects. This checks the JavaScript half of the contract:
- the app asks before connecting the Claude Code login, and calls /api/ai/connect only on "Connect";
- documents are saved through /api/documents (not the browser-only store);
- AI calls go to /api/ai/complete carrying the prompt id, and the label names the service's model.
The Java half (same endpoints over real HTTP, JPA and the demo model) is ApiFlowTest.browserAppBridge.
"""
import json

from conftest import APP

BASE = "http://appdesk.test/"


def service_fake(calls, docs, state):
    page = APP.read_text(encoding="utf-8").replace("<head>", '<head><meta name="appdesk-server" content="1">', 1)

    def reply(route, body, status=200):
        route.fulfill(status=status, content_type="application/json", body=json.dumps(body) if body is not None else "")

    def handle(route):
        req = route.request
        url = req.url
        if not url.startswith(BASE):
            return False
        path = url[len(BASE) - 1:].split("?")[0]
        calls.append((req.method, path, req.post_data))
        if path == "/":
            route.fulfill(status=200, content_type="text/html", body=page)
        elif path == "/api/me":
            reply(route, {"id": "local-user", "authMode": "local"})
        elif path == "/api/ai/status":
            reply(route, {"connected": state["connected"], "provider": None, "model": None,
                          "description": "Claude Code · your login" if state["connected"] else "not connected"})
        elif path == "/api/ai/detect":
            installed = state.get("installed", True)
            reply(route, {"claudeCodeInstalled": installed, "claudeCodeVersion": "2.1.0" if installed else None, "anthropicKeyInEnv": False,
                          "openAiKeyInEnv": False, "autoConnect": "ask",
                          "claudeCodePath": "C:/Users/alex/AppData/Roaming/npm/claude.cmd" if installed else None})
        elif path == "/api/ai/connect":
            state["connected"] = True
            reply(route, {"connected": True, "provider": "CLAUDE_CODE", "model": "", "description": "Claude Code · your login"})
        elif path == "/api/ai/complete" and state.get("fail"):
            reply(route, {"type": "about:blank", "status": 502, "detail": "The AI provider returned an error.", "code": "PROVIDER_ERROR",
                          "reason": state["fail"]}, 502)
        elif path == "/api/ai/complete":
            body = json.loads(req.post_data)
            reply(route, {"text": "OK from the service", "json": {"ok": True} if body["json"] else None,
                          "prompt": body["promptId"] + "@1", "contractIssues": []})
        elif path == "/api/storage" and req.method == "GET":
            reply(route, state["storage"])
        elif path == "/api/storage":
            body = json.loads(req.post_data)
            st = dict(state["storage"], selected=body["mode"])
            st["restartRequired"] = st["selected"] != st["active"]
            if body.get("restart") and st["restartRequired"]:
                st["active"], st["restartRequired"] = st["selected"], False   # the "restarted" service
                state["restarts"] = state.get("restarts", 0) + 1
            state["storage"] = st
            reply(route, st)
        elif path == "/api/documents" and req.method == "GET":
            reply(route, [{"id": k, "data": v, "updatedAt": "2026-12-18T10:00:00Z"} for k, v in docs.items()])
        elif path.startswith("/api/documents/"):
            doc_id = path.rsplit("/", 1)[1]
            if req.method == "PUT":
                docs[doc_id] = json.loads(req.post_data)
            else:
                docs.pop(doc_id, None)
            route.fulfill(status=204, body="")
        else:
            reply(route, {"detail": "not found"}, 404)
        return True

    return handle


def test_app_runs_on_the_service(make_app):
    calls, docs, state = [], {"prefs": {"theme": "ocean"}}, {"connected": False, "storage": {
        "active": "file", "selected": "file", "changeable": True, "location": "C:/Users/alex/.application-desk", "restartRequired": False}}
    app = make_app(framed=False, route_extra=service_fake(calls, docs, state))
    page = app.page
    page.goto(BASE)
    page.wait_for_selector("#main h1, #main h2", timeout=8000)

    # Asks first; nothing is connected until the person says yes.
    dialog = page.locator('role=dialog[name="Connect Claude Code"]')
    dialog.wait_for(timeout=5000)
    assert "2.1.0" in dialog.inner_text()
    assert not [c for c in calls if c[1] == "/api/ai/connect"]
    dialog.get_by_role("button", name="Connect", exact=True).click()
    dialog.wait_for(state="detached", timeout=5000)
    assert [c for c in calls if c[1] == "/api/ai/connect"][0][2] == '{"provider":"CLAUDE_CODE"}'

    # Storage goes to the service: a preference change is PUT to /api/documents.
    assert ("GET", "/api/documents", None) in calls
    page.click('.tb-tile[data-name="Sakura"]')
    page.wait_for_timeout(1500)
    assert docs.get("prefs", {}).get("theme") == "sakura"

    # Model calls go through the service with the prompt id, and Settings names the service's model.
    page.goto(BASE + "#settings")
    page.wait_for_selector("text=Now using:", timeout=5000)
    assert "Application Desk service" in page.inner_text("#connect")
    page.get_by_role("button", name="Test connection").click()
    page.wait_for_selector("text=Connected: OK from the service", timeout=5000)
    sent = json.loads([c for c in calls if c[1] == "/api/ai/complete"][-1][2])
    assert sent["promptId"] == "connection.test" and sent["json"] is False
    assert sent["input"][0]["role"] == "user"
    assert not app.errors, app.errors


def test_header_shows_storage_and_settings_switches_it(make_app):
    calls, docs, state = [], {}, {"connected": True, "storage": {
        "active": "memory", "selected": "memory", "changeable": True, "location": "C:/Users/alex/.application-desk", "restartRequired": False}}
    app = make_app(framed=False, route_extra=service_fake(calls, docs, state))
    page = app.page
    page.on("dialog", lambda d: d.accept())
    page.goto(BASE)
    chip = page.locator("#tb-store")
    chip.wait_for(timeout=8000)
    assert "Temporary · cleared on restart" in chip.inner_text()
    assert "warn" in chip.get_attribute("class")

    chip.click()                                   # the chip opens Settings → Storage
    page.wait_for_selector("#storage-card .store-opt[data-mode=file]", timeout=5000)
    page.click("#storage-card .store-opt[data-mode=file]")
    page.wait_for_function("document.querySelector('#tb-store') && document.querySelector('#tb-store').textContent.includes('Saved on this computer')", timeout=15000)
    put = [c for c in calls if c[0] == "PUT" and c[1] == "/api/storage"][-1]
    assert json.loads(put[2]) == {"mode": "file", "restart": True}
    assert state.get("restarts") == 1
    assert "ok" in page.locator("#tb-store").get_attribute("class")
    assert not app.errors, app.errors


def test_settings_connects_claude_code_and_explains_when_missing(make_app):
    calls, docs, state = [], {}, {"connected": False, "installed": False, "storage": {
        "active": "file", "selected": "file", "changeable": True, "location": "C:/Users/alex/.application-desk", "restartRequired": False}}
    app = make_app(framed=False, route_extra=service_fake(calls, docs, state))
    page = app.page
    page.goto(BASE + "#settings")
    button = page.get_by_role("button", name="Connect Claude Code (your Claude login)")
    button.wait_for(timeout=8000)
    assert page.locator('role=dialog[name="Connect Claude Code"]').count() == 0   # nothing found: no prompt
    button.click()
    page.wait_for_selector("text=Claude Code was not found", timeout=5000)
    assert "CLAUDE_CODE_PATH" in page.inner_text("#connect")

    state["installed"] = True                                   # user installs / logs in, tries again
    page.get_by_role("button", name="Connect Claude Code (your Claude login)").click()
    page.wait_for_selector("text=Now using: Application Desk service", timeout=10000)
    assert [c for c in calls if c[1] == "/api/ai/connect"][-1][2] == '{"provider":"CLAUDE_CODE"}'
    assert not app.errors, app.errors


def test_failed_call_shows_the_reason(make_app):
    calls, docs, state = [], {}, {"connected": True, "fail": "Claude Code exited with 1: Error: unknown option --output-format",
                                  "storage": {"active": "file", "selected": "file", "changeable": True, "location": "C:/x", "restartRequired": False}}
    app = make_app(framed=False, route_extra=service_fake(calls, docs, state))
    page = app.page
    page.goto(BASE + "#settings")
    page.get_by_role("button", name="Test connection").first.wait_for(timeout=8000)
    page.wait_for_function("!document.querySelector('#connect button.btn').disabled", timeout=5000)
    page.get_by_role("button", name="Test connection").first.click()
    page.wait_for_selector(".test-result >> text=unknown option --output-format", timeout=5000)
    page.click("text=AI activity in this session")
    page.wait_for_selector(".trace .trace-reason >> text=unknown option", timeout=5000)
    assert not app.errors, app.errors


def test_header_shows_browser_storage_outside_the_service(make_app):
    app = make_app(framed=False)
    app.open()
    app.page.locator("#tb-store").wait_for(timeout=5000)
    assert "Saved in this browser" in app.page.locator("#tb-store").inner_text()


def test_without_the_marker_the_bridge_stays_off(make_app):
    app = make_app(framed=False)
    app.open()
    assert app.page.evaluate("typeof window.claude") == "undefined"
    assert app.page.evaluate("window.__appdeskServer === undefined")
