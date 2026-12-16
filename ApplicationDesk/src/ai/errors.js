// ---------- Claude ----------
function claudeErr(e) {
  const c = e && e.code;
  if (c === "not_granted") { AI.sample = null; return "Claude wasn’t allowed for this page, so Claude features are off. Reload the page to be asked again."; }
  if (c === "no_ai") return "No AI model is connected. Open Settings and add your API key.";
  if (c === "bad_key") return "The API key was refused" + (e.message ? ": " + e.message : "") + ". Check it in Settings.";
  if (c === "bad_model") return "That model name wasn’t found" + (e.message ? ": " + e.message : "") + ". Check it in Settings.";
  if (c === "network") return "Couldn’t reach Claude. Check your connection and try again.";
  if (c === "api_error") return "Claude returned an error" + (e.message ? ": " + e.message : ".") ;
  if (c === "rate_limited") return "Too many Claude requests right now. Wait a minute and try again.";
  if (c === "invalid_json") return "Claude’s answer was cut short or couldn’t be read. Try again.";
  if (c === "cancelled") return null;
  return "Claude couldn’t finish that request. Try again.";
}
