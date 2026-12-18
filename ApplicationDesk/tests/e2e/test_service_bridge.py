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
            reply(route, {"claudeCodeInstalled": True, "claudeCodeVersion": "2.1.0", "anthropicKeyInEnv": False,
                          "openAiKeyInEnv": False, "autoConnect": "ask"})
        elif path == "/api/ai/connect":
            state["connected"] = True
            reply(route, {"connected": True, "provider": "CLAUDE_CODE", "model": "", "description": "Claude Code · your login"})
        elif path == "/api/ai/complete":
            body = json.loads(req.post_data)
            reply(route, {"text": "OK from the service", "json": {"ok": True} if body["json"] else None,
                          "prompt": body["promptId"] + "@1", "contractIssues": []})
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
    calls, docs, state = [], {"prefs": {"theme": "ocean"}}, {"connected": False}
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


def test_without_the_marker_the_bridge_stays_off(make_app):
    app = make_app(framed=False)
    app.open()
    assert app.page.evaluate("typeof window.claude") == "undefined"
    assert app.page.evaluate("window.__appdeskServer === undefined")
