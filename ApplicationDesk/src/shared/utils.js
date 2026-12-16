// ---------- helpers ----------
const $ = (s, r) => (r || document).querySelector(s);
function h(tag, attrs) {
  const el = document.createElement(tag);
  if (attrs) for (const k in attrs) {
    const v = attrs[k];
    if (v == null || v === false) continue;
    if (k === "class") el.className = v;
    else if (k === "text") el.textContent = v;
    else if (k === "value") el.value = v;
    else if (k === "checked") el.checked = !!v;
    else if (k === "style") el.style.cssText = v;
    else if (k.slice(0, 2) === "on") el.addEventListener(k.slice(2), v);
    else el.setAttribute(k, v === true ? "" : v);
  }
  for (let i = 2; i < arguments.length; i++) append(el, arguments[i]);
  return el;
}
function append(el, k) {
  if (k == null || k === false) return;
  if (Array.isArray(k)) { k.forEach(x => append(el, x)); return; }
  el.append(k.nodeType ? k : document.createTextNode(String(k)));
}
const uid = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
const clone = o => JSON.parse(JSON.stringify(o == null ? null : o));
const listJoin = a => a.length < 2 ? (a[0] || "") : a.slice(0, -1).join(", ") + " and " + a[a.length - 1];
const scoreClass = n => n == null ? "" : n >= 75 ? "hi" : n >= 55 ? "mid" : "lo";
function withTimeout(p, ms) {
  return new Promise((res, rej) => { const t = setTimeout(() => rej({ code: "timeout" }), ms); p.then(v => { clearTimeout(t); res(v); }, e => { clearTimeout(t); rej(e); }); });
}
const libs = {};
function loadScript(src) {
  if (!libs[src]) libs[src] = new Promise((res, rej) => {
    const s = document.createElement("script"); s.src = src; s.async = true;
    s.onload = () => res(); s.onerror = () => { delete libs[src]; rej(new Error("Could not load " + src)); };
    document.head.append(s);
  });
  return libs[src];
}
function capUse(name) {
  try { return window.claude && typeof window.claude.use === "function" ? window.claude.use(name).catch(() => null) : Promise.resolve(null); }
  catch (e) { return Promise.resolve(null); }
}



