// Clean copy of this app's own source, for "Download the app" (taken before anything is rendered)
const APP_SOURCE = (() => {
  try {
    const hd = document.head.cloneNode(true);
    hd.querySelectorAll("script:not([data-app]), base").forEach(n => n.remove());
    const scripts = [...document.querySelectorAll("body script[data-app]")].map(s => s.outerHTML).join("\n");
    return "<!doctype html>\n<html lang=\"en\">\n<head>\n" + hd.innerHTML + "\n</head>\n<body>\n<div class=\"shell\">\n  <aside id=\"rail\" class=\"rail\" aria-label=\"Application Desk\"></aside>\n  <main id=\"main\" class=\"main\" tabindex=\"-1\"></main>\n</div>\n<noscript><p style=\"padding:24px\">Application Desk needs JavaScript to run.</p></noscript>\n" + scripts + "\n</body>\n</html>\n";
  } catch (e) { return ""; }
})();
