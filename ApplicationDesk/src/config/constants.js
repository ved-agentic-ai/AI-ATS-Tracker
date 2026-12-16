// ---------- Application Desk ----------
const LIBS = {
  jspdf: "https://cdn.jsdelivr.net/npm/jspdf@2.5.2/dist/jspdf.umd.min.js",
  pdfjs: "https://cdn.jsdelivr.net/npm/pdfjs-dist@3.11.174/build/pdf.min.js",
  pdfworker: "https://cdn.jsdelivr.net/npm/pdfjs-dist@3.11.174/build/pdf.worker.min.js",
  mammoth: "https://cdn.jsdelivr.net/npm/mammoth@1.12.1/mammoth.browser.min.js",
  docx: "https://cdn.jsdelivr.net/npm/docx@9.7.1/dist/index.iife.js",
  jszip: "https://cdn.jsdelivr.net/npm/jszip@3.10.1/dist/jszip.min.js"
};
const LKEY = "application-desk-v1";
const VIEWS = ["new", "apps", "app", "replies", "history", "work", "master", "settings"];
const STATUSES = [["saved", "Draft"], ["applied", "Applied"], ["interview", "Interview"], ["offer", "Offer"], ["rejected", "Closed"]];

