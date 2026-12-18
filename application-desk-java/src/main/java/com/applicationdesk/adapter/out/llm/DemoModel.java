package com.applicationdesk.adapter.out.llm;

import com.applicationdesk.application.port.out.LanguageModel;

/**
 * Offline, deterministic model for demos and end-to-end tests: recognises each prompt template by a phrase and
 * returns a valid, contract-conforming answer. Lets anyone run the whole flow with no key and no cost.
 * Its texts say they come from the demo model, so nobody mistakes them for real AI output.
 */
public class DemoModel implements LanguageModel {

    @Override
    public String complete(Request request) {
        String p = request.turns().get(0).content();
        if (p.contains("tailor a candidate")) {
            return "{\"summary\":\"[Demo model] Backend engineer whose experience matches the posting's core stack.\",\"experience\":[],\"projectOrder\":[0]}";
        }
        if (p.contains("Write a cover letter")) {
            return "{\"company\":\"Demo Company\",\"role\":\"Demo Role\",\"location\":\"Stockholm\",\"paragraphs\":[\"[Demo model] I am writing about the role.\",\"**Why me.** My CV shows the relevant experience.\"]}";
        }
        if (p.contains("Assess honestly")) {
            return "{\"requirements\":[{\"requirement\":\"Core stack\",\"type\":\"must\",\"status\":\"met\",\"evidence\":\"CV\"}],\"verdict\":\"good\",\"score\":70,"
                    + "\"summary\":\"[Demo model] Good overall match.\",\"fits\":[{\"point\":\"Core stack\",\"evidence\":\"CV\"}],"
                    + "\"gaps\":[{\"point\":\"Local language\",\"severity\":\"medium\",\"suggestion\":\"Mention your level.\"}],\"questions\":[],\"dealbreakers\":[]}";
        }
        if (p.contains("Identify the language")) {
            return "{\"language\":\"Unknown\",\"english\":\"[Demo model] Translation is not available offline.\"}";
        }
        if (p.contains("Review this")) {
            return "{\"suggestions\":[{\"title\":\"Use the posting's terms\",\"detail\":\"[Demo model] Mirror the posting's key terms where true.\",\"evidence\":\"CV\"}],\"canAdd\":[],\"cannotAdd\":[]}";
        }
        if (p.contains("Convert this CV text")) {
            return "{\"name\":\"Demo Candidate\",\"title\":\"Engineer\",\"experience\":[],\"skills\":[]}";
        }
        return "[Demo model] This is a placeholder answer. Connect Claude Code or add an API key in Settings for real answers.";
    }

    @Override
    public String describe() {
        return "Demo model (offline)";
    }
}
