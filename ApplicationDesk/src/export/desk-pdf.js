// ---------- Application Desk PDF renderer: reproduces the original CV / cover-letter design ----------
var DESK = (function () {
  const NAVY = [46, 58, 79], TEAL = [74, 155, 156], INK = [31, 31, 31], GRAY = [122, 122, 122], LIGHT = [207, 220, 221];
  const PW = 595.28, PH = 841.89, L = 51, R = 555.3;
  // Page area and page-break rules. Defaults are the Application Desk design (and what the Java port renders); a CV
  // can carry layout options (cv.layout, F-CV-LAYOUT) that renderCV applies for one render:
  //   flow:    let sections and entries continue on the next page instead of moving whole blocks (no big gaps)
  //   compact: smaller top/bottom page margins on continuation pages (about one more line block per page)
  let TOP = 42, BOTTOM = 790, KEEP = true;
  // Font for one render. "helvetica" = the standard PDF font (WinAnsi only, nothing embedded). When the text has a
  // character WinAnsi lacks and the caller supplies Unicode font files (opts.fonts), Liberation Sans is embedded:
  // same widths as Helvetica, so the layout is identical, and every character prints as typed (F-EXP-UNICODE).
  let FAMILY = "helvetica", UNI = false, FONTS = null;
  // Run one render with the right font: Unicode font only if the content needs it and the files were supplied.
  function withFont(text, opts, fn) {
    const use = !!(opts && opts.fonts && needsUnicode(text));
    FAMILY = use ? "LiberationSans" : "helvetica"; UNI = use; FONTS = use ? opts.fonts : null;
    try { return fn(); } finally { FAMILY = "helvetica"; UNI = false; FONTS = null; }
  }
  const WIN = "€‚ƒ„…†‡ˆ‰Š‹ŒŽ‘’“”•–—˜™š›œžŸ";
  const MAP = { "→": "->", "←": "<-", "≈": "~", "−": "-", "‑": "-", "‐": "-", "≥": ">=", "≤": "<=", "×": "x", "✓": "", "★": "*", "\u00A0": " ", "\u202F": " ", "\u2009": " ",
    // Latin letters with a stroke or other mark that Unicode does not decompose, so the accent fallback below can't
    // reach them; without these, "Sławińska" printed as "S?awinska". Standard PDF fonts have no ł, so it becomes l.
    "ł": "l", "Ł": "L", "đ": "d", "Đ": "D", "ħ": "h", "Ħ": "H", "ı": "i", "ŀ": "l", "Ŀ": "L", "ŧ": "t", "Ŧ": "T", "ŋ": "n", "Ŋ": "N", "ĸ": "k", "ſ": "s", "ƀ": "b", "ɨ": "i" };
  // True when some character in the text would not print exactly with the standard font.
  function needsUnicode(s) {
    for (const ch of String(s == null ? "" : s)) {
      const c = ch.codePointAt(0);
      if (c < 256 || WIN.includes(ch) || /[\u00A0\u202F\u2009\u2010\u2011\u2212\u2192\u2190\u2248\u2265\u2264\u00D7\u2713\u2605\u00AD]/.test(ch)) continue;
      if (/\s/.test(ch)) continue;
      return true;
    }
    return false;
  }
  function clean(s) {
    s = String(s == null ? "" : s);
    if (UNI) { // embedded Unicode font: keep every letter; only invisible and unsupported symbols are simplified
      let o = "";
      for (const ch of s) o += ch === "\u00AD" ? "" : ch === "\u202F" || ch === "\u2009" ? " " : ch === "✓" ? "" : ch === "★" ? "*" : ch;
      return o;
    }
    let o = "";
    for (const ch of s) {
      const c = ch.codePointAt(0);
      if (c < 256 && c !== 0xAD) o += ch;
      else if (WIN.includes(ch)) o += ch;
      else if (MAP[ch] != null) o += MAP[ch];
      else if (ch.normalize("NFD")[0].codePointAt(0) < 256) o += ch.normalize("NFD")[0];
      else o += "?";
    }
    return o;
  }
  const BL = (top, size) => top + size * 0.79; // pdf "top" to baseline

  function makeDoc(jsPDF) {
    const doc = new jsPDF({ unit: "pt", format: "a4", compress: true });
    if (UNI && FONTS) { // register the embedded font (jsPDF subsets it to the glyphs used when it writes the file)
      [["normal", "regular"], ["bold", "bold"], ["italic", "italic"]].forEach(([style, k]) => {
        const name = "LiberationSans-" + style + ".ttf";
        doc.addFileToVFS(name, FONTS[k]); doc.addFont(name, "LiberationSans", style); // TrueType: Identity-H by default
      });
    }
    const D = { doc, y: TOP };
    D.font = (style, size, color) => { doc.setFont(FAMILY, style); doc.setFontSize(size); doc.setTextColor(color[0], color[1], color[2]); };
    D.text = (s, x, top, size, style, color, opt) => { D.font(style, size, color); doc.text(clean(s), x, BL(top, size), opt || {}); };
    D.width = (s, size, style) => { doc.setFont(FAMILY, style); doc.setFontSize(size); return doc.getTextWidth(clean(s)); };
    D.line = (x1, y, x2, color, w) => { doc.setDrawColor(color[0], color[1], color[2]); doc.setLineWidth(w); doc.line(x1, y, x2, y); };
    D.rect = (x, y, w, h, color) => { doc.setFillColor(color[0], color[1], color[2]); doc.rect(x, y, w, h, "F"); };
    D.newPage = () => { doc.addPage(); D.y = TOP; };
    D.need = h => { if (D.y + h > BOTTOM) { D.newPage(); return true; } return false; };
    // Plain wrapped text
    D.wrap = (s, size, style, maxW) => { doc.setFont(FAMILY, style); doc.setFontSize(size); return doc.splitTextToSize(clean(s), maxW); };
    // Rich text with **bold** runs, greedy wrapping
    D.richLines = (md, size, maxW) => {
      const words = []; let cur = null, pendingSpace = false;
      String(md || "").split("**").forEach((part, i) => {
        const bold = i % 2 === 1;
        clean(part).split(/( +)/).forEach(tok => {
          if (!tok) return;
          if (/^ +$/.test(tok)) { pendingSpace = true; cur = null; return; }
          if (!cur || pendingSpace) { cur = { segs: [], w: 0 }; words.push(cur); }
          const w = D.width(tok, size, bold ? "bold" : "normal");
          cur.segs.push({ t: tok, b: bold, w }); cur.w += w; pendingSpace = false;
        });
      });
      const sp = D.width(" ", size, "normal");
      const lines = []; let line = [], lw = 0;
      words.forEach(wd => {
        const add = line.length ? sp + wd.w : wd.w;
        if (line.length && lw + add > maxW) { lines.push(line); line = [wd]; lw = wd.w; }
        else { line.push(wd); lw += add; }
      });
      if (line.length) lines.push(line);
      lines.sp = sp;
      return lines;
    };
    D.drawRichLine = (line, x, top, size, color, sp) => {
      let cx = x;
      line.forEach((wd, i) => {
        if (i) cx += sp;
        wd.segs.forEach(sg => { D.font(sg.b ? "bold" : "normal", size, color); doc.text(sg.t, cx, BL(top, size)); cx += sg.w; });
      });
    };
    // Draw rich paragraph at D.y with page breaks; returns nothing, advances D.y to bottom of last line
    D.rich = (md, x, size, step, maxW, color) => {
      const lines = D.richLines(md, size, maxW);
      lines.forEach((ln, i) => {
        if (i) D.y += step;
        if (D.y + size > BOTTOM) D.newPage();
        D.drawRichLine(ln, x, D.y, size, color || INK, lines.sp);
      });
      D.y += size;
    };
    D.plain = (s, x, size, style, color, step, maxW) => {
      const lines = D.wrap(s, size, style, maxW);
      lines.forEach((ln, i) => { if (i) D.y += step; if (D.y + size > BOTTOM) D.newPage(); D.text(ln, x, D.y, size, style, color); });
      D.y += size;
    };
    return D;
  }

  function header(D, cv) {
    D.rect(0, 42, 17, 38, NAVY);
    D.text(cv.name || "Your name", L, 42.2, 25, "normal", NAVY);
    D.text(cv.title || "", L, 70.1, 12.5, "normal", TEAL);
    let t = 41;
    (cv.contacts || []).filter(c => c && c.value).forEach(c => {
      const lab = (c.label || "") + ": ";
      D.text(lab, 423, t, 8.8, "bold", TEAL);
      const lw = D.width(lab, 8.8, "bold");
      D.text(c.value, 423 + lw, t, 8.8, "normal", INK);
      t += 13;
    });
    return Math.max(82.6, t - 13 + 8.8);
  }
  function section(D, title, minAfter) {
    D.need(45 + (KEEP ? (minAfter || 30) : 30));
    if (D.y > TOP + 1) D.y += 18.5; else D.y = 52.7;
    D.text(String(title).toUpperCase(), L, D.y, 13, "bold", NAVY);
    const ly = D.y + 15.3;
    D.line(L, ly, R, LIGHT, 0.6);
    D.line(L, ly, 113, TEAL, 2.4);
    D.y = ly + 10.9;
  }
  function bullets(D, list, size) {
    (list || []).filter(b => String(b || "").trim()).forEach((b, i) => {
      const lines = D.richLines(b, 9.2, R - 63);
      if (i) D.y += 1.9 + 12.4 - 9.2 + 0; // gap between bullets
      if (D.y + Math.min(lines.length, 2) * 12.4 > BOTTOM) D.newPage();
      D.text("•", 52, D.y - 0.6, 10, "normal", TEAL);
      lines.forEach((ln, k) => {
        if (k) D.y += 12.4;
        if (D.y + 9.2 > BOTTOM) D.newPage();
        D.drawRichLine(ln, 63, D.y, 9.2, INK, lines.sp);
      });
      D.y += 9.2;
    });
  }
  function footer(D) {
    const n = D.doc.getNumberOfPages();
    for (let i = 1; i <= n; i++) {
      D.doc.setPage(i);
      D.text(`Page ${i} of ${n}`, R, 813.1, 8.5, "italic", GRAY, { align: "right" });
    }
  }

  function renderCV(jsPDF, cv, opts) {
    const lay = (cv && cv.layout) || {};
    TOP = lay.compact ? 30 : 42; BOTTOM = lay.compact ? 802 : 790; KEEP = !lay.flow;
    try { return withFont(JSON.stringify(cv || {}), opts, () => renderCVBody(jsPDF, cv)); } finally { TOP = 42; BOTTOM = 790; KEEP = true; }
  }
  function cvPages(jsPDF, cv, opts) { return renderCV(jsPDF, cv, opts).getNumberOfPages(); }
  function renderCVBody(jsPDF, cv) {
    const D = makeDoc(jsPDF);
    const hb = header(D, cv);
    D.y = hb + 23.1;
    if ((cv.summary || "").trim()) { D.rich(cv.summary, L, 9.4, 13, R - L, INK); }
    D.y += 7.7;
    D.line(0, D.y, PW, NAVY, 1.3);
    D.y -= 1.8;

    const exp = (cv.experience || []).filter(e => e && (e.role || e.company));
    if (exp.length) {
      section(D, cv.experienceTitle || "Work experience");
      exp.forEach((e, i) => {
        if (i) {
          D.y += 7.8;
          if (D.y + (KEEP ? 80 : 50) > BOTTOM) D.newPage();
          D.line(L, D.y, R, LIGHT, 0.8);
          D.doc.setFillColor(TEAL[0], TEAL[1], TEAL[2]); D.doc.circle((L + R) / 2, D.y, 1.8, "F");
          D.y += 12.9;
        } else if (D.y + (KEEP ? 80 : 50) > BOTTOM) D.newPage();
        D.rect(0, D.y - 0.9, 14, 27, TEAL);
        D.text(e.role || "", L, D.y, 11.5, "bold", NAVY); D.y += 14.8;
        if (e.company) { D.text(e.company, L, D.y, 10.5, "normal", INK); D.y += 13.5; }
        if (e.dates || e.location) {
          D.text(e.dates || "", L, D.y, 8.6, "italic", TEAL);
          if (e.location) D.text(e.location, R, D.y, 8.6, "italic", TEAL, { align: "right" });
          D.y += 11.5;
        }
        if (e.blurb) { D.plain(e.blurb, L, 8.2, "italic", GRAY, 10.5, R - L); D.y -= 8.2; D.y += 13.1; }
        else D.y += 1.6;
        bullets(D, e.bullets);
      });
    }

    const lp = cv.liveProjects;
    if (lp && ((lp.links || []).length || lp.intro)) {
      section(D, lp.title || "AI projects (live)");
      if (lp.intro) { D.plain(lp.intro, L, 9.2, "normal", INK, 12.2, R - L); D.y += 3; }
      if (lp.tech) { D.plain(lp.tech, L, 8.4, "italic", GRAY, 11, R - L); D.y += 5.2; }
      (lp.links || []).filter(Boolean).forEach((u, i) => {
        if (i) D.y += 3.8;
        D.need(12);
        D.text("•", 52, D.y - 0.6, 10, "normal", TEAL);
        D.text(u, 63, D.y, 9.2, "normal", TEAL);
        const w = D.width(u, 9.2, "normal");
        D.line(63, D.y + 8.5, 63 + w, TEAL, 0.5);
        const url = /^https?:\/\//.test(u) ? u : "https://" + u;
        try { D.doc.link(63, D.y, w, 9.2, { url }); } catch (e) {}
        D.y += 9.2;
      });
    }

    const pr = (cv.projects || []).filter(p => p && p.name);
    if (pr.length) {
      section(D, cv.projectsTitle || "Selected projects");
      pr.forEach((p, i) => {
        if (i) D.y += 10.1;
        if (D.y + (KEEP ? 70 : 45) > BOTTOM) D.newPage();
        D.rect(0, D.y - 0.3, 14, 22, TEAL);
        const nl = D.wrap(p.name, 11, "bold", R - L);
        nl.forEach((ln, k) => { if (k) D.y += 13; D.text(ln, L, D.y, 11, "bold", NAVY); });
        D.y += 13.5;
        if (p.client) { D.text(p.client, L, D.y, 8.6, "italic", TEAL); D.y += 10.9; }
        if (p.tech) { D.plain(p.tech, L, 8.2, "italic", GRAY, 10.5, R - L); D.y += 4.9; }
        else D.y += 2;
        bullets(D, p.bullets);
      });
    }

    const sk = (cv.skills || []).filter(s => s && (s.category || s.items));
    if (sk.length) {
      const tableH = sk.reduce((a, s) => a + Math.max(D.wrap(s.items || "", 9, "normal", R - 183).length, 1) * 12 + 9, 0);
      section(D, cv.skillsTitle || "Technical skills", Math.min(tableH, 300));
      sk.forEach((s, i) => {
        const vl = D.wrap(s.items || "", 9, "normal", R - 183);
        const ll = D.wrap(s.category || "", 9, "bold", 183 - L - 8);
        const rows = Math.max(vl.length, ll.length);
        if (i) { D.y += 2.6; D.need(rows * 12 + 6); if (D.y > TOP + 1) { D.line(L, D.y, R, LIGHT, 0.5); D.y += 6.4; } }
        ll.forEach((ln, k) => D.text(ln, L, D.y + k * 12, 9, "bold", NAVY));
        vl.forEach((ln, k) => D.text(ln, 183, D.y + k * 12, 9, "normal", INK));
        D.y += (rows - 1) * 12 + 9;
      });
    }

    const ce = (cv.certifications || []).filter(c => c && c.name);
    if (ce.length) {
      section(D, cv.certificationsTitle || "Certifications");
      const colW = 240, xs = [L, 303];
      for (let i = 0; i < ce.length; i += 2) {
        const pair = ce.slice(i, i + 2);
        const lines = pair.map(c => D.wrap(c.name, 9.3, "normal", colW));
        const nameRows = Math.max.apply(null, lines.map(l => l.length));
        if (i) D.y += 8.7;
        D.need(nameRows * 12 + 20);
        pair.forEach((c, k) => {
          const x = xs[k];
          lines[k].forEach((ln, j) => D.text(ln, x, D.y + j * 12, 9.3, "normal", INK));
          const iy = D.y + (lines[k].length - 1) * 12 + 12.1;
          let cx = x;
          if (c.issuer) { D.text(c.issuer, cx, iy, 8.2, "italic", GRAY); cx += D.width(c.issuer, 8.2, "italic"); }
          if (c.date) {
            if (c.issuer) { const sep = "  \u00B7  "; D.text(sep, cx, iy, 8.2, "italic", TEAL); cx += D.width(sep, 8.2, "italic"); }
            D.text(c.date, cx, iy, 8.2, "italic", TEAL);
          }
        });
        D.y += (nameRows - 1) * 12 + 12.1 + 8.2;
      }
    }

    const ed = (cv.education || []).filter(e => e && (e.degree || e.school));
    if (ed.length) {
      section(D, cv.educationTitle || "Education");
      ed.forEach((e, i) => {
        if (i) D.y += 8;
        D.need(26);
        D.plain(e.degree || "", L, 10, "normal", INK, 12.5, R - L);
        if (e.school) { D.y += 4.2; D.plain(e.school, L, 8.4, "italic", GRAY, 11, R - L); }
      });
    }

    const la = (cv.languages || []).filter(l => l && l.name);
    if (la.length) {
      section(D, cv.languagesTitle || "Languages");
      const xs = [L, 219, 387];
      for (let i = 0; i < la.length; i += 3) {
        if (i) D.y += 10;
        D.need(26);
        la.slice(i, i + 3).forEach((l, k) => {
          D.text(l.name, xs[k], D.y, 9.8, "normal", INK);
          if (l.level) D.text(l.level, xs[k], D.y + 14.3, 8.2, "italic", GRAY);
        });
        D.y += 14.3 + 8.2;
      }
    }
    footer(D);
    return D.doc;
  }

  function renderLetter(jsPDF, cv, lt, opts) {
    return withFont(JSON.stringify([cv && cv.name, cv && cv.title, cv && cv.contacts, lt || {}]), opts, () => renderLetterBody(jsPDF, cv, lt));
  }
  function renderLetterBody(jsPDF, cv, lt) {
    const D = makeDoc(jsPDF);
    header(D, cv);
    D.line(0, 125, PW, NAVY, 1.3);
    D.y = 144.7;
    if (lt.date) { D.text(lt.date, L, D.y, 9.2, "italic", TEAL); D.y += 20.5; }
    if (lt.toLabel) { D.text(lt.toLabel, L, D.y, 9.8, "bold", INK); D.y += 13.5; }
    if (lt.toLine) { D.plain(lt.toLine, L, 9.8, "normal", INK, 13.5, R - L); D.y += 11.8; } else D.y += 8;
    if (lt.re) {
      D.plain(lt.re, L, 11.2, "bold", NAVY, 14, R - L);
      const ly = D.y + 2.5;
      D.line(L, ly, R, LIGHT, 0.6); D.line(L, ly, 113, TEAL, 2.4);
      D.y = ly + 14;
    }
    if (lt.salutation) { D.text(lt.salutation, L, D.y, 9.9, "normal", INK); D.y += 20; }
    (lt.paragraphs || []).filter(p => String(p || "").trim()).forEach((p, i) => {
      if (i) D.y += 21 - 9.9;
      D.rich(p, L, 9.9, 14, R - L, INK);
    });
    D.y += 25.1 - 9.9;
    if (D.y + 70 > BOTTOM) D.newPage();
    D.text(lt.closing || "Sincerely,", L, D.y, 9.9, "normal", INK);
    D.y += 34.4;
    D.text(cv.name || "", L, D.y, 17, "normal", NAVY);
    D.y += 20;
    D.text(cv.title || "", L, D.y, 9.4, "normal", TEAL);
    footer(D);
    return D.doc;
  }

  function cvToText(cv) {
    if (!cv) return "";
    const strip = s => String(s || "").replace(/\*\*/g, "");
    let t = [cv.name, cv.title].concat((cv.contacts || []).map(c => c.value)).join(" ") + "\n" + strip(cv.summary) + "\n";
    (cv.experience || []).forEach(e => { t += [e.role, e.company, e.location, e.blurb].join(" ") + "\n" + (e.bullets || []).map(strip).join("\n") + "\n"; });
    if (cv.liveProjects) t += [cv.liveProjects.intro, cv.liveProjects.tech].join(" ") + "\n";
    (cv.projects || []).forEach(p => { t += [p.name, p.tech].join(" ") + "\n" + (p.bullets || []).map(strip).join("\n") + "\n"; });
    (cv.skills || []).forEach(s => { t += s.category + ": " + s.items + "\n"; });
    (cv.certifications || []).forEach(c => { t += c.name + "\n"; });
    (cv.education || []).forEach(e => { t += e.degree + " " + e.school + "\n"; });
    (cv.languages || []).forEach(l => { t += l.name + " (" + l.level + ")\n"; });
    return t;
  }

  return { renderCV, renderLetter, cvPages, cvToText, clean, needsUnicode };
})();
if (typeof module !== "undefined") module.exports = DESK;

